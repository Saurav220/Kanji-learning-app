package com.kanjiforge.app.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.foundation.layout.BoxWithConstraints
import com.kanjiforge.app.domain.studyLabel
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.kanjiforge.app.R
import com.kanjiforge.app.domain.DailyForgeQuest
import com.kanjiforge.app.domain.DailyQuestKind
import com.kanjiforge.app.domain.GradedReadingLevelProgress
import com.kanjiforge.app.domain.GuidedStudyMetrics
import com.kanjiforge.app.domain.KanjiMasteryTier
import com.kanjiforge.app.domain.RecentActivityEntry
import com.kanjiforge.app.domain.RecentActivityKind
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.StreakMapDay
import com.kanjiforge.app.domain.StreakMapState
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.TanukiVoiceEngine
import com.kanjiforge.app.domain.TodayDashboardState
import com.kanjiforge.app.domain.UpcomingDaySlot
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.ForgeSoundCue
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LivingTanukiAvatar
import com.kanjiforge.app.ui.components.LocalSoundPlayer
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.kanjiforge.app.ui.icons.KanjiIcons
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.flowOn

class TodayViewModel(private val studyCatalog: StudyCatalog) : ViewModel() {
    val uiState: StateFlow<TodayDashboardState> = studyCatalog.observeTodayDashboard()
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayDashboardState.Loading)

    init {
        viewModelScope.launch {
            runCatching { studyCatalog.ensureStreakShieldApplied() }
        }
    }

    fun resumeFromVacation() {
        viewModelScope.launch {
            studyCatalog.setVacationMode(false)
        }
    }

    fun updateDailyNew(limit: Int) {
        viewModelScope.launch {
            studyCatalog.updateDailyNew(limit)
        }
    }
}

@Composable
fun TodayScreen(
    viewModel: TodayViewModel,
    onRecall: () -> Unit,
    onStart: (SessionMode, Boolean) -> Unit,
    onKana: () -> Unit,
    onBeginnerKanji: () -> Unit,
    onProgress: () -> Unit,
    onReviewDueWords: () -> Unit = {},
    onSentenceReader: (Int) -> Unit = {},
    onCharacter: (Int) -> Unit,
    onKanjiWall: () -> Unit = {},
    onSettings: () -> Unit = {},
    onOpenRecentActivity: (RecentActivityEntry) -> Unit = {},
    onOpenBlitz: () -> Unit = {},
    onOpenRadicalForge: () -> Unit = {},
    onOpenTwinDuel: () -> Unit = {},
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    when (val current = state) {
        TodayDashboardState.Loading -> {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }
        is TodayDashboardState.Ready -> {
            TodayReadyContent(
                state = current,
                onRecall = onRecall,
                onStart = onStart,
                onKana = onKana,
                onBeginnerKanji = onBeginnerKanji,
                onProgress = onProgress,
                onReviewDueWords = onReviewDueWords,
                onSentenceReader = onSentenceReader,
                onCharacter = onCharacter,
                onKanjiWall = onKanjiWall,
                onSettings = onSettings,
                onOpenRecentActivity = onOpenRecentActivity,
                onOpenBlitz = onOpenBlitz,
                onOpenRadicalForge = onOpenRadicalForge,
                onOpenTwinDuel = onOpenTwinDuel,
                onUpdateDailyNew = viewModel::updateDailyNew,
                onResumeVacation = viewModel::resumeFromVacation,
            )
        }
    }
}

@Composable
private fun TodayReadyContent(
    state: TodayDashboardState.Ready,
    onRecall: () -> Unit,
    onStart: (SessionMode, Boolean) -> Unit,
    onKana: () -> Unit,
    onBeginnerKanji: () -> Unit,
    onProgress: () -> Unit,
    onReviewDueWords: () -> Unit,
    onSentenceReader: (Int) -> Unit,
    onCharacter: (Int) -> Unit,
    onKanjiWall: () -> Unit,
    onSettings: () -> Unit,
    onOpenRecentActivity: (RecentActivityEntry) -> Unit,
    onOpenBlitz: () -> Unit,
    onOpenRadicalForge: () -> Unit,
    onOpenTwinDuel: () -> Unit,
    onUpdateDailyNew: (Int) -> Unit,
    onResumeVacation: () -> Unit,
) {
    val uiPrefs = LocalContext.current.applicationContext
        .getSharedPreferences("kanjiforge_ui", android.content.Context.MODE_PRIVATE)
    var showIntroCard by remember { mutableStateOf(!uiPrefs.getBoolean("intro_card_dismissed", false)) }
    var selectedLevelNumber by rememberSaveable { mutableIntStateOf(1) }
    var showGuidedInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showQuickSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showGradedLevelDialog by rememberSaveable { mutableStateOf(false) }

    val gradedLevels = state.gradedReadingLevels.ifEmpty {
        GuidedStudyMetrics.computeGradedReadingLevels(emptyMap(), emptySet())
    }
    val selectedGradedLevel = gradedLevels.firstOrNull { it.levelNumber == selectedLevelNumber }
        ?: gradedLevels.first()

    val cardModifier = Modifier.fillMaxWidth()

    // Size lanes from the actual window constraints so dragging a WSA edge reflows Home.
    LazyVerticalGrid(
        columns = GridCells.Adaptive(370.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (state.vacationMode) {
            item(key = "vacation-banner", contentType = "vacation-banner", span = { GridItemSpan(maxLineSpan) }) {
                Box(cardModifier) {
                    VacationModeBanner(onResume = onResumeVacation)
                }
            }
        }
        item(key = "streak-map-card", contentType = "streak-map-card") {
            Box(cardModifier) {
                StreakMapCard(
                    streakMap = state.streakMap,
                    streakShields = state.streakShields,
                )
            }
        }
        item(key = "guided-study-card", contentType = "guided-study-card") {
            Box(cardModifier) {
                GuidedStudyCard(
                    onRecall = onRecall,
                    onProgress = onProgress,
                    state = state,
                    onOpenInfo = { showGuidedInfoDialog = true },
                    onOpenQuickSettings = { showQuickSettingsDialog = true },
                    onStartMain = { onStart(SessionMode.CARDS, state.dueKanji > 0) },
                    onQuickQuiz = { onStart(SessionMode.QUIZ, false) },
                )
            }
        }
        item(key = "forge-dojo-card", contentType = "forge-dojo-card") {
            Box(cardModifier) {
                ForgeDojoCard(
                    blitzBestScore = state.blitzBestScore,
                    radicalForgeSolved = state.radicalForgeSolved,
                    confusionCount = state.confusionCount,
                    onOpenBlitz = onOpenBlitz,
                    onOpenRadicalForge = onOpenRadicalForge,
                    onOpenTwinDuel = onOpenTwinDuel,
                )
            }
        }
        if (state.recentActivities.isNotEmpty()) {
            item(key = "recent-activity-card", contentType = "recent-activity-card") {
                Box(cardModifier) {
                    RecentActivityCard(
                        entries = state.recentActivities,
                        onOpen = onOpenRecentActivity,
                    )
                }
            }
        }
        item(key = "kanji-progress") {
            KanjiProgressCard(state.trackedKanji, onCharacter, onKanjiWall)
        }
        if (state.dailyQuests.isNotEmpty()) {
            item(key = "daily-quests-card", contentType = "daily-quests-card") {
                Box(cardModifier) {
                    DailyForgeQuestsCard(
                        quests = state.dailyQuests,
                        recallLabel = when {
                            state.recallPlan.size == 0 -> "Kanji Blitz"
                            state.recallPlan.practiceOnly -> "Free practice"
                            else -> "Daily recall"
                        },
                        onLaunchQuest = { kind ->
                            when (kind) {
                                DailyQuestKind.CARDS -> if (state.recallPlan.size > 0) onRecall() else onOpenBlitz()
                                DailyQuestKind.COMBO -> onOpenBlitz()
                                DailyQuestKind.CRAFT -> onOpenRadicalForge()
                            }
                        },
                    )
                }
            }
        }
        if (showIntroCard && state.showBeginnerPrompt) {
            item(key = "intro-card", contentType = "intro-card") {
                Box(cardModifier) {
                    NewToJapaneseCard(
                        onKana = onKana,
                        onBeginnerKanji = onBeginnerKanji,
                        onDismiss = {
                            showIntroCard = false
                            uiPrefs.edit().putBoolean("intro_card_dismissed", true).apply()
                        },
                    )
                }
            }
        }
        item(key = "graded-reading-card", contentType = "graded-reading-card") {
            Box(cardModifier) {
                GradedReadingSetsCard(
                    selected = selectedGradedLevel,
                    onSelectLevel = { showGradedLevelDialog = true },
                    onStudy = { onSentenceReader(selectedGradedLevel.jlptLevel) },
                )
            }
        }
        if (state.dueWords > 0) {
            item(key = "due-words-card", contentType = "due-words-card") {
                Box(cardModifier) {
                    DueWordsActionCard(
                        dueWords = state.dueWords,
                        onReviewDueWords = onReviewDueWords,
                    )
                }
            }
        }
    }

    if (showGuidedInfoDialog) {
        GuidedStudyInfoDialog(
            state = state,
            onDismiss = { showGuidedInfoDialog = false },
            onOpenProgress = {
                showGuidedInfoDialog = false
                onProgress()
            },
        )
    }

    if (showQuickSettingsDialog) {
        GuidedStudyQuickSettingsDialog(
            dailyNew = state.dailyNew,
            onSelectDailyNew = onUpdateDailyNew,
            onOpenProgress = {
                showQuickSettingsDialog = false
                onProgress()
            },
            onOpenSettings = {
                showQuickSettingsDialog = false
                onSettings()
            },
            onDismiss = { showQuickSettingsDialog = false },
        )
    }

    if (showGradedLevelDialog) {
        GradedLevelPickerDialog(
            levels = gradedLevels,
            selectedLevelNumber = selectedGradedLevel.levelNumber,
            onSelect = { levelNumber ->
                selectedLevelNumber = levelNumber
                showGradedLevelDialog = false
            },
            onDismiss = { showGradedLevelDialog = false },
        )
    }
}

@Composable
private fun VacationModeBanner(onResume: () -> Unit) {
    val haptics = rememberKanjiHaptics()
    ForgeCard(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f),
        borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(KanjiIcons.Outlined.PauseCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Column(Modifier.weight(1f)) {
                    Text("Vacation mode active", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Scheduled reviews are paused. Resuming shifts all due dates forward for time away.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    haptics(KanjiHaptic.CONFIRM)
                    onResume()
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
            ) {
                Text("Resume & shift schedule")
            }
        }
    }
}

@Composable
private fun NewToJapaneseCard(
    onKana: () -> Unit,
    onBeginnerKanji: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    ForgeCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 14.dp, top = 16.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "New to Japanese?",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onDismiss()
                    },
                    modifier = Modifier.size(32.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "Hide introduction",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Text(
                text = "Start with hiragana and katakana to read the sounds in each example, or explore the N5 kanji.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onKana()
                    },
                ) {
                    Text(
                        text = "Kana charts",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                TextButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onBeginnerKanji()
                    },
                ) {
                    Text(
                        text = "Beginner kanji",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun StreakMapCard(
    streakMap: StreakMapState,
    streakShields: Int = 0,
) {
    val haptics = rememberKanjiHaptics()
    val days = streakMap.days
    if (days.isEmpty()) return

    var selectedIndex by rememberSaveable(days.size) { mutableIntStateOf(days.lastIndex) }
    val safeIndex = selectedIndex.coerceIn(days.indices)
    val selectedDay: StreakMapDay = days[safeIndex]
    val dateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.US) }
    val rows = remember(days) { days.chunked(7) }

    ForgeCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text("Study history · 4 weeks", style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = if (streakMap.currentStreakDays == 1) "1 day" else "${streakMap.currentStreakDays} days",
                        fontFamily = FontFamily.Serif,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Current streak",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = streakMap.lastStudiedLabel,
                        fontFamily = FontFamily.Serif,
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Last studied",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                rows.forEachIndexed { rowIdx, week ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        week.forEachIndexed { colIdx, day ->
                            val absoluteIdx = rowIdx * 7 + colIdx
                            val isSelected = absoluteIdx == safeIndex
                            val circleColor = when {
                                isSelected -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.28f)
                                day.isShielded -> MaterialTheme.colorScheme.tertiaryContainer
                                day.hasActivity -> MaterialTheme.colorScheme.surfaceContainerHighest
                                else -> MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.65f)
                            }
                            val borderMod = when {
                                isSelected -> Modifier.border(1.5.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                                day.isShielded -> Modifier.border(1.2.dp, MaterialTheme.colorScheme.tertiary, CircleShape)
                                else -> Modifier
                            }
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(circleColor)
                                    .then(borderMod)
                                    .clickable {
                                        haptics(KanjiHaptic.TICK)
                                        selectedIndex = absoluteIdx
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (day.isShielded) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.tertiary),
                                    )
                                } else if (day.hasActivity) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.secondary),
                                    )
                                } else if (day.isToday) {
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = selectedDay.date.format(dateFormatter),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val shieldSuffix = if (streakShields > 0) {
                    " · $streakShields shield${if (streakShields == 1) "" else "s"}"
                } else {
                    ""
                }
                Text(
                    text = GuidedStudyMetrics.formatStreakDaySummary(selectedDay) + shieldSuffix,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selectedDay.hasActivity || selectedDay.isShielded) {
                        MaterialTheme.colorScheme.secondary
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

@Composable
private fun KanjiProgressCard(
    tracked: Map<String, KanjiMasteryTier>,
    onCharacter: (Int) -> Unit,
    onWall: () -> Unit,
) {
    val groups = remember(tracked) { tracked.entries.groupBy { it.value } }
    ForgeCard {
        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Your kanji", Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
                TextButton(onClick = onWall) { Text("View all") }
            }
            Text(if (tracked.isEmpty()) "Finish a round to see your first kanji here."
                else "Tap a recent kanji to see its history.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            for (tier in listOf(KanjiMasteryTier.TROUBLE, KanjiMasteryTier.LEARNING,
                KanjiMasteryTier.YOUNG, KanjiMasteryTier.MATURE)) {
                val entries = groups[tier].orEmpty()
                val tint = when (tier) {
                    KanjiMasteryTier.MATURE -> KanjiForgeTheme.colors.ratingGood
                    KanjiMasteryTier.TROUBLE -> MaterialTheme.colorScheme.error
                    KanjiMasteryTier.YOUNG -> com.kanjiforge.app.ui.progress.buildingColor()
                    else -> KanjiForgeTheme.colors.modeQuizAccent
                }
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                    val slots = ((maxWidth.value - 130f) / 48f).toInt().coerceIn(1, 8)
                    Row(Modifier.fillMaxWidth().heightIn(min = 38.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${tier.studyLabel} · ${entries.size}", Modifier.weight(1f), color = tint,
                            style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        entries.take(slots).forEach { entry ->
                            Box(Modifier.size(48.dp).clickable { onCharacter(entry.key.codePointAt(0)) },
                                contentAlignment = Alignment.Center) {
                                Text(entry.key, fontSize = 24.sp, lineHeight = 32.sp)
                            }
                        }
                    }
                }
            }
            HorizontalDivider()
            Text("Learned means your review interval reached 21 days and the kanji isn’t flagged for practice.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun GuidedStudyCard(
    onRecall: () -> Unit,
    onProgress: () -> Unit,
    state: TodayDashboardState.Ready,
    onOpenInfo: () -> Unit,

    onOpenQuickSettings: () -> Unit,
    onStartMain: () -> Unit,
    onQuickQuiz: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val sound = LocalSoundPlayer.current
    val plan = state.recallPlan
    var expanded by rememberSaveable { mutableStateOf(false) }
    val level = state.guidedLevel
    var petTapCount by remember { mutableIntStateOf(0) }
    val questsRemaining = state.dailyQuests.count { !it.completed }
    val hourOfDay = remember { LocalTime.now().hour }
    val (tanukiMood, bubbleText) = remember(
        hourOfDay,
        state.dueKanji,
        state.remainingNew,
        state.streakMap.currentStreakDays,
        questsRemaining,
        state.shieldedYesterday,
        petTapCount,
    ) {
        TanukiVoiceEngine.homeGreeting(
            hourOfDay = hourOfDay,
            dueKanji = state.dueKanji,
            remainingNew = state.remainingNew,
            streakDays = state.streakMap.currentStreakDays,
            questsRemaining = questsRemaining,
            shieldedYesterday = state.shieldedYesterday,
            petTapCount = petTapCount,
        )
    }

    ForgeCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LivingTanukiAvatar(
                    mood = tanukiMood,
                    size = 58.dp,
                    onPet = {
                        petTapCount += 1
                        sound.play(ForgeSoundCue.CARD_FLIP)
                        haptics(KanjiHaptic.TICK)
                    },
                )
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        when {
                            plan.size == 0 -> "Guided study"
                            plan.practiceOnly -> "Free practice"
                            else -> "Daily recall"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        when {
                            petTapCount > 0 || plan.size == 0 -> bubbleText
                            plan.practiceOnly -> state.nextReviewLabel ?: "Review dates stay the same"
                            plan.dueCount == 0 -> "${plan.size} new kanji"
                            plan.newCharacters.isEmpty() -> "${state.dueKanji} due · ${plan.size} in this round"
                            else -> "${plan.dueCount} due · ${plan.newCharacters.size} new"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onOpenQuickSettings) {
                    Icon(Icons.Outlined.Settings, contentDescription = "Guided study quick settings")
                }
            }
            if (plan.size > 0) {
                Text(if (plan.practiceOnly) "Practice without changing review dates."
                    else "Choose each meaning, then write the kanji from memory.",
                    style = MaterialTheme.typography.bodyMedium)
                Button(
                    onClick = { haptics(KanjiHaptic.TAP); onRecall() },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp),
                ) {
                    Text(if (plan.practiceOnly) "Practice ${plan.size} kanji" else "Start recall · ${plan.size} kanji",
                        style = MaterialTheme.typography.titleMedium)
                }
            }
            if (state.dueKanji > 0 || state.remainingNew > 0) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = onStartMain, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(8.dp)) {
                        Text("Flashcards", color = MaterialTheme.colorScheme.onSurface)
                    }
                    OutlinedButton(onClick = onQuickQuiz, modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp), contentPadding = PaddingValues(8.dp)) {
                        Text("Quick quiz", color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            // Rank, Level & XP progress bar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "${state.forgeRank.englishTitle} · ${level.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = "${level.xpToNextLevel} XP to next",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ForgeProgressBar(progress = level.levelProgress, height = 6.dp)
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { expanded = !expanded }, modifier = Modifier.weight(1f)) {
                    Text(if (expanded) "Hide details" else "Study details", textAlign = TextAlign.Center)
                }
                TextButton(onClick = onProgress, modifier = Modifier.weight(1f)) {
                    Text("My progress", textAlign = TextAlign.Center)
                }
            }
            if (expanded) {
                // 7-day Japanese weekday schedule
                if (state.upcomingSchedule.isNotEmpty()) {
                    UpcomingScheduleRow(schedule = state.upcomingSchedule)
                }

                TextButton(onClick = onOpenInfo) { Text("How guided study works") }
            }
        }
    }
}

@Composable
private fun UpcomingScheduleRow(schedule: List<UpcomingDaySlot>) {
    val colors = KanjiForgeTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        schedule.forEach { slot ->
            val labelColor = when {
                slot.isSunday -> MaterialTheme.colorScheme.primary
                slot.isSaturday -> MaterialTheme.colorScheme.secondary
                slot.isToday -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            val circleColor = when {
                slot.dueCount > 0 && slot.isToday -> colors.activeDayFill
                else -> colors.inactiveDayFill
            }
            val countColor = when {
                slot.dueCount > 0 && slot.isToday -> colors.onActiveDayFill
                slot.dueCount > 0 -> MaterialTheme.colorScheme.onSurface
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = slot.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = labelColor,
                    fontWeight = if (slot.isToday) FontWeight.SemiBold else FontWeight.Normal,
                    maxLines = 1,
                )
                Surface(
                    modifier = Modifier.defaultMinSize(minWidth = 36.dp, minHeight = 36.dp),
                    shape = CircleShape,
                    color = circleColor,
                    border = if (slot.isToday) BorderStroke(1.dp, colors.cardBorder) else null,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (slot.dueCount == 0) "-" else slot.dueCount.toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = countColor,
                            fontWeight = if (slot.dueCount > 0) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GradedReadingSetsCard(
    selected: GradedReadingLevelProgress,
    onSelectLevel: () -> Unit,
    onStudy: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    ForgeCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = "Graded Reading Sets",
                style = MaterialTheme.typography.titleLarge,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = selected.title,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${selected.percentRead}% read",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ForgeProgressBar(progress = selected.progress, height = 4.dp)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onSelectLevel()
                    },
                ) {
                    Text(
                        text = "SELECT LEVEL",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                TextButton(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onStudy()
                    },
                ) {
                    Text(
                        text = "STUDY",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun RecentActivityCard(
    entries: List<RecentActivityEntry>,
    onOpen: (RecentActivityEntry) -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    val haptics = rememberKanjiHaptics()
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }

    ForgeCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text("Study sets", Modifier.padding(start = 16.dp, top = 16.dp),
                style = MaterialTheme.typography.titleMedium, fontFamily = FontFamily.Serif)
            entries.forEachIndexed { index, entry ->
                if (index > 0) {
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 0.75.dp,
                        color = colors.dockBorder.copy(alpha = 0.55f),
                    )
                }
                val badgeBackground = when (entry.kind) {
                    RecentActivityKind.RADICALS -> MaterialTheme.colorScheme.tertiary
                    RecentActivityKind.KANA -> MaterialTheme.colorScheme.secondary
                    RecentActivityKind.STUDY_DECK -> entry.level?.let { colors.jlptColor(it) } ?: MaterialTheme.colorScheme.primary
                    RecentActivityKind.WORD_DECK -> entry.level?.let { colors.jlptColor(it) } ?: colors.modeQuizAccent
                    RecentActivityKind.COLLECTION -> colors.modeCardsAccent
                }
                val badgeTextColor = if (badgeBackground.luminance() > 0.5f) Color(0xFF1A1714) else Color(0xFFF5F2EC)
                val subtitle = GuidedStudyMetrics.formatRecentActivitySubtitle(
                    totalStudyMillis = entry.totalStudyMillis,
                    lastVisitedAt = entry.lastVisitedAt,
                    today = today,
                    zone = zone,
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            haptics(KanjiHaptic.TICK)
                            onOpen(entry)
                        }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(badgeBackground),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = entry.badge,
                            color = badgeTextColor,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = entry.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "${entry.itemCount} items",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyForgeQuestsCard(
    quests: List<DailyForgeQuest>,
    recallLabel: String,
    onLaunchQuest: (DailyQuestKind) -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    val completedCount = quests.count { it.completed }
    val allDone = completedCount == quests.size && quests.isNotEmpty()

    ForgeCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Daily Forge Quests",
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (allDone) "Complete · +100 bonus XP" else "$completedCount / ${quests.size}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Medium,
                    color = if (allDone) colors.ratingGood else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            quests.forEachIndexed { idx, quest ->
                if (idx > 0) {
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = colors.dockBorder.copy(alpha = 0.45f),
                    )
                }
                val icon = when {
                    quest.completed -> Icons.Outlined.CheckCircle
                    quest.kind == DailyQuestKind.CARDS -> KanjiIcons.Outlined.AutoStories
                    quest.kind == DailyQuestKind.COMBO -> KanjiIcons.Outlined.LocalFireDepartment
                    else -> KanjiIcons.Outlined.Bolt
                }
                val iconTint = if (quest.completed) colors.ratingGood else MaterialTheme.colorScheme.onSurfaceVariant
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = !quest.completed) {
                            haptics(KanjiHaptic.TAP)
                            onLaunchQuest(quest.kind)
                        }
                        .padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = quest.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (quest.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "+${quest.rewardXp} XP",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (quest.completed) colors.ratingGood else MaterialTheme.colorScheme.primary,
                            )
                        }
                        if (!quest.completed) {
                            val destination = when (quest.kind) {
                                DailyQuestKind.CARDS -> recallLabel
                                DailyQuestKind.COMBO -> "Kanji Blitz"
                                DailyQuestKind.CRAFT -> "Radical Forge"
                            }
                            Text("Open $destination", style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ForgeProgressBar(
                                progress = quest.progress,
                                height = 4.dp,
                                color = if (quest.completed) colors.ratingGood else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = "${quest.current}/${quest.target}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ForgeDojoCard(
    blitzBestScore: Int,
    radicalForgeSolved: Int,
    confusionCount: Int,
    onOpenBlitz: () -> Unit,
    onOpenRadicalForge: () -> Unit,
    onOpenTwinDuel: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    ForgeCard {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Arcade Dojo",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
            )
            DojoListRow(
                icon = KanjiIcons.Outlined.Bolt,
                iconTint = MaterialTheme.colorScheme.primary,
                title = "Kanji Blitz",
                subtitle = "60-second speed recall",
                trailing = if (blitzBestScore > 0) "Best $blitzBestScore" else null,
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    onOpenBlitz()
                },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.75.dp,
                color = colors.dockBorder.copy(alpha = 0.55f),
            )
            DojoListRow(
                icon = KanjiIcons.Outlined.Extension,
                iconTint = MaterialTheme.colorScheme.tertiary,
                title = "Radical Forge",
                subtitle = "Assemble kanji from radicals",
                trailing = if (radicalForgeSolved > 0) "$radicalForgeSolved built" else null,
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    onOpenRadicalForge()
                },
            )
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                thickness = 0.75.dp,
                color = colors.dockBorder.copy(alpha = 0.55f),
            )
            DojoListRow(
                icon = KanjiIcons.Outlined.SwapHoriz,
                iconTint = MaterialTheme.colorScheme.secondary,
                title = "Twin Duel",
                subtitle = "Distinguish look-alike kanji",
                trailing = if (confusionCount > 0) "$confusionCount mix-ups" else null,
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    onOpenTwinDuel()
                },
            )
            Spacer(Modifier.size(4.dp))
        }
    }
}

@Composable
private fun DojoListRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailing: String?,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 58.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(22.dp),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!trailing.isNullOrBlank()) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
        Icon(
            imageVector = KanjiIcons.Outlined.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun DueWordsActionCard(
    dueWords: Int,
    onReviewDueWords: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    ForgeCard {
        Box(Modifier.fillMaxWidth().padding(14.dp)) {
            OutlinedButton(
                onClick = {
                    haptics(KanjiHaptic.TAP)
                    onReviewDueWords()
                },
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth().heightIn(min = 46.dp),
            ) {
                Text(
                    "Review due words ($dueWords)",
                    color = MaterialTheme.colorScheme.secondary,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun GuidedStudyInfoDialog(
    state: TodayDashboardState.Ready,
    onDismiss: () -> Unit,
    onOpenProgress: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Guided Study",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    haptics(KanjiHaptic.TAP)
                    onDismiss()
                }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Guided Study schedules your daily new kanji and due reviews automatically with FSRS spaced repetition.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "Current level: ${state.guidedLevel.label} (${state.guidedLevel.totalXp} XP) · New today: ${state.newKanjiToday.coerceAtMost(state.dailyNew)} / ${state.dailyNew}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    "Open Your kanji to check your progress. Choose View all to filter the Kanji Wall by learning stage.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                haptics(KanjiHaptic.TAP)
                onOpenProgress()
            }) {
                Text("View progress")
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GuidedStudyQuickSettingsDialog(
    dailyNew: Int,
    onSelectDailyNew: (Int) -> Unit,
    onOpenProgress: () -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val chipColors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Daily study limit",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    haptics(KanjiHaptic.TAP)
                    onDismiss()
                }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "Choose how many new kanji appear each day in Guided Study.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    listOf(5, 10, 20, 50, 100).forEach { count ->
                        FilterChip(
                            selected = dailyNew == count,
                            onClick = {
                                haptics(KanjiHaptic.TICK)
                                onSelectDailyNew(count)
                            },
                            colors = chipColors,
                            label = { Text("$count / day") },
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = {
                haptics(KanjiHaptic.TAP)
                onOpenProgress()
            }) {
                Text("Progress")
            }
        },
        confirmButton = {
            TextButton(onClick = {
                haptics(KanjiHaptic.TAP)
                onOpenSettings()
            }) {
                Text("Full settings")
            }
        },
    )
}

@Composable
private fun GradedLevelPickerDialog(
    levels: List<GradedReadingLevelProgress>,
    selectedLevelNumber: Int,
    onSelect: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "Select reading level",
                    style = MaterialTheme.typography.titleLarge,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = {
                    haptics(KanjiHaptic.TAP)
                    onDismiss()
                }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Close")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                levels.forEach { level ->
                    val isSelected = level.levelNumber == selectedLevelNumber
                    ForgeCard(
                        onClick = {
                            haptics(KanjiHaptic.TICK)
                            onSelect(level.levelNumber)
                        },
                        containerColor = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainerLow,
                        borderColor = if (isSelected) MaterialTheme.colorScheme.primary else colors.cardBorder,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${level.title} (JLPT N${level.jlptLevel})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    "${level.percentRead}% read · ${level.studiedCount} / ${level.totalCount} sentences",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            RadioButton(selected = isSelected, onClick = null)
                        }
                    }
                }
            }
        },
        confirmButton = {},
    )
}
