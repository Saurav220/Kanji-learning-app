package com.kanjiforge.app.ui.arcade

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.kanjiforge.app.ui.components.ForgeSoundCue
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalCharacterFontFamily
import com.kanjiforge.app.ui.components.LocalSoundPlayer
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.SessionVictoryCeremony
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeTheme

@Composable
fun TwinDuelScreen(
    viewModel: TwinDuelViewModel,
    onDone: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val sound = LocalSoundPlayer.current
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    val charFont = LocalCharacterFontFamily.current

    when (val current = state) {
        TwinDuelUiState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        is TwinDuelUiState.Empty -> {
            Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EmptyMessage("Twin Duel unavailable", current.message)
                    Button(onClick = onDone, shape = RoundedCornerShape(10.dp)) { Text("Back") }
                }
            }
        }

        is TwinDuelUiState.Playing -> {
            val round = current.round
            val target = round.target
            val answered = current.selectedChar != null

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Duel ${current.index + 1} / ${current.total}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        if (round.isFromUserConfusion) {
                            MetaPill(
                                text = "YOUR MIX-UP",
                                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                            Spacer(Modifier.padding(horizontal = 4.dp))
                        }
                        ComboFlameBadge(combo = current.combo)
                    }
                    ForgeProgressBar(
                        progress = ((current.index + 1f) / current.total.coerceAtLeast(1)).coerceIn(0f, 1f),
                        height = 4.dp,
                    )
                }

                ForgeCard(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "SPOT THE TRUE KANJI",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(Modifier.weight(1f))
                            TextButton(onClick = viewModel::toggleReadings) {
                                Text(if (current.showReadings) "Hide reading" else "Show reading")
                            }
                        }
                        Text(
                            text = target.summary.meaning.ifBlank { target.translation },
                            fontFamily = FontFamily.Serif,
                            fontSize = 30.sp,
                            lineHeight = 36.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                        )
                        if (current.showReadings || answered) {
                            val readings = (target.on + target.kun).take(3).joinToString(" · ")
                            if (readings.isNotBlank()) {
                                MetaPill(
                                    text = readings,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                FloatingXpBadge(
                    eventId = current.xpEventSeq,
                    xpDelta = current.lastXpDelta,
                )

                // Large side-by-side twin grid
                Column(
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    round.options.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            pair.forEach { option ->
                                val isRight = option.summary.character == target.summary.character
                                val isSelected = current.selectedChar == option.summary.character
                                val bg = when {
                                    !answered -> MaterialTheme.colorScheme.surfaceContainerHigh
                                    isRight -> colors.successContainer
                                    isSelected -> MaterialTheme.colorScheme.errorContainer
                                    else -> MaterialTheme.colorScheme.surfaceContainerLow
                                }
                                val border = when {
                                    !answered -> BorderStroke(1.dp, colors.cardBorder)
                                    isRight -> BorderStroke(2.dp, colors.ratingGood)
                                    isSelected -> BorderStroke(2.dp, MaterialTheme.colorScheme.error)
                                    else -> BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.4f))
                                }
                                val fg = when {
                                    !answered -> MaterialTheme.colorScheme.onSurface
                                    isRight -> colors.onSuccessContainer
                                    isSelected -> MaterialTheme.colorScheme.onErrorContainer
                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                }
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 128.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !answered, role = Role.Button) {
                                            if (isRight) {
                                                sound.play(ForgeSoundCue.CORRECT, combo = current.combo + 1)
                                                haptics(KanjiHaptic.CONFIRM)
                                            } else {
                                                sound.play(ForgeSoundCue.WRONG)
                                                haptics(KanjiHaptic.REJECT)
                                            }
                                            viewModel.pickKanji(option.summary.character)
                                        },
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg,
                                    border = border,
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center,
                                    ) {
                                        Text(
                                            text = option.summary.character,
                                            fontFamily = charFont,
                                            fontSize = 54.sp,
                                            lineHeight = 60.sp,
                                            color = fg,
                                        )
                                        if (answered) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = option.summary.meaning.split(';', ',').firstOrNull().orEmpty(),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = fg,
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }

                // Difference Spotlight Card after answering
                AnimatedVisibility(visible = answered, enter = fadeIn()) {
                    Column(
                        modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (!current.contrastSpotlight.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (current.wasCorrect) {
                                    colors.successContainer.copy(alpha = 0.78f)
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (current.wasCorrect) colors.ratingGood else MaterialTheme.colorScheme.tertiary,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = if (current.wasCorrect) "SHARP EYE · DIFFERENCE LOCK" else "DIFFERENCE SPOTLIGHT",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (current.wasCorrect) colors.onSuccessContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                    Text(
                                        text = current.contrastSpotlight,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = if (current.wasCorrect) colors.onSuccessContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                viewModel.nextRound()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                        ) {
                            Text(
                                text = if (current.index + 1 >= current.total) "FINISH DUEL" else "NEXT DUEL",
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        is TwinDuelUiState.Finished -> {
            SessionVictoryCeremony(
                title = "Twin Duel complete!",
                subtitle = "Confusable look-alikes just got way easier to tell apart.",
                answeredCount = current.total,
                correctCount = current.wins,
                maxCombo = current.maxCombo,
                xpEarned = current.xpEarned,
                rank = current.rank,
                totalXp = current.totalXp,
                missedKanji = current.missedKanji,
                newlyCompletedQuests = current.newlyCompletedQuests,
                newlyUnlockedBadges = current.newlyUnlockedBadges,
                primaryActionLabel = "DUEL 10 MORE TWINS",
                onPrimaryAction = viewModel::reloadRound,
                doneLabel = "Back",
                onDone = onDone,
            )
        }
    }
}
