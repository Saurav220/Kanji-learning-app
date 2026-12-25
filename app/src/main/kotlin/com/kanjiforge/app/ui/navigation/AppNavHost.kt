package com.kanjiforge.app.ui.navigation

import android.app.Activity
import android.content.Context
import android.view.WindowManager
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.kanjiforge.app.AppContainer
import com.kanjiforge.app.data.reference.CatalogBootstrapState
import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import com.kanjiforge.app.domain.CharacterFontStyle
import com.kanjiforge.app.domain.CommuteSource
import com.kanjiforge.app.domain.DrawerStatsState
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.RecentActivityEntry
import com.kanjiforge.app.domain.RecentActivityKind
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionSpec
import com.kanjiforge.app.domain.StudyPreferences
import com.kanjiforge.app.domain.StudyStore
import com.kanjiforge.app.domain.ThemeMode
import com.kanjiforge.app.reminders.StudyReminderReceiver
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import com.kanjiforge.app.ui.library.RadicalPracticeMode
import com.kanjiforge.app.ui.library.RadicalPracticeScreen
import com.kanjiforge.app.ui.library.RadicalPracticeViewModel
import com.kanjiforge.app.ui.library.SentenceReaderScreen
import com.kanjiforge.app.ui.library.SentenceReaderViewModel
import com.kanjiforge.app.ui.progress.KanjiWallScreen
import com.kanjiforge.app.ui.progress.KanjiWallViewModel
import com.kanjiforge.app.ui.study.AudioCommuteScreen
import com.kanjiforge.app.ui.study.AudioCommuteViewModel
import com.kanjiforge.app.ui.arcade.KanjiBlitzScreen
import com.kanjiforge.app.ui.arcade.KanjiBlitzViewModel
import com.kanjiforge.app.ui.arcade.RadicalForgeScreen
import com.kanjiforge.app.ui.arcade.RadicalForgeViewModel
import com.kanjiforge.app.ui.arcade.TwinDuelScreen
import com.kanjiforge.app.ui.arcade.TwinDuelViewModel
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalSoundPlayer
import com.kanjiforge.app.ui.components.LocalAnimateStrokes
import com.kanjiforge.app.ui.components.LocalAutoplayStrokeAnimations
import com.kanjiforge.app.ui.components.LocalBrushStyle
import com.kanjiforge.app.ui.components.LocalCharacterFontFamily
import com.kanjiforge.app.ui.components.LocalDisableVibrations
import com.kanjiforge.app.ui.components.LocalDrawingPadGridLines
import com.kanjiforge.app.ui.components.LocalDrawingPadMaxDp
import com.kanjiforge.app.ui.components.LocalLargeExampleText
import com.kanjiforge.app.ui.components.LocalLeftHanded
import com.kanjiforge.app.ui.components.LocalReduceMotionOverride
import com.kanjiforge.app.ui.components.LocalShowFurigana
import com.kanjiforge.app.ui.components.LocalShowNotesInLists
import com.kanjiforge.app.ui.components.LocalShowRomaji
import com.kanjiforge.app.ui.components.LocalSimplifyMeanings
import com.kanjiforge.app.ui.components.LocalSimplifyReadings
import com.kanjiforge.app.ui.components.LocalSnackbarHostState
import com.kanjiforge.app.ui.components.LocalSpeechReady
import com.kanjiforge.app.ui.components.LocalSpeechSpeaker
import com.kanjiforge.app.ui.components.LocalStrokeAnimationSpeedMs
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.components.rememberReduceMotion
import com.kanjiforge.app.ui.kanji.KanjiDetailScreen
import com.kanjiforge.app.ui.kanji.KanjiDetailViewModel
import com.kanjiforge.app.ui.kanji.KanjiListScreen
import com.kanjiforge.app.ui.kanji.KanjiListViewModel
import com.kanjiforge.app.ui.library.KanaLibraryScreen
import com.kanjiforge.app.ui.library.KanaLibraryViewModel
import com.kanjiforge.app.ui.library.KanaPracticeMode
import com.kanjiforge.app.ui.library.KanaPracticeScreen
import com.kanjiforge.app.ui.library.KanaPracticeViewModel
import com.kanjiforge.app.ui.library.KanaScriptFilter
import com.kanjiforge.app.ui.library.OutlierLibraryScreen
import com.kanjiforge.app.ui.library.OutlierLibraryViewModel
import com.kanjiforge.app.ui.library.RadicalsLibraryScreen
import com.kanjiforge.app.ui.library.RadicalsLibraryViewModel
import com.kanjiforge.app.ui.library.TextAnalyzerScreen
import com.kanjiforge.app.ui.library.TextAnalyzerViewModel
import com.kanjiforge.app.ui.progress.ProgressScreen
import com.kanjiforge.app.ui.progress.ProgressViewModel
import com.kanjiforge.app.ui.sets.CollectionDetailScreen
import com.kanjiforge.app.ui.sets.CollectionDetailViewModel
import com.kanjiforge.app.ui.sets.CollectionsScreen
import com.kanjiforge.app.ui.sets.CollectionsViewModel
import com.kanjiforge.app.ui.settings.SettingsScreen
import com.kanjiforge.app.ui.settings.SettingsViewModel
import com.kanjiforge.app.ui.setup.CatalogSetupScreen
import com.kanjiforge.app.ui.study.QuizFocusPickerDialog
import com.kanjiforge.app.ui.study.StudyLevelsScreen
import com.kanjiforge.app.ui.study.StudyLevelsViewModel
import com.kanjiforge.app.ui.study.StudySequencesScreen
import com.kanjiforge.app.ui.study.StudySequencesViewModel
import com.kanjiforge.app.ui.study.StudySessionScreen
import com.kanjiforge.app.ui.study.StudySessionViewModel
import com.kanjiforge.app.ui.study.StudySetsScreen
import com.kanjiforge.app.ui.study.StudySetsViewModel
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import com.kanjiforge.app.ui.today.TodayScreen
import com.kanjiforge.app.ui.recall.RecallScreen
import com.kanjiforge.app.ui.recall.RecallViewModel
import com.kanjiforge.app.ui.today.TodayViewModel
import com.kanjiforge.app.ui.words.WordDetailScreen
import com.kanjiforge.app.ui.words.WordDetailViewModel
import com.kanjiforge.app.ui.words.WordListScreen
import com.kanjiforge.app.ui.words.WordListViewModel
import com.kanjiforge.app.ui.words.WordQuizScreen
import com.kanjiforge.app.ui.words.WordQuizViewModel
import com.kanjiforge.app.ui.words.WordSessionSource
import com.kanjiforge.app.ui.words.WordSetsScreen
import com.kanjiforge.app.ui.words.WordSetsViewModel
import com.kanjiforge.app.ui.words.WordStudyMode
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.launch

@Composable
fun KanjiForgeApp(
    container: AppContainer,
    uiState: AppUiState,
    pendingLaunch: ExternalLaunchRequest? = null,
    onLaunchHandled: () -> Unit = {},
    onRetryBootstrap: () -> Unit,
    onRequestQuizFocus: (SessionSpec) -> Unit,
    onDismissQuizFocus: () -> Unit,
    onUpdateQuizPrompt: (QuizPrompt) -> Unit,
) {
    when (val current = uiState.bootstrapState) {
        is CatalogBootstrapState.Copying,
        CatalogBootstrapState.Verifying,
        is CatalogBootstrapState.Failed,
        -> CatalogSetupScreen(current, onRetry = onRetryBootstrap)

        is CatalogBootstrapState.Ready -> {
            val studyCatalog = remember(current.catalog) { container.studyCatalogFor(current.catalog) }
            val speechReady by container.speechSpeaker.isReady.collectAsStateWithLifecycle()
            LaunchedEffect(uiState.preferences.speechRate) {
                container.speechSpeaker.setSpeechRate(uiState.preferences.speechRate)
            }
            LaunchedEffect(uiState.preferences.soundEffectsEnabled) {
                container.soundPlayer.setEnabled(uiState.preferences.soundEffectsEnabled)
            }
            val charFontFamily = when (uiState.preferences.characterFont) {
                CharacterFontStyle.SERIF -> FontFamily.Serif
                CharacterFontStyle.SANS -> FontFamily.SansSerif
                CharacterFontStyle.HANDWRITTEN -> FontFamily.Cursive
            }
            val reduceMotionOverride: Boolean? = when {
                uiState.preferences.removeTransitions -> true
                uiState.preferences.ignoreSystemReduceMotion -> false
                else -> null
            }
            CompositionLocalProvider(
                LocalSpeechSpeaker provides container.speechSpeaker,
                LocalSoundPlayer provides container.soundPlayer,
                LocalSpeechReady provides speechReady,
                LocalShowFurigana provides uiState.preferences.showFurigana,
                LocalBrushStyle provides uiState.preferences.brushStyle,
                LocalDisableVibrations provides uiState.preferences.disableVibrations,
                LocalReduceMotionOverride provides reduceMotionOverride,
                LocalCharacterFontFamily provides charFontFamily,
                LocalStrokeAnimationSpeedMs provides uiState.preferences.strokeAnimationSpeed.stepDelayMs,
                LocalAutoplayStrokeAnimations provides uiState.preferences.autoplayStrokeAnimations,
                LocalAnimateStrokes provides !uiState.preferences.removeStrokeTransitions,
                LocalDrawingPadMaxDp provides uiState.preferences.drawingPadMaxDp,
                LocalDrawingPadGridLines provides uiState.preferences.drawingPadGridLines,
                LocalShowRomaji provides uiState.preferences.showRomaji,
                LocalSimplifyReadings provides uiState.preferences.simplifyReadings,
                LocalSimplifyMeanings provides uiState.preferences.simplifyMeanings,
                LocalShowNotesInLists provides uiState.preferences.showNotesInLists,
                LocalLargeExampleText provides uiState.preferences.largeExampleText,
                LocalLeftHanded provides uiState.preferences.leftHanded,
            ) {
                AppShell(
                    container = container,
                    reference = current.catalog,
                    studyCatalog = studyCatalog,
                    preferences = uiState.preferences,
                    pendingQuizSpec = uiState.pendingQuizSpec,
                    pendingLaunch = pendingLaunch,
                    onLaunchHandled = onLaunchHandled,
                    onRequestQuizFocus = onRequestQuizFocus,
                    onDismissQuizFocus = onDismissQuizFocus,
                    onUpdateQuizPrompt = onUpdateQuizPrompt,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppShell(
    container: AppContainer,
    reference: ReferenceCatalog,
    studyCatalog: com.kanjiforge.app.domain.StudyCatalog,
    preferences: StudyPreferences,
    pendingQuizSpec: SessionSpec?,
    pendingLaunch: ExternalLaunchRequest?,
    onLaunchHandled: () -> Unit,
    onRequestQuizFocus: (SessionSpec) -> Unit,
    onDismissQuizFocus: () -> Unit,
    onUpdateQuizPrompt: (QuizPrompt) -> Unit,
) {
    LifecycleResumeEffect(studyCatalog) {
        studyCatalog.refreshClock()
        onPauseOrDispose { }
    }

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRouteKey = backStack?.destination?.toAppRouteKey() ?: AppRouteKey.TODAY
    val chrome = resolveChrome(currentRouteKey)
    val context = LocalContext.current
    val isInStudyScreen = currentRouteKey == AppRouteKey.STUDY_SESSION ||
        currentRouteKey == AppRouteKey.RECALL ||
        currentRouteKey == AppRouteKey.WORD_QUIZ ||
        currentRouteKey == AppRouteKey.KANA_PRACTICE ||
        currentRouteKey == AppRouteKey.RADICAL_PRACTICE ||
        currentRouteKey == AppRouteKey.KANJI_BLITZ ||
        currentRouteKey == AppRouteKey.RADICAL_FORGE ||
        currentRouteKey == AppRouteKey.TWIN_DUEL ||
        currentRouteKey == AppRouteKey.AUDIO_COMMUTE

    DisposableEffect(preferences.keepScreenOn, isInStudyScreen) {
        val window = (context as? Activity)?.window
        val shouldKeep = preferences.keepScreenOn && isInStudyScreen
        if (shouldKeep) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (shouldKeep) {
                window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
    TargetReachedObserver(
        store = container.studyStore,
        context = context,
        enabled = preferences.targetReachedNotification,
        dailyTargetMinutes = preferences.dailyTargetMinutes,
    )
    val systemDark = isSystemInDarkTheme()
    val isLightTheme = when (preferences.effectiveThemeMode) {
        ThemeMode.LIGHT -> true
        ThemeMode.SYSTEM -> !systemDark
        ThemeMode.DARK, ThemeMode.AMOLED -> false
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = rememberKanjiHaptics()
    val reduceMotion = rememberReduceMotion()
    val scope = rememberCoroutineScope()
    var sessionExitHandler by remember { mutableStateOf<(() -> Unit)?>(null) }

    fun launchSession(
        mode: SessionMode,
        spec: SessionSpec,
        quizFocus: QuizPrompt? = null,
        cramMode: Boolean = false,
    ) {
        if (mode == SessionMode.QUIZ && quizFocus != null) {
            onUpdateQuizPrompt(quizFocus)
            navController.navigate(StudySessionRoute.from(mode, spec, quizFocus, cramMode))
        } else if (mode == SessionMode.QUIZ) {
            onRequestQuizFocus(spec)
        } else {
            navController.navigate(StudySessionRoute.from(mode, spec, cramMode = cramMode))
        }
    }

    fun navigateToTopLevel(route: Any) {
        navController.navigate(route) {
            popUpTo<TodayRoute> { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    LaunchedEffect(pendingLaunch) {
        when (val req = pendingLaunch) {
            ExternalLaunchRequest.DailyReview -> {
                onLaunchHandled()
                navController.navigate(StudySessionRoute.from(SessionMode.CARDS, SessionSpec.DailyReview)) {
                    launchSingleTop = true
                }
            }
            ExternalLaunchRequest.KanjiSearch -> {
                onLaunchHandled()
                navigateToTopLevel(KanjiListRoute())
            }
            ExternalLaunchRequest.DueWords -> {
                onLaunchHandled()
                navController.navigate(
                    WordQuizRoute(
                        sourceName = WordSessionSource.DUE_WORDS.name,
                        studyModeName = WordStudyMode.FLASHCARDS.name,
                        batchSize = 20,
                    ),
                ) { launchSingleTop = true }
            }
            is ExternalLaunchRequest.TextAnalyzer -> {
                onLaunchHandled()
                navController.navigate(TextAnalyzerRoute(initialText = req.text)) {
                    launchSingleTop = true
                }
            }
            null -> Unit
        }
    }

    CompositionLocalProvider(LocalSnackbarHostState provides snackbarHostState) {
        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen,
            drawerContent = {
                DrawerContentHost(
                    drawerState = drawerState,
                    studyCatalog = studyCatalog,
                    currentRouteKey = currentRouteKey,
                    isLightTheme = isLightTheme,
                    onNavigateTopLevel = { route ->
                        scope.launch { drawerState.close() }
                        navigateToTopLevel(route)
                    },
                    onOpenFavorites = {
                        scope.launch { drawerState.close() }
                        navController.navigate(KanjiListRoute(savedOnly = true)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenJlptLevel = { level ->
                        scope.launch { drawerState.close() }
                        navController.navigate(StudySetsRoute.from(StudySequenceFamily.JLPT, level)) {
                            launchSingleTop = true
                        }
                    },
                    onOpenAudioCommute = {
                        scope.launch { drawerState.close() }
                        navController.navigate(AudioCommuteRoute(CommuteSource.KANJI.name)) {
                            launchSingleTop = true
                        }
                    },
                    onStartDailySrs = {
                        scope.launch { drawerState.close() }
                        launchSession(SessionMode.CARDS, SessionSpec.DailyReview)
                    },
                    onOpenBlitz = {
                        scope.launch { drawerState.close() }
                        navController.navigate(KanjiBlitzRoute()) { launchSingleTop = true }
                    },
                    onOpenRadicalForge = {
                        scope.launch { drawerState.close() }
                        navController.navigate(RadicalForgeRoute()) { launchSingleTop = true }
                    },
                    onOpenTwinDuel = {
                        scope.launch { drawerState.close() }
                        navController.navigate(TwinDuelRoute()) { launchSingleTop = true }
                    },
                    onToggleDayMode = {
                        scope.launch {
                            container.studyStore.updatePreferences { prefs ->
                                val resolvedLight = when (prefs.effectiveThemeMode) {
                                    ThemeMode.LIGHT -> true
                                    ThemeMode.SYSTEM -> !systemDark
                                    ThemeMode.DARK, ThemeMode.AMOLED -> false
                                }
                                prefs.copy(
                                    themeMode = if (resolvedLight) ThemeMode.DARK else ThemeMode.LIGHT,
                                    amoledDark = false,
                                )
                            }
                        }
                    },
                )
            },
        ) {
            val colors = KanjiForgeTheme.colors
            val homeWidth = 1152.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        CenterAlignedTopAppBar(
                            modifier = if (currentRouteKey == AppRouteKey.TODAY) Modifier.widthIn(max = homeWidth) else Modifier,
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        if (chrome.isTopLevel) {
                                            scope.launch { drawerState.open() }
                                        } else {
                                            val activeExit = sessionExitHandler
                                            val inActiveQuiz = currentRouteKey == AppRouteKey.STUDY_SESSION ||
                                                currentRouteKey == AppRouteKey.RECALL ||
                                                currentRouteKey == AppRouteKey.WORD_QUIZ ||
                                                currentRouteKey == AppRouteKey.KANA_PRACTICE ||
                                                currentRouteKey == AppRouteKey.RADICAL_PRACTICE
                                            if (inActiveQuiz && activeExit != null) {
                                                activeExit()
                                            } else {
                                                navController.popBackStack()
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        if (chrome.isTopLevel) Icons.Outlined.Menu else Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = if (chrome.isTopLevel) "Open navigation" else "Go back",
                                    )
                                }
                            },
                            title = {
                                val topBarTitle = if (currentRouteKey == AppRouteKey.STUDY_SETS) {
                                    runCatching { backStack?.toRoute<StudySetsRoute>() }
                                        .getOrNull()
                                        ?.let { it.family.shortDeckTitle(it.level) }
                                        ?: chrome.title
                                } else {
                                    chrome.title
                                }
                                Text(
                                    topBarTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            },
                            actions = {
                                if (chrome.showSearchFab) {
                                    IconButton(onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        navigateToTopLevel(WordListRoute)
                                    }) {
                                        Icon(Icons.Outlined.Search, contentDescription = "Search dictionary")
                                    }
                                }
                                if (chrome.showSettings) {
                                    IconButton(onClick = {
                                        haptics(KanjiHaptic.TAP)
                                        navController.navigate(SettingsRoute) { launchSingleTop = true }
                                    }) {
                                        Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                                    }
                                } else if (!chrome.showSearchFab) {
                                    Spacer(Modifier.widthIn(min = 48.dp))
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = colors.topBarContainer,
                                titleContentColor = colors.topBarContent,
                                navigationIconContentColor = colors.topBarContent,
                                actionIconContentColor = colors.topBarContent,
                            ),
                        )
                        HorizontalDivider(thickness = 0.75.dp, color = colors.dockBorder.copy(alpha = 0.6f))
                    }
                },
            ) { contentPadding ->
                        val maxContentWidth = when (currentRouteKey) {
                            AppRouteKey.TODAY -> homeWidth
                            AppRouteKey.STUDY_SESSION,
                            AppRouteKey.WORD_QUIZ,
                            AppRouteKey.KANA_PRACTICE,
                            AppRouteKey.RADICAL_PRACTICE,
                            AppRouteKey.KANJI_BLITZ,
                            AppRouteKey.RADICAL_FORGE,
                            AppRouteKey.TWIN_DUEL,
                            -> 880.dp
                            AppRouteKey.KANJI_DETAIL,
                            AppRouteKey.KANJI_LIST,
                            AppRouteKey.KANJI_WALL,
                            AppRouteKey.WORD_LIST,
                            AppRouteKey.WORD_SETS,
                            AppRouteKey.STUDY_SEQUENCES,
                            AppRouteKey.STUDY_LEVELS,
                            AppRouteKey.STUDY_SETS,
                            -> 1000.dp
                            else -> 760.dp
                        }
                        CenteredContent(
                            maxWidth = maxContentWidth,
                            modifier = Modifier.padding(contentPadding).fillMaxSize(),
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = TodayRoute,
                                modifier = Modifier.fillMaxSize(),
                                enterTransition = { if (reduceMotion) EnterTransition.None else fadeIn(tween(120)) },
                                exitTransition = { if (reduceMotion) ExitTransition.None else fadeOut(tween(90)) },
                                popEnterTransition = { if (reduceMotion) EnterTransition.None else fadeIn(tween(120)) },
                                popExitTransition = { if (reduceMotion) ExitTransition.None else fadeOut(tween(90)) },
                            ) {
                    composable<TodayRoute> {
                        val vm = rememberVm("today") { TodayViewModel(studyCatalog) }
                        TodayScreen(
                            viewModel = vm,
                            onRecall = { navController.navigate(RecallRoute) { launchSingleTop = true } },
                            onStart = { mode, dueOnly ->
                                launchSession(mode, if (dueOnly) SessionSpec.DueOnly else SessionSpec.DailyReview)
                            },
                            onKana = {
                                navController.navigate(KanaLibraryRoute) { launchSingleTop = true }
                            },
                            onBeginnerKanji = {
                                navController.navigate(StudySetsRoute.from(StudySequenceFamily.JLPT, 5)) { launchSingleTop = true }
                            },
                            onProgress = {
                                navController.navigate(ProgressRoute) { launchSingleTop = true }
                            },
                            onReviewDueWords = {
                                navController.navigate(
                                    WordQuizRoute(
                                        sourceName = WordSessionSource.DUE_WORDS.name,
                                        studyModeName = WordStudyMode.FLASHCARDS.name,
                                        batchSize = 20,
                                    ),
                                )
                            },
                            onSentenceReader = { jlpt ->
                                navController.navigate(SentenceReaderRoute(jlpt))
                            },
                            onCharacter = { code -> navController.navigate(KanjiDetailRoute(code)) },
                            onKanjiWall = {
                                navigateToTopLevel(KanjiWallRoute)
                            },
                            onSettings = {
                                navController.navigate(SettingsRoute) { launchSingleTop = true }
                            },
                            onOpenBlitz = {
                                navController.navigate(KanjiBlitzRoute()) { launchSingleTop = true }
                            },
                            onOpenRadicalForge = {
                                navController.navigate(RadicalForgeRoute()) { launchSingleTop = true }
                            },
                            onOpenTwinDuel = {
                                navController.navigate(TwinDuelRoute()) { launchSingleTop = true }
                            },
                            onOpenRecentActivity = { entry ->
                                when (entry.kind) {
                                    RecentActivityKind.KANA -> navController.navigate(KanaLibraryRoute) { launchSingleTop = true }
                                    RecentActivityKind.RADICALS -> navController.navigate(RadicalsLibraryRoute) { launchSingleTop = true }
                                    RecentActivityKind.STUDY_DECK -> {
                                        val family = entry.familyName?.let {
                                            runCatching { StudySequenceFamily.valueOf(it) }.getOrNull()
                                        } ?: StudySequenceFamily.JLPT
                                        val level = entry.level ?: 5
                                        navController.navigate(StudySetsRoute.from(family, level)) { launchSingleTop = true }
                                    }
                                    RecentActivityKind.WORD_DECK -> {
                                        navController.navigate(WordSetsRoute(entry.level ?: 5)) { launchSingleTop = true }
                                    }
                                    RecentActivityKind.COLLECTION -> {
                                        entry.setId?.let { id ->
                                            navController.navigate(CollectionDetailRoute(id)) { launchSingleTop = true }
                                        }
                                    }
                                }
                            },
                        )
                    }

                    composable<KanjiListRoute> { entry ->
                        val route = entry.toRoute<KanjiListRoute>()
                        val vm = rememberVm("kanji-list-${route.initialGrade}-${route.initialRadical}-${route.savedOnly}") {
                            KanjiListViewModel(
                                initialGrade = route.initialGrade,
                                studyCatalog = studyCatalog,
                                reference = reference,
                                initialRadical = route.initialRadical,
                                initialSavedOnly = route.savedOnly,
                            )
                        }
                        KanjiListScreen(
                            viewModel = vm,
                            onOpen = { code -> navController.navigate(KanjiDetailRoute(code)) },
                            onSwitchToWords = { navigateToTopLevel(WordListRoute) },
                            onOpenCreatedDeck = { setId -> navController.navigate(CollectionDetailRoute(setId)) },
                        )
                    }

                    composable<KanjiDetailRoute> { entry ->
                        val route = entry.toRoute<KanjiDetailRoute>()
                        val vm = rememberVm("kanji-detail-${route.code}") {
                            KanjiDetailViewModel(route.code, studyCatalog)
                        }
                        KanjiDetailScreen(
                            viewModel = vm,
                            onStart = { mode, selectedCode ->
                                navController.navigate(StudySessionRoute.from(mode, SessionSpec.SingleKanji(selectedCode)))
                            },
                            onWord = { wordId -> navController.navigate(WordDetailRoute(wordId)) },
                            onOpenRadical = { radicalCode ->
                                navController.navigate(KanjiListRoute(initialRadical = radicalCode))
                            },
                            onOpenKanji = { kanjiCode ->
                                navController.navigate(KanjiDetailRoute(kanjiCode))
                            },
                        )
                    }

                    composable<WordListRoute> {
                        val vm = rememberVm("word-list") { WordListViewModel(reference, studyCatalog) }
                        WordListScreen(
                            viewModel = vm,
                            onOpenWordDeck = { level -> navController.navigate(WordSetsRoute(level)) },
                            onOpen = { id -> navController.navigate(WordDetailRoute(id)) },
                            onSwitchToKanji = { navigateToTopLevel(KanjiListRoute()) },
                            onOpenCreatedDeck = { setId -> navController.navigate(CollectionDetailRoute(setId)) },
                        )
                    }

                    composable<WordSetsRoute> { entry ->
                        val route = entry.toRoute<WordSetsRoute>()
                        val vm = rememberVm("word-sets-${route.level}") {
                            WordSetsViewModel(route.level, studyCatalog)
                        }
                        LaunchedEffect(vm, route.level) {
                            vm.uiState
                                .mapNotNull { (it as? com.kanjiforge.app.domain.WordDeckSetsState.Ready)?.totalWords }
                                .distinctUntilChanged()
                                .collect { totalWordsCount ->
                                    studyCatalog.recordRecentActivity(
                                        RecentActivityEntry(
                                            id = "worddeck:${route.level}",
                                            kind = RecentActivityKind.WORD_DECK,
                                            title = "JLPT N${route.level} Words",
                                            badge = "N${route.level}",
                                            itemCount = totalWordsCount,
                                            level = route.level,
                                        ),
                                    )
                                }
                        }
                        WordSetsScreen(
                            viewModel = vm,
                            onQuizNextTen = { level, mode, cramMode ->
                                navController.navigate(
                                    WordQuizRoute(
                                        level = level,
                                        offset = null,
                                        batchSize = 10,
                                        sourceName = WordSessionSource.JLPT.name,
                                        studyModeName = mode.name,
                                        cramMode = cramMode,
                                    ),
                                )
                            },
                            onStartSet = { level, offset, batchSize, mode, cramMode ->
                                navController.navigate(
                                    WordQuizRoute(
                                        level = level,
                                        offset = offset,
                                        batchSize = batchSize,
                                        sourceName = WordSessionSource.JLPT.name,
                                        studyModeName = mode.name,
                                        cramMode = cramMode,
                                    ),
                                )
                            },
                        )
                    }

                    composable<WordQuizRoute> { entry ->
                        val route = entry.toRoute<WordQuizRoute>()
                        val source = runCatching { WordSessionSource.valueOf(route.sourceName) }
                            .getOrDefault(WordSessionSource.JLPT)
                        val studyMode = runCatching { WordStudyMode.valueOf(route.studyModeName) }
                            .getOrDefault(WordStudyMode.QUIZ_MEANING)
                        val vm = rememberVm("word-quiz-${route.sourceName}-${route.studyModeName}-${route.setId}-${route.level}-${route.offset}-${route.batchSize}-${route.cramMode}") {
                            WordQuizViewModel(
                                level = route.level,
                                offset = route.offset,
                                batchSize = route.batchSize,
                                catalog = reference,
                                store = container.studyStore,
                                clock = container.clock,
                                applicationScope = container.applicationScope,
                                source = source,
                                studyMode = studyMode,
                                setId = route.setId,
                                cramMode = route.cramMode,
                            )
                        }
                        WordQuizScreen(
                            viewModel = vm,
                            registerExitHandler = { handler -> sessionExitHandler = handler },
                            onExit = { navController.popBackStack() },
                        )
                    }

                    composable<WordDetailRoute> { entry ->
                        val route = entry.toRoute<WordDetailRoute>()
                        val vm = rememberVm("word-detail-${route.id}") {
                            WordDetailViewModel(route.id, studyCatalog)
                        }
                        WordDetailScreen(
                            viewModel = vm,
                            onOpenKanji = { code -> navController.navigate(KanjiDetailRoute(code)) },
                        )
                    }

                    composable<StudySequencesRoute> {
                        val vm = rememberVm("study-sequences") { StudySequencesViewModel(studyCatalog) }
                        StudySequencesScreen(
                            viewModel = vm,
                            onSelectSequence = { family ->
                                navController.navigate(StudyLevelsRoute.from(family))
                            },
                            onStartDaily = { mode ->
                                launchSession(mode, SessionSpec.DailyReview)
                            },
                        )
                    }

                    composable<StudyLevelsRoute> { entry ->
                        val route = entry.toRoute<StudyLevelsRoute>()
                        val vm = rememberVm("study-levels-${route.family.name}") {
                            StudyLevelsViewModel(route.family, studyCatalog)
                        }
                        StudyLevelsScreen(vm) { level ->
                            navController.navigate(StudySetsRoute.from(route.family, level))
                        }
                    }

                    composable<StudySetsRoute> { entry ->
                        val route = entry.toRoute<StudySetsRoute>()
                        val vm = rememberVm("study-sets-${route.family.name}-${route.level}") {
                            StudySetsViewModel(route.family, route.level, studyCatalog)
                        }
                        LaunchedEffect(vm, route.family, route.level) {
                            vm.uiState
                                .mapNotNull { (it as? com.kanjiforge.app.domain.SequenceSetsState.Ready)?.totalKanji }
                                .distinctUntilChanged()
                                .collect { totalKanjiInDeck ->
                                    studyCatalog.recordRecentActivity(
                                        RecentActivityEntry(
                                            id = "deck:${route.family.name}:${route.level}",
                                            kind = RecentActivityKind.STUDY_DECK,
                                            title = route.family.shortDeckTitle(route.level),
                                            badge = route.family.levelLabel(route.level).take(4),
                                            itemCount = totalKanjiInDeck,
                                            familyName = route.family.name,
                                            level = route.level,
                                        ),
                                    )
                                }
                        }
                        StudySetsScreen(
                            viewModel = vm,
                            onOpenKanji = { code -> navController.navigate(KanjiDetailRoute(code)) },
                            onOpenReading = {
                                navController.navigate(SentenceReaderRoute()) { launchSingleTop = true }
                            },
                        ) { mode, quizFocus, offset, batchSize, cramMode ->
                            launchSession(
                                mode,
                                SessionSpec.SequenceSet(route.family, route.level, offset, batchSize),
                                quizFocus,
                                cramMode,
                            )
                        }
                    }

                    composable<StudySessionRoute> { entry ->
                        val route = entry.toRoute<StudySessionRoute>()
                        val spec = route.toSpec()
                        if (spec is SessionSpec.SequenceSet) {
                            DisposableEffect(spec.family, spec.level) {
                                val enteredAt = container.clock.millis()
                                onDispose {
                                    val elapsed = (container.clock.millis() - enteredAt).coerceAtLeast(0L)
                                    if (elapsed >= 1_000L) {
                                        container.applicationScope.launch {
                                            studyCatalog.recordRecentActivity(
                                                RecentActivityEntry(
                                                    id = "deck:${spec.family.name}:${spec.level}",
                                                    kind = RecentActivityKind.STUDY_DECK,
                                                    title = spec.family.shortDeckTitle(spec.level),
                                                    badge = spec.family.levelLabel(spec.level).take(4),
                                                    itemCount = spec.batchSize,
                                                    familyName = spec.family.name,
                                                    level = spec.level,
                                                ),
                                                addedStudyMillis = elapsed,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        val vm = rememberVm("study-session-${route.modeName}-${route.quizPromptName}-${route.specKind}-${route.code}-${route.setId}-${route.familyName}-${route.level}-${route.offset}-${route.batchSize}-${route.cramMode}") {
                            StudySessionViewModel(
                                mode = route.mode,
                                spec = spec,
                                catalog = reference,
                                store = container.studyStore,
                                clock = container.clock,
                                applicationScope = container.applicationScope,
                                quizFocus = route.quizPrompt,
                                cramMode = route.cramMode,
                            )
                        }
                        StudySessionScreen(
                            viewModel = vm,
                            registerExitHandler = { handler -> sessionExitHandler = handler },
                            onExit = { navController.popBackStack() },
                            onLaunchBlitz = {
                                navController.navigate(KanjiBlitzRoute()) { launchSingleTop = true }
                            },
                        )
                    }

                    composable<CollectionsRoute> {
                        val vm = rememberVm("collections") { CollectionsViewModel(studyCatalog) }
                        CollectionsScreen(
                            viewModel = vm,
                            onOpenAnalyzer = { navController.navigate(TextAnalyzerRoute()) },
                            onOpenCollection = { setId ->
                                navController.navigate(CollectionDetailRoute(setId))
                            },
                        )
                    }

                    composable<CollectionDetailRoute> { entry ->
                        val route = entry.toRoute<CollectionDetailRoute>()
                        val vm = rememberVm("collection-detail-${route.setId}") {
                            CollectionDetailViewModel(route.setId, studyCatalog)
                        }
                        LaunchedEffect(vm) {
                            vm.uiState
                                .mapNotNull { (it as? com.kanjiforge.app.domain.CollectionDetailState.Ready)?.set }
                                .distinctUntilChanged { a, b ->
                                    a.id == b.id && a.kanjiCount == b.kanjiCount && a.wordCount == b.wordCount
                                }
                                .collect { readySet ->
                                    studyCatalog.recordRecentActivity(
                                        RecentActivityEntry(
                                            id = "collection:${readySet.id}",
                                            kind = RecentActivityKind.COLLECTION,
                                            title = readySet.name,
                                            badge = "集",
                                            itemCount = readySet.kanjiCount + readySet.wordCount,
                                            setId = readySet.id,
                                        ),
                                    )
                                }
                        }
                        CollectionDetailScreen(
                            viewModel = vm,
                            defaultQuizFocus = preferences.quizPrompt,
                            onStartStudy = { mode, quizFocus, setId, cramMode ->
                                launchSession(mode, SessionSpec.Collection(setId), quizFocus, cramMode)
                            },
                            onStartWordStudy = { wordMode, setId, cramMode ->
                                navController.navigate(
                                    WordQuizRoute(
                                        sourceName = WordSessionSource.COLLECTION.name,
                                        studyModeName = wordMode.name,
                                        setId = setId,
                                        cramMode = cramMode,
                                    ),
                                )
                            },
                            onOpenKanji = { code -> navController.navigate(KanjiDetailRoute(code)) },
                            onOpenWord = { wordId -> navController.navigate(WordDetailRoute(wordId)) },
                            onDeleted = { navController.popBackStack() },
                        )
                    }

                    composable<KanaLibraryRoute> {
                        val vm = rememberVm("library-kana") { KanaLibraryViewModel(reference) }
                        LaunchedEffect(vm) {
                            vm.uiState
                                .mapNotNull { (it.content as? com.kanjiforge.app.ui.library.StaticLibraryState.Ready)?.items }
                                .distinctUntilChanged { a, b -> a.size == b.size }
                                .collect { loadedKana ->
                                    val activeCount = loadedKana.count { !it.archaic && !it.katakana }
                                    studyCatalog.recordRecentActivity(
                                        RecentActivityEntry(
                                            id = "kana",
                                            kind = RecentActivityKind.KANA,
                                            title = "Kana charts",
                                            badge = "カ",
                                            itemCount = activeCount.coerceAtLeast(71),
                                        ),
                                    )
                                }
                        }
                        KanaLibraryScreen(
                            viewModel = vm,
                            onStartPractice = { scriptFilter, mode, includeDakuten, selectedCharacters ->
                                navController.navigate(
                                    KanaPracticeRoute(
                                        scriptName = scriptFilter.name,
                                        modeName = mode.name,
                                        includeDakuten = includeDakuten,
                                        selectedChars = selectedCharacters.joinToString(","),
                                        batchSize = selectedCharacters.size.coerceAtLeast(10),
                                    ),
                                )
                            },
                        )
                    }

                    composable<KanaPracticeRoute> { entry ->
                        val route = entry.toRoute<KanaPracticeRoute>()
                        val scriptFilter = runCatching { KanaScriptFilter.valueOf(route.scriptName) }
                            .getOrDefault(KanaScriptFilter.HIRAGANA)
                        val mode = runCatching { KanaPracticeMode.valueOf(route.modeName) }
                            .getOrDefault(KanaPracticeMode.QUIZ)
                        val selectedSet = remember(route.selectedChars) {
                            route.selectedChars.split(",").filter(String::isNotBlank).toSet()
                        }
                        val vm = rememberVm("kana-practice-${route.scriptName}-${route.modeName}-${route.includeDakuten}-${route.selectedChars.hashCode()}-${route.batchSize}") {
                            KanaPracticeViewModel(
                                scriptFilter = scriptFilter,
                                mode = mode,
                                includeDakuten = route.includeDakuten,
                                batchSize = route.batchSize,
                                selectedCharacters = selectedSet,
                                catalog = reference,
                                store = container.studyStore,
                                clock = container.clock,
                                applicationScope = container.applicationScope,
                                onSessionSaved = { durationMs ->
                                    container.applicationScope.launch {
                                        studyCatalog.recordRecentActivity(
                                            RecentActivityEntry(
                                                id = "kana",
                                                kind = RecentActivityKind.KANA,
                                                title = "Kana charts",
                                                badge = "カ",
                                                itemCount = selectedSet.size.takeIf { it > 0 } ?: 71,
                                            ),
                                            addedStudyMillis = durationMs,
                                        )
                                    }
                                },
                            )
                        }
                        KanaPracticeScreen(
                            viewModel = vm,
                            registerExitHandler = { handler -> sessionExitHandler = handler },
                            onExit = { navController.popBackStack() },
                        )
                    }

                    composable<RadicalsLibraryRoute> {
                        val vm = rememberVm("library-radicals") { RadicalsLibraryViewModel(reference) }
                        LaunchedEffect(vm) {
                            vm.uiState
                                .mapNotNull { (it.content as? com.kanjiforge.app.ui.library.StaticLibraryState.Ready)?.items?.size }
                                .distinctUntilChanged()
                                .collect { radicalCount ->
                                    studyCatalog.recordRecentActivity(
                                        RecentActivityEntry(
                                            id = "radicals",
                                            kind = RecentActivityKind.RADICALS,
                                            title = "Radicals",
                                            badge = "部",
                                            itemCount = radicalCount,
                                        ),
                                    )
                                }
                        }
                        RadicalsLibraryScreen(
                            viewModel = vm,
                            onBrowseRadical = { radicalCode ->
                                navController.navigate(KanjiListRoute(initialRadical = radicalCode))
                            },
                            onStartPractice = { mode, selectedCodes ->
                                navController.navigate(
                                    RadicalPracticeRoute(
                                        modeName = mode.name,
                                        selectedCodes = selectedCodes.joinToString(","),
                                    ),
                                )
                            },
                        )
                    }

                    composable<RadicalPracticeRoute> { entry ->
                        val route = entry.toRoute<RadicalPracticeRoute>()
                        val mode = runCatching { RadicalPracticeMode.valueOf(route.modeName) }
                            .getOrDefault(RadicalPracticeMode.QUIZ)
                        val selectedCodes = remember(route.selectedCodes) {
                            route.selectedCodes.split(",").mapNotNull { it.toIntOrNull() }.toSet()
                        }
                        val vm = rememberVm("radical-practice-${route.modeName}-${route.selectedCodes.hashCode()}") {
                            RadicalPracticeViewModel(
                                mode = mode,
                                selectedCodes = selectedCodes,
                                catalog = reference,
                                store = container.studyStore,
                                clock = container.clock,
                                applicationScope = container.applicationScope,
                                onSessionSaved = { durationMs ->
                                    container.applicationScope.launch {
                                        studyCatalog.recordRecentActivity(
                                            RecentActivityEntry(
                                                id = "radicals",
                                                kind = RecentActivityKind.RADICALS,
                                                title = "Radicals",
                                                badge = "部",
                                                itemCount = 265,
                                            ),
                                            addedStudyMillis = durationMs,
                                        )
                                    }
                                },
                            )
                        }
                        RadicalPracticeScreen(
                            viewModel = vm,
                            registerExitHandler = { handler -> sessionExitHandler = handler },
                            onExit = { navController.popBackStack() },
                        )
                    }

                    composable<OutlierLibraryRoute> {
                        val vm = rememberVm("library-outlier") { OutlierLibraryViewModel(reference) }
                        OutlierLibraryScreen(vm)
                    }

                    composable<TextAnalyzerRoute> { entry ->
                        val route = entry.toRoute<TextAnalyzerRoute>()
                        val vm = rememberVm("text-analyzer-${route.initialText.hashCode()}") {
                            TextAnalyzerViewModel(route.initialText, studyCatalog)
                        }
                        TextAnalyzerScreen(
                            viewModel = vm,
                            onOpenKanji = { code -> navController.navigate(KanjiDetailRoute(code)) },
                            onPracticeKanji = { code ->
                                launchSession(SessionMode.CARDS, SessionSpec.SingleKanji(code))
                            },
                        )
                    }

                    composable<SentenceReaderRoute> { entry ->
                        val jlpt = entry.toRoute<SentenceReaderRoute>().jlpt
                        val vm = rememberVm("sentence-reader-$jlpt") { SentenceReaderViewModel(studyCatalog, jlpt) }
                        SentenceReaderScreen(
                            viewModel = vm,
                            onPracticeKanji = { code ->
                                launchSession(SessionMode.CARDS, SessionSpec.SingleKanji(code))
                            },
                            onOpenFullKanji = { code -> navController.navigate(KanjiDetailRoute(code)) },
                        )
                    }

                    composable<KanjiWallRoute> {
                        val vm = rememberVm("kanji-wall") { KanjiWallViewModel(studyCatalog) }
                        KanjiWallScreen(
                            viewModel = vm,
                            onOpenKanji = { code -> navController.navigate(KanjiDetailRoute(code)) },
                        )
                    }

                    composable<RecallRoute> {
                        val vm = rememberVm("recall") {
                            RecallViewModel(reference, container.studyStore, container.clock, studyCatalog::nextRecallPlan)
                        }
                        RecallScreen(
                            controller = vm.controller,
                            registerExitHandler = { sessionExitHandler = it },
                            onDone = {
                                studyCatalog.refreshClock()
                                navController.popBackStack()
                            },
                        )
                    }

                    composable<KanjiBlitzRoute> { entry ->
                        val route = entry.toRoute<KanjiBlitzRoute>()
                        val vm = rememberVm("kanji-blitz-${route.initialJlpt}") {
                            KanjiBlitzViewModel(reference, container.studyStore, container.clock, route.initialJlpt)
                        }
                        KanjiBlitzScreen(
                            viewModel = vm,
                            onDone = { navController.popBackStack() },
                        )
                    }

                    composable<RadicalForgeRoute> { entry ->
                        val route = entry.toRoute<RadicalForgeRoute>()
                        val vm = rememberVm("radical-forge-${route.initialJlpt}") {
                            RadicalForgeViewModel(reference, container.studyStore, container.clock, route.initialJlpt)
                        }
                        RadicalForgeScreen(
                            viewModel = vm,
                            onDone = { navController.popBackStack() },
                        )
                    }

                    composable<TwinDuelRoute> { entry ->
                        val route = entry.toRoute<TwinDuelRoute>()
                        val vm = rememberVm("twin-duel-${route.focusConfusions}") {
                            TwinDuelViewModel(reference, container.studyStore, container.clock, route.focusConfusions)
                        }
                        TwinDuelScreen(
                            viewModel = vm,
                            onDone = { navController.popBackStack() },
                        )
                    }

                    composable<AudioCommuteRoute> { entry ->
                        val route = entry.toRoute<AudioCommuteRoute>()
                        val source = runCatching { CommuteSource.valueOf(route.sourceName) }.getOrDefault(CommuteSource.KANJI)
                        val vm = rememberVm("audio-commute-${route.sourceName}") { AudioCommuteViewModel(source, studyCatalog) }
                        AudioCommuteScreen(
                            viewModel = vm,
                            onDone = { navController.popBackStack() },
                        )
                    }

                    composable<ProgressRoute> {
                        val vm = rememberVm("progress") { ProgressViewModel(studyCatalog) }
                        ProgressScreen(
                            viewModel = vm,
                            onPracticeTroubleKanji = {
                                launchSession(SessionMode.CARDS, SessionSpec.TroubleKanji)
                            },
                            onOpenKanji = { code ->
                                navController.navigate(KanjiDetailRoute(code))
                            },
                            onOpenKanjiWall = {
                                navigateToTopLevel(KanjiWallRoute)
                            },
                            onOpenTwinDuel = {
                                navController.navigate(TwinDuelRoute(focusConfusions = true)) { launchSingleTop = true }
                            },
                        )
                    }

                            composable<SettingsRoute> {
                                val vm = rememberVm("settings") { SettingsViewModel(container.studyStore, container.backupManager) }
                                SettingsScreen(vm)
                            }
                        }
                        pendingQuizSpec?.let { spec ->
                            QuizFocusPickerDialog(
                                currentFocus = preferences.quizPrompt,
                                onSelectFocus = { focus ->
                                    launchSession(SessionMode.QUIZ, spec, focus)
                                },
                                onDismiss = onDismissQuizFocus,
                            )
                        }
                    }
                }
            }
        }
    }

@Composable
private fun DrawerContentHost(
    drawerState: DrawerState,
    studyCatalog: com.kanjiforge.app.domain.StudyCatalog,
    currentRouteKey: AppRouteKey,
    isLightTheme: Boolean,
    onNavigateTopLevel: (Any) -> Unit,
    onOpenFavorites: () -> Unit,
    onOpenJlptLevel: (Int) -> Unit,
    onOpenAudioCommute: () -> Unit,
    onStartDailySrs: () -> Unit,
    onOpenBlitz: () -> Unit,
    onOpenRadicalForge: () -> Unit,
    onOpenTwinDuel: () -> Unit,
    onToggleDayMode: () -> Unit,
) {
    var everOpened by remember { mutableStateOf(false) }
    LaunchedEffect(drawerState.isOpen, drawerState.targetValue) {
        if (drawerState.isOpen || drawerState.targetValue == DrawerValue.Open) {
            everOpened = true
        }
    }
    val drawerStats by if (everOpened) {
        remember(studyCatalog) { studyCatalog.observeDrawerStats() }
            .collectAsStateWithLifecycle(initialValue = DrawerStatsState())
    } else {
        remember { mutableStateOf(DrawerStatsState()) }
    }
    AppNavigationDrawerContent(
        stats = drawerStats,
        currentRouteKey = currentRouteKey,
        isLightTheme = isLightTheme,
        onNavigateTopLevel = onNavigateTopLevel,
        onOpenFavorites = onOpenFavorites,
        onOpenJlptLevel = onOpenJlptLevel,
        onOpenAudioCommute = onOpenAudioCommute,
        onStartDailySrs = onStartDailySrs,
        onOpenBlitz = onOpenBlitz,
        onOpenRadicalForge = onOpenRadicalForge,
        onOpenTwinDuel = onOpenTwinDuel,
        onToggleDayMode = onToggleDayMode,
    )
}

@Composable
private fun TargetReachedObserver(
    store: StudyStore,
    context: Context,
    enabled: Boolean,
    dailyTargetMinutes: Int,
) {
    if (!enabled) return
    val sessions by store.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
    var targetNotifiedDate by rememberSaveable { mutableStateOf("") }
    var targetTrackerReady by remember { mutableStateOf(false) }

    LaunchedEffect(sessions, dailyTargetMinutes) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val todayKey = today.toString()
        val todayMillis = sessions
            .filter { s -> Instant.ofEpochMilli(s.finishedAt).atZone(zone).toLocalDate() == today }
            .sumOf { s -> (s.finishedAt - s.startedAt).coerceAtLeast(0L) }
        val targetMillis = dailyTargetMinutes.coerceAtLeast(1) * 60_000L
        if (!targetTrackerReady) {
            if (todayMillis >= targetMillis) {
                targetNotifiedDate = todayKey
            }
            targetTrackerReady = true
            return@LaunchedEffect
        }
        if (todayMillis >= targetMillis && targetNotifiedDate != todayKey) {
            targetNotifiedDate = todayKey
            StudyReminderReceiver.postTargetReachedNotification(context, dailyTargetMinutes)
        }
    }
}

@Composable
private fun CenteredContent(
    maxWidth: Dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(modifier = modifier, contentAlignment = Alignment.TopCenter) {
        Box(
            modifier = Modifier.widthIn(max = maxWidth).fillMaxWidth().fillMaxHeight(),
        ) {
            content()
        }
    }
}

@Composable
private inline fun <reified VM : ViewModel> rememberVm(
    key: String,
    crossinline create: () -> VM,
): VM {
    val factory = remember(key) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = create() as T
        }
    }
    return viewModel(key = key, factory = factory)
}

private fun NavDestination.toAppRouteKey(): AppRouteKey = when {
    hasRoute<TodayRoute>() -> AppRouteKey.TODAY
    hasRoute<KanjiListRoute>() -> AppRouteKey.KANJI_LIST
    hasRoute<KanjiDetailRoute>() -> AppRouteKey.KANJI_DETAIL
    hasRoute<WordListRoute>() -> AppRouteKey.WORD_LIST
    hasRoute<WordDetailRoute>() -> AppRouteKey.WORD_DETAIL
    hasRoute<WordSetsRoute>() -> AppRouteKey.WORD_SETS
    hasRoute<WordQuizRoute>() -> AppRouteKey.WORD_QUIZ
    hasRoute<StudySequencesRoute>() -> AppRouteKey.STUDY_SEQUENCES
    hasRoute<StudyLevelsRoute>() -> AppRouteKey.STUDY_LEVELS
    hasRoute<StudySetsRoute>() -> AppRouteKey.STUDY_SETS
    hasRoute<StudySessionRoute>() -> AppRouteKey.STUDY_SESSION
    hasRoute<CollectionsRoute>() -> AppRouteKey.COLLECTIONS
    hasRoute<CollectionDetailRoute>() -> AppRouteKey.COLLECTION_DETAIL
    hasRoute<KanaLibraryRoute>() -> AppRouteKey.KANA_LIBRARY
    hasRoute<KanaPracticeRoute>() -> AppRouteKey.KANA_PRACTICE
    hasRoute<RadicalsLibraryRoute>() -> AppRouteKey.RADICALS_LIBRARY
    hasRoute<RadicalPracticeRoute>() -> AppRouteKey.RADICAL_PRACTICE
    hasRoute<OutlierLibraryRoute>() -> AppRouteKey.OUTLIER_LIBRARY
    hasRoute<TextAnalyzerRoute>() -> AppRouteKey.TEXT_ANALYZER
    hasRoute<SentenceReaderRoute>() -> AppRouteKey.SENTENCE_READER
    hasRoute<KanjiWallRoute>() -> AppRouteKey.KANJI_WALL
    hasRoute<KanjiBlitzRoute>() -> AppRouteKey.KANJI_BLITZ
    hasRoute<RecallRoute>() -> AppRouteKey.RECALL
    hasRoute<RadicalForgeRoute>() -> AppRouteKey.RADICAL_FORGE
    hasRoute<TwinDuelRoute>() -> AppRouteKey.TWIN_DUEL
    hasRoute<AudioCommuteRoute>() -> AppRouteKey.AUDIO_COMMUTE
    hasRoute<ProgressRoute>() -> AppRouteKey.PROGRESS
    hasRoute<SettingsRoute>() -> AppRouteKey.SETTINGS
    else -> AppRouteKey.TODAY
}
