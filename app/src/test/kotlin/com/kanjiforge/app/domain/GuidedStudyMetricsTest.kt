package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.SequenceKanjiRef
import com.kanjiforge.app.data.reference.model.StudyDeckLevel
import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class GuidedStudyMetricsTest {

    private fun review(
        id: String,
        repetitions: Int = 1,
        intervalDays: Double = 0.0,
        dueAt: Long = 0L,
    ) = ReviewRecord(
        type = ReviewType.KANJI,
        id = id,
        repetitions = repetitions,
        intervalDays = intervalDays,
        dueAt = dueAt,
        lastReviewedAt = 1_000L,
        firstReviewedAt = 1_000L,
        lastRating = Rating.GOOD,
    )

    @Test
    fun computeLevelRollsSubLevelsAndTiersEvery100Xp() {
        val empty = GuidedStudyMetrics.computeLevel(emptyList(), emptyList())
        assertEquals("Level 1-1", empty.label)
        assertEquals(0, empty.totalXp)
        assertEquals(100, empty.xpToNextLevel)
        assertEquals(0f, empty.levelProgress, 0.001f)

        // 12 repetitions * 10 XP = 120 XP -> 1 completed level -> Level 1-2, 20 XP in, 80 XP to next
        val mid = GuidedStudyMetrics.computeLevel(
            kanjiReviews = listOf(review("日", repetitions = 10), review("月", repetitions = 2)),
            sessions = listOf(SessionRecord("s1", SessionMode.QUIZ, 0L, 1_000L, total = 5, correct = 5)), // +10 XP -> 130 total
        )
        assertEquals(130, mid.totalXp)
        assertEquals("Level 1-2", mid.label)
        assertEquals(30, mid.xpInCurrentLevel)
        assertEquals(70, mid.xpToNextLevel)
        assertEquals(0.30f, mid.levelProgress, 0.001f)

        // 500 XP -> 5 completed levels -> Level 2-1
        val tierTwo = GuidedStudyMetrics.computeLevel(
            kanjiReviews = listOf(review("本", repetitions = 50)),
            sessions = emptyList(),
        )
        assertEquals("Level 2-1", tierTwo.label)
        assertEquals(100, tierTwo.xpToNextLevel)
    }

    @Test
    fun computeMasteryBucketsMatchesExactFivePercentRanges() {
        val reviews = listOf(
            review("一", intervalDays = 0.2),   // 0% - 24%
            review("二", intervalDays = 0.99),  // 0% - 24%
            review("三", intervalDays = 1.0),   // 25% - 49%
            review("四", intervalDays = 6.9),   // 25% - 49%
            review("五", intervalDays = 7.0),   // 50% - 74%
            review("六", intervalDays = 21.0),  // 75% - 99%
            review("七", intervalDays = 89.9),  // 75% - 99%
            review("八", intervalDays = 90.0),  // 100%
        )
        val buckets = GuidedStudyMetrics.computeMasteryBuckets(reviews)
        assertEquals(listOf("0% - 24%", "25% - 49%", "50% - 74%", "75% - 99%", "100%"), buckets.map { it.label })
        assertEquals(listOf(2, 2, 1, 2, 1), buckets.map { it.count })
    }

    @Test
    fun computeUpcomingScheduleUsesJapaneseWeekdaysAndExcludesHiddenCards() {
        // 2026-12-11 is a Friday -> 今日, 土, 日, 月, 火, 水, 木
        val today = LocalDate.of(2026, 12, 11)
        val zone = ZoneOffset.UTC
        val day0Due = today.atStartOfDay(zone).plusHours(2).toInstant().toEpochMilli()
        val overdue = today.minusDays(2).atStartOfDay(zone).toInstant().toEpochMilli()
        val day1Due = today.plusDays(1).atStartOfDay(zone).plusHours(5).toInstant().toEpochMilli()
        val day2Due = today.plusDays(2).atStartOfDay(zone).plusHours(9).toInstant().toEpochMilli()

        val reviews = listOf(
            review("日", dueAt = overdue),
            review("月", dueAt = day0Due),
            review("火", dueAt = day1Due),
            review("水", dueAt = day2Due),
            review("木", dueAt = day0Due), // will be hidden
        )

        val schedule = GuidedStudyMetrics.computeUpcomingSchedule(
            kanjiReviews = reviews,
            hiddenKanjiIds = setOf("木"),
            today = today,
            zone = zone,
        )

        assertEquals(listOf("今日", "土", "日", "月", "火", "水", "木"), schedule.map { it.label })
        assertEquals(listOf(2, 1, 1, 0, 0, 0, 0), schedule.map { it.dueCount })
        assertTrue(schedule[0].isToday)
        assertTrue(schedule[1].isSaturday)
        assertFalse(schedule[1].isSunday)
        assertTrue(schedule[2].isSunday)
        assertFalse(schedule[2].isSaturday)
    }

    @Test
    fun computeGradedReadingLevelsMapsLevelsOneToFiveFromJlptN5ToN1() {
        val refs = mapOf(
            5 to listOf(
                SequenceKanjiRef(5, 1, "一"),
                SequenceKanjiRef(5, 2, "二"),
                SequenceKanjiRef(5, 3, "三"),
                SequenceKanjiRef(5, 4, "四"),
            ),
            4 to listOf(
                SequenceKanjiRef(4, 5, "駅"),
                SequenceKanjiRef(4, 6, "銀"),
            ),
        )
        val reviews = listOf(review("一"), review("三"), review("駅"))
        val levels = GuidedStudyMetrics.computeGradedReadingLevels(refs, reviews)

        assertEquals(5, levels.size)
        assertEquals("Level 1", levels[0].title)
        assertEquals(5, levels[0].jlptLevel)
        assertEquals(2, levels[0].studiedCount)
        assertEquals(4, levels[0].totalCount)
        assertEquals(50, levels[0].percentRead)

        assertEquals("Level 2", levels[1].title)
        assertEquals(4, levels[1].jlptLevel)
        assertEquals(1, levels[1].studiedCount)
        assertEquals(50, levels[1].percentRead)

        assertEquals(0, levels[4].totalCount)
        assertEquals(0, levels[4].percentRead)
    }

    @Test
    fun computeDrawerStatsSummarizesStarsTimeDaysAndJlptCounts() {
        val day1 = LocalDate.of(2026, 12, 10).atStartOfDay(ZoneOffset.UTC).plusHours(9).toInstant().toEpochMilli()
        val day2 = LocalDate.of(2026, 12, 11).atStartOfDay(ZoneOffset.UTC).plusHours(10).toInstant().toEpochMilli()

        val reviews = listOf(
            review("一", intervalDays = 1.0).copy(lastReviewedAt = day1),   // learning (<7d)
            review("二", intervalDays = 10.0).copy(lastReviewedAt = day1),  // young (7..20.9d)
            review("三", intervalDays = 30.0).copy(lastReviewedAt = day2),  // mature (>=21d)
            ReviewRecord(ReviewType.WORD, "10", 2, 10.0, day2, day2, day1, Rating.GOOD),
        )
        val sessions = listOf(
            SessionRecord("s1", SessionMode.CARDS, startedAt = day1, finishedAt = day1 + 45_000L, total = 5, correct = 5),
            SessionRecord("s2", SessionMode.QUIZ, startedAt = day2, finishedAt = day2 + 90_000L, total = 5, correct = 4),
        )
        val jlptLevels = listOf(
            StudyDeckLevel(StudySequenceFamily.JLPT, 5, 103),
            StudyDeckLevel(StudySequenceFamily.JLPT, 4, 181),
        )

        val stats = GuidedStudyMetrics.computeDrawerStats(
            reviews = reviews,
            sessions = sessions,
            jlptLevels = jlptLevels,
            totalKanjiCount = 500,
            zone = ZoneOffset.UTC,
        )

        assertEquals(1, stats.learningCount)
        assertEquals(1, stats.youngCount)
        assertEquals(1, stats.matureCount)
        assertEquals(135_000L, stats.totalStudyMillis)
        assertEquals(2, stats.daysStudied)
        assertEquals(103, stats.jlptCounts[5])
        assertEquals(181, stats.jlptCounts[4])
        assertEquals(216, stats.otherKanjiCount)
    }

    @Test
    fun formatJapaneseStudyDurationFormatsSecondsMinutesAndHours() {
        assertEquals("0秒", GuidedStudyMetrics.formatJapaneseStudyDuration(0L))
        assertEquals("45秒", GuidedStudyMetrics.formatJapaneseStudyDuration(45_000L))
        assertEquals("3分", GuidedStudyMetrics.formatJapaneseStudyDuration(185_000L))
        assertEquals("1時間", GuidedStudyMetrics.formatJapaneseStudyDuration(3_600_000L))
        assertEquals("2時間15分", GuidedStudyMetrics.formatJapaneseStudyDuration((2 * 60 + 15) * 60_000L))
    }

    @Test
    fun recentActivityCodecAndSubtitleFormatWorkAcrossDaysAndAccumulate() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 12)
        val todayMs = today.atStartOfDay(zone).plusHours(8).toInstant().toEpochMilli()
        val yesterdayMs = today.minusDays(1).atStartOfDay(zone).plusHours(8).toInstant().toEpochMilli()

        assertEquals("0秒 - No history", GuidedStudyMetrics.formatRecentActivitySubtitle(0L, 0L, today, zone))
        assertEquals("7秒 - Today", GuidedStudyMetrics.formatRecentActivitySubtitle(7_500L, todayMs, today, zone))
        assertEquals("1分 - Yesterday", GuidedStudyMetrics.formatRecentActivitySubtitle(65_000L, yesterdayMs, today, zone))

        val initial = listOf(
            RecentActivityEntry("radicals", RecentActivityKind.RADICALS, "Radicals", "部", 265, 7_000L, yesterdayMs),
            RecentActivityEntry("deck:JLPT:5", RecentActivityKind.STUDY_DECK, "Beginner", "N5", 103, 18_000L, todayMs - 10_000L, "JLPT", 5),
        )
        val merged = RecentActivityCodec.mergeActivity(
            existing = initial,
            entry = RecentActivityEntry("radicals", RecentActivityKind.RADICALS, "Radicals", "部", 265),
            addedStudyMillis = 5_000L,
            nowMillis = todayMs,
        )
        val roundTripped = RecentActivityCodec.decode(RecentActivityCodec.encode(merged))
        assertEquals(2, roundTripped.size)
        assertEquals("radicals", roundTripped.first().id)
        assertEquals(12_000L, roundTripped.first().totalStudyMillis)
        assertEquals("JLPT", roundTripped[1].familyName)
        assertEquals(5, roundTripped[1].level)
    }

    @Test
    fun computeStreakMapBuilds28DaysPreservesYesterdayStreakAndFormatsSummary() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 12)
        val yesterdayMs = today.minusDays(1).atStartOfDay(zone).plusHours(9).toInstant().toEpochMilli()

        val empty = GuidedStudyMetrics.computeStreakMap(emptyList(), emptyList(), today, zone)
        assertEquals(0, empty.currentStreakDays)
        assertEquals("—", empty.lastStudiedLabel)
        assertEquals(28, empty.days.size)
        assertEquals(today, empty.days.last().date)
        assertEquals("No study history", GuidedStudyMetrics.formatStreakDaySummary(empty.days.last()))

        val yesterdayActive = GuidedStudyMetrics.computeStreakMap(
            reviews = listOf(review("日").copy(lastReviewedAt = yesterdayMs)),
            sessions = listOf(SessionRecord("s-y", SessionMode.CARDS, yesterdayMs, yesterdayMs + 12_000L, total = 5, correct = 5)),
            today = today,
            zone = zone,
        )
        assertEquals(1, yesterdayActive.currentStreakDays)
        assertEquals("昨日", yesterdayActive.lastStudiedLabel)
        val yesterdayEntry = yesterdayActive.days[yesterdayActive.days.lastIndex - 1]
        assertTrue(yesterdayEntry.hasActivity)
        assertEquals("5 studied · 12秒", GuidedStudyMetrics.formatStreakDaySummary(yesterdayEntry))
    }

    @Test
    fun computeStreakMapRespectsMinStudyMillisPerDayWhenTargetRequired() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 12)
        val todayMs = today.atStartOfDay(zone).plusHours(10).toInstant().toEpochMilli()
        val yesterdayMs = today.minusDays(1).atStartOfDay(zone).plusHours(10).toInstant().toEpochMilli()

        // Today has only 3 min (< 10 min target), yesterday met 10 min target
        val sessions = listOf(
            SessionRecord("s-y", SessionMode.CARDS, yesterdayMs, yesterdayMs + 600_000L, total = 8, correct = 8),
            SessionRecord("s-t", SessionMode.CARDS, todayMs, todayMs + 180_000L, total = 4, correct = 4),
        )
        val unfiltered = GuidedStudyMetrics.computeStreakMap(
            reviews = emptyList(),
            sessions = sessions,
            today = today,
            zone = zone,
        )
        assertEquals(2, unfiltered.currentStreakDays)

        val targetRequired = GuidedStudyMetrics.computeStreakMap(
            reviews = emptyList(),
            sessions = sessions,
            today = today,
            zone = zone,
            minStudyMillisPerDay = 600_000L,
        )
        assertEquals(1, targetRequired.currentStreakDays)
        assertEquals("昨日", targetRequired.lastStudiedLabel)
    }
}
