package com.kanjiforge.app.ui.navigation

import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionSpec
import kotlinx.serialization.Serializable

@Serializable data object TodayRoute
@Serializable data object RecallRoute
@Serializable data class KanjiListRoute(
    val initialGrade: Int? = null,
    val initialRadical: Int? = null,
    val savedOnly: Boolean = false,
)
@Serializable data class KanjiDetailRoute(val code: Int)
@Serializable data object WordListRoute
@Serializable data class WordDetailRoute(val id: Long)
@Serializable data class WordSetsRoute(val level: Int)
@Serializable data class WordQuizRoute(
    val level: Int = 5,
    val offset: Int? = null,
    val batchSize: Int = 10,
    val sourceName: String = "JLPT",
    val studyModeName: String = "QUIZ_MEANING",
    val setId: String? = null,
    val cramMode: Boolean = false,
)
@Serializable data object StudySequencesRoute
@Serializable data class StudyLevelsRoute(val familyName: String) {
    val family: StudySequenceFamily
        get() = runCatching { StudySequenceFamily.valueOf(familyName) }.getOrDefault(StudySequenceFamily.JLPT)

    companion object {
        fun from(family: StudySequenceFamily) = StudyLevelsRoute(family.name)
    }
}

@Serializable data class StudySetsRoute(val familyName: String, val level: Int) {
    val family: StudySequenceFamily
        get() = runCatching { StudySequenceFamily.valueOf(familyName) }.getOrDefault(StudySequenceFamily.JLPT)

    companion object {
        fun from(family: StudySequenceFamily, level: Int) = StudySetsRoute(family.name, level)
    }
}

@Serializable
data class StudySessionRoute(
    val modeName: String,
    val specKind: String,
    val code: Int? = null,
    val setId: String? = null,
    val familyName: String? = null,
    val level: Int? = null,
    val offset: Int? = null,
    val batchSize: Int? = null,
    val quizPromptName: String? = null,
    val cramMode: Boolean = false,
) {
    val mode: SessionMode
        get() = runCatching { SessionMode.valueOf(modeName) }.getOrDefault(SessionMode.CARDS)

    val quizPrompt: QuizPrompt?
        get() = quizPromptName?.let { runCatching { QuizPrompt.valueOf(it) }.getOrNull() }

    fun toSpec(): SessionSpec = when (specKind) {
        SPEC_DUE -> SessionSpec.DueOnly
        SPEC_SINGLE -> SessionSpec.SingleKanji(code ?: 0)
        SPEC_TROUBLE -> SessionSpec.TroubleKanji
        SPEC_COLLECTION -> SessionSpec.Collection(setId.orEmpty())
        SPEC_SEQUENCE -> SessionSpec.SequenceSet(
            family = runCatching { StudySequenceFamily.valueOf(familyName.orEmpty()) }.getOrDefault(StudySequenceFamily.JLPT),
            level = level ?: 5,
            offset = (offset ?: 0).coerceAtLeast(0),
            batchSize = (batchSize ?: 10).coerceIn(1, 100),
        )
        else -> SessionSpec.DailyReview
    }

    companion object {
        private const val SPEC_DUE = "due"
        private const val SPEC_DAILY = "daily"
        private const val SPEC_TROUBLE = "trouble"
        private const val SPEC_SINGLE = "single"
        private const val SPEC_COLLECTION = "collection"
        private const val SPEC_SEQUENCE = "sequence"

        fun from(
            mode: SessionMode,
            spec: SessionSpec,
            quizPrompt: QuizPrompt? = null,
            cramMode: Boolean = false,
        ): StudySessionRoute {
            val promptName = if (mode == SessionMode.QUIZ) quizPrompt?.name else null
            return when (spec) {
                SessionSpec.DueOnly, SessionSpec.DailyReview -> StudySessionRoute(
                    modeName = mode.name,
                    specKind = if (spec == SessionSpec.DueOnly) SPEC_DUE else SPEC_DAILY,
                    quizPromptName = promptName,
                    cramMode = cramMode,
                )
                SessionSpec.TroubleKanji -> StudySessionRoute(
                    modeName = mode.name,
                    specKind = SPEC_TROUBLE,
                    quizPromptName = promptName,
                    cramMode = cramMode,
                )
                is SessionSpec.SingleKanji -> StudySessionRoute(
                    modeName = mode.name,
                    specKind = SPEC_SINGLE,
                    code = spec.code,
                    quizPromptName = promptName,
                    cramMode = cramMode,
                )
                is SessionSpec.Collection -> StudySessionRoute(
                    modeName = mode.name,
                    specKind = SPEC_COLLECTION,
                    setId = spec.setId,
                    quizPromptName = promptName,
                    cramMode = cramMode,
                )
                is SessionSpec.SequenceSet -> StudySessionRoute(
                    modeName = mode.name,
                    specKind = SPEC_SEQUENCE,
                    familyName = spec.family.name,
                    level = spec.level,
                    offset = spec.offset,
                    batchSize = spec.batchSize,
                    quizPromptName = promptName,
                    cramMode = cramMode,
                )
            }
        }
    }
}

@Serializable data object CollectionsRoute
@Serializable data class CollectionDetailRoute(val setId: String)
@Serializable data object KanaLibraryRoute
@Serializable data class KanaPracticeRoute(
    val scriptName: String = "HIRAGANA",
    val modeName: String = "QUIZ",
    val includeDakuten: Boolean = false,
    val selectedChars: String = "",
    val batchSize: Int = 71,
)
@Serializable data object RadicalsLibraryRoute
@Serializable data class RadicalPracticeRoute(
    val modeName: String = "QUIZ",
    val selectedCodes: String = "",
)
@Serializable data object OutlierLibraryRoute
@Serializable data class TextAnalyzerRoute(val initialText: String = "")
@Serializable data class SentenceReaderRoute(val jlpt: Int? = null)
@Serializable data object KanjiWallRoute
@Serializable data class KanjiBlitzRoute(val initialJlpt: Int? = null)
@Serializable data class RadicalForgeRoute(val initialJlpt: Int? = null)
@Serializable data class TwinDuelRoute(val focusConfusions: Boolean = true)
@Serializable data class AudioCommuteRoute(val sourceName: String = "KANJI")
@Serializable data object ProgressRoute
@Serializable data object SettingsRoute

object LaunchTargets {
    const val ACTION_DAILY_REVIEW = "com.kanjiforge.app.ACTION_DAILY_REVIEW"
    const val ACTION_KANJI_SEARCH = "com.kanjiforge.app.ACTION_KANJI_SEARCH"
    const val ACTION_DUE_WORDS = "com.kanjiforge.app.ACTION_DUE_WORDS"
    const val ACTION_TEXT_ANALYZER = "com.kanjiforge.app.ACTION_TEXT_ANALYZER"
}

sealed interface ExternalLaunchRequest {
    data object DailyReview : ExternalLaunchRequest
    data object KanjiSearch : ExternalLaunchRequest
    data object DueWords : ExternalLaunchRequest
    data class TextAnalyzer(val text: String) : ExternalLaunchRequest
}

enum class AppRouteKey {
    TODAY,
    RECALL,
    KANJI_LIST,
    KANJI_DETAIL,
    WORD_LIST,
    WORD_DETAIL,
    WORD_SETS,
    WORD_QUIZ,
    STUDY_SEQUENCES,
    STUDY_LEVELS,
    STUDY_SETS,
    STUDY_SESSION,
    COLLECTIONS,
    COLLECTION_DETAIL,
    KANA_LIBRARY,
    KANA_PRACTICE,
    RADICALS_LIBRARY,
    RADICAL_PRACTICE,
    OUTLIER_LIBRARY,
    TEXT_ANALYZER,
    SENTENCE_READER,
    KANJI_WALL,
    KANJI_BLITZ,
    RADICAL_FORGE,
    TWIN_DUEL,
    AUDIO_COMMUTE,
    PROGRESS,
    SETTINGS,
}

data class TopBarConfig(
    val title: String,
    val isTopLevel: Boolean,
    val showSettings: Boolean,
    val showSearchFab: Boolean,
)

fun resolveChrome(routeKey: AppRouteKey): TopBarConfig = when (routeKey) {
    AppRouteKey.RECALL -> TopBarConfig("Daily recall", isTopLevel = false, showSettings = false, showSearchFab = false)
    AppRouteKey.TODAY -> TopBarConfig("KanjiForge", isTopLevel = true, showSettings = true, showSearchFab = true)
    AppRouteKey.KANJI_LIST -> TopBarConfig("Kanji", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.KANJI_DETAIL -> TopBarConfig("Character", isTopLevel = false, showSettings = true, showSearchFab = false)
    AppRouteKey.WORD_LIST -> TopBarConfig("Words", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.WORD_DETAIL -> TopBarConfig("Dictionary entry", isTopLevel = false, showSettings = true, showSearchFab = false)
    AppRouteKey.WORD_SETS -> TopBarConfig("Word sets", isTopLevel = false, showSettings = true, showSearchFab = false)
    AppRouteKey.WORD_QUIZ -> TopBarConfig("Word quiz", isTopLevel = false, showSettings = false, showSearchFab = false)
    AppRouteKey.STUDY_SEQUENCES -> TopBarConfig("Study", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.STUDY_LEVELS -> TopBarConfig("Choose level", isTopLevel = false, showSettings = true, showSearchFab = false)
    AppRouteKey.STUDY_SETS -> TopBarConfig("Study sets", isTopLevel = false, showSettings = true, showSearchFab = false)
    AppRouteKey.STUDY_SESSION -> TopBarConfig("Study session", isTopLevel = false, showSettings = false, showSearchFab = false)
    AppRouteKey.COLLECTIONS -> TopBarConfig("Saved sets", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.COLLECTION_DETAIL -> TopBarConfig("Collection", isTopLevel = false, showSettings = true, showSearchFab = false)
    AppRouteKey.KANA_LIBRARY -> TopBarConfig("Kana charts", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.KANA_PRACTICE -> TopBarConfig("Kana practice", isTopLevel = false, showSettings = false, showSearchFab = false)
    AppRouteKey.RADICALS_LIBRARY -> TopBarConfig("Radicals", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.RADICAL_PRACTICE -> TopBarConfig("Radical practice", isTopLevel = false, showSettings = false, showSearchFab = false)
    AppRouteKey.OUTLIER_LIBRARY -> TopBarConfig("Outlier reference", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.TEXT_ANALYZER -> TopBarConfig("Text analyzer", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.SENTENCE_READER -> TopBarConfig("Sentence reader", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.KANJI_WALL -> TopBarConfig("Kanji wall", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.KANJI_BLITZ -> TopBarConfig("Kanji Blitz", isTopLevel = false, showSettings = false, showSearchFab = false)
    AppRouteKey.RADICAL_FORGE -> TopBarConfig("Radical Forge", isTopLevel = false, showSettings = false, showSearchFab = false)
    AppRouteKey.TWIN_DUEL -> TopBarConfig("Twin Duel", isTopLevel = false, showSettings = false, showSearchFab = false)
    AppRouteKey.AUDIO_COMMUTE -> TopBarConfig("Audio commute", isTopLevel = false, showSettings = false, showSearchFab = false)
    AppRouteKey.PROGRESS -> TopBarConfig("Progress", isTopLevel = true, showSettings = true, showSearchFab = false)
    AppRouteKey.SETTINGS -> TopBarConfig("Settings", isTopLevel = false, showSettings = false, showSearchFab = false)
}

fun drawerSelectionFor(routeKey: AppRouteKey): AppRouteKey = when (routeKey) {
    AppRouteKey.RECALL -> AppRouteKey.TODAY
    AppRouteKey.TODAY -> AppRouteKey.TODAY
    AppRouteKey.KANJI_LIST, AppRouteKey.KANJI_DETAIL -> AppRouteKey.KANJI_LIST
    AppRouteKey.WORD_LIST, AppRouteKey.WORD_DETAIL, AppRouteKey.WORD_SETS, AppRouteKey.WORD_QUIZ -> AppRouteKey.WORD_LIST
    AppRouteKey.STUDY_SEQUENCES, AppRouteKey.STUDY_LEVELS, AppRouteKey.STUDY_SETS, AppRouteKey.STUDY_SESSION -> AppRouteKey.STUDY_SEQUENCES
    AppRouteKey.PROGRESS -> AppRouteKey.PROGRESS
    AppRouteKey.COLLECTIONS, AppRouteKey.COLLECTION_DETAIL -> AppRouteKey.COLLECTIONS
    AppRouteKey.KANA_LIBRARY, AppRouteKey.KANA_PRACTICE -> AppRouteKey.KANA_LIBRARY
    AppRouteKey.RADICALS_LIBRARY, AppRouteKey.RADICAL_PRACTICE -> AppRouteKey.RADICALS_LIBRARY
    AppRouteKey.OUTLIER_LIBRARY -> AppRouteKey.OUTLIER_LIBRARY
    AppRouteKey.TEXT_ANALYZER -> AppRouteKey.TEXT_ANALYZER
    AppRouteKey.SENTENCE_READER -> AppRouteKey.SENTENCE_READER
    AppRouteKey.KANJI_WALL -> AppRouteKey.KANJI_WALL
    AppRouteKey.KANJI_BLITZ -> AppRouteKey.TODAY
    AppRouteKey.RADICAL_FORGE -> AppRouteKey.TODAY
    AppRouteKey.TWIN_DUEL -> AppRouteKey.TODAY
    AppRouteKey.AUDIO_COMMUTE -> AppRouteKey.TODAY
    AppRouteKey.SETTINGS -> AppRouteKey.SETTINGS
}
