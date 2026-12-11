package com.kanjiforge.app.ui.progress

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.domain.DayForecast
import com.kanjiforge.app.domain.JlptMasterySummary
import com.kanjiforge.app.domain.ProgressState
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionRecord
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.TroubleKanjiItem
import com.kanjiforge.app.domain.formatSessionTimestamp
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.KanjiGlyphBadge
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.MetricTile
import com.kanjiforge.app.ui.components.ModeIconBadge
import com.kanjiforge.app.ui.components.ScreenHeading
import com.kanjiforge.app.ui.components.SectionLabel
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlin.math.roundToInt

class ProgressViewModel(studyCatalog: StudyCatalog) : ViewModel() {
    val uiState: StateFlow<ProgressState> = studyCatalog.observeProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressState.Loading)
}

@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    onPracticeTroubleKanji: () -> Unit = {},
    onOpenKanji: (Int) -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            ScreenHeading(
                "YOUR PROGRESS",
                "Small steps add up",
                "Review history lives locally and can be exported from Settings.",
            )
        }
        when (val current = state) {
            ProgressState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }
            is ProgressState.Ready -> {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "Due now",
                            value = (current.dueKanji + current.dueWords).toString(),
                            accent = MaterialTheme.colorScheme.tertiary,
                            icon = Icons.Outlined.Schedule,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Reviewed today",
                            value = current.reviewedToday.toString(),
                            accent = MaterialTheme.colorScheme.primary,
                            icon = Icons.Outlined.CheckCircle,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "Streak",
                            value = "${current.currentStreakDays}d",
                            accent = MaterialTheme.colorScheme.primary,
                            icon = Icons.Outlined.LocalFireDepartment,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Best streak",
                            value = "${current.longestStreakDays}d",
                            accent = MaterialTheme.colorScheme.secondary,
                            icon = Icons.Outlined.LocalFireDepartment,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            label = "Saved kanji",
                            value = current.favoriteKanji.toString(),
                            accent = MaterialTheme.colorScheme.secondary,
                            icon = Icons.Outlined.BookmarkBorder,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Saved words",
                            value = current.favoriteWords.toString(),
                            accent = MaterialTheme.colorScheme.secondary,
                            icon = Icons.AutoMirrored.Outlined.MenuBook,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (current.forecastNext7Days.isNotEmpty()) {
                    item(key = "progress-forecast") {
                        ForecastCard(days = current.forecastNext7Days)
                    }
                }
                if (current.jlptMastery.isNotEmpty()) {
                    item(key = "progress-jlpt") {
                        JlptMasteryCard(levels = current.jlptMastery)
                    }
                }
                if (current.troubleKanji.isNotEmpty()) {
                    item(key = "progress-trouble") {
                        TroubleKanjiCard(
                            items = current.troubleKanji,
                            totalCount = current.troubleKanjiCount,
                            onPractice = onPracticeTroubleKanji,
                            onOpenKanji = onOpenKanji,
                        )
                    }
                }
                item {
                    SectionLabel(
                        title = "Recent sessions",
                        badge = current.sessions.size.toString(),
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                if (current.sessions.isEmpty()) {
                    item {
                        EmptyMessage(
                            title = "No sessions yet",
                            message = "Your completed study sessions will appear here.",
                            icon = Icons.Outlined.History,
                        )
                    }
                } else {
                    items(current.sessions, key = { it.id }, contentType = { "session-row" }) { item -> SessionRow(item) }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ForecastCard(days: List<DayForecast>) {
    val maxDue = days.maxOfOrNull { it.dueCount }?.coerceAtLeast(1) ?: 1
    val total7Days = days.sumOf { it.dueCount }
    val colors = KanjiForgeTheme.colors

    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(
                title = "7-day review forecast",
                badge = "$total7Days due",
            )
            Row(
                modifier = Modifier.fillMaxWidth().height(92.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                days.forEach { day ->
                    val fraction = if (day.dueCount == 0) 0f else (day.dueCount.toFloat() / maxDue).coerceIn(0.15f, 1f)
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            day.dueCount.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (day.dueCount > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.progressTrack),
                            contentAlignment = Alignment.BottomCenter,
                        ) {
                            if (fraction > 0f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height((48 * fraction).dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                        Text(
                            day.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun JlptMasteryCard(levels: List<JlptMasterySummary>) {
    val colors = KanjiForgeTheme.colors
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(title = "JLPT mastery", badge = "21d+ mature")
            levels.forEach { item ->
                val tint = colors.jlptColor(item.level)
                val studiedFraction = if (item.total > 0) item.studied.toFloat() / item.total else 0f
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "JLPT N${item.level}",
                            style = MaterialTheme.typography.labelLarge,
                            color = tint,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "${item.studied}/${item.total} studied · ${item.mature} mature",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    ForgeProgressBar(
                        progress = studiedFraction,
                        height = 5.dp,
                        color = tint,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TroubleKanjiCard(
    items: List<TroubleKanjiItem>,
    totalCount: Int,
    onPractice: () -> Unit,
    onOpenKanji: (Int) -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(
                title = "Trouble kanji",
                badge = "$totalCount flagged",
                trailing = {
                    Icon(
                        Icons.Outlined.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                    )
                },
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items.forEach { item ->
                    Surface(
                        onClick = {
                            haptics(KanjiHaptic.TAP)
                            onOpenKanji(item.code)
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            KanjiGlyphBadge(glyph = item.character, size = 32.dp)
                            Column {
                                Text(
                                    item.meaning.ifBlank { item.character },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                )
                                Text(
                                    "${item.lapses} lapses",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
            Button(
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    onPractice()
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) {
                Text("Practice trouble kanji")
            }
        }
    }
}

@Composable
private fun SessionRow(item: SessionRecord) {
    val colors = KanjiForgeTheme.colors
    val (icon, accent, modeLabel) = when (item.mode) {
        SessionMode.CARDS -> Triple(Icons.Outlined.AutoStories, colors.modeCardsAccent, "Flashcards")
        SessionMode.QUIZ -> Triple(Icons.Outlined.Quiz, colors.modeQuizAccent, "Multiple choice")
        SessionMode.WRITING -> Triple(Icons.Outlined.Gesture, colors.modeWritingAccent, "Writing practice")
    }
    val accuracy = if (item.total > 0) ((item.correct.toFloat() / item.total) * 100f).roundToInt() else 0

    ForgeCard {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ModeIconBadge(icon = icon, accent = accent, size = 42.dp)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(modeLabel, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(
                    "${item.correct} of ${item.total} · ${formatSessionTimestamp(item.finishedAt)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MetaPill(
                text = "$accuracy%",
                containerColor = accent.copy(alpha = 0.16f),
                contentColor = accent,
            )
        }
    }
}
