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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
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
import com.kanjiforge.app.domain.IntervalBucket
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
import com.kanjiforge.app.ui.components.HankoSealStamp
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.LivingTanukiAvatar
import com.kanjiforge.app.ui.components.LocalSoundPlayer
import com.kanjiforge.app.ui.components.MetaPill
import com.kanjiforge.app.ui.components.SpeechBubbleTail
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.kanjiforge.app.ui.icons.KanjiIcons
import androidx.compose.ui.platform.LocalContext

class TodayViewModel(private val studyCatalog: StudyCatalog) : ViewModel() {
    val uiState: StateFlow<TodayDashboardState> = studyCatalog.observeTodayDashboard()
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
    onStart: (SessionMode, Boolean) -> Unit,
    onKana: () -> Unit,
    onBeginnerKanji: () -> Unit,
    onProgress: () -> Unit,
    onReviewDueWords: () -> Unit = {},
    onSentenceReader: (Int) -> Unit = {},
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
                onStart = onStart,
                onKana = onKana,
                onBeginnerKanji = onBeginnerKanji,
                onProgress = onProgress,
                onReviewDueWords = onReviewDueWords,
                onSentenceReader = onSentenceReader,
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
    onStart: (SessionMode, Boolean) -> Unit,
    onKana: () -> Unit,
    onBeginnerKanji: () -> Unit,
    onProgress: () -> Unit,
    onReviewDueWords: () -> Unit,
    onSentenceReader: (Int) -> Unit,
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

    val cardModifier = Modifier.widthIn(max = 560.dp).fillMaxWidth()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.vacationMode) {
            item(key = "vacation-banner", contentType = "vacation-banner") {
                Box(cardModifier) {
                    VacationModeBanner(onResume = onResumeVacation)
                }
            }
        }
        if (showIntroCard) {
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
                    state = state,
                    onOpenInfo = { showGuidedInfoDialog = true },
                    onOpenMastery = onKanjiWall,
                    onOpenQuickSettings = { showQuickSettingsDialog = true },
                    onStartMain = { onStart(SessionMode.CARDS, state.dueKanji > 0) },
                    onQuickQuiz = { onStart(SessionMode.QUIZ, false) },
                )
            }
        }
        if (state.dailyQuests.isNotEmpty()) {
            item(key = "daily-quests-card", contentType = "daily-quests-card") {
                Box(cardModifier) {
                    DailyForgeQuestsCard(
                        quests = state.dailyQuests,
                        onLaunchQuest = { kind ->
                            when (kind) {
                                DailyQuestKind.CARDS -> onStart(SessionMode.CARDS, state.dueKanji > 0)
                                DailyQuestKind.COMBO -> onOpenBlitz()
                                DailyQuestKind.CRAFT -> onOpenRadicalForge()
                            }
                        },
                    )
                }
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
        item(key = "graded-reading-card", contentType = "graded-reading-card") {
            Box(cardModifier) {
                GradedReadingSetsCard(
                    selected = selectedGradedLevel,
                    onSelectLevel = { showGradedLevelDialog = true },
                    onStudy = { onSentenceReader(selectedGradedLevel.jlptLevel) },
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
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Japanese has three writing systems: hiragana, katakana, and kanji. Hiragana and katakana (together referred to as kana) are similar alphabets containing about 70 phonetic symbols each. Learn these first before learning kanji.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "There are around 2000 commonly used kanji that most Japanese people know. Kanji can be read many ways, but the readings fall into two types: kun-yomi (native Japanese readings) and on-yomi (borrowed Chinese readings).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "Select either kana or kanji to begin.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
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
                        text = "KANA CHARTS",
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
                        text = "BEGINNER KANJI",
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
                        text = "${streakMap.currentStreakDays}日",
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
                                    Text(
                                        text = "守",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary,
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (streakShields > 0) {
                        MetaPill(
                            text = "守 ×$streakShields Shield${if (streakShields == 1) "" else "s"}",
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                    Text(
                        text = GuidedStudyMetrics.formatStreakDaySummary(selectedDay),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selectedDay.hasActivity || selectedDay.isShielded) {
                            MaterialTheme.colorScheme.secondary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun GuidedStudyCard(
    state: TodayDashboardState.Ready,
    onOpenInfo: () -> Unit,
    onOpenMastery: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onStartMain: () -> Unit,
    onQuickQuiz: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val sound = LocalSoundPlayer.current
    val colors = KanjiForgeTheme.colors
    val bubbleColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val level = state.guidedLevel
    val buckets = state.masteryBuckets.ifEmpty {
        GuidedStudyMetrics.computeMasteryBuckets(emptyList())
    }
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Living Mascot + speech bubble
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LivingTanukiAvatar(
                    mood = tanukiMood,
                    size = 76.dp,
                    onPet = {
                        petTapCount += 1
                        sound.play(ForgeSoundCue.CARD_FLIP)
                        haptics(KanjiHaptic.TICK)
                    },
                )
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            haptics(KanjiHaptic.TAP)
                            onOpenInfo()
                        },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    SpeechBubbleTail(color = bubbleColor)
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = bubbleColor,
                        border = BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.65f)),
                    ) {
                        Text(
                            text = bubbleText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            // Rank, Level & XP progress bar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MetaPill(
                        text = state.forgeRank.label,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = level.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Next: ${level.xpToNextLevel} XP",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ForgeProgressBar(progress = level.levelProgress, height = 6.dp)
            }

            // 5 Mastery buckets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                buckets.forEachIndexed { index, bucket ->
                    val tint = colors.intervalBuckets.getOrElse(index) { MaterialTheme.colorScheme.primary }
                    MasteryBucketTile(
                        bucket = bucket,
                        tint = tint,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenMastery,
                    )
                }
            }

            // 7-day Japanese weekday schedule
            if (state.upcomingSchedule.isNotEmpty()) {
                UpcomingScheduleRow(schedule = state.upcomingSchedule)
            }

            // Bottom action row: Quick Settings + Primary Start Button + Bolt Quick Quiz
            val mainEnabled = state.dueKanji > 0 || state.remainingNew > 0
            val mainLabel = when {
                state.dueKanji > 0 -> "REVIEW KANJI (${state.nextSessionSize})"
                state.remainingNew > 0 -> "START NEW KANJI (${state.nextSessionSize})"
                else -> "TODAY'S STUDY COMPLETE"
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SquareIconAction(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Guided study quick settings",
                    onClick = onOpenQuickSettings,
                )
                Button(
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onStartMain()
                    },
                    enabled = mainEnabled,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                ) {
                    Text(
                        text = mainLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                SquareIconAction(
                    icon = KanjiIcons.Outlined.Bolt,
                    contentDescription = "Quick quiz session",
                    onClick = onQuickQuiz,
                )
            }
        }
    }
}

@Composable
private fun MasteryBucketTile(
    bucket: IntervalBucket,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    Surface(
        modifier = modifier.clickable(role = Role.Button) {
            haptics(KanjiHaptic.TAP)
            onClick()
        },
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.9.dp, colors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = bucket.count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = tint,
                maxLines = 1,
            )
            Text(
                text = bucket.label,
                fontSize = 9.5.sp,
                lineHeight = 12.sp,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Clip,
                textAlign = TextAlign.Center,
            )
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
private fun SquareIconAction(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    Surface(
        modifier = Modifier
            .size(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.Button) {
                haptics(KanjiHaptic.TAP)
                onClick()
            },
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.75.dp, colors.cardBorder.copy(alpha = 0.85f)),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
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
                            text = entry.itemCount.toString(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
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
                MetaPill(
                    text = if (allDone) "ALL STAMPED · +100 XP" else "$completedCount / ${quests.size}",
                    containerColor = if (allDone) colors.successContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = if (allDone) colors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            quests.forEachIndexed { idx, quest ->
                if (idx > 0) {
                    HorizontalDivider(
                        thickness = 0.6.dp,
                        color = colors.dockBorder.copy(alpha = 0.45f),
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = !quest.completed) {
                            haptics(KanjiHaptic.TAP)
                            onLaunchQuest(quest.kind)
                        }
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (quest.completed) {
                        HankoSealStamp(
                            kanji = "済",
                            color = MaterialTheme.colorScheme.primary,
                            size = 38.dp,
                            animateEntrance = false,
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .border(0.75.dp, colors.cardBorder, RoundedCornerShape(9.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = quest.sealKanji,
                                fontFamily = FontFamily.Serif,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }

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
                                fontWeight = FontWeight.Bold,
                                color = if (quest.completed) colors.ratingGood else MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ForgeProgressBar(
                                progress = quest.progress,
                                height = 5.dp,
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
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Arcade Dojo",
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DojoTile(
                    sealKanji = "迅",
                    title = "Kanji Blitz",
                    subtitle = if (blitzBestScore > 0) "Best $blitzBestScore" else "60s speed",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onOpenBlitz()
                    },
                )
                DojoTile(
                    sealKanji = "錬",
                    title = "Forge",
                    subtitle = if (radicalForgeSolved > 0) "$radicalForgeSolved built" else "Build kanji",
                    accent = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onOpenRadicalForge()
                    },
                )
                DojoTile(
                    sealKanji = "双",
                    title = "Twin Duel",
                    subtitle = if (confusionCount > 0) "$confusionCount mix-ups" else "Look-alikes",
                    accent = colors.ratingGood,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics(KanjiHaptic.TAP)
                        onOpenTwinDuel()
                    },
                )
            }
        }
    }
}

@Composable
private fun DojoTile(
    sealKanji: String,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = KanjiForgeTheme.colors
    Surface(
        modifier = modifier
            .heightIn(min = 96.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(0.75.dp, colors.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = sealKanji,
                    fontFamily = FontFamily.Serif,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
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
                    "Tap any of the 5 mastery boxes to inspect your full Kanji Wall, or tap the bolt button for an instant quiz.",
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
