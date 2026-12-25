package com.kanjiforge.app.ui.recall

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.domain.RecallCard
import com.kanjiforge.app.domain.RecallRound
import com.kanjiforge.app.domain.RecallStep
import com.kanjiforge.app.domain.formatInterval
import com.kanjiforge.app.ui.components.*

@Composable
fun RecallScreen(
    controller: RecallController,
    registerExitHandler: ((() -> Unit)?) -> Unit,
    onDone: () -> Unit,
) {
    val state by controller.state.collectAsStateWithLifecycle()
    val round = state.round
    var confirmExit by rememberSaveable { mutableStateOf(false) }
    val exit by rememberUpdatedState {
        if (round != null && !round.finished && (round.index > 0 || round.revealed || round.choice != null)) {
            confirmExit = true
        } else {
            controller.close()
        }
    }
    DisposableEffect(controller) {
        registerExitHandler { exit() }
        onDispose { registerExitHandler(null) }
    }
    BackHandler { exit() }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(controller) {
        controller.state.collect { if (it.exit) done() }
    }
    if (confirmExit) {
        AlertDialog(
            onDismissRequest = { confirmExit = false },
            title = { Text("End this round?") },
            text = { Text("Completed recall checks are saved. Unfinished kanji can come up next time.") },
            confirmButton = {
                TextButton(onClick = { confirmExit = false; controller.close() }, enabled = !state.busy) {
                    Text("End round")
                }
            },
            dismissButton = { TextButton(onClick = { confirmExit = false }) { Text("Keep going") } },
        )
    }
    Column(
        Modifier.widthIn(max = 540.dp).fillMaxSize().padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
    ) {
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        when {
            round == null && state.busy -> CircularProgressIndicator()
            round == null -> RecallButton("Try again") { controller.start() }
            round.cards.isEmpty() -> {
                Text("No kanji available", style = MaterialTheme.typography.headlineSmall)
                Text("Check your study limits or paused cards.", textAlign = TextAlign.Center)
                RecallButton("Back to today") { controller.close() }
            }
            round.finished -> RecallSummary(
                round, state.bonusXp, state.quests, state.error == null,
                onReplay = { controller.start(missedOnly = true) },
                onNext = { controller.start() },
                onClose = controller::close,
            )
            else -> key(round.index, round.turn?.card?.character) {
                RecallPrompt(round, controller, state.busy)
            }
        }
    }
}

@Composable
private fun ColumnScope.RecallPrompt(round: RecallRound, controller: RecallController, busy: Boolean) {
    val turn = round.turn ?: return
    val card = turn.card
    val haptics = rememberKanjiHaptics()
    val sound = LocalSoundPlayer.current
    var ink by remember { mutableStateOf<List<List<Offset>>>(emptyList()) }
    var drawing by remember { mutableStateOf(false) }
    val title = when (turn.step) {
        RecallStep.LEARN -> "Meet the kanji"
        RecallStep.MEANING -> "Find the meaning"
        RecallStep.WRITE -> "From memory"
        RecallStep.RETRY -> "Second chance"
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (round.combo >= 2) {
            Text("${round.combo} in a row", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.tertiary)
        }
        Text("${round.index + 1} / ${round.turns.size}", style = MaterialTheme.typography.labelLarge)
    }
    ForgeProgressBar(progress = (round.index + 1f) / round.turns.size, height = 5.dp)
    if (round.practiceOnly) Text("Practice only · Review dates stay the same", style = MaterialTheme.typography.bodySmall)
    fun feedback(correct: Boolean) {
        haptics(if (correct) KanjiHaptic.CONFIRM else KanjiHaptic.REJECT)
        sound.play(if (correct) ForgeSoundCue.CORRECT else ForgeSoundCue.WRONG, if (correct) round.combo + 1 else 0)
    }
    val chosen = round.choice
    Column(
        modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState(), enabled = !drawing),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        when (turn.step) {
            RecallStep.LEARN -> {
                StudyGlyph(card)
                Meaning(card)
                MemoryCue(card)
            }
            RecallStep.MEANING -> {
                if (chosen == null) {
                    Glyph(card.character)
                    for (option in card.options) {
                        OutlinedButton(
                            onClick = {
                                controller.choose(round, option)
                                feedback(option == card.summary)
                            },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Text(option.shortMeaning(), color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleMedium)
                        }
                    }
                } else {
                    val correct = chosen == card.summary
                    Text(
                        if (correct) "That's right" else "${chosen.character} means ${chosen.shortMeaning()}",
                        color = if (correct) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    )
                    Glyph(card.character)
                    Meaning(card)
                    MemoryCue(card)
                }
            }
            RecallStep.WRITE, RecallStep.RETRY -> {
                Meaning(card)
                if (!round.revealed) {
                    Text("Draw it below or picture it in your head.", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center)
                    KanjiDrawingPad(
                        paths = ink, onPathsChange = { ink = it }, onDrawingChanged = { drawing = it },
                        drawBackground = true,
                        modifier = Modifier.widthIn(max = LocalDrawingPadMaxDp.current.dp).fillMaxWidth().aspectRatio(1f),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        TextButton(onClick = { ink = ink.dropLast(1) }, enabled = ink.isNotEmpty()) { Text("Undo") }
                        if (card.hint.isNotBlank() && !round.hinted) {
                            TextButton(onClick = { controller.hint(round) }) { Text("Hint") }
                        }
                        TextButton(onClick = { ink = emptyList() }, enabled = ink.isNotEmpty()) { Text("Clear") }
                    }
                    if (round.hinted) {
                        Text(card.hint, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
                    }
                } else {
                    if (ink.isEmpty()) {
                        StudyGlyph(card)
                    } else {
                        Text("Compare your strokes", style = MaterialTheme.typography.bodyMedium)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                KanjiDrawingPad(ink, {}, Modifier.fillMaxWidth().aspectRatio(1f), drawBackground = true, readOnly = true)
                                Text("Yours", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(6.dp))
                            }
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                StudyGlyph(card)
                            }
                        }
                    }
                    MemoryCue(card)
                }
            }
        }
    }
    when {
        round.revealed -> {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (correct in listOf(false, true)) {
                    val action = {
                        feedback(correct)
                        controller.grade(round, recalled = correct, drew = ink.isNotEmpty())
                    }
                    if (correct) {
                        RecallButton("Got it", modifier = Modifier.weight(1f), enabled = !busy, onClick = action)
                    } else {
                        OutlinedButton(
                            onClick = action, enabled = !busy, shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                        ) { Text("Missed it", color = MaterialTheme.colorScheme.onSurface) }
                    }
                }
            }
        }
        turn.step == RecallStep.MEANING && chosen == null -> {
            Text("Pick one meaning", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        else -> {
            val label = when (turn.step) {
                RecallStep.LEARN -> "Ready"
                RecallStep.MEANING -> "Continue"
                else -> "Reveal kanji"
            }
            RecallButton(label, enabled = !busy) {
                haptics(KanjiHaptic.TICK)
                sound.play(ForgeSoundCue.CARD_FLIP)
                controller.advance(round)
            }
        }
    }
}

private fun KanjiSummary.shortMeaning(): String = meaning.split(", ", limit = 3).take(2).joinToString(", ")

@Composable
private fun Meaning(card: RecallCard) {
    Text(
        card.summary.shortMeaning(), style = MaterialTheme.typography.headlineMedium,
        fontFamily = FontFamily.Serif, textAlign = TextAlign.Center,
    )
}

@Composable
private fun Glyph(character: String) {
    Text(character, fontFamily = LocalCharacterFontFamily.current, fontSize = 104.sp, lineHeight = 124.sp)
}

@Composable
private fun StudyGlyph(card: RecallCard) {
    val strokes = card.detail.strokePaths
    if (strokes.isEmpty()) {
        Glyph(card.character)
        return
    }
    val playback = rememberStrokePlaybackController(card.character, strokes.size)
    val playing = playback.state.isPlaying
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        StrokePathCanvas(
            paths = strokes,
            modifier = Modifier.widthIn(max = 190.dp).fillMaxWidth().aspectRatio(1f)
                .semantics { contentDescription = card.character },
            activeCount = if (playing) playback.state.visibleCount else strokes.size,
            animateActiveStroke = playing,
            showStrokeNumbers = playing,
        )
        TextButton(onClick = playback::togglePlay) {
            val label = when {
                playing -> "Show ${card.character}"
                strokes.size == 1 -> "Play stroke"
                else -> "Play ${strokes.size} strokes"
            }
            Text(label, color = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun MemoryCue(card: RecallCard) {
    val example = card.example
    val readings = card.readings.joinToString("   ·   ")
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (readings.isNotBlank()) {
                Text(readings, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.tertiary)
            }
            Text(card.hook.story, style = MaterialTheme.typography.bodyLarge)
            if (example != null) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("${example.forms.first()}   ${example.readings.first()}", style = MaterialTheme.typography.titleMedium)
                        Text(example.glosses.first(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    JapaneseSpeechButton(example.readings.first())
                }
            }
        }
    }
}

@Composable
private fun ColumnScope.RecallSummary(
    round: RecallRound,
    bonus: Int,
    quests: List<String>,
    saved: Boolean,
    onReplay: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val missed = round.results.filterNot { it.clean }
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterVertically),
    ) {
        HankoSealStamp(if (missed.isEmpty()) "秀" else "習", size = 70.dp)
        Text(if (missed.isEmpty()) "Perfect round" else "Round complete", style = MaterialTheme.typography.headlineMedium)
        Text("${round.cleanCount} of ${round.cards.size} first try  ·  Best run ${round.bestCombo}", textAlign = TextAlign.Center)
        quests.forEach { Text("Quest complete · $it", textAlign = TextAlign.Center) }
        if (bonus > 0) Text("+$bonus bonus XP", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
        HorizontalDivider()
        for (result in round.results) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(result.card.character, fontSize = 36.sp, lineHeight = 42.sp, fontFamily = LocalCharacterFontFamily.current)
                Column(Modifier.weight(1f)) {
                    Text(result.card.summary.shortMeaning(), style = MaterialTheme.typography.titleMedium)
                    Text(
                        when {
                            result.clean -> "First try"
                            result.assisted && result.recalled && result.recognized -> "With a hint"
                            result.recalled || result.recovered -> "Recovered"
                            else -> "Keep practicing"
                        }, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                result.review?.let {
                    Text("In ${formatInterval(it.intervalDays)}", style = MaterialTheme.typography.labelLarge,
                        color = if (result.clean) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary)
                }
            }
        }
        Text(
            if (round.practiceOnly) "Your review dates haven’t changed." else "Review times follow your first attempts.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (saved && missed.isNotEmpty()) {
        RecallButton("Retry ${missed.size} kanji", onClick = onReplay)
    } else if (saved) {
        RecallButton("Another round", onClick = onNext)
    }
    TextButton(onClick = onClose) { Text(if (saved) "Back to today" else "Retry saving") }
}

@Composable
private fun RecallButton(label: String, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled, shape = RoundedCornerShape(12.dp),
        modifier = modifier.fillMaxWidth().heightIn(min = 54.dp),
    ) { Text(label, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center) }
}
