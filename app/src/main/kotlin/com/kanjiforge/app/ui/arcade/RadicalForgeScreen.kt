package com.kanjiforge.app.ui.arcade

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kanjiforge.app.ui.components.ComboFlameBadge
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.FloatingXpBadge
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.ForgeSoundCue
import com.kanjiforge.app.ui.components.HankoSealStamp
import com.kanjiforge.app.ui.components.JapaneseSpeechButton
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalSoundPlayer
import com.kanjiforge.app.ui.components.LocalSpeechSpeaker
import com.kanjiforge.app.ui.components.MemoryHookCard
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.SessionVictoryCeremony
import com.kanjiforge.app.ui.components.StrokePathCanvas
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.components.rememberReduceMotion
import com.kanjiforge.app.ui.icons.KanjiIcons
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RadicalForgeScreen(
    viewModel: RadicalForgeViewModel,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound = LocalSoundPlayer.current
    val speech = LocalSpeechSpeaker.current
    val haptics = rememberKanjiHaptics()
    val reduceMotion = rememberReduceMotion()
    val colors = KanjiForgeTheme.colors

    when (val current = state) {
        RadicalForgeUiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is RadicalForgeUiState.Empty -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EmptyMessage("Radical Forge unavailable", current.message)
                    Button(onClick = onDone, shape = RoundedCornerShape(10.dp)) { Text("Back") }
                }
            }
        }

        is RadicalForgeUiState.Playing -> {
            val puzzle = current.puzzle
            val detail = puzzle.detail
            val requiredCount = puzzle.requiredRadicals.size
            val optionsByCode = remember(puzzle) { puzzle.trayOptions.associateBy { it.code } }
            val shakeX = remember { Animatable(0f) }

            LaunchedEffect(current.shakeSeq, reduceMotion) {
                if (current.shakeSeq > 0) {
                    sound.play(ForgeSoundCue.WRONG)
                    haptics(KanjiHaptic.REJECT)
                    if (!reduceMotion) {
                        for (dx in listOf(-14f, 14f, -10f, 10f, -5f, 0f)) {
                            shakeX.animateTo(dx, tween(38))
                        }
                    }
                }
            }

            LaunchedEffect(current.solved, current.index) {
                if (current.solved) {
                    sound.play(ForgeSoundCue.FORGE_IGNITE)
                    haptics(KanjiHaptic.CONFIRM)
                    val reading = (detail.on + detail.kun).firstOrNull().orEmpty()
                    if (reading.isNotBlank()) speech.speak(reading)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Header progress + combo
                Column(
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Puzzle ${current.index + 1} / ${current.total}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        ComboFlameBadge(combo = current.combo)
                    }
                    ForgeProgressBar(
                        progress = ((current.index + 1f) / current.total.coerceAtLeast(1)).coerceIn(0f, 1f),
                        height = 4.dp,
                    )
                }

                // Target meaning prompt card
                ForgeCard(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "FORGE THIS KANJI FROM $requiredCount RADICALS",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                        )
                        Text(
                            text = detail.summary.meaning.ifBlank { detail.translation },
                            fontFamily = FontFamily.Serif,
                            fontSize = 28.sp,
                            lineHeight = 34.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        val readingHint = (detail.on + detail.kun).take(2).joinToString(" · ")
                        if (readingHint.isNotBlank()) {
                            MetaPill(
                                text = readingHint,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                FloatingXpBadge(
                    eventId = current.xpEventSeq,
                    xpDelta = current.lastXpDelta,
                )

                // Forge Assembly Slots
                Row(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .offset { IntOffset(shakeX.value.roundToInt(), 0) },
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    for (slotIdx in 0 until requiredCount) {
                        if (slotIdx > 0) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val filledCode = current.selectedCodes.getOrNull(slotIdx)
                        val option = filledCode?.let { optionsByCode[it] }
                        val isLocked = filledCode != null && filledCode in current.lockedHintCodes
                        Surface(
                            modifier = Modifier
                                .size(66.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(enabled = option != null && !isLocked && !current.solved) {
                                    haptics(KanjiHaptic.TICK)
                                    viewModel.removeSlotRadical(option!!.code)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                current.solved -> colors.successContainer
                                isLocked -> MaterialTheme.colorScheme.tertiaryContainer
                                option != null -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                else -> MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = BorderStroke(
                                width = if (option != null) 1.5.dp else 1.dp,
                                color = when {
                                    current.solved -> colors.ratingGood
                                    isLocked -> MaterialTheme.colorScheme.tertiary
                                    option != null -> MaterialTheme.colorScheme.primary
                                    else -> colors.cardBorder
                                },
                            ),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (option != null) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = option.character,
                                            fontFamily = FontFamily.Serif,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = option.meaning,
                                            fontSize = 9.sp,
                                            lineHeight = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "?",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    )
                                }
                            }
                        }
                    }
                }

                if (!current.feedbackText.isNullOrBlank()) {
                    Text(
                        text = current.feedbackText,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (current.solved) colors.ratingGood else MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                }

                if (!current.solved) {
                    // Radical Choice Tray
                    ForgeCard(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "TAP PIECES TO BUILD",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                puzzle.trayOptions.forEach { option ->
                                    val chosen = option.code in current.selectedCodes
                                    Surface(
                                        modifier = Modifier
                                            .widthIn(min = 76.dp)
                                            .heightIn(min = 66.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable(enabled = !chosen, role = Role.Button) {
                                                sound.play(ForgeSoundCue.CARD_FLIP)
                                                haptics(KanjiHaptic.TICK)
                                                viewModel.selectTrayRadical(option.code)
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (chosen) {
                                            MaterialTheme.colorScheme.surfaceContainerLow
                                        } else {
                                            MaterialTheme.colorScheme.surfaceContainerHigh
                                        },
                                        border = BorderStroke(
                                            0.75.dp,
                                            if (chosen) colors.cardBorder.copy(alpha = 0.25f) else colors.cardBorder,
                                        ),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                        ) {
                                            Text(
                                                text = option.character,
                                                fontFamily = FontFamily.Serif,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (chosen) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                            )
                                            Text(
                                                text = option.meaning,
                                                fontSize = 10.sp,
                                                lineHeight = 12.sp,
                                                color = if (chosen) {
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            viewModel.revealHintPiece()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Icon(KanjiIcons.Outlined.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Reveal 1 Piece")
                    }
                } else {
                    // Forged Reveal Celebration
                    AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn(initialScale = 0.9f)) {
                        Column(
                            modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(contentAlignment = Alignment.TopEnd) {
                                if (detail.strokePaths.isNotEmpty()) {
                                    StrokePathCanvas(
                                        paths = detail.strokePaths,
                                        modifier = Modifier.size(140.dp),
                                        showGuide = true,
                                        activeCount = detail.strokePaths.size,
                                        drawBackground = true,
                                        animateActiveStroke = true,
                                        showStrokeNumbers = false,
                                    )
                                } else {
                                    Text(
                                        text = detail.summary.character,
                                        fontFamily = FontFamily.Serif,
                                        fontSize = 96.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                                HankoSealStamp(
                                    kanji = "錬",
                                    color = MaterialTheme.colorScheme.primary,
                                    size = 46.dp,
                                    animateEntrance = true,
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "${detail.summary.character} · ${detail.summary.meaning}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                JapaneseSpeechButton((detail.on + detail.kun).firstOrNull().orEmpty())
                            }

                            MemoryHookCard(hook = puzzle.memoryHook)

                            Button(
                                onClick = {
                                    haptics(KanjiHaptic.TAP)
                                    viewModel.nextPuzzle()
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                            ) {
                                Text(
                                    text = if (current.index + 1 >= current.total) "FINISH FORGE" else "NEXT KANJI",
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        is RadicalForgeUiState.Finished -> {
            SessionVictoryCeremony(
                title = "Radical Forge complete!",
                subtitle = "You forged ${current.forgedCount} kanji from their core pieces.",
                answeredCount = current.total,
                correctCount = current.perfectCount,
                maxCombo = current.maxCombo,
                xpEarned = current.xpEarned,
                rank = current.rank,
                totalXp = current.totalXp,
                missedKanji = current.missedKanji,
                newlyCompletedQuests = current.newlyCompletedQuests,
                newlyUnlockedBadges = current.newlyUnlockedBadges,
                scoreHighlightLabel = "First try",
                scoreHighlightValue = "${current.perfectCount}/${current.total}",
                primaryActionLabel = "FORGE 10 MORE",
                onPrimaryAction = viewModel::reloadRound,
                doneLabel = "Back",
                onDone = onDone,
            )
        }
    }
}
