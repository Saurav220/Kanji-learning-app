package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.SequenceKanjiRef
import com.kanjiforge.app.data.reference.model.StudyDeckLevel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

data class GuidedLevelSummary(
    val tier: Int,
    val subLevel: Int,
    val totalXp: Int,
    val xpInCurrentLevel: Int,
    val xpToNextLevel: Int,
    val levelProgress: Float,
) {
    val label: String
        get() = "Level $tier-$subLevel"
}

data class UpcomingDaySlot(
    val date: LocalDate,
    val label: String,
    val dueCount: Int,
    val isToday: Boolean,
    val isSaturday: Boolean,
    val isSunday: Boolean,
)

data class GradedReadingLevelProgress(
    val levelNumber: Int,
    val jlptLevel: Int,
    val title: String,
    val studiedCount: Int,
    val totalCount: Int,
    val percentRead: Int,
    val progress: Float,
)

data class DrawerStatsState(
    val learningCount: Int = 0,
    val youngCount: Int = 0,
    val matureCount: Int = 0,
    val totalStudyMillis: Long = 0L,
    val daysStudied: Int = 0,
    val jlptCounts: Map<Int, Int> = emptyMap(),
    val otherKanjiCount: Int = 0,
)

object GuidedStudyMetrics {
    private const val XP_PER_LEVEL = 100
    private const val SUB_LEVELS_PER_TIER = 5

    fun computeLevel(
        kanjiReviews: List<ReviewRecord>,
        sessions: List<SessionRecord>,
    ): GuidedLevelSummary {
        val totalXp = kanjiReviews.sumOf { it.repetitions.coerceAtLeast(1) * 10 } +
            sessions.sumOf { it.correct.coerceAtLeast(0) * 2 }
        val completedLevels = totalXp / XP_PER_LEVEL
        val tier = (completedLevels / SUB_LEVELS_PER_TIER) + 1
        val subLevel = (completedLevels % SUB_LEVELS_PER_TIER) + 1
        val xpInCurrentLevel = totalXp % XP_PER_LEVEL
        val xpToNextLevel = XP_PER_LEVEL - xpInCurrentLevel
        return GuidedLevelSummary(
            tier = tier,
            subLevel = subLevel,
            totalXp = totalXp,
            xpInCurrentLevel = xpInCurrentLevel,
            xpToNextLevel = xpToNextLevel,
            levelProgress = xpInCurrentLevel.toFloat() / XP_PER_LEVEL.toFloat(),
        )
    }

    fun computeMasteryBuckets(kanjiReviews: List<ReviewRecord>): List<IntervalBucket> = listOf(
        IntervalBucket("0% - 24%", kanjiReviews.count { it.intervalDays < 1.0 }),
        IntervalBucket("25% - 49%", kanjiReviews.count { it.intervalDays >= 1.0 && it.intervalDays < 7.0 }),
        IntervalBucket("50% - 74%", kanjiReviews.count { it.intervalDays >= 7.0 && it.intervalDays < 21.0 }),
        IntervalBucket("75% - 99%", kanjiReviews.count { it.intervalDays >= 21.0 && it.intervalDays < 90.0 }),
        IntervalBucket("100%", kanjiReviews.count { it.intervalDays >= 90.0 }),
    )

    fun computeUpcomingSchedule(
        kanjiReviews: List<ReviewRecord>,
        hiddenKanjiIds: Set<String>,
        today: LocalDate,
        zone: ZoneId,
    ): List<UpcomingDaySlot> {
        val activeReviews = kanjiReviews.filter { it.id !in hiddenKanjiIds }
        return (0..6).map { offset ->
            val date = today.plusDays(offset.toLong())
            val startMs = date.atStartOfDay(zone).toInstant().toEpochMilli()
            val endMs = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
            val dueCount = if (offset == 0) {
                activeReviews.count { it.dueAt < endMs }
            } else {
                activeReviews.count { it.dueAt in startMs until endMs }
            }
            UpcomingDaySlot(
                date = date,
                label = if (offset == 0) "今日" else japaneseWeekdayKanji(date.dayOfWeek),
                dueCount = dueCount,
                isToday = offset == 0,
                isSaturday = date.dayOfWeek == DayOfWeek.SATURDAY,
                isSunday = date.dayOfWeek == DayOfWeek.SUNDAY,
            )
        }
    }

    fun computeGradedReadingLevels(
        jlptRefs: Map<Int, List<SequenceKanjiRef>>,
        kanjiReviews: List<ReviewRecord>,
    ): List<GradedReadingLevelProgress> {
        val studiedChars = kanjiReviews.map { it.id }.toSet()
        return (1..5).map { levelNumber ->
            val jlptLevel = 6 - levelNumber
            val refs = jlptRefs[jlptLevel].orEmpty()
            val totalCount = refs.size
            val studiedCount = refs.count { it.character in studiedChars }
            val progress = if (totalCount == 0) 0f else (studiedCount.toFloat() / totalCount).coerceIn(0f, 1f)
            GradedReadingLevelProgress(
                levelNumber = levelNumber,
                jlptLevel = jlptLevel,
                title = "Level $levelNumber",
                studiedCount = studiedCount,
                totalCount = totalCount,
                percentRead = (progress * 100f).roundToInt(),
                progress = progress,
            )
        }
    }

    fun computeDrawerStats(
        reviews: List<ReviewRecord>,
        sessions: List<SessionRecord>,
        jlptLevels: List<StudyDeckLevel>,
        totalKanjiCount: Int,
        zone: ZoneId,
    ): DrawerStatsState {
        val kanjiReviews = reviews.filter { it.type == ReviewType.KANJI }
        val learningCount = kanjiReviews.count { it.intervalDays < 7.0 }
        val youngCount = kanjiReviews.count { it.intervalDays >= 7.0 && it.intervalDays < 21.0 }
        val matureCount = kanjiReviews.count { it.intervalDays >= 21.0 }
        val totalStudyMillis = sessions.sumOf { (it.finishedAt - it.startedAt).coerceAtLeast(0L) }
        val activeDates = buildSet {
            sessions.forEach { add(Instant.ofEpochMilli(it.finishedAt).atZone(zone).toLocalDate()) }
            reviews.forEach { add(Instant.ofEpochMilli(it.lastReviewedAt).atZone(zone).toLocalDate()) }
        }
        val jlptCounts = jlptLevels.associate { it.level to it.count }
        val otherKanjiCount = (totalKanjiCount - jlptCounts.values.sum()).coerceAtLeast(0)
        return DrawerStatsState(
            learningCount = learningCount,
            youngCount = youngCount,
            matureCount = matureCount,
            totalStudyMillis = totalStudyMillis,
            daysStudied = activeDates.size,
            jlptCounts = jlptCounts,
            otherKanjiCount = otherKanjiCount,
        )
    }

    fun formatJapaneseStudyDuration(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) / 1_000L)
        if (totalSeconds < 60L) return "${totalSeconds}秒"
        val totalMinutes = totalSeconds / 60L
        if (totalMinutes < 60L) return "${totalMinutes}分"
        val hours = totalMinutes / 60L
        val minutes = totalMinutes % 60L
        return if (minutes == 0L) "${hours}時間" else "${hours}時間${minutes}分"
    }

    private fun japaneseWeekdayKanji(dayOfWeek: DayOfWeek): String = when (dayOfWeek) {
        DayOfWeek.MONDAY -> "月"
        DayOfWeek.TUESDAY -> "火"
        DayOfWeek.WEDNESDAY -> "水"
        DayOfWeek.THURSDAY -> "木"
        DayOfWeek.FRIDAY -> "金"
        DayOfWeek.SATURDAY -> "土"
        DayOfWeek.SUNDAY -> "日"
    }
}
