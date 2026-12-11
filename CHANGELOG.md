# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

### Added
- **FSRS-5 interval previews, Target Retention & session Undo**: `RatingButtons` now display projected next-review intervals (`Again` / `Hard` / `Good` / `Easy`), `SettingsScreen` adds configurable Target Retention (`85%`, `90%`, `95%`), and Flashcards / Writing / Word Flashcards support single-step Undo.
- **Animated stroke direction & offline Guided Stroke Check**: `StrokePathCanvas` animates stroke paths with `PathMeasure.getSegment` and stroke-start numbers; new pure-Kotlin `StrokeMatcher` + `SvgPathSampler` validate stroke order and direction offline during kanji and kana writing practice and suggest a recall rating.
- **Word review everywhere**: Expanded `WordQuizController` & `WordQuizScreen` to support `QUIZ_MEANING`, `QUIZ_READING`, and `FLASHCARDS`, plus `DUE_WORDS` (launched from `TodayScreen`) and `COLLECTION` word sessions (launched from `CollectionDetailScreen`).
- **Kana Quiz & Kana Writing Practice**: Added `KanaPracticeScreen` with Hiragana/Katakana and dakuten filters, 4-choice recognition quizzes, and guided stroke writing launched from `KanaLibraryScreen`.
- **Interactive details & personal notes**: Added Room v3 `user_notes` (`MIGRATION_2_3`) + JSON v2 backup support, `PersonalNoteCard` on `KanjiDetailScreen` & `WordDetailScreen`, clickable radicals and component/sentence kanji chips, inline TTS on words and sentences, and FSRS-5 memory stats (`Stability`, `Difficulty`, `Recall %`, `Lapses`).
- **Upgraded Progress insights & Trouble Kanji**: Added current/best study streaks, 7-day due forecast chart, JLPT N5–N1 mastery bars, and a `Trouble Kanji` leeches deck (`SessionSpec.TroubleKanji`).
- **Washi Paper Light theme, offline reminders, & Home-screen widget**: Added `ThemeMode` (`System`, `Washi Light`, `Charcoal`, `AMOLED`), offline `AlarmManager` daily reminders (`StudyReminderScheduler` / `StudyReminderReceiver`), and a native Android home-screen due-count widget (`KanjiForgeWidgetProvider`).
- **Web companion FSRS-5 parity**: Ported the 19-parameter FSRS-5 model (`src/core/fsrs.ts`) into `src/core/state.ts` and `src/ui/App.tsx`, with unit tests in `tests/fsrs.test.mjs`.

## [1.1.0] - 2026-12-03

### Added
- **JLPT N5–N1 Word Decks, Word Sets & Word Quiz**: Added N5–N1 Word Deck cards to the Words tab (`WordListScreen`), a dedicated `WordSetsScreen` with a 1-tap *"Quiz next 10 words"* CTA and ordered 10-word sets, and a meaning-based `WordQuizScreen` / `WordQuizController` with post-answer kana reading pills, romaji, and Japanese audio reveal backed by FSRS-5 (`ReviewType.WORD`).
- **Readings on answer across all study modes**: Added an animated post-answer reading panel (color-coded `ReadingChipRow` + `JapaneseSpeechButton` + *"Autoplay Japanese readings"* support) inside Multiple-Choice Quiz (`QuizBody`) and replaced truncated plain-text readings in Writing practice (`WritingPromptCard`) with the full color-coded `ReadingChipRow`.
- **Domain glossary & unit tests**: Added *On reading*, *Kun reading*, *Name reading*, *Study Session*, *Word Deck*, and *Word Quiz* to [GLOSSARY.md](./GLOSSARY.md), added `WordQuizControllerTest`, and expanded `StudySessionControllerTest` and `NavigationChromeTest`.
- **App-level MVVM state holder**: Added `AppViewModel` and `AppUiState` to manage catalog bootstrap state, theme/study preferences, and Quiz Focus picker state outside composables.
- **FSRS-5 Spaced Repetition Scheduler**: Replaced the fixed-multiplier heuristic in `ReviewScheduler` with the official 19-parameter FSRS-5 DSR (Difficulty, Stability, Retrievability) model featuring a power-law forgetting curve (90% target retention), elapsed-time overdue recall bonuses, partial post-lapse stability retention, same-day short-term stability updates, and linear-damped difficulty with mean reversion.
- **Room database migration (`1 -> 2`) & backup support**: Added `stability`, `difficulty`, and `lapses` fields to `ReviewRecord`, `ReviewEntity`, `AppDatabase.MIGRATION_1_2`, and v2 JSON backups (with full backward compatibility for legacy records and backups).
- **R8 release minification & resource shrinking**: Configured `isMinifyEnabled = true`, `isShrinkResources = true`, `proguard-android-optimize.txt`, and a minimal `app/proguard-rules.pro` (reducing `arm64-v8a` APK size from 104.67 MB debug to 86.31 MB release).
- **Unit tests**: Added `ViewModelUdfTest` (5 ViewModel `StateFlow` / UDF tests) and `ReviewSchedulerTest` (7 FSRS-5 scheduling, forgetting curve, lapse, and legacy-migration tests).
- **Quiz Focus picker on Multiple-Choice Quiz launch**: Added `QuizFocusPickerDialog` for 1-tap selection across all five focuses (*Meanings*, *Readings*, *Vocabulary*, *Sentences*, and *Mixed questions*) with a *Last used* badge when launching from Today or Study.
- **Inline Quiz Focus selector**: Added expandable *Quiz focus* filter chips inside `StudyModePickerDialog` when *Multiple choice* is chosen from Sequence Sets or Collections.
- **Session header focus indicator**: Displayed the active Quiz Focus in the study session header (for example, `Multiple choice · Meanings`).
- **Domain glossary**: Added [GLOSSARY.md](./GLOSSARY.md) defining *Multiple-Choice Quiz* and *Quiz Focus*.
- **Unit tests**: Added coverage for explicit `quizPrompt` route round-trips, session `quizFocus` preference overrides, and missing-data fallback prompt resolution.

### Changed
- **App launcher icon**: Replaced the placeholder vector icon with the new illustrated KanjiForge `日` adaptive launcher icon and density mipmap assets.
- **Tagless color-coded reading pills**: Removed `ON` / `KUN` / `NAME` text prefixes from `ReadingChipRow` / `ReadingPill` in favor of capsule pills (`CircleShape`) with tinted text, a compact inline dot legend (`On`, `Kun`, `Name`), and TalkBack semantics across Study cards and Kanji Detail.
- **Study screen ordering**: Moved **Daily review** and **Daily practice modes** above **Choose a kanji sequence** and **Curated sequences** in `StudySequencesScreen`, and updated footer copy to reflect FSRS-5 scheduling.
- **Layered MVVM & Unidirectional Data Flow (UDF)**: Unified screen ViewModels (`TodayViewModel`, `ProgressViewModel`, `StudySequencesViewModel`, `StudyLevelsViewModel`, `StudySetsViewModel`, `SettingsViewModel`, `KanjiListViewModel`, `KanjiDetailViewModel`, `WordDetailViewModel`, `CollectionsViewModel`, `CollectionDetailViewModel`, `KanaLibraryViewModel`, `RadicalsLibraryViewModel`, `OutlierLibraryViewModel`, `StudySessionViewModel`) around `StateFlow` `uiState` with `SharingStarted.WhileSubscribed(5_000)`. Removed `suspend` ViewModel calls and UI callbacks from `CollectionPickerButton`, detail/collection screens, and `StudySessionScreen`, replaced `LifecycleEventObserver` with `LifecycleResumeEffect`, injected `ioDispatcher` into `SettingsViewModel`, and added one-shot snackbar consumption.
- **Jetpack Compose performance**: Migrated `KanjiDrawingPad` to `Modifier.drawWithCache` + `Path.rewind()` + snapshotted point reads; eliminated per-scroll `Pair` allocations in `AutoLoadMoreEffect` via `packInts` and guarded inactive effects; replaced non-suspending `LaunchedEffect` in `StrokeOrderPlayer` with `SideEffect`; added explicit `contentType` alongside stable `key`s across all `LazyColumn` and `LazyVerticalGrid` lists.
- **Default Quiz Focus**: Changed the fresh-install and backup-import fallback default from `MIXED` to `MEANING`.
- **Synced preference memory**: Persisted the selected Quiz Focus back to `StudyPreferences` on quiz launch and relabeled the Settings dropdown to *Default quiz focus*.
- **Consistent terminology**: Renamed *Quick quiz* to *Multiple choice* on the Today and Progress screens.

### Fixed
- **First-launch extraction progress bar**: Refactored `ForgeProgressBar` to draw track and fill in a single `drawBehind` pass and disabled easing restarts on `CatalogSetupScreen` so the 0%→100% extraction bar advances smoothly without stalling or clipping.
- **Sequence-set card batching**: Updated `StudySessionController.buildStudyDeckBatch` to serve only actionable (`unseen + due`) cards when any remain, falling back to already-learned non-due cards only when the set is caught up (e.g., manual *"Review set"*).
- **Missing-reading prompt mismatch**: Updated `StudySessionController.resolveQuizPrompt` so kanji without *on* or *kun* readings fall back cleanly to `MEANING` instead of showing *"Which reading is correct?"* with a meaning answer.

## [1.0.0]

### Added
- Initial KanjiForge Android and web Japanese kanji learning app with offline reference catalog, flashcards, multiple-choice quizzes, writing practice, collections, and v2 JSON backup/restore.
