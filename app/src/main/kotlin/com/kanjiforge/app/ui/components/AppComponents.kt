package com.kanjiforge.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.displayLabel
import com.kanjiforge.app.ui.theme.KanjiForgeTheme

@Composable
fun ForgeCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = KanjiForgeTheme.colors.cardBorder,
    shape: Shape = RoundedCornerShape(14.dp),
    @Suppress("UNUSED_PARAMETER") ambientGlow: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val border = BorderStroke(0.75.dp, borderColor.copy(alpha = 0.75f))

    if (onClick != null) {
        Card(
            onClick = {
                haptics(KanjiHaptic.TAP)
                onClick()
            },
            modifier = modifier,
            enabled = enabled,
            shape = shape,
            border = border,
            colors = CardDefaults.cardColors(
                containerColor = containerColor,
                disabledContainerColor = containerColor.copy(alpha = 0.65f),
            ),
            content = content,
        )
    } else {
        Card(
            modifier = modifier,
            shape = shape,
            border = border,
            colors = CardDefaults.cardColors(containerColor = containerColor),
            content = content,
        )
    }
}

@Composable
fun RecessedKanjiFrame(
    character: String,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    glyphSize: TextUnit = 80.sp,
    glyphColor: Color = MaterialTheme.colorScheme.onSurface,
    @Suppress("UNUSED_PARAMETER") bottomLeftLabel: String? = null,
    @Suppress("UNUSED_PARAMETER") bottomRightLabel: String? = null,
) {
    val colors = KanjiForgeTheme.colors
    val gridColor = colors.cardBorder
    val shape = RoundedCornerShape(16.dp)

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
            .border(0.75.dp, colors.cardBorder.copy(alpha = 0.85f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val dash = PathEffect.dashPathEffect(floatArrayOf(5f, 7f), 0f)
            val w = this.size.width
            val h = this.size.height
            drawLine(gridColor.copy(alpha = 0.65f), Offset(w / 2f, 0f), Offset(w / 2f, h), 0.75f, pathEffect = dash)
            drawLine(gridColor.copy(alpha = 0.65f), Offset(0f, h / 2f), Offset(w, h / 2f), 0.75f, pathEffect = dash)
        }
        Text(
            text = character,
            fontFamily = FontFamily.Serif,
            fontSize = glyphSize,
            lineHeight = glyphSize * 1.12f,
            fontWeight = FontWeight.Normal,
            color = glyphColor,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun DotStatusPill(
    text: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ScreenHeading(eyebrow: String, title: String, description: String? = null) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp)) {
        Text(
            eyebrow.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.2.sp,
        )
        Spacer(Modifier.height(4.dp))
        Text(title, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
        if (!description.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun SectionLabel(
    title: String,
    modifier: Modifier = Modifier,
    badge: String? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.2.sp,
        )
        if (!badge.isNullOrBlank()) {
            MetaPill(
                text = badge,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.weight(1f))
        if (trailing != null) {
            trailing()
        }
    }
}

@Composable
fun KanjiGlyphBadge(
    glyph: String,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    accent: Color = MaterialTheme.colorScheme.onSurface,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(0.75.dp, KanjiForgeTheme.colors.cardBorder.copy(alpha = 0.75f), shape),
        contentAlignment = Alignment.Center,
    ) {
        val textStyle = when {
            size >= 68.dp -> MaterialTheme.typography.displayMedium
            size >= 48.dp -> MaterialTheme.typography.headlineMedium
            else -> MaterialTheme.typography.titleLarge
        }
        Text(
            text = glyph.ifBlank { "·" },
            style = textStyle,
            fontFamily = FontFamily.Serif,
            color = accent,
            fontWeight = FontWeight.Normal,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

@Composable
fun LevelCircleBadge(
    label: String,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = accent,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun ModeIconBadge(
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(size * 0.50f),
        )
    }
}

@Composable
fun MetaPill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant,
    contentColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelMedium,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReadingChipRow(
    on: List<String>,
    kun: List<String>,
    nanori: List<String> = emptyList(),
    modifier: Modifier = Modifier,
) {
    if (on.isEmpty() && kun.isEmpty() && nanori.isEmpty()) return
    val colors = KanjiForgeTheme.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (on.isNotEmpty()) {
                ReadingLegendItem(label = "On", dotColor = colors.onReadingOn)
            }
            if (kun.isNotEmpty()) {
                ReadingLegendItem(label = "Kun", dotColor = colors.onReadingKun)
            }
            if (nanori.isNotEmpty()) {
                ReadingLegendItem(label = "Name", dotColor = colors.onReadingName)
            }
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            on.forEach { reading ->
                ReadingPill(
                    reading = reading,
                    categoryLabel = "On reading",
                    container = colors.readingOnContainer,
                    content = colors.onReadingOn,
                )
            }
            kun.forEach { reading ->
                ReadingPill(
                    reading = reading,
                    categoryLabel = "Kun reading",
                    container = colors.readingKunContainer,
                    content = colors.onReadingKun,
                )
            }
            nanori.forEach { reading ->
                ReadingPill(
                    reading = reading,
                    categoryLabel = "Name reading",
                    container = colors.readingNameContainer,
                    content = colors.onReadingName,
                )
            }
        }
    }
}

@Composable
private fun ReadingLegendItem(
    label: String,
    dotColor: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun ReadingPill(
    reading: String,
    categoryLabel: String,
    container: Color,
    content: Color,
) {
    Surface(
        shape = CircleShape,
        color = container,
        border = BorderStroke(0.75.dp, content.copy(alpha = 0.25f)),
        modifier = Modifier.semantics(mergeDescendants = true) {
            contentDescription = "$categoryLabel: $reading"
        },
    ) {
        Text(
            text = reading,
            style = MaterialTheme.typography.bodyMedium,
            color = content,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}

@Composable
fun ForgeProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = 4.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = KanjiForgeTheme.colors.progressTrack,
    animate: Boolean = true,
) {
    val reduceMotion = rememberReduceMotion()
    val clamped = progress.coerceIn(0f, 1f)
    val animatedState = animateFloatAsState(
        targetValue = clamped,
        animationSpec = tween(durationMillis = if (!animate || reduceMotion) 0 else 220),
        label = "forge-progress",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .drawBehind {
                drawRect(color = trackColor)
                val fraction = if (animate) animatedState.value else clamped
                if (fraction > 0f) {
                    val fillWidth = (size.width * fraction).coerceIn(0f, size.width)
                    val radius = size.height / 2f
                    drawRoundRect(
                        color = color,
                        size = Size(fillWidth, size.height),
                        cornerRadius = CornerRadius(radius, radius),
                    )
                }
            },
    )
}

@Composable
fun MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.onSurface,
    icon: ImageVector? = null,
) {
    ForgeCard(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (icon != null) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
                color = accent,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun KanjiListRow(
    character: String,
    title: String,
    subtitle: String,
    trailing: String = "",
    metaTags: List<Pair<String, Color?>> = emptyList(),
    showChevron: Boolean = true,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KanjiGlyphBadge(glyph = character, size = 48.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                title.ifBlank { "Meaning unavailable" },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (metaTags.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    metaTags.forEach { (label, tint) ->
                        MetaPill(
                            text = label,
                            containerColor = tint?.copy(alpha = 0.14f) ?: MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = tint ?: MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else if (subtitle.isNotBlank()) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (trailing.isNotBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(trailing, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
        } else if (showChevron) {
            Spacer(Modifier.width(8.dp))
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun EmptyMessage(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.SearchOff,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun RatingButtons(
    enabled: Boolean,
    showHeader: Boolean = true,
    previews: Map<Rating, String> = emptyMap(),
    suggestedRating: Rating? = null,
    onRate: (Rating) -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val themeColors = KanjiForgeTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (showHeader) {
            Text(
                "Rate your recall",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Rating.entries.forEach { rating ->
                val accent = when (rating) {
                    Rating.AGAIN -> themeColors.ratingAgain
                    Rating.HARD -> themeColors.ratingHard
                    Rating.GOOD -> themeColors.ratingGood
                    Rating.EASY -> themeColors.ratingEasy
                }
                val isSuggested = suggestedRating == rating
                val preview = previews[rating]
                OutlinedButton(
                    onClick = {
                        haptics(if (rating == Rating.AGAIN) KanjiHaptic.REJECT else KanjiHaptic.CONFIRM)
                        onRate(rating)
                    },
                    enabled = enabled,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (isSuggested) 1.75.dp else 0.75.dp,
                        color = accent.copy(alpha = if (!enabled) 0.2f else if (isSuggested) 0.95f else 0.45f),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = accent.copy(alpha = if (!enabled) 0.03f else if (isSuggested) 0.16f else 0.08f),
                        contentColor = accent,
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 54.dp),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            rating.displayLabel(),
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelLarge,
                        )
                        if (!preview.isNullOrBlank()) {
                            Text(
                                preview,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelSmall,
                                color = accent.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PersonalNoteCard(
    note: String,
    placeholder: String,
    onSaveNote: (String) -> Unit,
    modifier: Modifier = Modifier,
    scaffoldText: String? = null,
) {
    val haptics = rememberKanjiHaptics()
    var editing by remember(note) { mutableStateOf(false) }
    var draft by remember(note) { mutableStateOf(note) }

    ForgeCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionLabel(
                title = "Personal note",
                trailing = {
                    if (!editing) {
                        TextButton(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                draft = note
                                editing = true
                            },
                        ) {
                            Text(if (note.isBlank()) "Add note" else "Edit")
                        }
                    }
                },
            )
            if (editing) {
                if (!scaffoldText.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            draft = if (draft.isBlank()) scaffoldText else "$draft\n$scaffoldText"
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 38.dp),
                    ) {
                        Text("Insert component breakdown", style = MaterialTheme.typography.labelMedium)
                    }
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text(placeholder) },
                    minLines = 2,
                    maxLines = 5,
                    shape = RoundedCornerShape(12.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (note.isNotBlank()) {
                        OutlinedButton(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                draft = ""
                                editing = false
                                onSaveNote("")
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 44.dp),
                        ) {
                            Text("Clear", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    TextButton(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            draft = note
                            editing = false
                        },
                    ) {
                        Text("Cancel")
                    }
                    Button(
                        onClick = {
                            haptics(KanjiHaptic.CONFIRM)
                            editing = false
                            onSaveNote(draft)
                        },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.heightIn(min = 44.dp),
                    ) {
                        Text("Save")
                    }
                }
            } else if (note.isBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "Save a mnemonic, nuance, or personal reminder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (!scaffoldText.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = {
                                haptics(KanjiHaptic.TAP)
                                draft = scaffoldText
                                editing = true
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.heightIn(min = 40.dp),
                        ) {
                            Text("Scaffold from components")
                        }
                    }
                }
            } else {
                Text(
                    note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }
    }
}
