package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.StudyDeckLevel
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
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

data class StreakMapDay(
    val date: LocalDate,
    val reviewCount: Int,
    val studyMillis: Long,
    val isToday: Boolean,
    val isShielded: Boolean = false,
) {
    val hasActivity: Boolean
        get() = reviewCount > 0 || studyMillis > 0L
}

data class StreakMapState(
    val currentStreakDays: Int = 0,
    val lastStudiedLabel: String = "—",
    val days: List<StreakMapDay> = emptyList(),
)

object GuidedStudyMetrics {
    private const val XP_PER_LEVEL = 100
    private const val SUB_LEVELS_PER_TIER = 5

    fun computeLevel(
        kanjiReviews: List<ReviewRecord>,
        sessions: List<SessionRecord>,
        bonusXp: Int = 0,
    ): GuidedLevelSummary {
        val totalXp = (kanjiReviews.sumOf { it.repetitions.coerceAtLeast(1) * 10 } +
            sessions.sumOf { it.studyXp } +
            bonusXp.coerceAtLeast(0)).coerceAtLeast(0)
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
        sentenceIds: Map<Int, List<Long>>,
        readIds: Set<Long>,
    ): List<GradedReadingLevelProgress> {
        return (1..5).map { levelNumber ->
            val jlptLevel = 6 - levelNumber
            val refs = sentenceIds[jlptLevel].orEmpty()
            val totalCount = refs.size
            val studiedCount = refs.count { it in readIds }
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

    fun formatRecentActivitySubtitle(
        totalStudyMillis: Long,
        lastVisitedAt: Long,
        today: LocalDate,
        zone: ZoneId,
    ): String {
        val duration = formatJapaneseStudyDuration(totalStudyMillis)
        val recency = if (lastVisitedAt <= 0L) {
            "No history"
        } else {
            val visitedDate = Instant.ofEpochMilli(lastVisitedAt).atZone(zone).toLocalDate()
            val days = ChronoUnit.DAYS.between(visitedDate, today)
            when {
                days <= 0L -> "Today"
                days == 1L -> "Yesterday"
                days in 2L..6L -> "${days}d ago"
                else -> visitedDate.format(DateTimeFormatter.ofPattern("MMM d", Locale.US))
            }
        }
        return "$duration - $recency"
    }

    fun computeStreakMap(
        reviews: List<ReviewRecord>,
        sessions: List<SessionRecord>,
        today: LocalDate,
        zone: ZoneId,
        dayCount: Int = 28,
        minStudyMillisPerDay: Long = 0L,
        protectedDates: Set<LocalDate> = emptySet(),
    ): StreakMapState {
        val reviewDates = mutableMapOf<LocalDate, Int>()
        val durationByDate = mutableMapOf<LocalDate, Long>()

        sessions.forEach { session ->
            val date = Instant.ofEpochMilli(session.finishedAt).atZone(zone).toLocalDate()
            if (!date.isAfter(today)) {
                reviewDates[date] = (reviewDates[date] ?: 0) + session.total.coerceAtLeast(0)
                val dur = (session.finishedAt - session.startedAt).coerceAtLeast(0L)
                durationByDate[date] = (durationByDate[date] ?: 0L) + dur
            }
        }
        reviews.forEach { review ->
            val date = Instant.ofEpochMilli(review.lastReviewedAt).atZone(zone).toLocalDate()
            if (!date.isAfter(today)) {
                reviewDates.putIfAbsent(date, 1)
            }
        }

        val activeDates = buildSet {
            if (minStudyMillisPerDay > 0L) {
                durationByDate.forEach { (d, ms) ->
                    if (ms >= minStudyMillisPerDay) add(d)
                }
            } else {
                reviewDates.forEach { (d, count) -> if (count > 0) add(d) }
                durationByDate.forEach { (d, ms) -> if (ms > 0L) add(d) }
            }
        }
        val effectiveStreakDates = activeDates + protectedDates.filter { !it.isAfter(today) }

        val start = today.minusDays((dayCount - 1).toLong())
        val days = (0 until dayCount).map { offset ->
            val date = start.plusDays(offset.toLong())
            StreakMapDay(
                date = date,
                reviewCount = reviewDates[date] ?: 0,
                studyMillis = durationByDate[date] ?: 0L,
                isToday = date == today,
                isShielded = date in protectedDates && date !in activeDates,
            )
        }

        val streakAnchor = when {
            today in effectiveStreakDates -> today
            today.minusDays(1) in effectiveStreakDates -> today.minusDays(1)
            else -> null
        }
        var currentStreak = 0
        streakAnchor?.let { anchor ->
            var cursor = anchor
            while (cursor in effectiveStreakDates) {
                currentStreak += 1
                cursor = cursor.minusDays(1)
            }
        }

        val latestDate = activeDates.maxOrNull()
        val lastStudiedLabel = when {
            latestDate == null -> "—"
            latestDate == today -> "Today"
            latestDate == today.minusDays(1) -> "Yesterday"
            else -> "${ChronoUnit.DAYS.between(latestDate, today).coerceAtLeast(2L)} days ago"
        }

        return StreakMapState(
            currentStreakDays = currentStreak,
            lastStudiedLabel = lastStudiedLabel,
            days = days,
        )
    }

    fun formatStreakDaySummary(day: StreakMapDay): String {
        if (day.isShielded) return "Protected by Streak Shield"
        if (!day.hasActivity) return "No sessions this day"
        val parts = mutableListOf<String>()
        if (day.reviewCount > 0) parts += "${day.reviewCount} studied"
        if (day.studyMillis >= 1_000L) parts += formatJapaneseStudyDuration(day.studyMillis)
        return parts.joinToString(" · ")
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

object RecentActivityCodec {
    private const val FIELD_SEP = "\u001F"
    private const val RECORD_SEP = "\u001E"

    private fun sanitize(value: String): String = value
        .replace(FIELD_SEP, " ")
        .replace(RECORD_SEP, " ")

    fun encode(entries: List<RecentActivityEntry>): String = entries.joinToString(RECORD_SEP) { entry ->
        listOf(
            sanitize(entry.id),
            entry.kind.name,
            sanitize(entry.title),
            sanitize(entry.badge),
            entry.itemCount.toString(),
            entry.totalStudyMillis.toString(),
            entry.lastVisitedAt.toString(),
            sanitize(entry.familyName.orEmpty()),
            entry.level?.toString().orEmpty(),
            sanitize(entry.setId.orEmpty()),
        ).joinToString(FIELD_SEP)
    }

    fun decode(raw: String): List<RecentActivityEntry> {
        if (raw.isBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { line ->
            val parts = line.split(FIELD_SEP)
            if (parts.size < 7) return@mapNotNull null
            val kind = runCatching { RecentActivityKind.valueOf(parts[1]) }.getOrNull() ?: return@mapNotNull null
            RecentActivityEntry(
                id = parts[0],
                kind = kind,
                title = parts[2],
                badge = parts[3],
                itemCount = parts[4].toIntOrNull() ?: 0,
                totalStudyMillis = parts[5].toLongOrNull() ?: 0L,
                lastVisitedAt = parts[6].toLongOrNull() ?: 0L,
                familyName = parts.getOrNull(7)?.takeIf(String::isNotBlank),
                level = parts.getOrNull(8)?.toIntOrNull(),
                setId = parts.getOrNull(9)?.takeIf(String::isNotBlank),
            )
        }
    }

    fun mergeActivity(
        existing: List<RecentActivityEntry>,
        entry: RecentActivityEntry,
        addedStudyMillis: Long,
        nowMillis: Long,
        maxEntries: Int = 6,
    ): List<RecentActivityEntry> {
        val previous = existing.firstOrNull { it.id == entry.id }
        val updated = entry.copy(
            totalStudyMillis = ((previous?.totalStudyMillis ?: 0L) + addedStudyMillis.coerceAtLeast(0L)).coerceAtLeast(0L),
            lastVisitedAt = maxOf(previous?.lastVisitedAt ?: 0L, entry.lastVisitedAt, nowMillis),
        )
        return (listOf(updated) + existing.filterNot { it.id == entry.id })
            .sortedByDescending { it.lastVisitedAt }
            .take(maxEntries)
    }
}
