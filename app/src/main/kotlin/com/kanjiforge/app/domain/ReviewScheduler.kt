package com.kanjiforge.app.domain

import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/**
 * Free Spaced Repetition Scheduler (FSRS-5) implementation using the DSR
 * (Difficulty, Stability, Retrievability) memory model.
 *
 * Uses the official 19 default FSRS-5 parameters (w0..w18) and power-law
 * forgetting curve R(t, S) = (1 + FACTOR * t / S)^DECAY with DECAY = -0.5.
 */
class ReviewScheduler(
    private val weights: DoubleArray = DEFAULT_WEIGHTS,
    private val desiredRetention: Double = DEFAULT_DESIRED_RETENTION,
    private val maximumIntervalDays: Double = MAX_INTERVAL_DAYS,
) {
    init {
        require(weights.size == 19) { "FSRS-5 requires 19 parameters, got ${weights.size}." }
        require(desiredRetention in 0.70..0.99) { "Desired retention must be in 0.70..0.99." }
    }

    fun schedule(
        previous: ReviewRecord?,
        rating: Rating,
        now: Long,
        type: ReviewType = previous?.type ?: ReviewType.KANJI,
        id: String = previous?.id.orEmpty(),
        desiredRetention: Double = this.desiredRetention,
    ): ReviewRecord {
        require(desiredRetention in 0.70..0.99) { "Desired retention must be in 0.70..0.99." }
        val grade = rating.toGrade()
        val isFirstReview = previous == null || (previous.repetitions == 0 && previous.lapses == 0 && previous.stability == null)

        val newStability: Double
        val newDifficulty: Double
        val newRepetitions: Int
        val newLapses: Int

        if (isFirstReview) {
            newStability = initialStability(grade)
            newDifficulty = initialDifficulty(grade)
            if (rating == Rating.AGAIN) {
                newRepetitions = 0
                newLapses = 1
            } else {
                newRepetitions = 1
                newLapses = 0
            }
        } else {
            val prev = previous!!
            val prevStability = (prev.stability ?: max(prev.intervalDays, MIN_STABILITY)).coerceAtLeast(MIN_STABILITY)
            val prevDifficulty = (prev.difficulty ?: initialDifficulty(prev.lastRating.toGrade())).coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
            val elapsedDays = ((now - prev.lastReviewedAt).coerceAtLeast(0L)).toDouble() / MILLIS_PER_DAY

            newDifficulty = nextDifficulty(prevDifficulty, grade)
            newStability = if (elapsedDays < 1.0) {
                shortTermStability(prevStability, grade)
            } else {
                val retrievability = retrievability(elapsedDays, prevStability)
                if (rating == Rating.AGAIN) {
                    nextForgetStability(newDifficulty, prevStability, retrievability)
                } else {
                    nextRecallStability(newDifficulty, prevStability, retrievability, grade)
                }
            }

            if (rating == Rating.AGAIN) {
                newRepetitions = 0
                newLapses = prev.lapses + 1
            } else {
                newRepetitions = prev.repetitions + 1
                newLapses = prev.lapses
            }
        }

        val intervalDays = if (rating == Rating.AGAIN) {
            RELEARN_INTERVAL_DAYS
        } else {
            nextIntervalDays(newStability, desiredRetention)
        }

        return ReviewRecord(
            type = type,
            id = id,
            repetitions = newRepetitions,
            intervalDays = intervalDays,
            dueAt = now + (intervalDays * MILLIS_PER_DAY).toLong(),
            lastReviewedAt = now,
            firstReviewedAt = previous?.firstReviewedAt ?: previous?.lastReviewedAt ?: now,
            lastRating = rating,
            stability = newStability,
            difficulty = newDifficulty,
            lapses = newLapses,
        )
    }

    /**
     * Previews the resulting interval (in days) for every [Rating] without mutating state.
     */
    fun previewIntervals(
        previous: ReviewRecord?,
        now: Long,
        desiredRetention: Double = this.desiredRetention,
    ): Map<Rating, Double> = Rating.entries.associateWith { rating ->
        schedule(
            previous = previous,
            rating = rating,
            now = now,
            type = previous?.type ?: ReviewType.KANJI,
            id = previous?.id.orEmpty(),
            desiredRetention = desiredRetention,
        ).intervalDays
    }

    /**
     * Current estimated probability of recall (0.0..1.0) for [record] at [now].
     */
    fun currentRetrievability(record: ReviewRecord, now: Long): Double {
        val prevStability = (record.stability ?: max(record.intervalDays, MIN_STABILITY)).coerceAtLeast(MIN_STABILITY)
        val elapsedDays = ((now - record.lastReviewedAt).coerceAtLeast(0L)).toDouble() / MILLIS_PER_DAY
        return retrievability(elapsedDays, prevStability)
    }

    /**
     * Power-law forgetting curve: probability of recall after [elapsedDays] given [stability].
     * Satisfies R(S, S) = 0.90.
     */
    fun retrievability(elapsedDays: Double, stability: Double): Double {
        if (elapsedDays <= 0.0) return 1.0
        val safeStability = stability.coerceAtLeast(MIN_STABILITY)
        return (1.0 + FACTOR * elapsedDays / safeStability).pow(DECAY)
    }

    /**
     * Next review interval (in days) at which retrievability reaches [desiredRetention].
     */
    fun nextIntervalDays(
        stability: Double,
        desiredRetention: Double = this.desiredRetention,
    ): Double {
        require(desiredRetention in 0.70..0.99) { "Desired retention must be in 0.70..0.99." }
        val raw = (stability / FACTOR) * (desiredRetention.pow(1.0 / DECAY) - 1.0)
        return raw.coerceIn(1.0, maximumIntervalDays)
    }

    internal fun initialStability(grade: Int): Double =
        weights[grade - 1].coerceAtLeast(MIN_STABILITY)

    internal fun initialDifficulty(grade: Int): Double =
        (weights[4] - exp(weights[5] * (grade - 1)) + 1.0).coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)

    internal fun nextDifficulty(difficulty: Double, grade: Int): Double {
        val deltaD = -weights[6] * (grade - 3)
        val damped = difficulty + deltaD * (10.0 - difficulty) / 9.0
        val meanReversionTarget = initialDifficulty(GRADE_EASY)
        return (weights[7] * meanReversionTarget + (1.0 - weights[7]) * damped)
            .coerceIn(MIN_DIFFICULTY, MAX_DIFFICULTY)
    }

    internal fun shortTermStability(stability: Double, grade: Int): Double {
        val updated = stability * exp(weights[17] * (grade - 3 + weights[18]))
        return updated.coerceAtLeast(MIN_STABILITY)
    }

    internal fun nextRecallStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double,
        grade: Int,
    ): Double {
        val hardPenalty = if (grade == GRADE_HARD) weights[15] else 1.0
        val easyBonus = if (grade == GRADE_EASY) weights[16] else 1.0
        val growthFactor = exp(weights[8]) *
            (11.0 - difficulty) *
            stability.pow(-weights[9]) *
            (exp(weights[10] * (1.0 - retrievability)) - 1.0) *
            hardPenalty *
            easyBonus
        return (stability * (1.0 + growthFactor)).coerceAtLeast(MIN_STABILITY)
    }

    internal fun nextForgetStability(
        difficulty: Double,
        stability: Double,
        retrievability: Double,
    ): Double {
        val postLapse = weights[11] *
            difficulty.pow(-weights[12]) *
            ((stability + 1.0).pow(weights[13]) - 1.0) *
            exp(weights[14] * (1.0 - retrievability))
        return min(postLapse, stability).coerceAtLeast(MIN_STABILITY)
    }

    private fun Rating.toGrade(): Int = when (this) {
        Rating.AGAIN -> GRADE_AGAIN
        Rating.HARD -> GRADE_HARD
        Rating.GOOD -> GRADE_GOOD
        Rating.EASY -> GRADE_EASY
    }

    companion object {
        const val DEFAULT_DESIRED_RETENTION = 0.90
        const val MAX_INTERVAL_DAYS = 36_500.0
        const val RELEARN_INTERVAL_DAYS = 10.0 / 1440.0
        private const val MILLIS_PER_DAY = 86_400_000.0
        private const val MIN_STABILITY = 0.1
        private const val MIN_DIFFICULTY = 1.0
        private const val MAX_DIFFICULTY = 10.0
        private const val DECAY = -0.5
        private const val FACTOR = 19.0 / 81.0

        private const val GRADE_AGAIN = 1
        private const val GRADE_HARD = 2
        private const val GRADE_GOOD = 3
        private const val GRADE_EASY = 4

        /** Official FSRS-5 default 19 parameters (w0..w18). */
        val DEFAULT_WEIGHTS: DoubleArray = doubleArrayOf(
            0.40255, 1.18385, 3.173, 15.69105,
            7.1949, 0.5345, 1.4604, 0.0046,
            1.54575, 0.1192, 1.01925,
            1.9395, 0.11, 0.29605, 2.2698,
            0.2315, 2.9898,
            0.51655, 0.6621,
        )

        /** Identifies reviews with repeated lapses, high FSRS difficulty, or a recent miss. */
        fun isTroubleReview(record: ReviewRecord): Boolean =
            record.lapses >= 2 ||
                (record.difficulty != null && record.difficulty >= 7.5) ||
                record.lastRating == Rating.AGAIN
    }
}
