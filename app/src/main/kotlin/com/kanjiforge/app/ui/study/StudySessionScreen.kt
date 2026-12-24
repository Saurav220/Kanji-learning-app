package com.kanjiforge.app.ui.study

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material3.AlertDialog
import com.kanjiforge.app.R
import com.kanjiforge.app.ui.components.FuriganaText
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kanjiforge.app.domain.CardDirection
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.RomajiConverter
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.StrokeMatchFeedback
import com.kanjiforge.app.domain.StrokeMatcher
import com.kanjiforge.app.domain.StrokePoint
import com.kanjiforge.app.domain.SvgPathSampler
import com.kanjiforge.app.domain.TanukiVoiceEngine
import com.kanjiforge.app.domain.displayLabel
import com.kanjiforge.app.ui.components.ComboFlameBadge
import com.kanjiforge.app.ui.components.FloatingXpBadge
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.ForgeSoundCue
import com.kanjiforge.app.ui.components.HankoSealStamp
import com.kanjiforge.app.ui.components.JapaneseSpeechButton
import com.kanjiforge.app.ui.components.KanjiDrawingPad
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LivingTanukiAvatar
import com.kanjiforge.app.ui.components.LocalCharacterFontFamily
import com.kanjiforge.app.ui.components.LocalDrawingPadMaxDp
import com.kanjiforge.app.ui.components.LocalLargeExampleText
import com.kanjiforge.app.ui.components.LocalLeftHanded
import com.kanjiforge.app.ui.components.LocalShowNotesInLists
import com.kanjiforge.app.ui.components.LocalSoundPlayer
import com.kanjiforge.app.ui.components.LocalSpeechSpeaker
import com.kanjiforge.app.ui.components.MemoryHookCard
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.MetricTile
import com.kanjiforge.app.ui.components.RatingButtons
import com.kanjiforge.app.ui.components.ReadingChipRow
import com.kanjiforge.app.ui.components.RecessedKanjiFrame
import com.kanjiforge.app.ui.components.SessionVictoryCeremony
import com.kanjiforge.app.ui.components.SpeechBubbleTail
import com.kanjiforge.app.ui.components.StrokeOrderControls
import com.kanjiforge.app.ui.components.StrokePathCanvas
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.components.rememberReduceMotion
import com.kanjiforge.app.ui.components.rememberStrokePlaybackController
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlin.math.roundToInt
import com.kanjiforge.app.ui.icons.KanjiIcons

@Composable
fun StudySessionScreen(
    viewModel: StudySessionViewModel,
    registerExitHandler: ((() -> Unit)?) -> Unit,
    onExit: () -> Unit,
    onLaunchBlitz: () -> Unit = {},
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val exitCompleted by viewModel.exitCompleted.collectAsStateWithLifecycle()
    val exitAction = remember(viewModel) { { viewModel.requestExit() } }

    LaunchedEffect(exitCompleted) {
        if (exitCompleted) {
            viewModel.onExitHandled()
            onExit()
        }
    }

    BackHandler(onBack = exitAction)
    DisposableEffect(registerExitHandler, exitAction) {
        registerExitHandler(exitAction)
        onDispose { registerExitHandler(null) }
    }

    when (val current = state) {
        StudySessionUiState.Loading -> {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Building your session…", style = MaterialTheme.typography.titleMedium)
            }
        }
        is StudySessionUiState.Error -> {
            SessionOutcomeShell(
                icon = KanjiIcons.Outlined.ErrorOutline,
                accent = MaterialTheme.colorScheme.error,
                title = "Could not start session",
                message = current.message,
                actions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onExit,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) { Text("Back") }
                        Button(
                            onClick = viewModel::retry,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                        ) { Text("Retry") }
                    }
                },
            )
        }
        is StudySessionUiState.Empty -> {
            SessionOutcomeShell(
                icon = KanjiIcons.Outlined.School,
                accent = MaterialTheme.colorScheme.secondary,
                title = current.title,
                message = current.message,
                actions = {
                    Button(
                        onClick = onExit,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) { Text(current.backLabel) }
                },
            )
        }
        is StudySessionUiState.Complete -> {
            SessionVictoryCeremony(
                title = current.title,
                subtitle = current.message,
                answeredCount = current.answeredCount,
                correctCount = current.correctCount,
                maxCombo = current.maxCombo,
                xpEarned = current.xpEarned,
                rank = current.currentRank,
                totalXp = current.totalXp,
                promotions = current.promotions,
                missedKanji = current.missedKanji,
                newlyCompletedQuests = current.newlyCompletedQuests,
                newlyUnlockedBadges = current.newlyUnlockedBadges,
                primaryActionLabel = if (current.missedKanji.isNotEmpty()) {
                    "DRILL ${current.missedKanji.size} MISSED KANJI"
                } else {
                    null
                },
                onPrimaryAction = if (current.missedKanji.isNotEmpty()) {
                    viewModel::restartMissedOnly
                } else {
                    null
                },
                secondaryActionLabel = "PLAY 60s KANJI BLITZ",
                onSecondaryAction = onLaunchBlitz,
                doneLabel = current.backLabel,
                onDone = onExit,
            )
        }
        is StudySessionUiState.Active -> {
            ActiveSessionContent(
                state = current,
                onReveal = viewModel::reveal,
                onRate = viewModel::rate,
                onSkip = viewModel::skipCurrentCard,
                onUndo = viewModel::undoLastRating,
                onToggleGuidedStrokeCheck = viewModel::toggleGuidedStrokeCheck,
                onSelectQuizOption = viewModel::selectQuizOption,
                onSubmitTypedAnswer = viewModel::submitTypedAnswer,
                onAdvanceQuiz = viewModel::advanceAfterQuiz,
                onBuryCard = viewModel::buryCurrentCard,
                onSuspendCard = viewModel::suspendCurrentCard,
                onSaveInlineNote = viewModel::saveInlineNote,
            )
        }
    }
}

@Composable
private fun SessionOutcomeShell(
    icon: ImageVector,
    accent: Color,
    title: String,
    message: String,
    extraContent: @Composable () -> Unit = {},
    actions: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        ForgeCard(modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(26.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
                }
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                Text(
                    message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                extraContent()
                actions()
            }
        }
    }
}

@Composable
private fun ActiveSessionContent(
    state: StudySessionUiState.Active,
    onReveal: () -> Unit,
    onRate: (Rating) -> Unit,
    onSkip: () -> Unit,
    onUndo: () -> Unit,
    onToggleGuidedStrokeCheck: (Boolean) -> Unit,
    onSelectQuizOption: (String?) -> Unit,
    onSubmitTypedAnswer: (String) -> Unit,
    onAdvanceQuiz: () -> Unit,
    onBuryCard: () -> Unit,
    onSuspendCard: () -> Unit,
    onSaveInlineNote: (String) -> Unit = {},
) {
    val card = state.card
    val speech = LocalSpeechSpeaker.current
    val speechReady by speech.isReady.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    val reduceMotion = rememberReduceMotion()
    val themeColors = KanjiForgeTheme.colors
    var writingSuggestedRating by remember(state.index, card.summary.code) { mutableStateOf<Rating?>(null) }
    var cardMenuOpen by remember { mutableStateOf(false) }
    var showSrsOptions by remember { mutableStateOf(false) }
    var showRomajiTiles by rememberSaveable(state.showRomaji) { mutableStateOf(state.showRomaji) }
    val modeLabel = when (state.mode) {
        SessionMode.CARDS -> "Flashcards"
        SessionMode.QUIZ -> state.quizFocus?.let { "Quiz · ${it.displayLabel()}" } ?: "Multiple choice"
        SessionMode.WRITING -> "Writing practice"
    }

    val isListeningQuiz = state.mode == SessionMode.QUIZ && card.quiz?.isListening == true
    val quizAnswered = state.mode == SessionMode.QUIZ && card.quiz?.selectedAnswer != null
    val shouldSpeakOnReveal = (state.mode == SessionMode.CARDS && (card.isNewCard || card.revealed)) || quizAnswered
    LaunchedEffect(state.index, card.summary.code, isListeningQuiz, speechReady) {
        if (isListeningQuiz && speechReady && card.spokenReading.isNotBlank()) {
            speech.speak(card.spokenReading)
        }
    }
    LaunchedEffect(state.index, card.summary.code, shouldSpeakOnReveal, state.autoPlayAudio, speechReady) {
        if (shouldSpeakOnReveal && state.autoPlayAudio && speechReady && card.spokenReading.isNotBlank()) {
            speech.speak(card.spokenReading)
        }
    }

    if (state.mode == SessionMode.CARDS) {
        SrsGuidedStudyContent(
            state = state,
            card = card,
            showRomaji = showRomajiTiles,
            onToggleRomaji = { showRomajiTiles = !showRomajiTiles },
            showOptionsDialog = showSrsOptions,
            onOpenOptionsDialog = { showSrsOptions = true },
            onDismissOptionsDialog = { showSrsOptions = false },
            onReveal = onReveal,
            onRate = onRate,
            onSkip = onSkip,
            onUndo = onUndo,
            onBuryCard = onBuryCard,
            onSuspendCard = onSuspendCard,
            onSaveInlineNote = onSaveInlineNote,
        )
        return
    }

    if (state.mode == SessionMode.QUIZ) {
        MultipleChoiceQuizContent(
            state = state,
            card = card,
            onSelectQuizOption = onSelectQuizOption,
            onSubmitTypedAnswer = onSubmitTypedAnswer,
            onAdvanceQuiz = onAdvanceQuiz,
            onBuryCard = onBuryCard,
            onSuspendCard = onSuspendCard,
            onSaveInlineNote = onSaveInlineNote,
        )
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val headerText = state.headerSubtitle?.let { "$modeLabel · $it" } ?: modeLabel
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = headerText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (state.cramMode) {
                        MetaPill(
                            text = "CRAM",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            cardMenuOpen = true
                        },
                        enabled = !state.isSubmitting,
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            Icons.Outlined.MoreVert,
                            contentDescription = "Card actions",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    DropdownMenu(expanded = cardMenuOpen, onDismissRequest = { cardMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Bury until tomorrow") },
                            onClick = {
                                cardMenuOpen = false
                                onBuryCard()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Suspend card") },
                            onClick = {
                                cardMenuOpen = false
                                onSuspendCard()
                            },
                        )
                    }
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${state.index + 1} / ${state.total}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            ForgeProgressBar(
                progress = ((state.index + 1f) / state.total.coerceAtLeast(1)).coerceIn(0f, 1f),
                height = 3.dp,
            )
        }

        AnimatedContent(
            targetState = state.index to card.summary.code,
            transitionSpec = {
                if (reduceMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 16 }) togetherWith fadeOut(tween(130))
                }
            },
            modifier = Modifier.weight(1f).widthIn(max = 680.dp).fillMaxWidth(),
            label = "study-session-card",
        ) { targetPair ->
            val snapshotHolder = remember { mutableStateOf(state) }
            if (targetPair == (state.index to card.summary.code)) {
                snapshotHolder.value = state
            }
            val shown = snapshotHolder.value
            val shownCard = shown.card

            when (shown.mode) {
                SessionMode.CARDS, SessionMode.QUIZ -> Box(Modifier.fillMaxSize())
                SessionMode.WRITING -> WritingBody(
                    cardIndex = shown.index,
                    card = shownCard,
                    guidedCheckEnabled = shown.guidedStrokeCheck,
                    onToggleGuidedCheck = onToggleGuidedStrokeCheck,
                    onSuggestedRatingChange = { writingSuggestedRating = it },
                )
            }
        }

        Surface(
            color = themeColors.dockContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                HorizontalDivider(thickness = 0.75.dp, color = themeColors.dockBorder)
                Column(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (state.mode) {
                        SessionMode.CARDS, SessionMode.QUIZ -> Unit
                        SessionMode.WRITING -> {
                            val activeSound = LocalSoundPlayer.current
                            RatingButtons(
                                enabled = !state.isSubmitting,
                                showHeader = false,
                                previews = card.ratingPreviews,
                                suggestedRating = writingSuggestedRating,
                                onRate = { rating ->
                                    activeSound.play(
                                        if (rating == Rating.AGAIN) ForgeSoundCue.WRONG else ForgeSoundCue.CORRECT,
                                        combo = if (rating == Rating.AGAIN) 0 else state.currentCombo + 1,
                                    )
                                    onRate(rating)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SrsGuidedStudyContent(
    state: StudySessionUiState.Active,
    card: StudyCardState,
    showRomaji: Boolean,
    onToggleRomaji: () -> Unit,
    showOptionsDialog: Boolean,
    onOpenOptionsDialog: () -> Unit,
    onDismissOptionsDialog: () -> Unit,
    onReveal: () -> Unit,
    onRate: (Rating) -> Unit,
    onSkip: () -> Unit,
    onUndo: () -> Unit,
    onBuryCard: () -> Unit,
    onSuspendCard: () -> Unit,
    onSaveInlineNote: (String) -> Unit = {},
) {
    val haptics = rememberKanjiHaptics()
    val sound = LocalSoundPlayer.current
    val colors = KanjiForgeTheme.colors
    val speech = LocalSpeechSpeaker.current
    val scope = rememberCoroutineScope()
    val showStudyDetails = card.isNewCard || card.revealed
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 5 })
    var editingNote by remember(state.index, card.summary.code) { mutableStateOf(false) }
    var noteDraft by remember(state.index, card.summary.code, card.userNote) { mutableStateOf(card.userNote) }

    LaunchedEffect(state.index, card.summary.code) {
        if (pagerState.currentPage != 0) {
            pagerState.scrollToPage(0)
        }
    }

    val (tanukiMood, promptText) = remember(card.isNewCard, card.revealed, state.currentCombo, state.lastPromotion) {
        TanukiVoiceEngine.sessionLine(
            isNewCard = card.isNewCard,
            revealed = card.revealed,
            combo = state.currentCombo,
            promotion = state.lastPromotion,
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ForgeProgressBar(
            progress = ((state.index + 1f) / state.total.coerceAtLeast(1)).coerceIn(0f, 1f),
            height = 2.dp,
            modifier = Modifier.fillMaxWidth(),
        )

        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LivingTanukiAvatar(
                    mood = tanukiMood,
                    size = 72.dp,
                )
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val bubbleBg = MaterialTheme.colorScheme.surfaceContainerHigh
                    SpeechBubbleTail(color = bubbleBg)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = bubbleBg,
                        border = BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = promptText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                ComboFlameBadge(combo = state.currentCombo)
                FloatingXpBadge(
                    eventId = state.xpEventSeq,
                    xpDelta = state.lastXpDelta,
                    extraLabel = state.lastPromotion?.let { "${it.character} → ${it.toStage.label}" },
                )
                if (state.cramMode) {
                    MetaPill(
                        text = "CRAM",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (card.currentStage != com.kanjiforge.app.domain.KanjiMemoryStage.UNSEEN) {
                    MetaPill(
                        text = "${card.currentStage.sealKanji} ${card.currentStage.label}",
                        containerColor = colors.successContainer.copy(alpha = 0.7f),
                        contentColor = colors.onSuccessContainer,
                    )
                }
                Text(
                    text = "#${card.summary.sequence ?: (state.index + 1)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                card.summary.jlpt?.let { jlpt ->
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Text(
                            text = "N$jlpt",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 680.dp)
                .fillMaxWidth(),
        ) {
            if (!showStudyDetails) {
                val swipeX = remember(state.index, card.summary.code) { Animatable(0f) }
                val swipeThresholdPx = 240f
                val showGoodHint = swipeX.value > 70f
                val showAgainHint = swipeX.value < -70f

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(state.index, card.summary.code, state.isSubmitting) {
                            if (state.isSubmitting) return@pointerInput
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        when {
                                            swipeX.value >= swipeThresholdPx -> {
                                                sound.play(ForgeSoundCue.CORRECT, combo = state.currentCombo + 1)
                                                haptics(KanjiHaptic.CONFIRM)
                                                onRate(Rating.GOOD)
                                            }
                                            swipeX.value <= -swipeThresholdPx -> {
                                                sound.play(ForgeSoundCue.WRONG)
                                                haptics(KanjiHaptic.REJECT)
                                                onRate(Rating.AGAIN)
                                            }
                                        }
                                        swipeX.animateTo(0f, tween(180))
                                    }
                                },
                                onDragCancel = {
                                    scope.launch { swipeX.animateTo(0f, tween(180)) }
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    scope.launch {
                                        swipeX.snapTo((swipeX.value + dragAmount).coerceIn(-340f, 340f))
                                    }
                                },
                            )
                        },
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .offset { IntOffset(swipeX.value.roundToInt(), 0) }
                            .rotate((swipeX.value / 48f).coerceIn(-8f, 8f))
                            .clickable {
                                sound.play(ForgeSoundCue.CARD_FLIP)
                                haptics(KanjiHaptic.TAP)
                                onReveal()
                            }
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        ThreeStyleKanjiShowcase(
                            cardKey = state.index to card.summary.code,
                            character = card.summary.character,
                            strokePaths = card.detail.strokePaths,
                            interactiveStrokes = false,
                        )
                        Spacer(Modifier.height(24.dp))
                        Text(
                            text = when {
                                showGoodHint -> "Release → GOOD"
                                showAgainHint -> "Release → AGAIN"
                                else -> "Tap to reveal · Swipe ← Again / Good →"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (showGoodHint || showAgainHint) FontWeight.Bold else FontWeight.Normal,
                            color = when {
                                showGoodHint -> colors.ratingGood
                                showAgainHint -> colors.ratingAgain
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                ) { page ->
                    when (page) {
                        0 -> SrsOverviewPage(
                            cardKey = state.index to card.summary.code,
                            card = card,
                            showRomaji = showRomaji,
                            simplifyReadings = state.simplifyReadings,
                            simplifyMeanings = state.simplifyMeanings,
                            onEditNote = {
                                noteDraft = card.userNote
                                editingNote = true
                            },
                        )
                        1 -> SrsStrokeOrderPage(card = card)
                        2 -> SrsVocabularyPage(card = card)
                        3 -> SrsSentencesPage(card = card)
                        else -> SrsComponentsPage(card = card)
                    }
                }
            }
        }

        if (editingNote) {
            AlertDialog(
                onDismissRequest = { editingNote = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = {
                    Text(
                        "Memory note for ${card.summary.character}",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                text = {
                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it },
                        placeholder = { Text("Write a vivid image or story...") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                dismissButton = {
                    TextButton(onClick = { editingNote = false }) { Text("Cancel") }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            editingNote = false
                            onSaveInlineNote(noteDraft)
                        },
                        shape = RoundedCornerShape(10.dp),
                    ) { Text("Save") }
                },
            )
        }

        if (showStudyDetails) {
            Row(
                modifier = Modifier.padding(bottom = 12.dp, top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(5) { idx ->
                    val selected = pagerState.currentPage == idx
                    Box(
                        modifier = Modifier
                            .size(if (selected) 8.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (selected) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                                },
                            )
                            .clickable {
                                haptics(KanjiHaptic.TICK)
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            },
                    )
                }
            }
        }

        Surface(
            color = Color.Transparent,
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when {
                    card.isNewCard -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SrsGearButton(onClick = onOpenOptionsDialog)
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(enabled = !state.isSubmitting, role = Role.Button) {
                                        haptics(KanjiHaptic.TAP)
                                        onSkip()
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                border = BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.7f)),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                    Text(
                                        text = "SKIP",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    haptics(KanjiHaptic.CONFIRM)
                                    onRate(Rating.GOOD)
                                },
                                enabled = !state.isSubmitting,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = "NEXT",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    !card.revealed -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            SrsGearButton(onClick = onOpenOptionsDialog)
                            Button(
                                onClick = {
                                    sound.play(ForgeSoundCue.CARD_FLIP)
                                    haptics(KanjiHaptic.TAP)
                                    onReveal()
                                },
                                enabled = !state.isSubmitting,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                            ) {
                                Text(
                                    text = "REVEAL ANSWER",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                    else -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Rate your recall",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = {
                                    haptics(KanjiHaptic.TICK)
                                    onOpenOptionsDialog()
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            ) {
                                Icon(Icons.Outlined.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Options", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                        RatingButtons(
                            enabled = !state.isSubmitting,
                            showHeader = false,
                            previews = card.ratingPreviews,
                            onRate = { rating ->
                                sound.play(
                                    if (rating == Rating.AGAIN) ForgeSoundCue.WRONG else ForgeSoundCue.CORRECT,
                                    combo = if (rating == Rating.AGAIN) 0 else state.currentCombo + 1,
                                )
                                onRate(rating)
                            },
                        )
                    }
                }
            }
        }
    }

    if (showOptionsDialog) {
        SrsCardOptionsDialog(
            showRomaji = showRomaji,
            canUndo = state.canUndo,
            canSpeak = card.spokenReading.isNotBlank(),
            onToggleRomaji = onToggleRomaji,
            onSpeak = { speech.speak(card.spokenReading) },
            onUndo = {
                onDismissOptionsDialog()
                onUndo()
            },
            onBury = {
                onDismissOptionsDialog()
                onBuryCard()
            },
            onSuspend = {
                onDismissOptionsDialog()
                onSuspendCard()
            },
            onDismiss = onDismissOptionsDialog,
        )
    }
}

@Composable
private fun SrsGearButton(onClick: () -> Unit) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    Surface(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .semantics { contentDescription = "Card study options" }
            .clickable(role = Role.Button) {
                haptics(KanjiHaptic.TAP)
                onClick()
            },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.7f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun ThreeStyleKanjiShowcase(
    cardKey: Any,
    character: String,
    strokePaths: List<String>,
    interactiveStrokes: Boolean,
) {
    val haptics = rememberKanjiHaptics()
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = character,
            fontFamily = FontFamily.SansSerif,
            fontSize = 64.sp,
            lineHeight = 72.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
        )
        if (strokePaths.isNotEmpty()) {
            val playback = rememberStrokePlaybackController(
                resetKey = cardKey,
                totalStrokes = strokePaths.size,
                initialShowGuide = false,
            )
            val isAnimatingOrStepping = playback.state.isPlaying || playback.state.visibleCount > 0
            val activeStrokes = if (isAnimatingOrStepping) playback.state.visibleCount else strokePaths.size
            StrokePathCanvas(
                paths = strokePaths,
                modifier = Modifier
                    .size(96.dp)
                    .then(
                        if (interactiveStrokes) {
                            Modifier.clickable {
                                haptics(KanjiHaptic.TICK)
                                playback.togglePlay()
                            }
                        } else {
                            Modifier
                        },
                    ),
                showGuide = false,
                activeCount = activeStrokes,
                drawBackground = false,
                animateActiveStroke = isAnimatingOrStepping,
                showStrokeNumbers = false,
            )
        } else {
            Text(
                text = character,
                fontFamily = FontFamily.Serif,
                fontSize = 74.sp,
                lineHeight = 82.sp,
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Text(
            text = character,
            fontFamily = FontFamily.Serif,
            fontSize = 64.sp,
            lineHeight = 72.sp,
            fontWeight = FontWeight.Normal,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}

@Composable
private fun SrsReadingTileRow(
    card: StudyCardState,
    showRomaji: Boolean,
    simplifyReadings: Boolean = false,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    val speech = LocalSpeechSpeaker.current
    val maxPerGroup = if (simplifyReadings) 2 else 4
    val readings = remember(card.summary.code, card.detail.on, card.detail.kun, simplifyReadings) {
        card.detail.on.filter(String::isNotBlank).take(maxPerGroup).map { it to true } +
            card.detail.kun.filter(String::isNotBlank).take(maxPerGroup).map { it to false }
    }
    if (readings.isEmpty()) return

    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        readings.forEach { (reading, isOn) ->
            val containerColor = if (isOn) colors.readingOnContainer else colors.readingKunContainer
            val contentColor = if (isOn) colors.onReadingOn else colors.onReadingKun
            val romaji = remember(reading) { RomajiConverter.kanaToRomaji(reading) }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = containerColor,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable {
                        haptics(KanjiHaptic.TAP)
                        speech.speak(reading)
                    },
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    if (showRomaji && romaji.isNotBlank()) {
                        Text(
                            text = romaji,
                            fontSize = 15.sp,
                            lineHeight = 18.sp,
                            color = contentColor,
                        )
                    }
                    Text(
                        text = reading,
                        fontSize = 15.sp,
                        lineHeight = 18.sp,
                        color = contentColor,
                    )
                }
            }
        }
    }
}

@Composable
private fun SrsOverviewPage(
    cardKey: Any,
    card: StudyCardState,
    showRomaji: Boolean,
    simplifyReadings: Boolean = false,
    simplifyMeanings: Boolean = false,
    onEditNote: (() -> Unit)? = null,
) {
    val rawMeaning = card.summary.meaning.ifBlank { card.detail.translation.ifBlank { "Meaning unavailable" } }
    val meaningText = if (simplifyMeanings) {
        rawMeaning.split(';', ',').firstOrNull()?.trim().orEmpty().ifBlank { rawMeaning }
    } else {
        rawMeaning
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        ThreeStyleKanjiShowcase(
            cardKey = cardKey,
            character = card.summary.character,
            strokePaths = card.detail.strokePaths,
            interactiveStrokes = true,
        )

        Spacer(Modifier.height(22.dp))
        SrsReadingTileRow(
            card = card,
            showRomaji = showRomaji,
            simplifyReadings = simplifyReadings,
        )

        Spacer(Modifier.height(14.dp))
        Text(
            text = meaningText,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )

        card.memoryHook?.let { hook ->
            Spacer(Modifier.height(18.dp))
            MemoryHookCard(
                hook = hook,
                onEditNote = onEditNote,
            )
        }
    }
}

@Composable
private fun SrsStrokeOrderPage(card: StudyCardState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (card.detail.strokePaths.isEmpty()) {
            Text(
                text = "Stroke order data is not available for this kanji.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        } else {
            val playback = rememberStrokePlaybackController(
                resetKey = "srs-stroke-${card.summary.code}",
                totalStrokes = card.detail.strokePaths.size,
                initialShowGuide = true,
            )
            Text(
                text = "STROKE ORDER · ${card.detail.strokePaths.size} STROKES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(14.dp))
            StrokePathCanvas(
                paths = card.detail.strokePaths,
                modifier = Modifier.size(184.dp),
                showGuide = playback.state.showGuide,
                activeCount = playback.state.visibleCount,
                drawBackground = true,
                showStrokeNumbers = true,
            )
            Spacer(Modifier.height(16.dp))
            StrokeOrderControls(
                state = playback.state,
                onTogglePlay = playback::togglePlay,
                onStepNext = playback::stepNext,
                showGuideToggle = true,
                onToggleGuide = playback::toggleGuide,
            )
        }
    }
}

@Composable
private fun SrsVocabularyPage(card: StudyCardState) {
    val largeExamples = LocalLargeExampleText.current
    val charFont = LocalCharacterFontFamily.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "EXAMPLE WORDS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (card.detail.words.isEmpty()) {
            Text(
                text = "No example words recorded for this kanji.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            card.detail.words.take(6).forEach { word ->
                val form = word.forms.firstOrNull().orEmpty().ifBlank { word.readings.firstOrNull().orEmpty() }
                val reading = word.readings.firstOrNull().orEmpty()
                val gloss = word.glosses.take(3).joinToString("; ").ifBlank { word.translation }
                ForgeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Bottom,
                            ) {
                                Text(
                                    text = form,
                                    style = if (largeExamples) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                                    fontFamily = charFont,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (reading.isNotBlank() && reading != form) {
                                    Text(
                                        text = reading,
                                        style = if (largeExamples) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            if (gloss.isNotBlank()) {
                                Text(
                                    text = gloss,
                                    style = if (largeExamples) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        JapaneseSpeechButton(reading.ifBlank { form })
                    }
                }
            }
        }
    }
}

@Composable
private fun SrsSentencesPage(card: StudyCardState) {
    val largeExamples = LocalLargeExampleText.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "EXAMPLE SENTENCES",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (card.detail.sentences.isEmpty()) {
            Text(
                text = "No example sentences available for this kanji.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            card.detail.sentences.take(4).forEach { sentence ->
                ForgeCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FuriganaText(
                                rawText = sentence.text,
                                style = if (largeExamples) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge,
                                showReadings = true,
                            )
                            if (sentence.translation.isNotBlank()) {
                                Text(
                                    text = sentence.translation,
                                    style = if (largeExamples) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        JapaneseSpeechButton(sentence.plainText)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SrsComponentsPage(card: StudyCardState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "COMPONENTS & DETAILS",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val meta = listOfNotNull(
            card.summary.jlpt?.let { "JLPT N$it" },
            card.summary.grade?.let { "Grade $it" },
            card.summary.strokeCount?.let { "$it strokes" },
        )
        if (meta.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                meta.forEach { MetaPill(text = it) }
            }
        }
        if (card.detail.decomposition.isNotBlank()) {
            ForgeCard {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Decomposition", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(card.detail.decomposition, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
        if (card.detail.radicals.isNotEmpty()) {
            ForgeCard {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Radicals", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        card.detail.radicals.forEach { rad ->
                            MetaPill(text = "${rad.character} · ${rad.meaning}")
                        }
                    }
                }
            }
        }
        if (LocalShowNotesInLists.current && card.userNote.isNotBlank()) {
            ForgeCard {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Personal note", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(card.userNote, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        if (card.detail.notes.isNotBlank()) {
            ForgeCard {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Reference note", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    Text(card.detail.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun SrsCardOptionsDialog(
    showRomaji: Boolean,
    canUndo: Boolean,
    canSpeak: Boolean,
    onToggleRomaji: () -> Unit,
    onSpeak: () -> Unit,
    onUndo: () -> Unit,
    onBury: () -> Unit,
    onSuspend: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Study options",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onToggleRomaji() }.padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Show romaji on reading tiles",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    androidx.compose.material3.Switch(
                        checked = showRomaji,
                        onCheckedChange = { onToggleRomaji() },
                    )
                }
                if (canSpeak) {
                    OutlinedButton(
                        onClick = onSpeak,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Speak pronunciation")
                    }
                }
                if (canUndo) {
                    OutlinedButton(
                        onClick = onUndo,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Undo last rating")
                    }
                }
                OutlinedButton(
                    onClick = onBury,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Bury until tomorrow")
                }
                OutlinedButton(
                    onClick = onSuspend,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Suspend card")
                }
            }
        },
        confirmButton = {},
    )
}

@Composable
private fun MultipleChoiceQuizContent(
    state: StudySessionUiState.Active,
    card: StudyCardState,
    onSelectQuizOption: (String?) -> Unit,
    onSubmitTypedAnswer: (String) -> Unit,
    onAdvanceQuiz: () -> Unit,
    onBuryCard: () -> Unit,
    onSuspendCard: () -> Unit,
    onSaveInlineNote: (String) -> Unit = {},
) {
    val quiz = card.quiz ?: return
    val themeColors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    val sound = LocalSoundPlayer.current
    val speech = LocalSpeechSpeaker.current
    val speechReady by speech.isReady.collectAsStateWithLifecycle()
    val charFont = LocalCharacterFontFamily.current
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var remainingQuestionSeconds by remember(state.index, card.summary.code, state.quizTimerSeconds) {
        mutableIntStateOf(state.quizTimerSeconds)
    }
    var isPaused by remember { mutableStateOf(false) }
    var typedInput by remember(state.index, card.summary.code) { mutableStateOf("") }
    val answered = quiz.selectedAnswer != null

    LaunchedEffect(isPaused) {
        while (!isPaused) {
            delay(1_000L)
            elapsedSeconds += 1
        }
    }

    LaunchedEffect(state.index, card.summary.code, state.quizTimerSeconds, answered, isPaused) {
        if (state.quizTimerSeconds > 0 && !answered && !quiz.isTyped && !isPaused) {
            while (remainingQuestionSeconds > 0) {
                delay(1_000L)
                remainingQuestionSeconds -= 1
            }
            if (!state.isSubmitting) {
                onSelectQuizOption(null)
            }
        }
    }

    LaunchedEffect(state.index, card.summary.code, quiz.selectedAnswer, isPaused, state.autoAdvanceQuiz) {
        if (quiz.selectedAnswer != null && quiz.wasCorrect && !isPaused && state.autoAdvanceQuiz) {
            delay(650L)
            onAdvanceQuiz()
        }
    }

    val timerText = "${elapsedSeconds / 60}:${(elapsedSeconds % 60).toString().padStart(2, '0')}"

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Top quiz HUD bar
        Surface(
            color = themeColors.topBarContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Row(
                    modifier = Modifier
                        .widthIn(max = 680.dp)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(themeColors.ratingGood),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = "Correct answers",
                            tint = Color(0xFF141312),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.correctCount.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = themeColors.topBarContent,
                    )
                    Spacer(Modifier.width(14.dp))
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(themeColors.ratingAgain),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Outlined.Close,
                            contentDescription = "Incorrect answers",
                            tint = Color(0xFF141312),
                            modifier = Modifier.size(14.dp),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = state.wrongCount.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = themeColors.topBarContent,
                    )
                    Spacer(Modifier.width(16.dp))
                    val timerUrgent = state.quizTimerSeconds > 0 && !answered && remainingQuestionSeconds in 1..3
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (timerUrgent) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                    ) {
                        Text(
                            text = if (state.quizTimerSeconds > 0) "$timerText · ${remainingQuestionSeconds}s" else timerText,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (timerUrgent) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    ComboFlameBadge(combo = state.currentCombo)
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            isPaused = !isPaused
                        },
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Outlined.PlayArrow else KanjiIcons.Outlined.Pause,
                            contentDescription = if (isPaused) "Resume quiz" else "Pause quiz",
                            tint = themeColors.topBarContent,
                        )
                    }
                }
                HorizontalDivider(thickness = 0.75.dp, color = themeColors.dockBorder.copy(alpha = 0.6f))
            }
        }

        // Question counter row
        Row(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${state.index + 1}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = " / ${state.total}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.cramMode) {
                Spacer(Modifier.width(10.dp))
                MetaPill(
                    text = "CRAM",
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                )
            }
            Spacer(Modifier.width(8.dp))
            FloatingXpBadge(
                eventId = state.xpEventSeq,
                xpDelta = state.lastXpDelta,
                extraLabel = state.lastPromotion?.let { "${it.character} → ${it.toStage.label}" },
            )
            Spacer(Modifier.weight(1f))
            if (!answered && !quiz.isTyped) {
                TextButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onSelectQuizOption(null)
                    },
                    enabled = !state.isSubmitting,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = "I don't know",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Centerpiece Kanji + Reading tiles
        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (quiz.isListening && !answered) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            speech.speak(card.spokenReading)
                        },
                        enabled = speechReady && card.spokenReading.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 52.dp),
                    ) {
                        Icon(KanjiIcons.AutoMirrored.Outlined.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (speechReady) "Play audio" else "TTS unavailable")
                    }
                    OutlinedButton(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            speech.speakSlow(card.spokenReading)
                        },
                        enabled = speechReady && card.spokenReading.isNotBlank(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.heightIn(min = 52.dp),
                    ) {
                        Text("0.7× Slow")
                    }
                }
            } else if (quiz.prompt == QuizPrompt.INFO_TO_KANJI) {
                if (answered) {
                    Text(
                        text = card.summary.character,
                        fontFamily = charFont,
                        fontSize = 68.sp,
                        lineHeight = 76.sp,
                        color = themeColors.ratingGood,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Text(
                    text = card.summary.meaning.ifBlank { card.detail.translation.ifBlank { card.summary.character } },
                    fontFamily = FontFamily.Serif,
                    fontSize = 34.sp,
                    lineHeight = 42.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
            } else if (quiz.prompt == QuizPrompt.EXAMPLE_TO_KANJI) {
                Text(
                    text = quiz.maskedExampleWord.orEmpty().ifBlank { card.summary.meaning },
                    fontFamily = FontFamily.Serif,
                    fontSize = 48.sp,
                    lineHeight = 56.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                )
                quiz.exampleReading?.let { readingText ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "【$readingText】",
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                    )
                }
                quiz.exampleMeaning?.let { meaningHint ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = meaningHint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                if (card.detail.strokePaths.isNotEmpty()) {
                    StrokePathCanvas(
                        paths = card.detail.strokePaths,
                        modifier = Modifier.size(144.dp),
                        showGuide = false,
                        activeCount = card.detail.strokePaths.size,
                        drawBackground = false,
                        animateActiveStroke = false,
                        showStrokeNumbers = false,
                    )
                } else {
                    Text(
                        text = card.summary.character,
                        fontFamily = charFont,
                        fontSize = 112.sp,
                        lineHeight = 122.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            val showReadings = answered || (
                !state.hideQuizReadingHints &&
                    quiz.prompt != QuizPrompt.READING &&
                    quiz.prompt != QuizPrompt.TYPED_READING &&
                    quiz.prompt != QuizPrompt.EXAMPLE_TO_KANJI &&
                    !quiz.isListening
                )
            if (showReadings) {
                Spacer(Modifier.height(14.dp))
                SrsReadingTileRow(
                    card = card,
                    showRomaji = state.showRomaji,
                    simplifyReadings = state.simplifyReadings,
                )
            }
        }

        // Answer grid / typed recall bottom section
        Column(
            modifier = Modifier
                .widthIn(max = 680.dp)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (quiz.isTyped) {
                val kanaPreview = if (quiz.prompt == QuizPrompt.TYPED_READING && typedInput.isNotBlank()) {
                    RomajiConverter.toHiragana(typedInput)
                } else {
                    ""
                }
                ForgeCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = typedInput,
                            onValueChange = { if (!answered) typedInput = it },
                            enabled = !answered && !state.isSubmitting,
                            singleLine = true,
                            label = {
                                Text(
                                    if (quiz.prompt == QuizPrompt.TYPED_READING) "Reading (romaji or kana)"
                                    else "Meaning in English",
                                )
                            },
                            supportingText = if (kanaPreview.isNotBlank()) {
                                { Text("Preview: $kanaPreview") }
                            } else {
                                null
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    if (!answered && typedInput.isNotBlank()) {
                                        onSubmitTypedAnswer(typedInput)
                                    }
                                },
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (!answered) {
                            Button(
                                onClick = { onSubmitTypedAnswer(typedInput) },
                                enabled = typedInput.isNotBlank() && !state.isSubmitting,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                            ) {
                                Text("Check answer")
                            }
                        } else if (!quiz.wasCorrect) {
                            Text(
                                text = "Answer: ${quiz.correctAnswer}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = themeColors.ratingGood,
                            )
                        }
                    }
                }
            } else if (quiz.prompt == QuizPrompt.SENTENCE) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    quiz.options.forEach { option ->
                        QuizAnswerOptionTile(
                            option = option,
                            answered = answered,
                            isCorrectOption = option == quiz.correctAnswer,
                            isWrongSelected = quiz.selectedAnswer == option && option != quiz.correctAnswer,
                            enabled = !answered && !state.isSubmitting,
                            minHeight = 56,
                            fontSize = 15,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                val isRight = option == quiz.correctAnswer
                                sound.play(
                                    if (isRight) ForgeSoundCue.CORRECT else ForgeSoundCue.WRONG,
                                    combo = if (isRight) state.currentCombo + 1 else 0,
                                )
                                haptics(if (isRight) KanjiHaptic.CONFIRM else KanjiHaptic.REJECT)
                                onSelectQuizOption(option)
                            },
                        )
                    }
                }
            } else {
                val isKanjiChoice = quiz.prompt == QuizPrompt.INFO_TO_KANJI ||
                    quiz.prompt == QuizPrompt.EXAMPLE_TO_KANJI
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    quiz.options.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { option ->
                                QuizAnswerOptionTile(
                                    option = option,
                                    answered = answered,
                                    isCorrectOption = option == quiz.correctAnswer,
                                    isWrongSelected = quiz.selectedAnswer == option && option != quiz.correctAnswer,
                                    enabled = !answered && !state.isSubmitting,
                                    minHeight = 76,
                                    fontSize = if (isKanjiChoice) 32 else 18,
                                    useSerif = isKanjiChoice,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        val isRight = option == quiz.correctAnswer
                                        sound.play(
                                            if (isRight) ForgeSoundCue.CORRECT else ForgeSoundCue.WRONG,
                                            combo = if (isRight) state.currentCombo + 1 else 0,
                                        )
                                        haptics(if (isRight) KanjiHaptic.CONFIRM else KanjiHaptic.REJECT)
                                        onSelectQuizOption(option)
                                    },
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            if (answered && !quiz.wasCorrect) {
                card.memoryHook?.let { hook ->
                    MemoryHookCard(
                        hook = hook,
                        twinContrastOverride = card.confusedTwinContrast,
                    )
                }
            }

            if (answered && (!quiz.wasCorrect || !state.autoAdvanceQuiz)) {
                Button(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onAdvanceQuiz()
                    },
                    enabled = !state.isSubmitting,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                ) {
                    Text(
                        text = if (state.index + 1 >= state.total) "FINISH" else "NEXT",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }

    if (isPaused) {
        AlertDialog(
            onDismissRequest = { isPaused = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Quiz paused",
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = { isPaused = false }) {
                        Icon(Icons.Outlined.Close, contentDescription = "Resume quiz")
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { isPaused = false },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
                    ) {
                        Text("Resume")
                    }
                    OutlinedButton(
                        onClick = {
                            isPaused = false
                            onBuryCard()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Bury until tomorrow")
                    }
                    OutlinedButton(
                        onClick = {
                            isPaused = false
                            onSuspendCard()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Suspend card")
                    }
                }
            },
            confirmButton = {},
        )
    }
}

@Composable
private fun QuizAnswerOptionTile(
    option: String,
    answered: Boolean,
    isCorrectOption: Boolean,
    isWrongSelected: Boolean,
    enabled: Boolean,
    minHeight: Int,
    fontSize: Int,
    useSerif: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val themeColors = KanjiForgeTheme.colors
    val containerColor = when {
        !answered -> MaterialTheme.colorScheme.surfaceContainerHigh
        isCorrectOption -> themeColors.successContainer
        isWrongSelected -> MaterialTheme.colorScheme.errorContainer
        else -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val borderStroke = when {
        !answered -> BorderStroke(0.75.dp, themeColors.cardBorder.copy(alpha = 0.65f))
        isCorrectOption -> BorderStroke(1.5.dp, themeColors.ratingGood)
        isWrongSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.error)
        else -> BorderStroke(0.75.dp, themeColors.cardBorder.copy(alpha = 0.45f))
    }
    val textColor = when {
        !answered -> MaterialTheme.colorScheme.onSurface
        isCorrectOption -> themeColors.onSuccessContainer
        isWrongSelected -> MaterialTheme.colorScheme.onErrorContainer
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val charFont = LocalCharacterFontFamily.current
    Surface(
        modifier = modifier
            .heightIn(min = minHeight.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        border = borderStroke,
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = option,
                fontFamily = if (useSerif) charFont else FontFamily.SansSerif,
                fontSize = fontSize.sp,
                lineHeight = (fontSize + 4).sp,
                fontWeight = if (isCorrectOption && answered) FontWeight.SemiBold else FontWeight.Normal,
                color = textColor,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

private enum class WritingGuideLevel(val label: String) {
    FULL("Full ghost"),
    DOTS("Start dots"),
    BLIND("Blind"),
}

@Composable
private fun WritingBody(
    cardIndex: Int,
    card: StudyCardState,
    guidedCheckEnabled: Boolean,
    onToggleGuidedCheck: (Boolean) -> Unit,
    onSuggestedRatingChange: (Rating?) -> Unit,
) {
    val strokes = card.detail.strokePaths
    val expectedSamples = remember(card.summary.code, strokes) {
        strokes.map { SvgPathSampler.samplePath(it) }
    }
    val defaultGuide = remember(cardIndex, card.summary.code, card.reviewIntervalDays) {
        when {
            card.reviewIntervalDays >= 14.0 -> WritingGuideLevel.BLIND
            card.reviewIntervalDays >= 1.0 -> WritingGuideLevel.DOTS
            else -> WritingGuideLevel.FULL
        }
    }
    val haptics = rememberKanjiHaptics()
    val sound = LocalSoundPlayer.current
    var isDrawing by remember { mutableStateOf(false) }
    var guideLevel by remember(cardIndex, card.summary.code) { mutableStateOf(defaultGuide) }
    var drawnPaths by remember(cardIndex, card.summary.code) { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var matchedStrokeCount by remember(cardIndex, card.summary.code) { mutableStateOf(0) }
    var strokeScores by remember(cardIndex, card.summary.code) { mutableStateOf<List<Float>>(emptyList()) }
    var mistakes by remember(cardIndex, card.summary.code) { mutableStateOf(0) }
    var hintsUsed by remember(cardIndex, card.summary.code) { mutableStateOf(0) }
    var hintStrokeIndex by remember(cardIndex, card.summary.code) { mutableStateOf<Int?>(null) }
    var peekingStrokeIndex by remember(cardIndex, card.summary.code) { mutableStateOf<Int?>(null) }
    var feedbackText by remember(cardIndex, card.summary.code) { mutableStateOf<String?>(null) }
    val playbackController = rememberStrokePlaybackController(
        resetKey = cardIndex to card.summary.code,
        totalStrokes = strokes.size,
        initialShowGuide = defaultGuide == WritingGuideLevel.FULL,
    )
    val playback = playbackController.state
    val hasReadings = card.detail.on.isNotEmpty() || card.detail.kun.isNotEmpty()
    val guidedActive = guidedCheckEnabled && strokes.isNotEmpty()
    val isGuidedComplete = guidedActive && matchedStrokeCount >= strokes.size
    val avgAccuracyPct = remember(strokeScores) {
        if (strokeScores.isEmpty()) null else (strokeScores.average() * 100.0).roundToInt().coerceIn(0, 100)
    }

    LaunchedEffect(peekingStrokeIndex) {
        if (peekingStrokeIndex != null) {
            delay(1600L)
            peekingStrokeIndex = null
        }
    }

    LaunchedEffect(cardIndex, card.summary.code, guidedActive, matchedStrokeCount, mistakes, hintsUsed) {
        if (isGuidedComplete) {
            onSuggestedRatingChange(StrokeMatcher.suggestRating(strokes.size, mistakes, hintsUsed))
        } else {
            onSuggestedRatingChange(null)
        }
    }

    @Composable
    fun WritingPadSurface(modifier: Modifier) {
        Box(modifier) {
            if (strokes.isNotEmpty()) {
                val showBgGuide = !playback.isPlaying && guideLevel == WritingGuideLevel.FULL && playback.showGuide
                val showDots = !playback.isPlaying && guideLevel == WritingGuideLevel.DOTS && playback.showGuide
                val activeVisible = when {
                    playback.isPlaying -> playback.visibleCount
                    guidedActive -> maxOf(matchedStrokeCount, if (!playback.showGuide) playback.visibleCount else 0)
                    !playback.showGuide && playback.visibleCount > 0 -> playback.visibleCount
                    else -> 0
                }
                StrokePathCanvas(
                    paths = strokes,
                    modifier = Modifier.matchParentSize(),
                    showGuide = showBgGuide,
                    activeCount = activeVisible,
                    drawBackground = true,
                    hintStrokeIndex = peekingStrokeIndex ?: hintStrokeIndex,
                    showStartDotsOnly = showDots,
                )
            } else {
                StrokePathCanvas(
                    paths = emptyList(),
                    modifier = Modifier.matchParentSize(),
                    showGuide = false,
                    activeCount = 0,
                    drawBackground = true,
                )
            }
            KanjiDrawingPad(
                paths = drawnPaths,
                onPathsChange = { updated ->
                    if (!guidedActive || playback.isPlaying) {
                        drawnPaths = updated
                        return@KanjiDrawingPad
                    }
                    if (updated.size <= drawnPaths.size) {
                        drawnPaths = updated
                        return@KanjiDrawingPad
                    }
                    if (matchedStrokeCount >= expectedSamples.size) {
                        return@KanjiDrawingPad
                    }
                    val latestStroke = updated.last().map { StrokePoint(it.x, it.y) }
                    val expected = expectedSamples[matchedStrokeCount]
                    val result = StrokeMatcher.evaluateStroke(latestStroke, expected)
                    when (result.feedback) {
                        StrokeMatchFeedback.MATCHED -> {
                            haptics(KanjiHaptic.CONFIRM)
                            matchedStrokeCount += 1
                            strokeScores = strokeScores + result.score
                            hintStrokeIndex = null
                            peekingStrokeIndex = null
                            if (matchedStrokeCount >= strokes.size) {
                                sound.play(ForgeSoundCue.FORGE_IGNITE)
                                val pct = (strokeScores.average() * 100.0).roundToInt().coerceIn(0, 100)
                                feedbackText = "All ${strokes.size} strokes matched ($pct% accuracy)!"
                            } else {
                                sound.play(ForgeSoundCue.STROKE_SNAP, combo = matchedStrokeCount)
                                feedbackText = "Stroke $matchedStrokeCount of ${strokes.size} matched"
                            }
                            drawnPaths = emptyList()
                        }
                        StrokeMatchFeedback.WRONG_DIRECTION -> {
                            sound.play(ForgeSoundCue.WRONG)
                            haptics(KanjiHaptic.REJECT)
                            mistakes += 1
                            hintsUsed += 1
                            hintStrokeIndex = matchedStrokeCount
                            feedbackText = "Try stroke ${matchedStrokeCount + 1} in the opposite direction"
                            drawnPaths = emptyList()
                        }
                        StrokeMatchFeedback.MISMATCH -> {
                            sound.play(ForgeSoundCue.WRONG)
                            haptics(KanjiHaptic.REJECT)
                            mistakes += 1
                            hintsUsed += 1
                            hintStrokeIndex = matchedStrokeCount
                            feedbackText = "Check stroke ${matchedStrokeCount + 1} — follow the highlighted guide"
                            drawnPaths = emptyList()
                        }
                    }
                },
                onDrawingChanged = { isDrawing = it },
                modifier = Modifier.matchParentSize(),
                drawBackground = false,
            )
            if (isGuidedComplete) {
                val sealKanji = when {
                    mistakes == 0 && (avgAccuracyPct ?: 0) >= 85 -> "秀"
                    mistakes <= 2 -> "良"
                    else -> "鍛"
                }
                HankoSealStamp(
                    kanji = sealKanji,
                    color = MaterialTheme.colorScheme.primary,
                    size = 56.dp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    animateEntrance = true,
                )
            }
            if (strokes.isEmpty()) {
                Text(
                    "Stroke guide unavailable",
                    modifier = Modifier.align(Alignment.Center),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    @Composable
    fun WritingPromptCard() {
        ForgeCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            card.summary.meaning.ifBlank { "Meaning unavailable" },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                        )
                        if (strokes.isNotEmpty()) {
                            val progressCount = if (guidedActive) matchedStrokeCount else drawnPaths.size
                            Text(
                                "$progressCount / ${strokes.size} strokes",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isGuidedComplete) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (strokes.isNotEmpty()) {
                        FilterChip(
                            selected = guidedCheckEnabled,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                onToggleGuidedCheck(!guidedCheckEnabled)
                                matchedStrokeCount = 0
                                drawnPaths = emptyList()
                                hintStrokeIndex = null
                                feedbackText = null
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            ),
                            label = { Text("Guided check") },
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        JapaneseSpeechButton(card.spokenReading, contentDescription = "Play character reading")
                    }
                }
                if (!feedbackText.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            feedbackText.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (hintStrokeIndex != null) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                        if (isGuidedComplete && avgAccuracyPct != null) {
                            MetaPill(
                                text = "Accuracy $avgAccuracyPct%",
                                containerColor = KanjiForgeTheme.colors.successContainer,
                                contentColor = KanjiForgeTheme.colors.onSuccessContainer,
                            )
                        }
                    }
                }
                if (strokes.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        WritingGuideLevel.entries.forEach { level ->
                            FilterChip(
                                selected = guideLevel == level,
                                onClick = {
                                    haptics(KanjiHaptic.TICK)
                                    guideLevel = level
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                label = { Text(level.label) },
                            )
                        }
                    }
                }
                if (hasReadings) {
                    ReadingChipRow(on = card.detail.on, kun = card.detail.kun)
                }
            }
        }
    }

    @Composable
    fun DrawingActionRow() {
        val canReset = drawnPaths.isNotEmpty() || matchedStrokeCount > 0 || hintStrokeIndex != null || peekingStrokeIndex != null
        val canPeek = guidedActive && matchedStrokeCount < strokes.size
        val leftHanded = LocalLeftHanded.current

        @Composable
        fun UndoButton(mod: Modifier) {
            OutlinedButton(
                onClick = {
                    haptics(KanjiHaptic.TICK)
                    if (guidedActive) {
                        if (matchedStrokeCount > 0) {
                            matchedStrokeCount -= 1
                            strokeScores = strokeScores.dropLast(1)
                            feedbackText = null
                        }
                    } else {
                        drawnPaths = drawnPaths.dropLast(1)
                    }
                },
                enabled = if (guidedActive) matchedStrokeCount > 0 else drawnPaths.isNotEmpty(),
                shape = RoundedCornerShape(10.dp),
                modifier = mod.heightIn(min = 48.dp),
            ) {
                Icon(KanjiIcons.AutoMirrored.Outlined.Undo, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Undo", style = MaterialTheme.typography.labelLarge)
            }
        }

        @Composable
        fun PeekButton(mod: Modifier) {
            OutlinedButton(
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    hintsUsed += 1
                    peekingStrokeIndex = matchedStrokeCount
                },
                enabled = canPeek,
                shape = RoundedCornerShape(10.dp),
                modifier = mod.heightIn(min = 48.dp),
            ) {
                Icon(KanjiIcons.Outlined.Visibility, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Peek", style = MaterialTheme.typography.labelLarge)
            }
        }

        @Composable
        fun ClearButton(mod: Modifier) {
            OutlinedButton(
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    drawnPaths = emptyList()
                    matchedStrokeCount = 0
                    strokeScores = emptyList()
                    mistakes = 0
                    hintsUsed = 0
                    hintStrokeIndex = null
                    peekingStrokeIndex = null
                    feedbackText = null
                },
                enabled = canReset,
                shape = RoundedCornerShape(10.dp),
                modifier = mod.heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.Clear, contentDescription = null)
                Spacer(Modifier.width(4.dp))
                Text("Clear", style = MaterialTheme.typography.labelLarge)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (leftHanded) {
                ClearButton(Modifier.weight(1f))
                if (guidedActive) PeekButton(Modifier.weight(1f))
                UndoButton(Modifier.weight(1f))
            } else {
                UndoButton(Modifier.weight(1f))
                if (guidedActive) PeekButton(Modifier.weight(1f))
                ClearButton(Modifier.weight(1f))
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 8.dp)) {
        val isLandscape = maxWidth >= 560.dp && maxWidth > maxHeight
        val maxPadDp = LocalDrawingPadMaxDp.current.dp
        if (isLandscape) {
            val padSize = (maxHeight - 8.dp).coerceAtMost(maxWidth * 0.45f).coerceAtMost(maxPadDp).coerceAtLeast(160.dp)
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WritingPadSurface(Modifier.size(padSize))
                Column(
                    modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    WritingPromptCard()
                    DrawingActionRow()
                    StrokeOrderControls(
                        state = playback,
                        onTogglePlay = playbackController::togglePlay,
                        onStepNext = playbackController::stepNext,
                        showGuideToggle = true,
                        onToggleGuide = playbackController::toggleGuide,
                    )
                    WritingHintText(guidedActive)
                }
            }
        } else {
            val scrollState = rememberScrollState()
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(scrollState, enabled = !isDrawing),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WritingPromptCard()
                WritingPadSurface(
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = maxPadDp)
                        .aspectRatio(1f)
                        .align(Alignment.CenterHorizontally),
                )
                DrawingActionRow()
                StrokeOrderControls(
                    state = playback,
                    onTogglePlay = playbackController::togglePlay,
                    onStepNext = playbackController::stepNext,
                    showGuideToggle = true,
                    onToggleGuide = playbackController::toggleGuide,
                )
                WritingHintText(guidedActive)
            }
        }
    }
}

@Composable
private fun WritingHintText(guidedActive: Boolean) {
    Text(
        if (guidedActive) {
            "Draw each stroke in order — matched strokes snap into place. Rate your recall below."
        } else {
            "Compare by eye — handwriting isn't auto-scored. Rate your recall below."
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
