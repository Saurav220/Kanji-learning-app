package com.kanjiforge.app.ui.words

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Undo
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.RomajiConverter
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.JapaneseSpeechButton
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalShowNotesInLists
import com.kanjiforge.app.ui.components.LocalSpeechSpeaker
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.MetricTile
import com.kanjiforge.app.ui.components.RatingButtons
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.components.rememberReduceMotion
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlin.math.roundToInt

@Composable
fun WordQuizScreen(
    viewModel: WordQuizViewModel,
    registerExitHandler: ((() -> Unit)?) -> Unit,
    onExit: () -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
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
        WordQuizUiState.Loading -> {
            Column(
                Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                CircularProgressIndicator()
                Spacer(Modifier.height(12.dp))
                Text("Building your word quiz…", style = MaterialTheme.typography.titleMedium)
            }
        }
        is WordQuizUiState.Error -> {
            WordQuizOutcomeShell(
                icon = Icons.Outlined.ErrorOutline,
                accent = MaterialTheme.colorScheme.error,
                title = "Could not start word quiz",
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
        is WordQuizUiState.Empty -> {
            WordQuizOutcomeShell(
                icon = Icons.Outlined.School,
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
        is WordQuizUiState.Complete -> {
            val accuracy = if (current.answeredCount > 0) {
                ((current.correctCount.toFloat() / current.answeredCount) * 100f).roundToInt()
            } else {
                0
            }
            WordQuizOutcomeShell(
                icon = Icons.Outlined.CheckCircle,
                accent = MaterialTheme.colorScheme.secondary,
                title = current.title,
                message = current.message,
                extraContent = {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MetricTile(
                            label = "Practiced",
                            value = current.answeredCount.toString(),
                            accent = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Accuracy",
                            value = "$accuracy%",
                            accent = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                },
                actions = {
                    Button(
                        onClick = onExit,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) { Text(current.backLabel) }
                },
            )
        }
        is WordQuizUiState.Active -> {
            ActiveWordQuizContent(
                state = current,
                onReveal = viewModel::reveal,
                onRate = viewModel::rate,
                onUndo = viewModel::undoLastRating,
                onSelectOption = viewModel::selectOption,
                onSubmitTypedAnswer = viewModel::submitTypedAnswer,
                onAdvance = viewModel::advance,
                onBuryCard = viewModel::buryCurrentCard,
                onSuspendCard = viewModel::suspendCurrentCard,
            )
        }
    }
}

@Composable
private fun WordQuizOutcomeShell(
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
                Spacer(Modifier.height(4.dp))
                actions()
            }
        }
    }
}

@Composable
private fun ActiveWordQuizContent(
    state: WordQuizUiState.Active,
    onReveal: () -> Unit,
    onRate: (Rating) -> Unit,
    onUndo: () -> Unit,
    onSelectOption: (String?) -> Unit,
    onSubmitTypedAnswer: (String) -> Unit,
    onAdvance: () -> Unit,
    onBuryCard: () -> Unit,
    onSuspendCard: () -> Unit,
) {
    val card = state.card
    val isFlashcards = state.studyMode == WordStudyMode.FLASHCARDS
    val answered = if (isFlashcards) card.revealed else card.selectedAnswer != null
    val speech = LocalSpeechSpeaker.current
    val speechReady by speech.isReady.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    val reduceMotion = rememberReduceMotion()
    val themeColors = KanjiForgeTheme.colors
    var cardMenuOpen by remember { mutableStateOf(false) }
    val modeTitle = when (state.studyMode) {
        WordStudyMode.QUIZ_MEANING -> "Word quiz"
        WordStudyMode.QUIZ_READING -> "Reading quiz"
        WordStudyMode.TYPED_READING -> "Type reading"
        WordStudyMode.TYPED_MEANING -> "Type meaning"
        WordStudyMode.QUIZ_LISTENING -> "Listening quiz"
        WordStudyMode.FLASHCARDS -> "Word flashcards"
    }

    LaunchedEffect(state.index, card.word.id, card.isListening, speechReady) {
        if (card.isListening && speechReady && card.spokenReading.isNotBlank()) {
            speech.speak(card.spokenReading)
        }
    }
    LaunchedEffect(state.index, card.word.id, answered, state.autoPlayAudio, speechReady) {
        if (answered && state.autoPlayAudio && speechReady && card.spokenReading.isNotBlank()) {
            speech.speak(card.spokenReading)
        }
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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "$modeTitle · ${state.headerSubtitle}",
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
                if (isFlashcards && state.canUndo) {
                    TextButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onUndo()
                        },
                        enabled = !state.isSubmitting,
                    ) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Undo,
                            contentDescription = "Undo last rating",
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Undo", style = MaterialTheme.typography.labelMedium)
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
                            contentDescription = "Word actions",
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
                            text = { Text("Suspend word") },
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
            targetState = state.index to card.word.id,
            transitionSpec = {
                if (reduceMotion) {
                    EnterTransition.None togetherWith ExitTransition.None
                } else {
                    (fadeIn(tween(180)) + slideInHorizontally(tween(180)) { it / 16 }) togetherWith fadeOut(tween(130))
                }
            },
            modifier = Modifier.weight(1f).widthIn(max = 680.dp).fillMaxWidth(),
            label = "word-quiz-card",
        ) { targetPair ->
            val snapshotHolder = remember { mutableStateOf(state) }
            if (targetPair == (state.index to card.word.id)) {
                snapshotHolder.value = state
            }
            val shown = snapshotHolder.value
            if (shown.studyMode == WordStudyMode.FLASHCARDS) {
                WordFlashcardBody(
                    card = shown.card,
                    reduceMotion = reduceMotion,
                    onReveal = onReveal,
                )
            } else {
                WordQuizBody(
                    cardIndex = shown.index,
                    card = shown.card,
                    studyMode = shown.studyMode,
                    reduceMotion = reduceMotion,
                    isSubmitting = shown.isSubmitting,
                    onSelectOption = { option ->
                        haptics(if (option == shown.card.correctAnswer) KanjiHaptic.CONFIRM else KanjiHaptic.REJECT)
                        onSelectOption(option)
                    },
                    onSubmitTypedAnswer = onSubmitTypedAnswer,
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
                    if (isFlashcards) {
                        if (!card.revealed) {
                            Button(
                                onClick = {
                                    haptics(KanjiHaptic.TAP)
                                    onReveal()
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                            ) {
                                Text("Reveal answer", style = MaterialTheme.typography.labelLarge)
                            }
                        } else {
                            RatingButtons(
                                enabled = !state.isSubmitting,
                                previews = card.ratingPreviews,
                                onRate = onRate,
                            )
                        }
                    } else if (card.selectedAnswer == null) {
                        OutlinedButton(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                onSelectOption(null)
                            },
                            enabled = !state.isSubmitting,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("I don't know", style = MaterialTheme.typography.labelLarge)
                        }
                    } else {
                        val verdictIcon = when {
                            card.wasCorrect -> Icons.Outlined.CheckCircle
                            card.didNotKnow -> Icons.Outlined.Info
                            else -> Icons.Outlined.Cancel
                        }
                        val verdictColor = when {
                            card.wasCorrect -> themeColors.onSuccessContainer
                            card.didNotKnow -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.onErrorContainer
                        }
                        val bannerColor = when {
                            card.wasCorrect -> themeColors.successContainer
                            card.didNotKnow -> MaterialTheme.colorScheme.surfaceVariant
                            else -> MaterialTheme.colorScheme.errorContainer
                        }
                        Surface(
                            color = bannerColor,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(verdictIcon, contentDescription = null, tint = verdictColor)
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        when {
                                            card.wasCorrect -> "Correct"
                                            card.didNotKnow -> "Keep this one in mind"
                                            else -> "Not quite"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = verdictColor,
                                    )
                                    Text(
                                        "Answer: ${card.correctAnswer}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = verdictColor,
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                onAdvance()
                            },
                            enabled = !state.isSubmitting,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        ) {
                            Text(
                                if (state.index + 1 >= state.total) "Finish session" else "Next",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordFlashcardBody(
    card: WordQuizCardState,
    reduceMotion: Boolean,
    onReveal: () -> Unit,
) {
    val themeColors = KanjiForgeTheme.colors
    val scrollState = rememberScrollState()
    val haptics = rememberKanjiHaptics()

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = if (!card.revealed) Arrangement.Center else Arrangement.Top,
    ) {
        ForgeCard(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (!card.revealed) {
                        Modifier.clickable {
                            haptics(KanjiHaptic.TAP)
                            onReveal()
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (!card.revealed) 280.dp else 0.dp)
                    .padding(26.dp),
                verticalArrangement = if (!card.revealed) Arrangement.Center else Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "Vocabulary",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!card.revealed) Spacer(Modifier.height(14.dp))
                Text(
                    text = card.promptForm,
                    fontFamily = FontFamily.Serif,
                    fontSize = 46.sp,
                    lineHeight = 54.sp,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (!card.revealed) {
                    Spacer(Modifier.height(18.dp))
                    Text(
                        "Tap card to reveal",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    )
                }

                AnimatedVisibility(
                    visible = card.revealed,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = ExitTransition.None,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = card.meaning.ifBlank { "Meaning unavailable" },
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontFamily = FontFamily.Serif,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                if (card.readings.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        card.readings.forEach { reading ->
                                            Surface(
                                                shape = CircleShape,
                                                color = themeColors.readingOnContainer,
                                                border = BorderStroke(0.75.dp, themeColors.onReadingOn.copy(alpha = 0.25f)),
                                            ) {
                                                Text(
                                                    text = reading,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = themeColors.onReadingOn,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                if (card.romaji.isNotBlank()) {
                                    Text(
                                        text = card.romaji,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (card.spokenReading.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    JapaneseSpeechButton(
                                        text = card.spokenReading,
                                        contentDescription = "Play word reading",
                                    )
                                }
                            }
                        }
                        if (card.word.glosses.size > 1) {
                            Text(
                                text = card.word.glosses.drop(1).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (LocalShowNotesInLists.current && card.userNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        "PERSONAL NOTE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        card.userNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WordQuizBody(
    cardIndex: Int,
    card: WordQuizCardState,
    studyMode: WordStudyMode,
    reduceMotion: Boolean,
    isSubmitting: Boolean,
    onSelectOption: (String) -> Unit,
    onSubmitTypedAnswer: (String) -> Unit,
) {
    val themeColors = KanjiForgeTheme.colors
    val scrollState = rememberScrollState()
    val optionLabels = listOf("A", "B", "C", "D")
    val answered = card.selectedAnswer != null
    val hasReadingReveal = card.readings.isNotEmpty() || card.romaji.isNotBlank() || card.meaning.isNotBlank()
    val speech = LocalSpeechSpeaker.current
    val speechReady by speech.isReady.collectAsStateWithLifecycle()
    val haptics = rememberKanjiHaptics()
    var typedInput by remember(cardIndex, card.word.id) { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(scrollState).padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ForgeCard {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    when (studyMode) {
                        WordStudyMode.QUIZ_READING -> "How is this word read?"
                        WordStudyMode.TYPED_READING -> "Type the reading (romaji or kana)"
                        WordStudyMode.TYPED_MEANING -> "Type the English meaning"
                        WordStudyMode.QUIZ_LISTENING -> "Listen and choose the matching word"
                        else -> "What does this word mean?"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
                if (card.isListening && !answered) {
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
                            Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null)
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
                } else {
                    Text(
                        text = card.promptForm,
                        fontFamily = FontFamily.Serif,
                        fontSize = 44.sp,
                        lineHeight = 52.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    if ((studyMode == WordStudyMode.QUIZ_READING || studyMode == WordStudyMode.TYPED_READING) && card.meaning.isNotBlank()) {
                        Text(
                            text = card.meaning,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                    if (studyMode == WordStudyMode.TYPED_MEANING && card.readings.isNotEmpty()) {
                        Text(
                            text = card.readings.joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.secondary,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
                AnimatedVisibility(
                    visible = answered && hasReadingReveal,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(180)) + expandVertically(tween(200)),
                    exit = ExitTransition.None,
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        HorizontalDivider(thickness = 0.75.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (studyMode != WordStudyMode.QUIZ_READING && studyMode != WordStudyMode.TYPED_READING && card.readings.isNotEmpty()) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        card.readings.forEach { reading ->
                                            Surface(
                                                shape = CircleShape,
                                                color = themeColors.readingOnContainer,
                                                border = BorderStroke(0.75.dp, themeColors.onReadingOn.copy(alpha = 0.25f)),
                                            ) {
                                                Text(
                                                    text = reading,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = themeColors.onReadingOn,
                                                    fontWeight = FontWeight.Medium,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                if (card.romaji.isNotBlank()) {
                                    Text(
                                        text = card.romaji,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                if (card.meaning.isNotBlank()) {
                                    Text(
                                        text = card.meaning,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                            if (card.spokenReading.isNotBlank()) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                ) {
                                    JapaneseSpeechButton(
                                        text = card.spokenReading,
                                        contentDescription = "Play word reading",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (card.isTyped) {
            val kanaPreview = if (studyMode == WordStudyMode.TYPED_READING && typedInput.isNotBlank()) {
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
                        enabled = !answered && !isSubmitting,
                        singleLine = true,
                        label = {
                            Text(
                                if (studyMode == WordStudyMode.TYPED_READING) "Reading (romaji or kana)"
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
                            enabled = typedInput.isNotBlank() && !isSubmitting,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                        ) {
                            Text("Check answer")
                        }
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                card.options.forEachIndexed { index, option ->
                    val correctOption = answered && option == card.correctAnswer
                    val wrongChoice = card.selectedAnswer == option && option != card.correctAnswer
                    val optionColor = when {
                        !answered -> MaterialTheme.colorScheme.surface
                        correctOption -> themeColors.successContainer
                        wrongChoice -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                    }
                    val borderColor = when {
                        !answered -> themeColors.cardBorder
                        correctOption -> themeColors.ratingGood.copy(alpha = 0.7f)
                        wrongChoice -> MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                        else -> themeColors.cardBorder.copy(alpha = 0.5f)
                    }
                    val contentColor = when {
                        correctOption -> themeColors.onSuccessContainer
                        wrongChoice -> MaterialTheme.colorScheme.onErrorContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }

                    ForgeCard(
                        onClick = { onSelectOption(option) },
                        enabled = !answered && !isSubmitting,
                        containerColor = optionColor,
                        borderColor = borderColor,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(contentColor.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = optionLabels.getOrElse(index) { "${index + 1}" },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = contentColor,
                                )
                            }
                            Text(
                                option,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyLarge,
                                color = contentColor,
                            )
                            if (correctOption) {
                                Icon(Icons.Outlined.CheckCircle, contentDescription = "Correct option", tint = contentColor)
                            } else if (wrongChoice) {
                                Icon(Icons.Outlined.Cancel, contentDescription = "Selected wrong option", tint = contentColor)
                            }
                        }
                    }
                }
            }
        }
    }
}
