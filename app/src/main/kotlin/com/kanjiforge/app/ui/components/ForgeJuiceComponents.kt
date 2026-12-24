package com.kanjiforge.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanjiforge.app.R
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.domain.DailyForgeQuest
import com.kanjiforge.app.domain.ForgeGamificationEngine
import com.kanjiforge.app.domain.ForgeMilestoneBadge
import com.kanjiforge.app.domain.ForgeRank
import com.kanjiforge.app.domain.KanjiMemoryHook
import com.kanjiforge.app.domain.KanjiStagePromotion
import com.kanjiforge.app.domain.TanukiMood
import com.kanjiforge.app.domain.TanukiVoiceEngine
import com.kanjiforge.app.ui.icons.KanjiIcons
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Authentic vermilion double-bordered Japanese Hanko seal stamp.
 * Animates with a bouncy ink-press slam and radial ink ring when [animateEntrance] is true.
 */
@Composable
fun HankoSealStamp(
    kanji: String,
    subtitle: String? = null,
    color: Color = MaterialTheme.colorScheme.primary,
    size: Dp = 84.dp,
    modifier: Modifier = Modifier,
    animateEntrance: Boolean = true,
) {
    val reduceMotion = rememberReduceMotion()
    val scale = remember(kanji, animateEntrance) { Animatable(if (animateEntrance && !reduceMotion) 2.15f else 1f) }
    val alpha = remember(kanji, animateEntrance) { Animatable(if (animateEntrance && !reduceMotion) 0f else 1f) }
    val ringProgress = remember(kanji, animateEntrance) { Animatable(if (animateEntrance && !reduceMotion) 0f else 1f) }

    LaunchedEffect(kanji, animateEntrance, reduceMotion) {
        if (animateEntrance && !reduceMotion) {
            launch {
                alpha.animateTo(1f, tween(130))
            }
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
            launch {
                delay(70L)
                ringProgress.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
            }
        } else {
            scale.snapTo(1f)
            alpha.snapTo(1f)
            ringProgress.snapTo(1f)
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = subtitle ?: kanji },
        contentAlignment = Alignment.Center,
    ) {
        if (animateEntrance && !reduceMotion && ringProgress.value < 0.99f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = ringProgress.value
                drawCircle(
                    color = color.copy(alpha = (1f - p) * 0.45f),
                    radius = (this.size.minDimension * 0.44f) + (this.size.minDimension * 0.34f * p),
                    style = Stroke(width = 3.dp.toPx() * (1f - p * 0.6f)),
                )
            }
        }

        Column(
            modifier = Modifier
                .scale(scale.value)
                .alpha(alpha.value)
                .rotate(-6f)
                .size(size * 0.88f)
                .border(2.5.dp, color, RoundedCornerShape(10.dp))
                .padding(3.dp)
                .border(1.dp, color.copy(alpha = 0.72f), RoundedCornerShape(7.dp))
                .background(color.copy(alpha = 0.08f), RoundedCornerShape(7.dp)),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = kanji,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = when {
                    kanji.length >= 2 -> (size.value * 0.25f).sp
                    else -> (size.value * 0.38f).sp
                },
                lineHeight = (size.value * 0.40f).sp,
                color = color,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle.uppercase(),
                    fontSize = (size.value * 0.095f).coerceAtLeast(8f).sp,
                    lineHeight = (size.value * 0.11f).coerceAtLeast(9f).sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = color.copy(alpha = 0.9f),
                    maxLines = 1,
                )
            }
        }
    }
}

/**
 * Tactile combo badge that scales sharply on each combo increment and surfaces the XP multiplier.
 */
@Composable
fun ComboFlameBadge(
    combo: Int,
    modifier: Modifier = Modifier,
) {
    if (combo < 2) return
    val reduceMotion = rememberReduceMotion()
    val colors = KanjiForgeTheme.colors
    val punch = remember { Animatable(1f) }
    val multiplier = ForgeGamificationEngine.comboMultiplier(combo)
    val accent = when {
        combo >= 10 -> MaterialTheme.colorScheme.primary
        combo >= 5 -> colors.modeQuizAccent
        else -> MaterialTheme.colorScheme.tertiary
    }

    LaunchedEffect(combo, reduceMotion) {
        if (!reduceMotion) {
            punch.snapTo(1.22f)
            punch.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    Surface(
        modifier = modifier.scale(punch.value),
        shape = CircleShape,
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(
                imageVector = KanjiIcons.Outlined.LocalFireDepartment,
                contentDescription = "Combo",
                tint = accent,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "${combo}×",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
            )
            if (combo >= 5) {
                val multText = if (multiplier % 1f == 0f) "${multiplier.toInt()}×" else "${multiplier}×"
                Text(
                    text = "· $multText XP",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = accent.copy(alpha = 0.9f),
                )
            }
        }
    }
}

/**
 * Ephemeral floating XP & promotion callout rising smoothly whenever [eventId] increments.
 */
@Composable
fun FloatingXpBadge(
    eventId: Int,
    xpDelta: Int,
    extraLabel: String? = null,
    modifier: Modifier = Modifier,
) {
    if (eventId <= 0 || xpDelta <= 0) return
    val reduceMotion = rememberReduceMotion()
    val alpha = remember(eventId) { Animatable(0f) }
    val riseDp = remember(eventId) { Animatable(0f) }
    val colors = KanjiForgeTheme.colors

    LaunchedEffect(eventId, reduceMotion) {
        if (reduceMotion) {
            alpha.snapTo(1f)
            riseDp.snapTo(0f)
            delay(650L)
            alpha.animateTo(0f, tween(200))
        } else {
            alpha.snapTo(1f)
            riseDp.snapTo(0f)
            launch {
                riseDp.animateTo(-26f, tween(760, easing = FastOutSlowInEasing))
            }
            delay(360L)
            alpha.animateTo(0f, tween(400))
        }
    }

    if (alpha.value <= 0.01f) return

    Surface(
        modifier = modifier
            .offset { IntOffset(0, riseDp.value.dp.roundToPx()) }
            .alpha(alpha.value),
        shape = CircleShape,
        color = colors.successContainer,
        border = BorderStroke(0.75.dp, colors.ratingGood.copy(alpha = 0.6f)),
    ) {
        val text = if (!extraLabel.isNullOrBlank()) "+$xpDelta XP · $extraLabel" else "+$xpDelta XP"
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = colors.onSuccessContainer,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            maxLines = 1,
        )
    }
}

/**
 * Animated Tanuki mascot with gentle breathing motion, mood accent spark, and tap-to-pet bounce.
 */
@Composable
fun LivingTanukiAvatar(
    mood: TanukiMood,
    size: Dp = 76.dp,
    modifier: Modifier = Modifier,
    onPet: (() -> Unit)? = null,
) {
    val reduceMotion = rememberReduceMotion()
    val bounce = remember { Animatable(1f) }
    var petPulse by remember { mutableIntStateOf(0) }

    val breathingScale = if (reduceMotion) {
        1f
    } else {
        val infinite = rememberInfiniteTransition(label = "tanuki-breath")
        val value by infinite.animateFloat(
            initialValue = 1f,
            targetValue = 1.035f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "tanuki-breath-scale",
        )
        value
    }

    LaunchedEffect(mood, petPulse, reduceMotion) {
        if (!reduceMotion && (petPulse > 0 || mood == TanukiMood.FIRE || mood == TanukiMood.PROUD)) {
            bounce.snapTo(1.14f)
            bounce.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
            )
        }
    }

    val boxModifier = modifier
        .size(size)
        .then(
            if (onPet != null) {
                Modifier
                    .clip(CircleShape)
                    .clickable {
                        petPulse += 1
                        onPet()
                    }
            } else {
                Modifier
            },
        )

    Box(modifier = boxModifier, contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(id = R.drawable.mascot_tanuki),
            contentDescription = "KanjiForge mascot",
            modifier = Modifier
                .fillMaxSize()
                .scale(breathingScale * bounce.value),
        )
        when (mood) {
            TanukiMood.FIRE -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = KanjiIcons.Outlined.LocalFireDepartment,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            TanukiMood.PROUD -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(KanjiForgeTheme.colors.modeQuizAccent)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = Color(0xFF1F1C18),
                        modifier = Modifier.size(13.dp),
                    )
                }
            }
            TanukiMood.CHEERING -> {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary)
                        .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
            TanukiMood.CALM, TanukiMood.ENCOURAGING, TanukiMood.SLEEPY -> Unit
        }
    }
}

/**
 * Dual-coding memory hook card displaying radical decomposition pills, a vivid story (or personal note),
 * optional phonetic cue, and optional confusable-twin spotlight banner.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoryHookCard(
    hook: KanjiMemoryHook,
    modifier: Modifier = Modifier,
    onEditNote: (() -> Unit)? = null,
    twinContrastOverride: String? = null,
) {
    val colors = KanjiForgeTheme.colors
    val contrastText = twinContrastOverride ?: hook.twinContrast

    ForgeCard(
        modifier = modifier.fillMaxWidth(),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        borderColor = if (!contrastText.isNullOrBlank()) {
            MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
        } else {
            colors.cardBorder
        },
        shape = RoundedCornerShape(12.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (!contrastText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.78f),
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                ) {
                    Text(
                        text = contrastText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (hook.isPersonalNote) "YOUR MEMORY NOTE" else "MEMORY STORY",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (hook.isPersonalNote) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (onEditNote != null) {
                    IconButton(
                        onClick = onEditNote,
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Edit memory note",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            if (hook.pieces.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    hook.pieces.forEachIndexed { idx, piece ->
                        if (idx > 0) {
                            Text(
                                text = "+",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.65f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = piece.character,
                                    fontFamily = FontFamily.Serif,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                if (piece.meaning.isNotBlank()) {
                                    Text(
                                        text = piece.meaning,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Text(
                text = hook.story,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            if (!hook.phoneticCue.isNullOrBlank()) {
                Text(
                    text = hook.phoneticCue,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Celebratory Hanko seal ceremony shared across Study Sessions, Kanji Blitz, Radical Forge, and Twin Duel.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SessionVictoryCeremony(
    title: String,
    subtitle: String,
    answeredCount: Int,
    correctCount: Int,
    maxCombo: Int,
    xpEarned: Int,
    rank: ForgeRank? = null,
    totalXp: Int = 0,
    promotions: List<KanjiStagePromotion> = emptyList(),
    missedKanji: List<KanjiSummary> = emptyList(),
    newlyCompletedQuests: List<DailyForgeQuest> = emptyList(),
    newlyUnlockedBadges: List<ForgeMilestoneBadge> = emptyList(),
    isNewBest: Boolean = false,
    scoreHighlightLabel: String? = null,
    scoreHighlightValue: String? = null,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    doneLabel: String = "Done",
    onDone: () -> Unit,
) {
    val sound = LocalSoundPlayer.current
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    val reduceMotion = rememberReduceMotion()
    val accuracyPct = if (answeredCount > 0) {
        ((correctCount.toFloat() / answeredCount.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    } else {
        100
    }
    val (sealKanji, sealSubtitle, sealColor) = when {
        accuracyPct == 100 && answeredCount > 0 -> Triple("極", "PERFECT", MaterialTheme.colorScheme.primary)
        accuracyPct >= 85 -> Triple("秀", "GREAT", MaterialTheme.colorScheme.primary)
        accuracyPct >= 65 -> Triple("良", "SOLID", colors.ratingGood)
        else -> Triple("完", "DONE", MaterialTheme.colorScheme.tertiary)
    }
    val (tanukiMood, tanukiLine) = remember(accuracyPct, maxCombo, promotions.size) {
        TanukiVoiceEngine.victoryLine(accuracyPct, maxCombo, promotions.size)
    }

    LaunchedEffect(Unit) {
        val hasMajorReward = newlyUnlockedBadges.isNotEmpty() || newlyCompletedQuests.isNotEmpty() || promotions.isNotEmpty() || isNewBest
        sound.play(if (hasMajorReward) ForgeSoundCue.LEVEL_UP else ForgeSoundCue.HANKO_STAMP)
        haptics(KanjiHaptic.CONFIRM)
    }

    val animatedXp = remember(xpEarned) { Animatable(if (reduceMotion) xpEarned.toFloat() else 0f) }
    LaunchedEffect(xpEarned, reduceMotion) {
        if (!reduceMotion && xpEarned > 0) {
            animatedXp.animateTo(xpEarned.toFloat(), tween(650, easing = FastOutSlowInEasing))
        } else {
            animatedXp.snapTo(xpEarned.toFloat())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        ForgeCard(modifier = Modifier.widthIn(max = 540.dp).fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    LivingTanukiAvatar(mood = tanukiMood, size = 66.dp)
                    HankoSealStamp(
                        kanji = sealKanji,
                        subtitle = sealSubtitle,
                        color = sealColor,
                        size = 86.dp,
                        animateEntrance = true,
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (isNewBest) {
                        MetaPill(
                            text = "NEW PERSONAL BEST",
                            containerColor = colors.modeQuizAccent.copy(alpha = 0.2f),
                            contentColor = colors.modeQuizAccent,
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = tanukiLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                // XP & Rank progress bar
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = rank?.label ?: "Forge XP",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "+${animatedXp.value.roundToInt()} XP",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.ratingGood,
                            )
                        }
                        if (rank != null) {
                            ForgeProgressBar(
                                progress = rank.progressForXp(totalXp),
                                height = 6.dp,
                            )
                        }
                    }
                }

                // 3 Stat Tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetricTile(
                        label = scoreHighlightLabel ?: "Accuracy",
                        value = scoreHighlightValue ?: "$accuracyPct%",
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Best combo",
                        value = "${maxCombo}×",
                        accent = if (maxCombo >= 5) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                    MetricTile(
                        label = "Cleared",
                        value = "$correctCount/$answeredCount",
                        accent = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }

                // Stage Promotions
                if (promotions.isNotEmpty()) {
                    AnimatedVisibility(visible = true, enter = fadeIn() + scaleIn(initialScale = 0.94f)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "KANJI LEVELED UP",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                promotions.take(8).forEach { promo ->
                                    MetaPill(
                                        text = "${promo.character} ${promo.fromStage.sealKanji}→${promo.toStage.sealKanji} ${promo.toStage.label}",
                                        containerColor = colors.successContainer,
                                        contentColor = colors.onSuccessContainer,
                                    )
                                }
                            }
                        }
                    }
                }

                // Quests / Badges earned
                if (newlyCompletedQuests.isNotEmpty() || newlyUnlockedBadges.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "NEW SEALS & QUESTS",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            newlyCompletedQuests.forEach { q ->
                                Text(
                                    text = "${q.sealKanji} ${q.title} (+${q.rewardXp} XP)",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            newlyUnlockedBadges.forEach { b ->
                                Text(
                                    text = "${b.sealKanji} Badge unlocked: ${b.title}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }

                // Missed kanji chips
                if (missedKanji.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "REVIEW AGAIN (${missedKanji.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            missedKanji.take(10).forEach { k ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
                                ) {
                                    Text(
                                        text = "${k.character} · ${k.meaning.split(';', ',').firstOrNull().orEmpty()}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                // Action buttons
                if (!primaryActionLabel.isNullOrBlank() && onPrimaryAction != null) {
                    Button(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            onPrimaryAction()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                    ) {
                        Text(primaryActionLabel, fontWeight = FontWeight.Bold)
                    }
                }
                if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                    OutlinedButton(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            onSecondaryAction()
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(secondaryActionLabel, fontWeight = FontWeight.SemiBold)
                    }
                }
                TextButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onDone()
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                ) {
                    Text(doneLabel)
                }
            }
        }
    }
}
