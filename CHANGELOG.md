# Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [Unreleased]

## [1.5.0] - 2026-12-25

### Added
- Home, the Kanji Wall and character details share learning stages. Tap a recent character to inspect its reviews.
- Completed arcade rounds contribute to study history and streaks. Daily recall prioritizes missed characters within the existing study limits.
- Daily recall on Today introduces up to five kanji, checks meanings, then asks for each character from memory. The summary separates first attempts and recoveries. Extra practice preserves scheduled review dates.
- Optional x86_64 emulator builds with `-PincludeEmulator`.

### Changed
- Home starts with Study history, Daily recall, Arcade Dojo and Study sets. Wide windows display these in two aligned rows.
- Set the initial daily allowance to five new characters and keep saved limits.
- Retired the web companion and its build tools. Moved catalog inputs to `data/reference/`, independent import outputs to `data/generated/` and license copies to `docs/licenses/`.

## [1.4.1] - 2026-12-25

### Changed
- **Editorial UI Cleanup**: Removed pill-shaped badges, floating avatar dot overlays, kanji-in-circle icons, nested card grids, and `FilterChip` walls across Home, Study, Progress, Drawer, and Arcade Dojo screens to match KanjiForge's Warm Japanese Editorial design system:
  - `ForgeJuiceComponents`: Stripped pill wrappers from `ComboFlameBadge` and `FloatingXpBadge`, removed the floating status dot on `LivingTanukiAvatar`, and replaced nested contrast boxes and pill rows in `MemoryHookCard` and `SessionVictoryCeremony` with inline typography and hairline dividers.
  - `TodayScreen`: Replaced the Streak Shield pill and cramped `守` day glyphs with muted footer text and hollow ring indicators, replaced the Craft Rank pill with inline typography, simplified `DailyForgeQuestsCard` with minimal vector icons and progress bars, and replaced the 3-column nested `DojoTile` grid with 3 flat hairline-divided rows inside one card.
  - `ProgressScreen` & `StudySessionScreen`: Replaced the 4-pill overview cluster with a 4-column tabular stat row, replaced the boxed selected-seal caption with a divider + caption, and collapsed the study metadata pill cluster into a single typographic label.
  - `AppNavigationDrawerContent`, `KanjiBlitzScreen`, `RadicalForgeScreen`, & `TwinDuelScreen`: Switched Arcade Dojo drawer icons from kanji glyphs to Material vector icons (`Bolt`, `Extension`, `SwapHoriz`), replaced the 11-chip `FilterChip` wall on `KanjiBlitzScreen` with radio picker rows inside a single card, and stripped uppercase eyebrows and `MetaPill` badges across all three Arcade modes.

## [1.4.0] - 2026-12-25

### Added
- **Arcade Dojo (`Kanji Blitz`, `Radical Forge`, `Twin Duel`)**:
  - **Kanji Blitz (`迅`)**: 60-second speed recall rounds (`+1.5s` hit / `−2.5s` miss) with combo multipliers, deck & prompt selectors, optional SRS sync, and personal best tracking.
  - **Radical Forge (`錬`)**: Assemble target kanji from constituent radical tiles with shake feedback, **Reveal 1 Piece** hint lock, stroke reveal, and memory story unlock.
  - **Twin Duel (`双`)**: Side-by-side drills prioritizing your actual `confusionPairs` plus 24 curated look-alike clusters (`未/末`, `待/持/特/時`, `右/左/石`, etc.) with a post-answer Difference Spotlight card.
- **Craft Ranks, Daily Forge Quests, Streak Shields & Hanko Seals** (`ForgeGamificationEngine`):
  - 6 Kanji Memory Stages (`未 Unseen → 種 Seed → 芽 Sprout → 鍛 Forged → 極 Mastered → 聖 Burned`) with automatic stage-promotion tracking.
  - 10 Japanese Craft Ranks (`見習い · Apprentice` → `書聖 · Kanji Sage`), combo multipliers (`1.0×`–`2.5×` XP), 3 daily quests (+100 XP full-clear bonus), 10 permanent Hanko seal milestone badges, and automatic Streak Shields (`守`, up to 3).
- **Offline Mnemonic Story & Twin Contrast Engine** (`MnemonicStoryEngine`): Curated offline stories for 140+ core kanji, personal note override, Outlier snippet fallback, dynamic radical-fusion synthesis, phonetic cues, and radical set-difference explanations on missed quizzes.
- **Synthesized Offline Japanese Sound Engine** (`ForgeSoundEngine`): Pure-Kotlin PCM audio (`AudioTrack`) with combo-pitched Yo pentatonic koto chimes, bamboo stroke snaps, wooden card flips, muted taiko misses, forge ignition chords, hanko stamps, and level-up fanfares. Controlled in Settings → Audio and respects ringer mode.
- **Tactile Feedback & Living Tanuki UI** (`ForgeJuiceComponents`): Animated double-bordered `HankoSealStamp`, `ComboFlameBadge`, `FloatingXpBadge`, breathing & tap-to-pet `LivingTanukiAvatar`, `MemoryHookCard`, and `SessionVictoryCeremony` (all respecting Reduce Motion).

### Changed
- **Study Sessions**: Added combos, floating XP & promotion badges, one-handed horizontal swipe-to-rate (`← Again` / `Good →`) on unrevealed flashcards, inline mnemonic note editor, twin-contrast spotlight on missed quizzes, guided writing mini-Hanko stamp (`秀`/`良`/`鍛`), and Victory Ceremony with *"Drill missed kanji"* and *"Play 60s Kanji Blitz"*.
- **Home, Progress, Navigation & Settings**: Integrated Daily Forge Quests, Arcade Dojo launcher, Craft Rank pill, Streak Shield indicators, Hanko seal trophy grid, *"Duel twins"* action on confused pairs, drawer shortcuts, and sound-effects toggle + chime preview. Preserves all v1.3.3/v1.3.4 graded reading progress and queue/count fixes.

## [1.3.0] - 2026-12-12

### Added
- **Unified Search Filters & Multi-Select Deck Creation**: Added `WORDS | KANJI` search switcher, advanced word command syntax (`WordSearchQueryParser`), `WordTagFilterDialog` with live tag counts, and `Select all` + `CREATE DECK` in both Kanji and Word search backed by shared `CreateStudyDeckDialog`.
- **Kana Chart & Stroke-Sorted Radicals Practice**: Added a 5-column paired Kana chart with multi-select and full/selected practice (`KanaChartModels`), plus stroke-sorted Radicals (`1 stroke`–`17 strokes`) with multi-select and `RadicalPracticeScreen`.
- **Streak Map & Recent Activity Cards**: Added the 28-day Streak Map and Recent Activity cards to `TodayScreen` (`GuidedStudyMetrics`), including optional daily study-target streak gating.
- **Comprehensive 8-Category Offline Settings**: Expanded `SettingsScreen` across *Study options*, *Display settings*, *Guided Study settings*, *Notifications*, *Audio*, *Backup and restore* (including TSV personal notes export/import and optional settings overwrite), *Troubleshooting* (selective resets & compatibility toggles), and *About*, wired end-to-end across theme colorblind mode, character font, orientation, quiz timer, auto-advance, simplified readings/meanings, drawing pad sizing/grids/left-handed actions, and reminder filters.

### Changed
- **Navigation Consolidation & Cleanup**: Removed bottom navigation bar & side rail (`AppRoutes`), removed the duplicate Drawer `Words` entry (unified into `Search`), removed dead route definitions and unused callbacks, and consolidated shared `SpeechBubbleTail` and `CreateStudyDeckDialog` components.
- **Startup, Recomposition & Drawing Performance**: Deferred `TextToSpeech` initialization off `Application.onCreate()`, hoisted `LocalSpeechReady` to app root, added thread-safe read-only caches in `SqliteReferenceCatalog` plus fast `countRadicals()`, replaced root `BoxWithConstraints` with `Box`, isolated `TargetReachedObserver` and lazy `DrawerContentHost`, added `contentType` across lazy lists, cached filters on `KanjiWallScreen` and `SentenceReaderScreen`, switched `StrokeOrderPlayer` to `Path.rewind()`, and eliminated per-frame list allocations in `KanjiDrawingPad`.

## [1.2.0] - 2026-12-12

### Added
- **Guided Study Starting Screen**: Redesigned `TodayScreen` with the 3-card layout ("New to Japanese?", Guided Study with custom `mascot_tanuki` illustration, XP level bar, 5 retention buckets, 7-day Japanese weekday forecast, quick settings, and Graded Reading Sets) powered by `GuidedStudyMetrics` while preserving KanjiForge's editorial palette.
- **Navigation Drawer Redesign**: Added `AppNavigationDrawerContent` with a live 3-tier star mastery header, dotted `Total time` / `Days studied` summary, circular icon/glyph rows (`Search`, `Favorites`, `Progress`, `Kana`, `Radicals`, `Custom sets`), JLPT N5–N1 + Other kanji counts, live Day/Dark Mode switch, and bottom study tools.
- **Study Sets & Single-Tap Study Menu**: Redesigned `StudySetsScreen` as a flat list with active-set caret indicator, tiny-tail set grouping (`partitionIntoStudySets`), set kanji preview sheet, sticky level summary bar, and a 4-option single-tap `SetStudyMenuDialog` (`Flashcard study`, `Multiple choice quizzes`, `Writing challenges`, `Learn by reading`).
- **SRS Flashcards & 6-Option Multiple Choice Quiz**: Redesigned `SessionMode.CARDS` with 3-style kanji showcase, stacked romaji-over-kana reading tiles (`RomajiConverter.kanaToRomaji`), 5-page swipeable study details, and `SKIP` / `NEXT` new-card flow; redesigned `SessionMode.QUIZ` with live `✓`/`✕` score HUD, elapsed timer, pause dialog, reading tiles, and a 2×3 6-option grid.
- **Choose Quiz Focus Polish**: Streamlined `QuizFocusPickerDialog` with a top-right `X` close button.
- **Phonetic Sound Families (Keisei) & Builds-Into Explorer**: Added `PhoneticFamilyAnalyzer` and `KanjiDetailScreen` cards grouping structural relatives sharing an *on-yomi* reading, listing compound kanji built from the current character/radical, and offering a 1-tap component mnemonic scaffold in `PersonalNoteCard`.
- **Interactive Kanji Mastery Wall**: Added `KanjiWallScreen` and `KanjiWallClassifier` displaying JLPT, School Grade, and Frequency grids color-coded by live FSRS-5 mastery tier (*Mature*, *Young*, *Learning*, *Trouble*, *Unseen*, *Due*).
- **Comprehensible Sentences (i+1) Reader & Tap-to-Inspect Sheet**: Added `SentenceImmersionEngine`, `SentenceReaderScreen`, and `QuickInspectKanjiSheet` (also embedded on `TextAnalyzerScreen`) to rank offline example sentences by known kanji and inspect any kanji inline.
- **Smart Confusable Distractors & Confusion Matrix**: Added Room v5 (`MIGRATION_4_5`) `confusion_pairs` tracking, visual look-alike MCQ distractors (`smartDistractors`), and a **Most Confused Pairs** card on `ProgressScreen`.
- **16-Week Activity Heatmap & Vacation Mode**: Added `ActivityHeatmapEngine` with an interactive 16-week review heatmap on `ProgressScreen`, plus `VacationMode` in `SettingsScreen` and `TodayScreen` that shifts all scheduled `dueAt` timestamps forward cleanly upon resuming.
- **Audio Commute Player & Progressive Writing Scaffolding**: Added hands-free `AudioCommuteScreen` TTS flashcard playback, progressive writing guide modes (`Full ghost`, `Start dots`, `Blind`) based on FSRS interval, a timed **Peek** stroke button, and stroke accuracy percentage in `StudySessionScreen`.
- **Offline Handwriting Kanji Lookup (Draw-to-Search)**: Added a drawing bottom sheet on `KanjiListScreen` powered by `HandwritingRecognizer` and `StrokeMatcher` to recognize hand-drawn kanji completely offline with zero ML/network dependencies.
- **Romaji Kanji Search & Multi-Radical Filter**: `SqliteReferenceCatalog.searchKanji` now matches `romanized_reading` plus live romaji→hiragana/katakana conversions, and the Radical dialog supports multi-radical intersection filtering.
- **Japanese Text Analyzer & Android Share / Highlight Lookup**: Added `TextAnalyzer` and `TextAnalyzerScreen` (reachable from the drawer, Collections, launcher shortcuts, and Android `ACTION_SEND` / `ACTION_PROCESS_TEXT` text selection) to analyze kanji in pasted/shared Japanese passages and save unknown kanji directly into a collection.
- **Typed Recall & Listening Quiz Modes**: Added `TYPED_READING` (with live romaji→kana IME conversion via `RomajiConverter`), `TYPED_MEANING`, and `LISTENING` quiz prompts across Kanji and Word study sessions, plus `0.7×` / `1.0×` / `1.2×` TTS speech speed controls.
- **Look-alike Kanji & Inline Outlier Etymology**: `KanjiDetailScreen` now displays a horizontally scrollable Look-alike kanji comparison strip, side-by-side comparison dialog, and inline Outlier etymology articles.
- **Card Suspension, Burying, Reset & Cram Mode**: Added Room v4 `card_states` (`MIGRATION_3_4`), Suspend / Bury 1d / Reset progress controls on detail and session screens, and a Cram mode toggle (`cramMode`) across Kanji, Word, and Collection study pickers.
- **Furigana Toggle, Calligraphy Brush Taper & Detail Scratchpad**: Added `showFurigana` and `brushStyle` preferences, inline Furigana toggles on example sentences, velocity-tapered calligraphy strokes in `KanjiDrawingPad`, and an inline writing scratchpad on `KanjiDetailScreen`.
- **Collection Text Import & Anki TSV Export**: Added kanji-extraction text import on `CollectionsScreen` and `.tsv` Anki export on `CollectionDetailScreen` and the Trouble Kanji card in `ProgressScreen`.
- **Launcher App Shortcuts & Widget Deep Links**: Added static Android shortcuts (`Daily review`, `Kanji search`, `Due words`, `Text analyzer`) and clickable widget targets deep-linking directly into daily kanji or due word sessions.
- **Full Web Companion Parity**: Added `src/core/romaji.ts`, light/dark/AMOLED CSS theme switching, typed recall & cram modes, Word/Kana practice, Progress insights (streaks, 7-day forecast, JLPT mastery, Trouble Kanji), inline notes/suspend/reset, and text import / Anki TSV export in `src/ui/App.tsx`.
- **FSRS-5 interval previews, Target Retention & session Undo**: `RatingButtons` now display projected next-review intervals (`Again` / `Hard` / `Good` / `Easy`), `SettingsScreen` adds configurable Target Retention (`85%`, `90%`, `95%`), and Flashcards / Writing / Word Flashcards support single-step Undo.
- **Animated stroke direction & offline Guided Stroke Check**: `StrokePathCanvas` animates stroke paths with `PathMeasure.getSegment` and stroke-start numbers; pure-Kotlin `StrokeMatcher` + `SvgPathSampler` validate stroke order and direction offline during kanji and kana writing practice and suggest a recall rating.
- **Word review everywhere, Kana Practice, Light Theme, Reminders, & Widget**: Expanded `WordQuizController`, added `KanaPracticeScreen`, Washi Light theme, `AlarmManager` daily reminders, and native `KanjiForgeWidgetProvider`.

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
