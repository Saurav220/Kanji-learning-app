package com.kanjiforge.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kanjiforge.app.domain.KanjiMasteryTier
import com.kanjiforge.app.domain.QuickInspectKanji
import com.kanjiforge.app.ui.theme.KanjiForgeTheme

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickInspectKanjiSheet(
    item: QuickInspectKanji,
    onDismiss: () -> Unit,
    onToggleFavorite: () -> Unit,
    onPracticeNow: (Int) -> Unit,
    onOpenFullEntry: (Int) -> Unit,
) {
    val detail = item.detail
    val summary = detail.summary
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    val spoken = (detail.on + detail.kun).firstOrNull().orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Text(
                        text = summary.character,
                        fontFamily = FontFamily.Serif,
                        fontSize = 48.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = summary.meaning.ifBlank { detail.translation.ifBlank { summary.character } },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        val tierColor = when (item.tier) {
                            KanjiMasteryTier.MATURE -> colors.ratingGood
                            KanjiMasteryTier.YOUNG -> colors.modeWritingAccent
                            KanjiMasteryTier.LEARNING -> colors.modeQuizAccent
                            KanjiMasteryTier.TROUBLE -> MaterialTheme.colorScheme.error
                            KanjiMasteryTier.SUSPENDED -> MaterialTheme.colorScheme.onSurfaceVariant
                            KanjiMasteryTier.UNSEEN -> MaterialTheme.colorScheme.primary
                        }
                        MetaPill(
                            text = item.tier.label,
                            containerColor = tierColor.copy(alpha = 0.16f),
                            contentColor = tierColor,
                        )
                        summary.jlpt?.let {
                            val jc = colors.jlptColor(it)
                            MetaPill("JLPT N$it", containerColor = jc.copy(alpha = 0.16f), contentColor = jc)
                        }
                        summary.strokeCount?.let { MetaPill("$it strokes") }
                    }
                    if (!item.dueText.isNullOrBlank()) {
                        Text(
                            item.dueText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = {
                    haptics(KanjiHaptic.TICK)
                    onToggleFavorite()
                }) {
                    Icon(
                        imageVector = if (item.isSaved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        contentDescription = if (item.isSaved) "Remove bookmark" else "Save kanji",
                        tint = if (item.isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (detail.on.isNotEmpty() || detail.kun.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ReadingChipRow(
                        on = detail.on,
                        kun = detail.kun,
                        modifier = Modifier.weight(1f),
                    )
                    if (spoken.isNotBlank()) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        ) {
                            JapaneseSpeechButton(text = spoken, contentDescription = "Speak reading")
                        }
                    }
                }
            }

            if (detail.words.isNotEmpty()) {
                val topWords = detail.words.take(3).joinToString(" · ") { w ->
                    val form = w.forms.firstOrNull().orEmpty()
                    val gloss = w.glosses.firstOrNull().orEmpty()
                    if (gloss.isNotBlank()) "$form ($gloss)" else form
                }
                if (topWords.isNotBlank()) {
                    Text(
                        text = "Words: $topWords",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onPracticeNow(summary.code)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Practice")
                }
                Button(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onOpenFullEntry(summary.code)
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Full entry")
                }
            }
        }
    }
}
