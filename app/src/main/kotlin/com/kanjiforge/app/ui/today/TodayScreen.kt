package com.kanjiforge.app.ui.today

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Gesture
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.Quiz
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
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
import com.kanjiforge.app.domain.GradedReadingLevelProgress
import com.kanjiforge.app.domain.GuidedStudyMetrics
import com.kanjiforge.app.domain.IntervalBucket
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.domain.TodayDashboardState
import com.kanjiforge.app.domain.UpcomingDaySlot
import com.kanjiforge.app.ui.components.ForgeCard
import com.kanjiforge.app.ui.components.ForgeProgressBar
import com.kanjiforge.app.ui.components.KanjiHaptic
import com.kanjiforge.app.ui.components.ModeIconBadge
import com.kanjiforge.app.ui.components.SectionLabel
import com.kanjiforge.app.ui.components.rememberKanjiHaptics
import com.kanjiforge.app.ui.theme.KanjiForgeTheme
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TodayViewModel(private val studyCatalog: StudyCatalog) : ViewModel() {
    val uiState: StateFlow<TodayDashboardState> = studyCatalog.observeTodayDashboard()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TodayDashboardState.Loading)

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
    onStart: (SessionMode) -> Unit,
    onStudy: () -> Unit,
    onKana: () -> Unit,
    onBeginnerKanji: () -> Unit,
    onProgress: () -> Unit,
    onReviewDueWords: () -> Unit = {},
    onWordDecks: () -> Unit = {},
    onSentenceReader: () -> Unit = {},
    onAudioCommute: () -> Unit = {},
    onKanjiWall: () -> Unit = {},
    onSettings: () -> Unit = {},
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
                onStudy = onStudy,
                onKana = onKana,
                onBeginnerKanji = onBeginnerKanji,
                onProgress = onProgress,
                onReviewDueWords = onReviewDueWords,
                onWordDecks = onWordDecks,
                onSentenceReader = onSentenceReader,
                onAudioCommute = onAudioCommute,
                onKanjiWall = onKanjiWall,
                onSettings = onSettings,
                onUpdateDailyNew = viewModel::updateDailyNew,
                onResumeVacation = viewModel::resumeFromVacation,
            )
        }
    }
}

@Composable
private fun TodayReadyContent(
    state: TodayDashboardState.Ready,
    onStart: (SessionMode) -> Unit,
    onStudy: () -> Unit,
    onKana: () -> Unit,
    onBeginnerKanji: () -> Unit,
    onProgress: () -> Unit,
    onReviewDueWords: () -> Unit,
    onWordDecks: () -> Unit,
    onSentenceReader: () -> Unit,
    onAudioCommute: () -> Unit,
    onKanjiWall: () -> Unit,
    onSettings: () -> Unit,
    onUpdateDailyNew: (Int) -> Unit,
    onResumeVacation: () -> Unit,
) {
    var showIntroCard by rememberSaveable { mutableStateOf(true) }
    var selectedLevelNumber by rememberSaveable { mutableIntStateOf(1) }
    var showGuidedInfoDialog by rememberSaveable { mutableStateOf(false) }
    var showQuickSettingsDialog by rememberSaveable { mutableStateOf(false) }
    var showGradedLevelDialog by rememberSaveable { mutableStateOf(false) }

    val gradedLevels = state.gradedReadingLevels.ifEmpty {
        GuidedStudyMetrics.computeGradedReadingLevels(emptyMap(), emptyList())
    }
    val selectedGradedLevel = gradedLevels.firstOrNull { it.levelNumber == selectedLevelNumber }
        ?: gradedLevels.first()

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val isWide = maxWidth >= 720.dp
        if (isWide) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Column(
                    modifier = Modifier.weight(1.15f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (state.vacationMode) {
                        VacationModeBanner(onResume = onResumeVacation)
                    }
                    if (showIntroCard) {
                        NewToJapaneseCard(
                            onKana = onKana,
                            onBeginnerKanji = onBeginnerKanji,
                            onDismiss = { showIntroCard = false },
                        )
                    }
                    GuidedStudyCard(
                        state = state,
                        onOpenInfo = { showGuidedInfoDialog = true },
                        onOpenMastery = onKanjiWall,
                        onOpenQuickSettings = { showQuickSettingsDialog = true },
                        onStartMain = { onStart(SessionMode.CARDS) },
                        onQuickQuiz = { onStart(SessionMode.QUIZ) },
                    )
                }
                Column(
                    modifier = Modifier.weight(0.85f),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    GradedReadingSetsCard(
                        selected = selectedGradedLevel,
                        onSelectLevel = { showGradedLevelDialog = true },
                        onStudy = onSentenceReader,
                    )
                    if (state.dueWords > 0) {
                        DueWordsActionCard(
                            dueWords = state.dueWords,
                            onReviewDueWords = onReviewDueWords,
                        )
                    }
                    PracticeSectionCard(
                        onStart = onStart,
                        onStudy = onStudy,
                        onWordDecks = onWordDecks,
                        onSentenceReader = onSentenceReader,
                        onAudioCommute = onAudioCommute,
                        onKanjiWall = onKanjiWall,
                    )
                    SummaryFooterText(state)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (state.vacationMode) {
                    item(key = "vacation-banner") { VacationModeBanner(onResume = onResumeVacation) }
                }
                if (showIntroCard) {
                    item(key = "intro-card") {
                        NewToJapaneseCard(
                            onKana = onKana,
                            onBeginnerKanji = onBeginnerKanji,
                            onDismiss = { showIntroCard = false },
                        )
                    }
                }
                item(key = "guided-study-card") {
                    GuidedStudyCard(
                        state = state,
                        onOpenInfo = { showGuidedInfoDialog = true },
                        onOpenMastery = onKanjiWall,
                        onOpenQuickSettings = { showQuickSettingsDialog = true },
                        onStartMain = { onStart(SessionMode.CARDS) },
                        onQuickQuiz = { onStart(SessionMode.QUIZ) },
                    )
                }
                item(key = "graded-reading-card") {
                    GradedReadingSetsCard(
                        selected = selectedGradedLevel,
                        onSelectLevel = { showGradedLevelDialog = true },
                        onStudy = onSentenceReader,
                    )
                }
                if (state.dueWords > 0) {
                    item(key = "due-words-card") {
                        DueWordsActionCard(
                            dueWords = state.dueWords,
                            onReviewDueWords = onReviewDueWords,
                        )
                    }
                }
                item(key = "practice-section") {
                    PracticeSectionCard(
                        onStart = onStart,
                        onStudy = onStudy,
                        onWordDecks = onWordDecks,
                        onSentenceReader = onSentenceReader,
                        onAudioCommute = onAudioCommute,
                        onKanjiWall = onKanjiWall,
                    )
                }
                item(key = "summary-footer") {
                    SummaryFooterText(state)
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
                Icon(Icons.Outlined.PauseCircle, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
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
private fun GuidedStudyCard(
    state: TodayDashboardState.Ready,
    onOpenInfo: () -> Unit,
    onOpenMastery: () -> Unit,
    onOpenQuickSettings: () -> Unit,
    onStartMain: () -> Unit,
    onQuickQuiz: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    val colors = KanjiForgeTheme.colors
    val bubbleColor = MaterialTheme.colorScheme.surfaceContainerHigh
    val level = state.guidedLevel
    val buckets = state.masteryBuckets.ifEmpty {
        GuidedStudyMetrics.computeMasteryBuckets(emptyList())
    }
    val bubbleText = when {
        state.dueKanji > 0 ->
            "Welcome to Guided Study (tap here for more info). You have ${state.dueKanji} kanji due and ${state.remainingNew} new kanji ready."
        state.remainingNew > 0 ->
            "Welcome to Guided Study (tap here for more info). You have ${state.remainingNew} kanji available to start learning."
        else ->
            "Welcome to Guided Study (tap here for more info). Today's study goal is complete — tap the bolt for extra practice."
    }

    ForgeCard {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Mascot + speech bubble
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Image(
                    painter = painterResource(id = R.drawable.mascot_tanuki),
                    contentDescription = "KanjiForge mascot",
                    modifier = Modifier.size(76.dp),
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
                    Canvas(modifier = Modifier.size(width = 8.dp, height = 14.dp)) {
                        val path = Path().apply {
                            moveTo(size.width, 0f)
                            lineTo(0f, size.height / 2f)
                            lineTo(size.width, size.height)
                            close()
                        }
                        drawPath(path = path, color = bubbleColor)
                    }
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

            // Level & XP progress bar
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = level.label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "Next Level: ${level.xpToNextLevel} XP",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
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
                state.dueKanji > 0 -> "REVIEW KANJI (${state.dueKanji})"
                state.remainingNew > 0 -> "START NEW KANJI (${state.remainingNew})"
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
                    icon = Icons.Outlined.Bolt,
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
private fun PracticeSectionCard(
    onStart: (SessionMode) -> Unit,
    onStudy: () -> Unit,
    onWordDecks: () -> Unit,
    onSentenceReader: () -> Unit,
    onAudioCommute: () -> Unit,
    onKanjiWall: () -> Unit,
) {
    val themeColors = KanjiForgeTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionLabel(title = "Practice")
        ForgeCard {
            Column(Modifier.fillMaxWidth()) {
                PracticeListRow(
                    title = "Flashcards",
                    detail = "Meanings and readings",
                    icon = Icons.Outlined.AutoStories,
                    accent = themeColors.modeCardsAccent,
                ) { onStart(SessionMode.CARDS) }
                PracticeDivider()
                PracticeListRow(
                    title = "Multiple choice",
                    detail = "Test meanings, readings, words, or sentences",
                    icon = Icons.Outlined.Quiz,
                    accent = themeColors.modeQuizAccent,
                ) { onStart(SessionMode.QUIZ) }
                PracticeDivider()
                PracticeListRow(
                    title = "Write kanji",
                    detail = "Draw each stroke with touch or pen",
                    icon = Icons.Outlined.Gesture,
                    accent = themeColors.modeWritingAccent,
                ) { onStart(SessionMode.WRITING) }
                PracticeDivider()
                PracticeListRow(
                    title = "Study by sequence",
                    detail = "JLPT, school grades, KLC & 10-card sets",
                    icon = Icons.Outlined.Apps,
                    accent = MaterialTheme.colorScheme.primary,
                ) { onStudy() }
                PracticeDivider()
                PracticeListRow(
                    title = "Word decks & review",
                    detail = "JLPT N5–N1 vocabulary flashcards and quizzes",
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    accent = MaterialTheme.colorScheme.secondary,
                ) { onWordDecks() }
                PracticeDivider()
                PracticeListRow(
                    title = "Sentence reader (i+1)",
                    detail = "Immersion sentences ranked by kanji you know",
                    icon = Icons.Outlined.AutoStories,
                    accent = MaterialTheme.colorScheme.primary,
                ) { onSentenceReader() }
                PracticeDivider()
                PracticeListRow(
                    title = "Audio commute",
                    detail = "Hands-free spoken flashcards with recall pauses",
                    icon = Icons.Outlined.Headphones,
                    accent = themeColors.modeQuizAccent,
                ) { onAudioCommute() }
                PracticeDivider()
                PracticeListRow(
                    title = "Kanji wall",
                    detail = "Visual FSRS mastery map across JLPT and frequency",
                    icon = Icons.Outlined.Insights,
                    accent = themeColors.modeWritingAccent,
                ) { onKanjiWall() }
            }
        }
    }
}

@Composable
private fun PracticeDivider() {
    HorizontalDivider(
        thickness = 0.75.dp,
        color = MaterialTheme.colorScheme.outlineVariant,
        modifier = Modifier.padding(horizontal = 16.dp),
    )
}

@Composable
private fun PracticeListRow(
    title: String,
    detail: String,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
) {
    val haptics = rememberKanjiHaptics()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clickable {
                haptics(KanjiHaptic.TAP)
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ModeIconBadge(icon = icon, accent = accent, size = 38.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(
            Icons.Outlined.ChevronRight,
            contentDescription = "Start $title",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SummaryFooterText(state: TodayDashboardState.Ready) {
    Text(
        "${state.totalReviewedKanji} kanji reviewed · ${state.reviewedToday} reviews today",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        textAlign = TextAlign.Center,
    )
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
                                    "${level.percentRead}% read · ${level.studiedCount} / ${level.totalCount} kanji",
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
