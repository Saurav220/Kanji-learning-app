package com.kanjiforge.app.ui.progress

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.domain.ConfusionPair
import com.kanjiforge.app.domain.HeatmapCell
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.domain.DayForecast
import com.kanjiforge.app.domain.ForgeMilestoneBadge
import com.kanjiforge.app.domain.ForgeRank
import com.kanjiforge.app.domain.JlptMasterySummary
import com.kanjiforge.app.domain.ProgressState
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionActivity
import com.kanjiforge.app.domain.SessionRecord
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.TroubleKanjiItem
import com.kanjiforge.app.domain.formatSessionTimestamp
import com.kanjiforge.app.ui.components.EmptyMessage
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.HankoSealStamp
import com.kanjiforge.app.ui.components.KanjiGlyphBadge
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LocalSnackbarHostState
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
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import com.kanjiforge.app.ui.icons.KanjiIcons

class ProgressViewModel(private val studyCatalog: StudyCatalog) : ViewModel() {
    val uiState: StateFlow<ProgressState> = studyCatalog.observeProgress()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProgressState.Loading)

    suspend fun exportTroubleAnkiTsv(): String = studyCatalog.exportTroubleKanjiAnkiTsv()

    fun clearConfusions() {
        viewModelScope.launch { studyCatalog.clearConfusions() }
    }
}

@Composable
fun ProgressScreen(
    viewModel: ProgressViewModel,
    onPracticeTroubleKanji: () -> Unit = {},
    onOpenKanji: (Int) -> Unit = {},
    onOpenKanjiWall: () -> Unit = {},
    onOpenTwinDuel: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = LocalSnackbarHostState.current
    val scope = rememberCoroutineScope()
    val exportTroubleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/tab-separated-values"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val tsv = viewModel.exportTroubleAnkiTsv()
                    context.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(tsv.toByteArray(Charsets.UTF_8))
                    } ?: error("Could not open destination")
                }.isSuccess
                snackbarHostState?.showSnackbar(
                    if (ok) "Exported Trouble Kanji TSV." else "Could not export TSV.",
                    duration = SnackbarDuration.Short,
                )
            }
        }
    }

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
                            icon = KanjiIcons.Outlined.Schedule,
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
                            icon = KanjiIcons.Outlined.LocalFireDepartment,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Best streak",
                            value = "${current.longestStreakDays}d",
                            accent = MaterialTheme.colorScheme.secondary,
                            icon = KanjiIcons.Outlined.LocalFireDepartment,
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
                            icon = KanjiIcons.Outlined.BookmarkBorder,
                            modifier = Modifier.weight(1f),
                        )
                        MetricTile(
                            label = "Saved words",
                            value = current.favoriteWords.toString(),
                            accent = MaterialTheme.colorScheme.secondary,
                            icon = KanjiIcons.AutoMirrored.Outlined.MenuBook,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                if (current.milestoneBadges.isNotEmpty()) {
                    item(key = "progress-rank-badges") {
                        ForgeRankAndBadgesCard(
                            rank = current.forgeRank,
                            totalXp = current.totalXp,
                            bestComboEver = current.bestComboEver,
                            blitzBestScore = current.blitzBestScore,
                            radicalForgeSolved = current.radicalForgeSolved,
                            twinDuelWins = current.twinDuelWins,
                            badges = current.milestoneBadges,
                        )
                    }
                }
                if (current.forecastNext7Days.isNotEmpty()) {
                    item(key = "progress-forecast") {
                        ForecastCard(days = current.forecastNext7Days)
                    }
                }
                if (current.heatmap.isNotEmpty()) {
                    item(key = "progress-heatmap") {
                        ActivityHeatmapCard(cells = current.heatmap)
                    }
                }
                if (current.jlptMastery.isNotEmpty()) {
                    item(key = "progress-jlpt") {
                        JlptMasteryCard(
                            levels = current.jlptMastery,
                            onOpenKanjiWall = onOpenKanjiWall,
                        )
                    }
                }
                if (current.topConfusions.isNotEmpty()) {
                    item(key = "progress-confusions") {
                        ConfusedPairsCard(
                            pairs = current.topConfusions,
                            summaries = current.confusionSummaries,
                            onOpenKanji = onOpenKanji,
                            onDuelTwins = onOpenTwinDuel,
                            onClear = viewModel::clearConfusions,
                        )
                    }
                }
                if (current.troubleKanji.isNotEmpty()) {
                    item(key = "progress-trouble") {
                        TroubleKanjiCard(
                            items = current.troubleKanji,
                            totalCount = current.troubleKanjiCount,
                            onPractice = onPracticeTroubleKanji,
                            onExportTsv = { exportTroubleLauncher.launch("kanjiforge-trouble-kanji.tsv") },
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
                            icon = KanjiIcons.Outlined.History,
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
private fun JlptMasteryCard(
    levels: List<JlptMasterySummary>,
    onOpenKanjiWall: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(
                title = "JLPT mastery",
                badge = "21d+ learned",
                trailing = {
                    TextButton(onClick = {
                        haptics(KanjiHaptic.TAP)
                        onOpenKanjiWall()
                    }) {
                        Text("Kanji wall")
                    }
                },
            )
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
                            "${item.studied}/${item.total} studied · ${item.mature} learned",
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
    onExportTsv: () -> Unit,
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
                        KanjiIcons.Outlined.WarningAmber,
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onPractice()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text("Practice trouble")
                }
                OutlinedButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onExportTsv()
                    },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Text("Export TSV")
                }
            }
        }
    }
}

@Composable
private fun SessionRow(item: SessionRecord) {
    val colors = KanjiForgeTheme.colors
    val (icon, accent, modeLabel) = when (item.mode) {
        SessionMode.CARDS -> Triple(KanjiIcons.Outlined.AutoStories, colors.modeCardsAccent, "Flashcards")
        SessionMode.QUIZ -> Triple(KanjiIcons.Outlined.Quiz, colors.modeQuizAccent, SessionActivity.fromId(item.id)?.label ?: "Multiple choice")
        SessionMode.WRITING -> Triple(KanjiIcons.Outlined.Gesture, colors.modeWritingAccent, "Writing practice")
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

@Composable
private fun ActivityHeatmapCard(cells: List<HeatmapCell>) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    val weeks = cells.chunked(7)
    var selectedCell by remember(cells) { mutableStateOf<HeatmapCell?>(cells.lastOrNull { it.isToday }) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.getDefault()) }

    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionLabel(
                title = "16-week activity",
                badge = selectedCell?.let {
                    "${it.date.format(dateFormatter)} · ${it.count} rev"
                } ?: "${cells.count { it.count > 0 }} active days",
            )
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                weeks.forEach { week ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        week.forEach { cell ->
                            val fillColor = when (cell.level) {
                                0 -> colors.inactiveDayFill
                                1 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                2 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                                3 -> MaterialTheme.colorScheme.primary.copy(alpha = 0.75f)
                                else -> MaterialTheme.colorScheme.primary
                            }
                            val borderColor = when {
                                selectedCell?.date == cell.date -> MaterialTheme.colorScheme.onSurface
                                cell.isToday -> MaterialTheme.colorScheme.primary
                                else -> Color.Transparent
                            }
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(fillColor)
                                    .then(
                                        if (borderColor != Color.Transparent) {
                                            Modifier.border(1.dp, borderColor, RoundedCornerShape(3.dp))
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable {
                                        haptics(KanjiHaptic.TICK)
                                        selectedCell = cell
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
private fun ForgeRankAndBadgesCard(
    rank: ForgeRank,
    totalXp: Int,
    bestComboEver: Int,
    blitzBestScore: Int,
    radicalForgeSolved: Int,
    twinDuelWins: Int,
    badges: List<ForgeMilestoneBadge>,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    var selectedBadge by remember { mutableStateOf<ForgeMilestoneBadge?>(null) }
    val unlockedCount = badges.count { it.unlocked }

    ForgeCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            SectionLabel(
                title = "Craft rank & hanko seals",
                badge = "$unlockedCount/${badges.size}",
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = rank.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "$totalXp XP",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                ForgeProgressBar(progress = rank.progressForXp(totalXp), height = 6.dp)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                listOf(
                    "Best combo" to "${bestComboEver}×",
                    "Blitz" to blitzBestScore.toString(),
                    "Forged" to radicalForgeSolved.toString(),
                    "Duels" to twinDuelWins.toString(),
                ).forEach { (label, value) ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                badges.chunked(5).forEach { row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        row.forEach { badge ->
                            val isSelected = selectedBadge?.id == badge.id
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        haptics(KanjiHaptic.TICK)
                                        selectedBadge = badge
                                    }
                                    .padding(vertical = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (badge.unlocked) {
                                    HankoSealStamp(
                                        kanji = badge.sealKanji,
                                        color = if (isSelected) colors.ratingGood else MaterialTheme.colorScheme.primary,
                                        size = 50.dp,
                                        animateEntrance = false,
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(46.dp)
                                            .border(
                                                1.dp,
                                                if (isSelected) MaterialTheme.colorScheme.onSurfaceVariant else colors.cardBorder,
                                                RoundedCornerShape(9.dp),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = badge.sealKanji,
                                            fontFamily = FontFamily.Serif,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            selectedBadge?.let { badge ->
                HorizontalDivider(
                    thickness = 0.6.dp,
                    color = colors.dockBorder.copy(alpha = 0.55f),
                )
                Text(
                    text = "${badge.sealKanji} ${badge.title} — ${badge.requirement}" +
                        if (badge.unlocked) " (Unlocked)" else " (Locked)",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (badge.unlocked) colors.ratingGood else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConfusedPairsCard(
    pairs: List<ConfusionPair>,
    summaries: Map<String, KanjiSummary>,
    onOpenKanji: (Int) -> Unit,
    onDuelTwins: () -> Unit,
    onClear: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionLabel(
                title = "Most confused pairs",
                badge = pairs.size.toString(),
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = {
                            haptics(KanjiHaptic.TAP)
                            onDuelTwins()
                        }) {
                            Text("Duel twins")
                        }
                        TextButton(onClick = {
                            haptics(KanjiHaptic.TAP)
                            onClear()
                        }) {
                            Text("Clear")
                        }
                    }
                },
            )
            Text(
                "Kanji you recently mixed up during Multiple-Choice quizzes. Tap either character to inspect.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pairs.forEach { pair ->
                    val targetCode = summaries[pair.targetChar]?.code
                    val confusedCode = summaries[pair.confusedChar]?.code
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                onClick = { if (targetCode != null) onOpenKanji(targetCode) },
                                enabled = targetCode != null,
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Text(
                                    pair.targetChar,
                                    fontFamily = FontFamily.Serif,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Icon(
                                KanjiIcons.Outlined.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Surface(
                                onClick = { if (confusedCode != null) onOpenKanji(confusedCode) },
                                enabled = confusedCode != null,
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Text(
                                    pair.confusedChar,
                                    fontFamily = FontFamily.Serif,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                            Text(
                                "×${pair.count}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }
                }
            }
        }
    }
}
