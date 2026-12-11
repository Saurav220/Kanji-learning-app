package com.kanjiforge.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewSchedulerTest {
    private val scheduler = ReviewScheduler()
    private val dayMs = 86_400_000L
    private val t0 = 1_700_000_000_000L

    @Test
    fun initialRatings_produceOrderedFsrsStabilityAndDifficulty() {
        val again = scheduler.schedule(null, Rating.AGAIN, t0, ReviewType.KANJI, "日")
        val hard = scheduler.schedule(null, Rating.HARD, t0, ReviewType.KANJI, "日")
        val good = scheduler.schedule(null, Rating.GOOD, t0, ReviewType.KANJI, "日")
        val easy = scheduler.schedule(null, Rating.EASY, t0, ReviewType.KANJI, "日")

        assertEquals(ReviewScheduler.DEFAULT_WEIGHTS[0], again.stability!!, 1e-6)
        assertEquals(ReviewScheduler.DEFAULT_WEIGHTS[1], hard.stability!!, 1e-6)
        assertEquals(ReviewScheduler.DEFAULT_WEIGHTS[2], good.stability!!, 1e-6)
        assertEquals(ReviewScheduler.DEFAULT_WEIGHTS[3], easy.stability!!, 1e-6)

        assertTrue(again.difficulty!! > hard.difficulty!!)
        assertTrue(hard.difficulty!! > good.difficulty!!)
        assertTrue(good.difficulty!! > easy.difficulty!!)
        assertEquals(ReviewScheduler.RELEARN_INTERVAL_DAYS, again.intervalDays, 1e-6)
        assertEquals(1, again.lapses)
        assertEquals(0, good.lapses)
        assertEquals(1, good.repetitions)
    }

    @Test
    fun forgettingCurve_matchesNinetyPercentAtStability() {
        assertEquals(1.0, scheduler.retrievability(elapsedDays = 0.0, stability = 10.0), 1e-9)
        assertEquals(0.90, scheduler.retrievability(elapsedDays = 10.0, stability = 10.0), 1e-9)
        assertEquals(10.0, scheduler.nextIntervalDays(stability = 10.0), 1e-9)
    }

    @Test
    fun overdueRecall_awardsGreaterStabilityThanOnTimeRecall() {
        val initial = scheduler.schedule(null, Rating.GOOD, t0, ReviewType.KANJI, "山")
        val onTime = scheduler.schedule(initial, Rating.GOOD, t0 + (3 * dayMs))
        val overdue = scheduler.schedule(initial, Rating.GOOD, t0 + (10 * dayMs))

        assertTrue(
            "Overdue successful recall should increase stability more than on-time recall",
            overdue.stability!! > onTime.stability!!,
        )
        assertTrue(overdue.intervalDays > onTime.intervalDays)
    }

    @Test
    fun matureLapse_schedulesRelearnWhileRetainingPartialStability() {
        var record = scheduler.schedule(null, Rating.EASY, t0, ReviewType.KANJI, "水")
        var now = t0
        repeat(3) {
            now += (record.intervalDays * dayMs).toLong()
            record = scheduler.schedule(record, Rating.GOOD, now)
        }
        val matureStability = record.stability!!
        assertTrue("Expected mature stability > 30 days, got $matureStability", matureStability > 30.0)

        now += (record.intervalDays * dayMs).toLong()
        val lapsed = scheduler.schedule(record, Rating.AGAIN, now)

        assertEquals(0, lapsed.repetitions)
        assertEquals(1, lapsed.lapses)
        assertEquals(ReviewScheduler.RELEARN_INTERVAL_DAYS, lapsed.intervalDays, 1e-6)
        assertTrue("Post-lapse stability should drop below mature stability", lapsed.stability!! < matureStability)
        assertTrue(
            "Post-lapse stability should retain partial memory rather than resetting to initial Again stability",
            lapsed.stability!! > ReviewScheduler.DEFAULT_WEIGHTS[0],
        )
    }

    @Test
    fun sameDayReview_usesShortTermStabilityUpdate() {
        val first = scheduler.schedule(null, Rating.AGAIN, t0, ReviewType.KANJI, "火")
        val tenMinLater = t0 + 10 * 60_000L
        val recovered = scheduler.schedule(first, Rating.GOOD, tenMinLater)

        assertEquals(1, recovered.repetitions)
        assertEquals(1, recovered.lapses)
        assertTrue(recovered.stability!! > first.stability!!)
        assertTrue(recovered.intervalDays >= 1.0)
    }

    @Test
    fun difficulty_remainsClampedWithinBoundsUnderExtremeRatings() {
        var hardCard = scheduler.schedule(null, Rating.AGAIN, t0, ReviewType.KANJI, "鬱")
        var easyCard = scheduler.schedule(null, Rating.EASY, t0, ReviewType.KANJI, "一")
        var now = t0

        repeat(15) {
            now += 2 * dayMs
            hardCard = scheduler.schedule(hardCard, Rating.AGAIN, now)
            easyCard = scheduler.schedule(easyCard, Rating.EASY, now)
        }

        assertTrue(hardCard.difficulty!! in 1.0..10.0)
        assertTrue(easyCard.difficulty!! in 1.0..10.0)
        assertTrue(hardCard.difficulty!! > easyCard.difficulty!!)
    }

    @Test
    fun legacyRecordWithoutFsrsFields_migratesGracefullyOnNextReview() {
        val legacy = ReviewRecord(
            type = ReviewType.KANJI,
            id = "木",
            repetitions = 3,
            intervalDays = 8.0,
            dueAt = t0 + 8 * dayMs,
            lastReviewedAt = t0,
            firstReviewedAt = t0 - 15 * dayMs,
            lastRating = Rating.GOOD,
            stability = null,
            difficulty = null,
            lapses = 0,
        )

        val updated = scheduler.schedule(legacy, Rating.GOOD, t0 + 8 * dayMs)
        assertNotNull(updated.stability)
        assertNotNull(updated.difficulty)
        assertTrue(updated.stability!! > 8.0)
        assertTrue(updated.intervalDays > 8.0)
        assertEquals(4, updated.repetitions)
        assertEquals(legacy.firstReviewedAt, updated.firstReviewedAt)
    }

    @Test
    fun previewIntervals_andDesiredRetentionScaling_andTroubleDetection() {
        val previews = scheduler.previewIntervals(previous = null, now = t0, desiredRetention = 0.90)
        assertEquals(4, previews.size)
        assertEquals(ReviewScheduler.RELEARN_INTERVAL_DAYS, previews[Rating.AGAIN]!!, 1e-9)
        assertTrue(previews[Rating.HARD]!! < previews[Rating.GOOD]!!)
        assertTrue(previews[Rating.GOOD]!! < previews[Rating.EASY]!!)

        val first = scheduler.schedule(null, Rating.GOOD, t0, ReviewType.KANJI, "日")
        val nextAt = t0 + (first.intervalDays * dayMs).toLong()
        val r85 = scheduler.schedule(first, Rating.GOOD, nextAt, desiredRetention = 0.85)
        val r90 = scheduler.schedule(first, Rating.GOOD, nextAt, desiredRetention = 0.90)
        val r95 = scheduler.schedule(first, Rating.GOOD, nextAt, desiredRetention = 0.95)
        assertTrue(r85.intervalDays > r90.intervalDays)
        assertTrue(r90.intervalDays > r95.intervalDays)

        val recallAtDue = scheduler.currentRetrievability(first, nextAt)
        assertEquals(0.90, recallAtDue, 0.02)

        assertTrue(ReviewScheduler.isTroubleReview(scheduler.schedule(null, Rating.AGAIN, t0, ReviewType.KANJI, "鬱")))
        assertTrue(ReviewScheduler.isTroubleReview(first.copy(lapses = 2)))
        assertTrue(ReviewScheduler.isTroubleReview(first.copy(difficulty = 8.0)))
    }
}
