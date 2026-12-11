package com.kanjiforge.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ActivityHeatmapEngineTest {

    @Test
    fun builds16WeekMondayAlignedGridWithIntensityBuckets() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 11) // Friday
        val yesterdayMs = today.minusDays(1).atStartOfDay(zone).plusHours(10).toInstant().toEpochMilli()
        val todayMs = today.atStartOfDay(zone).plusHours(12).toInstant().toEpochMilli()

        val sessions = listOf(
            SessionRecord("s1", SessionMode.CARDS, yesterdayMs, yesterdayMs + 1000L, total = 40, correct = 38),
        )
        val reviews = listOf(
            ReviewRecord(ReviewType.KANJI, "日", 1, 1.0, todayMs + 86_400_000L, todayMs, todayMs, Rating.GOOD),
            ReviewRecord(ReviewType.KANJI, "月", 1, 1.0, todayMs + 86_400_000L, todayMs, todayMs, Rating.GOOD),
        )

        val cells = ActivityHeatmapEngine.buildHeatmap(sessions, reviews, today, zone, weeks = 16)
        assertEquals(112, cells.size)
        val todayCell = cells.first { it.isToday }
        assertEquals(2, todayCell.count)
        assertEquals(1, todayCell.level)

        val yesterdayCell = cells.first { it.date == today.minusDays(1) }
        assertEquals(40, yesterdayCell.count)
        assertEquals(4, yesterdayCell.level)

        assertTrue(cells.filter { it.date.isAfter(today) }.all { it.count == 0 && it.level == 0 })
    }
}
