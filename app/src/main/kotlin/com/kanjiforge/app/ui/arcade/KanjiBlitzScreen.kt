package com.kanjiforge.app.ui.arcade

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kanjiforge.app.ui.components.ComboFlameBadge
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.FloatingXpBadge
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalCharacterFontFamily
import com.kanjiforge.app.ui.components.LocalSoundPlayer
import com.kanjiforge.app.ui.components.MetricTile
import com.kanjiforge.app.ui.components.SessionVictoryCeremony
import com.kanjiforge.app.ui.components.ForgeSoundCue
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.icons.KanjiIcons
import com.kanjiforge.app.ui.theme.KanjiForgeTheme

@Composable
fun KanjiBlitzScreen(
    viewModel: KanjiBlitzViewModel,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound = LocalSoundPlayer.current
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    val charFont = LocalCharacterFontFamily.current

    when (val current = state) {
        is KanjiBlitzUiState.Setup -> {
            var showDeckPicker by remember { mutableStateOf(false) }
            var showPromptPicker by remember { mutableStateOf(false) }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Kanji Blitz",
                        style = MaterialTheme.typography.headlineMedium,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "60-second speed recall. Hit right for +1.5s and climb your combo multiplier; miss for −2.5s.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MetricTile(
                        label = "Personal best",
                        value = current.bestScore.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        icon = KanjiIcons.Outlined.Bolt,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Best combo",
                        value = "${current.bestCombo}×",
                        accent = colors.modeQuizAccent,
                        icon = KanjiIcons.Outlined.LocalFireDepartment,
                        modifier = Modifier.weight(1f),
                    )
                }

                ForgeCard {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable {
                                    haptics(KanjiHaptic.TAP)
                                    showDeckPicker = true
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Deck source", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    current.selectedDeck.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                KanjiIcons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.75.dp,
                            color = colors.dockBorder.copy(alpha = 0.55f),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .clickable {
                                    haptics(KanjiHaptic.TAP)
                                    showPromptPicker = true
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Prompt style", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    current.selectedPrompt.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Icon(
                                KanjiIcons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            thickness = 0.75.dp,
                            color = colors.dockBorder.copy(alpha = 0.55f),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { viewModel.toggleUpdateSrs(!current.updateSrs) }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text("Sync with SRS intervals", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(
                                    "Off by default so due dates stay unchanged.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = current.updateSrs,
                                onCheckedChange = viewModel::toggleUpdateSrs,
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        haptics(KanjiHaptic.CONFIRM)
                        sound.play(ForgeSoundCue.FORGE_IGNITE)
                        viewModel.startRound()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp),
                ) {
                    Icon(KanjiIcons.Outlined.Bolt, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("START 60s BLITZ", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
            }

            if (showDeckPicker) {
                AlertDialog(
                    onDismissRequest = { showDeckPicker = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = { Text("Deck source", fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold) },
                    text = {
                        Column {
                            BlitzDeckSource.entries.forEach { deck ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics(KanjiHaptic.TICK)
                                            viewModel.selectDeck(deck)
                                            showDeckPicker = false
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = current.selectedDeck == deck, onClick = null)
                                    Spacer(Modifier.width(10.dp))
                                    Text(deck.label, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showDeckPicker = false }) { Text("Close") }
                    },
                )
            }

            if (showPromptPicker) {
                AlertDialog(
                    onDismissRequest = { showPromptPicker = false },
                    containerColor = MaterialTheme.colorScheme.surface,
                    title = { Text("Prompt style", fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold) },
                    text = {
                        Column {
                            BlitzPromptKind.entries.forEach { kind ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            haptics(KanjiHaptic.TICK)
                                            viewModel.selectPrompt(kind)
                                            showPromptPicker = false
                                        }
                                        .padding(vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RadioButton(selected = current.selectedPrompt == kind, onClick = null)
                                    Spacer(Modifier.width(10.dp))
                                    Text(kind.label, style = MaterialTheme.typography.bodyLarge)
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showPromptPicker = false }) { Text("Close") }
                    },
                )
            }
        }

        KanjiBlitzUiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is KanjiBlitzUiState.Empty -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EmptyMessage("Could not start Blitz", current.message)
                    Button(onClick = viewModel::backToSetup, shape = RoundedCornerShape(10.dp)) {
                        Text("Choose another deck")
                    }
                }
            }
        }

        is KanjiBlitzUiState.Playing -> {
            val timeFraction = (current.timeLeftMs.toFloat() / current.totalTimeMs.toFloat()).coerceIn(0f, 1f)
            val isUrgent = current.timeLeftMs <= 10_000L
            val secondsText = String.format("%.1fs", current.timeLeftMs / 1000f)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // HUD row
                Row(
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = secondsText,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                    )
                    if (!current.lastDeltaText.isNullOrBlank()) {
                        Text(
                            text = current.lastDeltaText,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (current.lastFeedback == BlitzFeedback.CORRECT) {
                                colors.ratingGood
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    ComboFlameBadge(combo = current.combo)
                    Text(
                        text = "${current.score} pts",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }

                Spacer(Modifier.height(8.dp))
                ForgeProgressBar(
                    progress = timeFraction,
                    height = 6.dp,
                    color = if (isUrgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    animate = false,
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 620.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FloatingXpBadge(
                            eventId = current.xpEventSeq,
                            xpDelta = current.lastXpDelta,
                        )
                        Text(
                            text = current.question.promptSubline,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = current.question.promptHeadline,
                            fontFamily = if (current.question.isKanjiPrompt) FontFamily.Serif else charFont,
                            fontSize = if (current.question.isKanjiPrompt) 38.sp else 92.sp,
                            lineHeight = if (current.question.isKanjiPrompt) 46.sp else 102.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        if (!current.lastHookHint.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                            ) {
                                Text(
                                    text = current.lastHookHint,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                // 2x2 fast-tap option grid
                Column(
                    modifier = Modifier.widthIn(max = 620.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    current.question.options.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { option ->
                                val isRight = option == current.question.correctOption
                                val isSelected = current.selectedOption == option
                                val bg = when {
                                    !current.isAnswerLocked -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    isRight -> colors.successContainer
                                    isSelected -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                                val border = when {
                                    !current.isAnswerLocked -> BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.7f))
                                    isRight -> BorderStroke(1.75.dp, colors.ratingGood)
                                    isSelected -> BorderStroke(1.75.dp, MaterialTheme.colorScheme.error)
                                    else -> BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.4f))
                                }
                                val fg = when {
                                    !current.isAnswerLocked -> MaterialTheme.colorScheme.onSurface
                                    isRight -> colors.onSuccessContainer
                                    isSelected -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 82.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable(enabled = !current.isAnswerLocked, role = Role.Button) {
                                            if (isRight) {
                                                sound.play(ForgeSoundCue.CORRECT, combo = current.combo + 1)
                                                haptics(KanjiHaptic.CONFIRM)
                                            } else {
                                                sound.play(ForgeSoundCue.WRONG)
                                                haptics(KanjiHaptic.REJECT)
                                            }
                                            viewModel.answer(option)
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = bg,
                                    border = border,
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 14.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = option,
                                            fontFamily = if (current.question.isKanjiPrompt) charFont else FontFamily.SansSerif,
                                            fontSize = if (current.question.isKanjiPrompt) 34.sp else 18.sp,
                                            color = fg,
                                            fontWeight = if (isRight && current.isAnswerLocked) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }

                    TextButton(
                        onClick = viewModel::finishEarly,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text("Finish early")
                    }
                }
            }
        }

        is KanjiBlitzUiState.Finished -> {
            val total = current.correctCount + current.wrongCount
            SessionVictoryCeremony(
                title = "Kanji Blitz complete!",
                subtitle = "Personal best: ${current.bestScore} pts",
                answeredCount = total,
                correctCount = current.correctCount,
                maxCombo = current.maxCombo,
                xpEarned = current.xpEarned,
                rank = current.rank,
                totalXp = current.totalXp,
                missedKanji = current.missedKanji,
                newlyCompletedQuests = current.newlyCompletedQuests,
                newlyUnlockedBadges = current.newlyUnlockedBadges,
                isNewBest = current.isNewBest,
                scoreHighlightLabel = "Score",
                scoreHighlightValue = current.score.toString(),
                primaryActionLabel = "PLAY AGAIN (60s)",
                onPrimaryAction = viewModel::startRound,
                secondaryActionLabel = "CHANGE DECK",
                onSecondaryAction = viewModel::backToSetup,
                doneLabel = "Back",
                onDone = onDone,
            )
        }
    }
}
