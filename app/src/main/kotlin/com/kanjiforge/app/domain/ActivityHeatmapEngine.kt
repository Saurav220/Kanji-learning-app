package com.kanjiforge.app.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

object ActivityHeatmapEngine {
    fun buildHeatmap(
        sessions: List<SessionRecord>,
        reviews: List<ReviewRecord>,
        today: LocalDate,
        zone: ZoneId,
        weeks: Int = 16,
    ): List<HeatmapCell> {
        val safeWeeks = weeks.coerceIn(1, 52)
        val mondayThisWeek = today.with(DayOfWeek.MONDAY)
        val startDate = mondayThisWeek.minusWeeks((safeWeeks - 1).toLong())
        val totalDays = safeWeeks * 7

        val sessionCounts = mutableMapOf<LocalDate, Int>()
        for (session in sessions) {
            val d = Instant.ofEpochMilli(session.finishedAt).atZone(zone).toLocalDate()
            sessionCounts[d] = (sessionCounts[d] ?: 0) + session.total
        }

        val reviewCounts = mutableMapOf<LocalDate, Int>()
        for (review in reviews) {
            val d = Instant.ofEpochMilli(review.lastReviewedAt).atZone(zone).toLocalDate()
            reviewCounts[d] = (reviewCounts[d] ?: 0) + 1
        }

        return (0 until totalDays).map { offset ->
            val date = startDate.plusDays(offset.toLong())
            val count = if (date.isAfter(today)) {
                0
            } else {
                maxOf(sessionCounts[date] ?: 0, reviewCounts[date] ?: 0)
            }
            val level = when {
                count <= 0 -> 0
                count <= 5 -> 1
                count <= 15 -> 2
                count <= 35 -> 3
                else -> 4
            }
            HeatmapCell(
                date = date,
                count = count,
                level = level,
                isToday = date == today,
            )
        }
    }
}
