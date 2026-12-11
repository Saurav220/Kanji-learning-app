package com.kanjiforge.app.domain

import java.time.LocalDate

enum class Rating { AGAIN, HARD, GOOD, EASY }
enum class ReviewType { KANJI, WORD }
enum class SessionMode { CARDS, QUIZ, WRITING }
enum class CardDirection { MEANING, READING, KANJI }
enum class QuizPrompt {
    MEANING,
    READING,
    WORD,
    SENTENCE,
    MIXED,
    TYPED_READING,
    TYPED_MEANING,
    LISTENING,
}
enum class ThemeMode { SYSTEM, LIGHT, DARK, AMOLED }

data class ReviewRecord(
    val type: ReviewType,
    val id: String,
    val repetitions: Int,
    val intervalDays: Double,
    val dueAt: Long,
    val lastReviewedAt: Long,
    val firstReviewedAt: Long,
    val lastRating: Rating,
    val stability: Double? = null,
    val difficulty: Double? = null,
    val lapses: Int = 0,
)

data class FavoriteRecord(
    val type: ReviewType,
    val id: String,
    val savedAt: Long,
)

data class SessionRecord(
    val id: String,
    val mode: SessionMode,
    val startedAt: Long,
    val finishedAt: Long,
    val total: Int,
    val correct: Int,
)

data class StudyPreferences(
    val dailyNew: Int = 100,
    val cardDirection: CardDirection = CardDirection.MEANING,
    val quizPrompt: QuizPrompt = QuizPrompt.MEANING,
    val repeatWrongAnswers: Boolean = false,
    val autoPlayAudio: Boolean = false,
    val amoledDark: Boolean = false,
    val themeMode: ThemeMode = if (amoledDark) ThemeMode.AMOLED else ThemeMode.DARK,
    val desiredRetention: Double = ReviewScheduler.DEFAULT_DESIRED_RETENTION,
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
    val guidedStrokeCheck: Boolean = true,
    val showFurigana: Boolean = true,
    val speechRate: Float = 1.0f,
    val brushStyle: Boolean = true,
    val smartDistractors: Boolean = true,
    val vacationMode: Boolean = false,
    val vacationStartedAt: Long = 0L,
) {
    val effectiveThemeMode: ThemeMode
        get() = if (themeMode == ThemeMode.DARK && amoledDark) ThemeMode.AMOLED else themeMode
}

data class UserNote(
    val type: ReviewType,
    val id: String,
    val text: String,
    val updatedAt: Long,
)

data class CardState(
    val type: ReviewType,
    val id: String,
    val suspended: Boolean = false,
    val buriedUntil: Long = 0L,
    val updatedAt: Long = 0L,
) {
    fun isBuried(now: Long): Boolean = buriedUntil > now
}

data class ConfusionPair(
    val targetChar: String,
    val confusedChar: String,
    val count: Int,
    val lastConfusedAt: Long,
)

data class HeatmapCell(
    val date: LocalDate,
    val count: Int,
    val level: Int,
    val isToday: Boolean,
)

enum class KanjiMasteryTier(val label: String) {
    UNSEEN("Unseen"),
    LEARNING("Learning"),
    YOUNG("Young"),
    MATURE("Mature"),
    TROUBLE("Trouble"),
    SUSPENDED("Suspended"),
}

data class DayForecast(
    val date: LocalDate,
    val label: String,
    val dueCount: Int,
)

data class JlptMasterySummary(
    val level: Int,
    val total: Int,
    val studied: Int,
    val mature: Int,
)

data class TroubleKanjiItem(
    val code: Int,
    val character: String,
    val meaning: String,
    val lapses: Int,
    val difficulty: Double?,
    val intervalDays: Double,
)

data class StudySet(
    val id: String,
    val name: String,
    val kanji: List<String>,
    val words: List<Long>,
    val createdAt: Long,
)

data class StudySetSummary(
    val id: String,
    val name: String,
    val createdAt: Long,
    val kanjiCount: Int,
    val wordCount: Int,
)

data class StudySetMember(
    val setId: String,
    val type: ReviewType,
    val itemId: String,
    val position: Int,
)

data class IntervalBucket(
    val label: String,
    val count: Int,
)

data class DayActivity(
    val date: LocalDate,
    val count: Int,
    val isToday: Boolean,
)

data class BackupPayload(
    val favorites: List<String>,
    val favoriteWords: List<Long>,
    val sets: List<StudySet>,
    val reviews: Map<String, ReviewRecord>,
    val sessions: List<SessionRecord>,
    val preferences: StudyPreferences,
    val notes: Map<String, String> = emptyMap(),
    val suspended: List<String> = emptyList(),
)
