package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiFilter
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.OutlierSummary
import com.kanjiforge.app.data.reference.model.PagedResult
import com.kanjiforge.app.data.reference.model.SequenceKanjiRef
import com.kanjiforge.app.data.reference.model.StudyDeckLevel
import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import com.kanjiforge.app.data.reference.model.WordFilter
import com.kanjiforge.app.data.reference.model.WordSummary
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import com.kanjiforge.app.data.reference.model.SentenceSummary
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.isActive
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

data class CollectionChoice(
    val id: String,
    val name: String,
    val containsItem: Boolean,
)

sealed interface TodayDashboardState {
    data object Loading : TodayDashboardState
    data class Ready(
        val dueKanji: Int,
        val dueWords: Int,
        val reviewedToday: Int,
        val newKanjiToday: Int,
        val dailyNew: Int,
        val remainingNew: Int,
        val dailyProgress: Float,
        val totalReviewedKanji: Int,
        val showBeginnerPrompt: Boolean,
        val intervals: List<IntervalBucket>,
        val weekActivity: List<DayActivity>,
        val vacationMode: Boolean = false,
        val vacationStartedAt: Long = 0L,
        val confusionCount: Int = 0,
        val guidedLevel: GuidedLevelSummary = GuidedStudyMetrics.computeLevel(emptyList(), emptyList()),
        val trackedKanji: Map<String, KanjiMasteryTier> = emptyMap(),
        val masteryBuckets: List<IntervalBucket> = GuidedStudyMetrics.computeMasteryBuckets(emptyList()),
        val upcomingSchedule: List<UpcomingDaySlot> = emptyList(),
        val gradedReadingLevels: List<GradedReadingLevelProgress> = emptyList(),
        val recentActivities: List<RecentActivityEntry> = emptyList(),
        val streakMap: StreakMapState = StreakMapState(),
        val sessionLimit: Int = 20,
        val forgeRank: ForgeRank = ForgeGamificationEngine.rankForXp(0),
        val dailyQuests: List<DailyForgeQuest> = emptyList(),
        val streakShields: Int = 1,
        val shieldedYesterday: Boolean = false,
        val blitzBestScore: Int = 0,
        val radicalForgeSolved: Int = 0,
        val bestComboEver: Int = 0,
        val recallPlan: RecallPlan = RecallPlan(),
        val nextReviewLabel: String? = null,
    ) : TodayDashboardState {
        val nextSessionSize: Int
            get() = (if (dueKanji > 0) dueKanji else remainingNew).coerceAtMost(sessionLimit)
    }
}

sealed interface ProgressState {
    data object Loading : ProgressState
    data class Ready(
        val dueKanji: Int,
        val dueWords: Int = 0,
        val favoriteKanji: Int,
        val favoriteWords: Int,
        val reviewedToday: Int,
        val currentStreakDays: Int = 0,
        val longestStreakDays: Int = 0,
        val forecastNext7Days: List<DayForecast> = emptyList(),
        val jlptMastery: List<JlptMasterySummary> = emptyList(),
        val troubleKanji: List<TroubleKanjiItem> = emptyList(),
        val troubleKanjiCount: Int = 0,
        val heatmap: List<HeatmapCell> = emptyList(),
        val topConfusions: List<ConfusionPair> = emptyList(),
        val confusionSummaries: Map<String, KanjiSummary> = emptyMap(),
        val sessions: List<SessionRecord>,
        val forgeRank: ForgeRank = ForgeGamificationEngine.rankForXp(0),
        val totalXp: Int = 0,
        val bestComboEver: Int = 0,
        val blitzBestScore: Int = 0,
        val radicalForgeSolved: Int = 0,
        val twinDuelWins: Int = 0,
        val milestoneBadges: List<ForgeMilestoneBadge> = emptyList(),
    ) : ProgressState
}

data class LevelProgressSummary(
    val deck: StudyDeckLevel,
    val learned: Int,
    val due: Int,
)

sealed interface SequenceLevelsState {
    data object Loading : SequenceLevelsState
    data class Ready(
        val family: StudySequenceFamily,
        val levels: List<LevelProgressSummary>,
        val remainingNew: Int,
        val dailyNew: Int,
    ) : SequenceLevelsState
    data class Error(val message: String) : SequenceLevelsState
}

data class DeckSetSummary(
    val setNumber: Int,
    val offset: Int,
    val batchSize: Int,
    val totalInSet: Int,
    val learned: Int,
    val due: Int,
    val newAvailable: Int,
    val canStudy: Boolean,
    val actionLabel: String,
    val leadCharacter: String = "",
    val kanjiItems: List<KanjiSummary> = emptyList(),
)

internal fun <T> partitionIntoStudySets(
    items: List<T>,
    targetSize: Int = 10,
): List<Pair<Int, List<T>>> {
    if (items.isEmpty()) return emptyList()
    val size = targetSize.coerceAtLeast(1)
    val chunks = items.chunked(size).toMutableList()
    if (chunks.size >= 2 && chunks.last().size <= size / 2) {
        val tail = chunks.removeAt(chunks.lastIndex)
        chunks[chunks.lastIndex] = chunks.last() + tail
    }
    var offset = 0
    return chunks.map { chunk ->
        val start = offset
        offset += chunk.size
        start to chunk
    }
}

sealed interface SequenceSetsState {
    data object Loading : SequenceSetsState
    data class Ready(
        val family: StudySequenceFamily,
        val level: Int,
        val levelTitle: String,
        val totalKanji: Int,
        val sets: List<DeckSetSummary>,
        val remainingNew: Int,
        val dailyNew: Int,
    ) : SequenceSetsState
    data class Error(val message: String) : SequenceSetsState
}

sealed interface CollectionsState {
    data object Loading : CollectionsState
    data class Ready(
        val sets: List<StudySetSummary>,
        val favoriteKanjiCount: Int,
        val favoriteWordCount: Int,
    ) : CollectionsState
}

data class ResolvedSetMember(
    val type: ReviewType,
    val itemId: String,
    val title: String,
    val subtitle: String,
    val kanjiCode: Int? = null,
    val wordId: Long? = null,
)

sealed interface CollectionDetailState {
    data object Loading : CollectionDetailState
    data object NotFound : CollectionDetailState
    data class Ready(
        val set: StudySetSummary,
        val members: List<ResolvedSetMember>,
    ) : CollectionDetailState
}

sealed interface KanjiDetailState {
    data object Loading : KanjiDetailState
    data object NotFound : KanjiDetailState
    data class Ready(
        val detail: KanjiDetail,
        val isSaved: Boolean,
        val review: ReviewRecord?,
        val dueText: String?,
        val collectionChoices: List<CollectionChoice>,
        val note: String = "",
        val retrievabilityPercent: Int? = null,
        val cardState: CardState? = null,
        val similarKanji: List<KanjiSummary> = emptyList(),
        val outlierEntries: List<OutlierSummary> = emptyList(),
        val practice: PracticeResult? = null,
        val familyAnalysis: KanjiFamilyAnalysis? = null,
    ) : KanjiDetailState
    data class Error(val message: String) : KanjiDetailState
}

sealed interface WordDetailState {
    data object Loading : WordDetailState
    data object NotFound : WordDetailState
    data class Ready(
        val word: WordSummary,
        val isSaved: Boolean,
        val collectionChoices: List<CollectionChoice>,
        val note: String = "",
        val containedKanji: List<KanjiSummary> = emptyList(),
        val cardState: CardState? = null,
        val review: ReviewRecord? = null,
    ) : WordDetailState
    data class Error(val message: String) : WordDetailState
}

data class WordLevelSummary(
    val level: Int,
    val totalWords: Int,
    val learned: Int,
    val due: Int,
)

sealed interface WordDecksState {
    data object Loading : WordDecksState
    data class Ready(val levels: List<WordLevelSummary>) : WordDecksState
    data class Error(val message: String) : WordDecksState
}

data class WordDeckSetSummary(
    val setNumber: Int,
    val offset: Int,
    val batchSize: Int,
    val totalInSet: Int,
    val learned: Int,
    val due: Int,
    val actionLabel: String,
    val leadWord: String = "",
)

sealed interface WordDeckSetsState {
    data object Loading : WordDeckSetsState
    data class Ready(
        val level: Int,
        val totalWords: Int,
        val learnedTotal: Int,
        val dueTotal: Int,
        val sets: List<WordDeckSetSummary>,
    ) : WordDeckSetsState
    data class Error(val message: String) : WordDeckSetsState
}

data class KanjiWallTile(
    val code: Int,
    val character: String,
    val meaning: String,
    val level: Int,
    val tier: KanjiMasteryTier,
    val isDue: Boolean,
)

sealed interface KanjiWallState {
    data object Loading : KanjiWallState
    data class Ready(
        val family: StudySequenceFamily,
        val tiles: List<KanjiWallTile>,
        val totalCount: Int,
        val studiedCount: Int,
        val matureCount: Int,
        val dueCount: Int,
    ) : KanjiWallState
    data class Error(val message: String) : KanjiWallState
}

data class QuickInspectKanji(
    val detail: KanjiDetail,
    val isSaved: Boolean,
    val tier: KanjiMasteryTier,
    val dueText: String?,
)

sealed interface SentenceReaderState {
    data object Loading : SentenceReaderState
    data class Ready(
        val sentences: List<ImmersionSentence>,
        val knownKanjiCount: Int,
        val oneUnknownCount: Int,
        val fullyReadableCount: Int,
    ) : SentenceReaderState
    data class Error(val message: String) : SentenceReaderState
}

enum class CommuteSource(val label: String) {
    KANJI("Kanji"),
    WORDS("Words"),
}

data class CommuteCard(
    val id: String,
    val headline: String,
    val reading: String,
    val spokenText: String,
    val meaning: String,
    val exampleJapanese: String? = null,
    val exampleEnglish: String? = null,
)

class StudyCatalog(
    private val reference: ReferenceCatalog,
    private val store: StudyStore,
    private val clock: Clock = Clock.systemDefaultZone(),
    private val tickIntervalMs: Long = 60_000L,
    initialReadIds: Set<Long> = emptySet(),
    private val persistReadIds: (Set<Long>) -> Unit = {},
) {
    private val manualTick = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    private val scheduler = ReviewScheduler()

    private val clockTick: Flow<Long> = merge(
        flow {
            emit(clock.millis())
            if (tickIntervalMs in 1 until Long.MAX_VALUE) {
                while (currentCoroutineContext().isActive) {
                    delay(tickIntervalMs)
                    emit(clock.millis())
                }
            }
        },
        manualTick.map { clock.millis() },
    )

    fun refreshClock() {
        manualTick.tryEmit(Unit)
    }

    private val readIds = MutableStateFlow(initialReadIds)
    val readSentenceIds = readIds.asStateFlow()

    @Synchronized
    fun toggleSentenceRead(id: Long) {
        val current = readIds.value
        val next = if (id in current) current - id else current + id
        persistReadIds(next)
        readIds.value = next
    }

    private data class ReadingCatalog(
        val levels: Map<Int, List<SentenceSummary>>,
        val characters: Set<String>,
        val recallCharacters: Set<String>,
        val jlptRefs: Map<Int, List<SequenceKanjiRef>>,
        val radicalCount: Int,
    )

    private val readingLock = Mutex()
    private var readingCache: ReadingCatalog? = null

    private suspend fun readingCatalog(): ReadingCatalog = readingLock.withLock {
        readingCache?.let { return@withLock it }
        val refs = reference.listStudyDeckRefs(StudySequenceFamily.JLPT)
        val byChar = refs.values.flatten().associate { it.character to it.level }
        val levels = (1..5).associateWith { level ->
            val codes = refs[level].orEmpty().map { it.code }
            if (codes.isEmpty()) return@associateWith emptyList()
            // Grade by the hardest kanji, excluding characters outside the JLPT decks.
            reference.listCandidateSentencesForKanji(codes, limit = 200)
                .distinctBy { it.id }
                .filter { sentence ->
                    extractKanjiCharacters(sentence.plainText).minOfOrNull { byChar[it] ?: 0 } == level
                }
                .take(100)
        }
        ReadingCatalog(
            levels, reference.listKanjiCharacters(), reference.listKanjiCharacters(requireMeaning = true),
            refs, reference.countRadicals(),
        )
            .also { readingCache = it }
    }

    private data class TodayExtraInputs(
        val cardStates: List<CardState>,
        val confusions: List<ConfusionPair>,
        val catalog: ReadingCatalog,
        val read: Set<Long>,
    ) {
        val jlptRefs get() = catalog.jlptRefs
        val radicalCount get() = catalog.radicalCount
    }

    fun observeTodayDashboard(): Flow<TodayDashboardState> {
        val catalogSnapshotFlow = cachedOneShot {
            readingCatalog()
        }
        return combine(
            store.reviews,
            store.sessions,
            store.preferences,
            combine(store.cardStates, store.confusionPairs, catalogSnapshotFlow, readIds) { cards, confusions, catalog, read ->
                TodayExtraInputs(cards, confusions, catalog, read)
            },
            clockTick,
        ) { reviews, sessions, prefs, extra, now ->
        val cardStates = extra.cardStates
        val confusions = extra.confusions
        val zone = clock.zone
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val localStart = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val hiddenKanjiIds = cardStates
            .filter { it.type == ReviewType.KANJI && (it.suspended || it.isBuried(now)) }
            .map { it.id }
            .toSet()
        val hiddenWordIds = cardStates
            .filter { it.type == ReviewType.WORD && (it.suspended || it.isBuried(now)) }
            .map { it.id }
            .toSet()
        val kanjiReviews = reviews.filter { it.type == ReviewType.KANJI }
        val newTodayRaw = kanjiReviews.count { it.firstReviewedAt >= localStart }
        val newTodayCapped = newTodayRaw.coerceAtMost(prefs.dailyNew)
        val unavailable = kanjiReviews.mapTo(hiddenKanjiIds.toMutableSet()) { it.id }
        val remainingNew = extra.catalog.characters.asSequence()
            .filterNot { it in unavailable }
            .take((prefs.dailyNew - newTodayCapped).coerceAtLeast(0))
            .count()
        val dailyProgress = (newTodayCapped.toFloat() / prefs.dailyNew.coerceAtLeast(1)).coerceIn(0f, 1f)

        val intervals = listOf(
            IntervalBucket("<1d", kanjiReviews.count { it.intervalDays < 1.0 }),
            IntervalBucket("1–7d", kanjiReviews.count { it.intervalDays >= 1.0 && it.intervalDays < 8.0 }),
            IntervalBucket("8–30d", kanjiReviews.count { it.intervalDays >= 8.0 && it.intervalDays < 31.0 }),
            IntervalBucket("31–120d", kanjiReviews.count { it.intervalDays >= 31.0 && it.intervalDays < 121.0 }),
            IntervalBucket("121d+", kanjiReviews.count { it.intervalDays >= 121.0 }),
        )

        val monday = today.with(DayOfWeek.MONDAY)
        val weekActivity = (0..6).map { offset ->
            val date = monday.plusDays(offset.toLong())
            val count = sessions
                .filter { Instant.ofEpochMilli(it.finishedAt).atZone(zone).toLocalDate() == date }
                .sumOf { it.total }
            DayActivity(date = date, count = count, isToday = date == today)
        }

        val profile = ForgeProfileCodec.decode(prefs.gamificationJson)
        val totalXp = ForgeGamificationEngine.totalXp(kanjiReviews, sessions, profile)
        val guidedLevel = ForgeGamificationEngine.computeGuidedLevel(totalXp)
        val forgeRank = ForgeGamificationEngine.rankForXp(totalXp)
        val dailyQuests = ForgeGamificationEngine.dailyQuestsFor(profile, today)
        val protectedDates = ForgeGamificationEngine.protectedDatesSet(profile)
        val shieldedYesterday = today.minusDays(1) in protectedDates
        val masteryBuckets = GuidedStudyMetrics.computeMasteryBuckets(kanjiReviews)
        val upcomingSchedule = GuidedStudyMetrics.computeUpcomingSchedule(
            kanjiReviews = kanjiReviews,
            hiddenKanjiIds = hiddenKanjiIds,
            today = today,
            zone = zone,
        )
        val gradedReadingLevels = GuidedStudyMetrics.computeGradedReadingLevels(
            sentenceIds = extra.catalog.levels.mapValues { (_, sentences) -> sentences.map { it.id } },
            readIds = extra.read,
        )
        val decodedRecent = RecentActivityCodec.decode(prefs.recentActivityJson)
        val recentActivities = if (decodedRecent.isNotEmpty()) {
            decodedRecent.take(4)
        } else {
            val starterRadicalsCount = extra.radicalCount.takeIf { it > 0 } ?: 265
            val starterBeginnerCount = extra.jlptRefs[5]?.size ?: 103
            listOf(
                RecentActivityEntry(
                    id = "radicals",
                    kind = RecentActivityKind.RADICALS,
                    title = "Radicals",
                    badge = "部",
                    itemCount = starterRadicalsCount,
                ),
                RecentActivityEntry(
                    id = "deck:${StudySequenceFamily.JLPT.name}:5",
                    kind = RecentActivityKind.STUDY_DECK,
                    title = StudySequenceFamily.JLPT.shortDeckTitle(5),
                    badge = "N5",
                    itemCount = starterBeginnerCount,
                    familyName = StudySequenceFamily.JLPT.name,
                    level = 5,
                ),
            )
        }
        val streakMap = GuidedStudyMetrics.computeStreakMap(
            reviews = reviews,
            sessions = sessions,
            today = today,
            zone = zone,
            minStudyMillisPerDay = if (prefs.streakRequiresTarget) prefs.dailyTargetMinutes * 60_000L else 0L,
            protectedDates = protectedDates,
        )

        val recallPlan = RecallPlan.select(
            available = extra.catalog.recallCharacters,
            curriculum = (5 downTo 1).asSequence().flatMap { level ->
                extra.jlptRefs[level].orEmpty().asSequence().map { it.character }
            },
            kanjiReviews = kanjiReviews,
            hidden = hiddenKanjiIds,
            remainingNew = remainingNew,
            prefs = prefs,
            now = now,
        )
        TodayDashboardState.Ready(
            recallPlan = recallPlan,
            nextReviewLabel = if (recallPlan.practiceOnly && !prefs.vacationMode) {
                kanjiReviews.asSequence().filter { it.id !in hiddenKanjiIds && it.dueAt > now }
                    .minOfOrNull { it.dueAt }?.let { formatDueStatus(it, now, zone) }
            } else null,
            sessionLimit = prefs.maxSessionSize.coerceIn(1, 200),
            dueKanji = kanjiReviews.count { it.dueAt <= now && it.id !in hiddenKanjiIds },
            dueWords = reviews.count { it.type == ReviewType.WORD && it.dueAt <= now && it.id !in hiddenWordIds },
            reviewedToday = reviews.count { it.lastReviewedAt >= localStart },
            newKanjiToday = newTodayRaw,
            dailyNew = prefs.dailyNew,
            remainingNew = remainingNew,
            dailyProgress = dailyProgress,
            totalReviewedKanji = kanjiReviews.size,
            showBeginnerPrompt = kanjiReviews.isEmpty(),
            intervals = intervals,
            weekActivity = weekActivity,
            vacationMode = prefs.vacationMode,
            vacationStartedAt = prefs.vacationStartedAt,
            confusionCount = confusions.size,
            guidedLevel = guidedLevel,
            trackedKanji = run {
                val byId = kanjiReviews.associateBy { it.id }
                val suspended = cardStates.filter { it.type == ReviewType.KANJI && it.suspended }.map { it.id }.toSet()
                (byId.keys + profile.practice.keys).filterNot { it in suspended }
                    .sortedByDescending { maxOf(byId[it]?.lastReviewedAt ?: 0L, profile.practice[it]?.at ?: 0L) }
                    .associateWith { KanjiWallClassifier.classify(byId[it], false, profile.practice[it]) }
            },
            masteryBuckets = masteryBuckets,
            upcomingSchedule = upcomingSchedule,
            gradedReadingLevels = gradedReadingLevels,
            recentActivities = recentActivities,
            streakMap = streakMap,
            forgeRank = forgeRank,
            dailyQuests = dailyQuests,
            streakShields = profile.streakShields,
            shieldedYesterday = shieldedYesterday,
            blitzBestScore = profile.blitzBestScore,
            radicalForgeSolved = profile.radicalForgeSolved,
            bestComboEver = profile.bestComboEver,
        ) as TodayDashboardState
    }.emitLoadingOnce(TodayDashboardState.Loading)
    }

    suspend fun nextRecallPlan(): RecallPlan = observeTodayDashboard()
        .filterIsInstance<TodayDashboardState.Ready>().first().recallPlan

    suspend fun ensureStreakShieldApplied() {
        val now = clock.millis()
        val zone = clock.zone
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val prefs = store.preferences.first()
        val profile = ForgeProfileCodec.decode(prefs.gamificationJson)
        val reviews = store.reviews.first()
        val sessions = store.sessions.first()
        val minMillis = if (prefs.streakRequiresTarget) prefs.dailyTargetMinutes * 60_000L else 0L
        val (updated, consumed) = ForgeGamificationEngine.evaluateStreakShield(
            profile = profile,
            reviews = reviews,
            sessions = sessions,
            today = today,
            zone = zone,
            minStudyMillisPerDay = minMillis,
        )
        if (consumed) {
            store.updatePreferences { it.copy(gamificationJson = ForgeProfileCodec.encode(updated)) }
        }
    }

    fun observeDrawerStats(): Flow<DrawerStatsState> {
        val jlptOverviewFlow = cachedOneShot {
            reference.listStudyDeckLevels(StudySequenceFamily.JLPT) to reference.countTotalKanji()
        }
        return combine(
            store.reviews,
            store.sessions,
            jlptOverviewFlow,
        ) { reviews, sessions, (jlptLevels, totalKanjiCount) ->
            GuidedStudyMetrics.computeDrawerStats(
                reviews = reviews,
                sessions = sessions,
                jlptLevels = jlptLevels,
                totalKanjiCount = totalKanjiCount,
                zone = clock.zone,
            )
        }.onStart { emit(DrawerStatsState()) }
    }

    private data class ProgressUserInputs(
        val reviews: List<ReviewRecord>,
        val favorites: List<FavoriteRecord>,
        val cardStates: List<CardState>,
        val confusions: List<ConfusionPair>,
    )

    fun observeProgress(): Flow<ProgressState> {
        val jlptRefsFlow = cachedOneShot { reference.listStudyDeckRefs(StudySequenceFamily.JLPT) }
        val userInputsFlow = combine(
            store.reviews,
            store.favorites,
            store.cardStates,
            store.confusionPairs,
        ) { reviews, favorites, cardStates, confusions ->
            ProgressUserInputs(reviews, favorites, cardStates, confusions)
        }
        return combine(
            userInputsFlow,
            store.sessions,
            store.preferences,
            jlptRefsFlow,
            clockTick,
        ) { userInputs, sessions, prefs, jlptRefs, now ->
            val reviews = userInputs.reviews
            val favorites = userInputs.favorites
            val cardStates = userInputs.cardStates
            val confusions = userInputs.confusions.take(10)
            val hiddenKanjiIds = cardStates
                .filter { it.type == ReviewType.KANJI && (it.suspended || it.isBuried(now)) }
                .map { it.id }
                .toSet()
            val suspendedKanjiIds = cardStates
                .filter { it.type == ReviewType.KANJI && it.suspended }
                .map { it.id }
                .toSet()
            val hiddenWordIds = cardStates
                .filter { it.type == ReviewType.WORD && (it.suspended || it.isBuried(now)) }
                .map { it.id }
                .toSet()

            val zone = clock.zone
            val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
            val localStart = today.atStartOfDay(zone).toInstant().toEpochMilli()

            val kanjiReviews = reviews.filter { it.type == ReviewType.KANJI }
            val kanjiByChar = kanjiReviews.associateBy { it.id }

            val activeDates = buildSet {
                sessions.forEach { add(Instant.ofEpochMilli(it.finishedAt).atZone(zone).toLocalDate()) }
                reviews.forEach { add(Instant.ofEpochMilli(it.lastReviewedAt).atZone(zone).toLocalDate()) }
            }
            val (currentStreak, longestStreak) = computeStreaks(activeDates, today)

            val dayFormatter = DateTimeFormatter.ofPattern("EEE", Locale.getDefault())
            val forecast = (1..7).map { offset ->
                val date = today.plusDays(offset.toLong())
                val startMs = date.atStartOfDay(zone).toInstant().toEpochMilli()
                val endMs = date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
                val count = reviews.count {
                    it.dueAt in startMs until endMs &&
                        if (it.type == ReviewType.KANJI) it.id !in suspendedKanjiIds else true
                }
                DayForecast(
                    date = date,
                    label = date.format(dayFormatter),
                    dueCount = count,
                )
            }

            val profile = ForgeProfileCodec.decode(prefs.gamificationJson)
            fun tier(character: String) = KanjiWallClassifier.classify(
                kanjiByChar[character], character in suspendedKanjiIds, profile.practice[character],
            )
            val mastery = (5 downTo 1).mapNotNull { level ->
                val refs = jlptRefs[level].orEmpty()
                if (refs.isEmpty()) return@mapNotNull null
                val studied = refs.count { it.character in kanjiByChar || it.character in profile.practice }
                val mature = refs.count { tier(it.character) == KanjiMasteryTier.MATURE }
                JlptMasterySummary(
                    level = level,
                    total = refs.size,
                    studied = studied,
                    mature = mature,
                )
            }

            val allTrouble = kanjiReviews
                .filter { it.id !in suspendedKanjiIds && ReviewScheduler.isTroubleReview(it) }
                .sortedWith(
                    compareByDescending<ReviewRecord> { it.lapses }
                        .thenByDescending { it.difficulty ?: 0.0 }
                        .thenBy { it.stability ?: it.intervalDays },
                )
            val troubleTop = allTrouble.take(12)
            val troubleSummaries = if (troubleTop.isEmpty()) {
                emptyMap()
            } else {
                reference.getKanjiSummaries(troubleTop.map { it.id })
            }
            val troubleItems = troubleTop.mapNotNull { rev ->
                val summary = troubleSummaries[rev.id] ?: return@mapNotNull null
                TroubleKanjiItem(
                    code = summary.code,
                    character = summary.character,
                    meaning = summary.meaning,
                    lapses = rev.lapses,
                    difficulty = rev.difficulty,
                    intervalDays = rev.intervalDays,
                )
            }

            val confusionChars = confusions.flatMap { listOf(it.targetChar, it.confusedChar) }.distinct()
            val confusionSummaries = if (confusionChars.isEmpty()) {
                emptyMap()
            } else {
                reference.getKanjiSummaries(confusionChars)
            }
            val heatmap = ActivityHeatmapEngine.buildHeatmap(
                sessions = sessions,
                reviews = reviews,
                today = today,
                zone = zone,
                weeks = 16,
            )

            val totalXp = ForgeGamificationEngine.totalXp(kanjiReviews, sessions, profile)
            val forgeRank = ForgeGamificationEngine.rankForXp(totalXp)
            val matureTotal = kanjiReviews.count { tier(it.id) == KanjiMasteryTier.MATURE }
            val protectedDates = ForgeGamificationEngine.protectedDatesSet(profile)
            val effectiveActiveDates = activeDates + protectedDates.filter { !it.isAfter(today) }
            val (effectiveCurrentStreak, effectiveLongestStreak) = computeStreaks(effectiveActiveDates, today)
            val milestoneBadges = ForgeGamificationEngine.milestoneBadgesFor(
                profile = profile,
                totalStudiedKanji = kanjiReviews.size,
                matureKanjiCount = matureTotal,
                bestStreakDays = effectiveLongestStreak,
            )

            ProgressState.Ready(
                dueKanji = kanjiReviews.count { it.dueAt <= now && it.id !in hiddenKanjiIds },
                dueWords = reviews.count { it.type == ReviewType.WORD && it.dueAt <= now && it.id !in hiddenWordIds },
                favoriteKanji = favorites.count { it.type == ReviewType.KANJI },
                favoriteWords = favorites.count { it.type == ReviewType.WORD },
                reviewedToday = reviews.count { it.lastReviewedAt >= localStart },
                currentStreakDays = effectiveCurrentStreak,
                longestStreakDays = effectiveLongestStreak,
                forecastNext7Days = forecast,
                jlptMastery = mastery,
                troubleKanji = troubleItems,
                troubleKanjiCount = allTrouble.size,
                heatmap = heatmap,
                topConfusions = confusions,
                confusionSummaries = confusionSummaries,
                sessions = sessions,
                forgeRank = forgeRank,
                totalXp = totalXp,
                bestComboEver = profile.bestComboEver,
                blitzBestScore = profile.blitzBestScore,
                radicalForgeSolved = profile.radicalForgeSolved,
                twinDuelWins = profile.twinDuelWins,
                milestoneBadges = milestoneBadges,
            ) as ProgressState
        }.emitLoadingOnce(ProgressState.Loading)
    }

    internal fun computeStreaks(dates: Set<LocalDate>, today: LocalDate): Pair<Int, Int> {
        if (dates.isEmpty()) return 0 to 0
        val sorted = dates.sorted()
        var longest = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (sorted[i - 1].plusDays(1) == sorted[i]) {
                run += 1
                if (run > longest) longest = run
            } else {
                run = 1
            }
        }
        var current = 0
        var cursor = if (today in dates) today else today.minusDays(1)
        while (cursor in dates) {
            current += 1
            cursor = cursor.minusDays(1)
        }
        return current to longest
    }

    fun observeSequenceLevels(family: StudySequenceFamily): Flow<SequenceLevelsState> {
        val refsFlow = cachedOneShot { reference.listStudyDeckRefs(family) }
        return combine(refsFlow, store.reviews, store.preferences, clockTick) { refsByLevel, reviews, prefs, now ->
            val zone = clock.zone
            val localStart = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
            val kanjiReviews = reviews.filter { it.type == ReviewType.KANJI }.associateBy { it.id }
            val newToday = kanjiReviews.values.count { it.firstReviewedAt >= localStart }
            val remainingNew = (prefs.dailyNew - newToday).coerceAtLeast(0)
            val summaries = refsByLevel.entries.map { (level, refs) ->
                val learned = refs.count { it.character in kanjiReviews }
                val due = refs.count { kanjiReviews[it.character]?.dueAt?.let { dueAt -> dueAt <= now } == true }
                LevelProgressSummary(
                    deck = StudyDeckLevel(family, level, refs.size),
                    learned = learned,
                    due = due,
                )
            }
            SequenceLevelsState.Ready(
                family = family,
                levels = summaries,
                remainingNew = remainingNew,
                dailyNew = prefs.dailyNew,
            ) as SequenceLevelsState
        }.emitLoadingOnce(SequenceLevelsState.Loading)
            .catch { emit(SequenceLevelsState.Error(it.message ?: "Could not load sequence levels.")) }
    }

    fun observeSequenceSets(family: StudySequenceFamily, level: Int): Flow<SequenceSetsState> {
        val cardsFlow = cachedOneShot { reference.searchStudyDeck(family, level, offset = 0, limit = 7071) }
        return combine(cardsFlow, store.reviews, store.preferences, clockTick) { cards, reviews, prefs, now ->
            val zone = clock.zone
            val localStart = Instant.ofEpochMilli(now).atZone(zone).toLocalDate().atStartOfDay(zone).toInstant().toEpochMilli()
            val kanjiReviews = reviews.filter { it.type == ReviewType.KANJI }.associateBy { it.id }
            val newToday = kanjiReviews.values.count { it.firstReviewedAt >= localStart }
            val remainingNew = (prefs.dailyNew - newToday).coerceAtLeast(0)
            val sets = partitionIntoStudySets(cards, 10).mapIndexed { index, (batchOffset, batch) ->
                val learned = batch.count { it.character in kanjiReviews }
                val due = batch.count { kanjiReviews[it.character]?.dueAt?.let { dueAt -> dueAt <= now } == true }
                val newAvailable = minOf(batch.count { it.character !in kanjiReviews }, remainingNew)
                val canStudy = batch.isNotEmpty() && (due > 0 || learned > 0 || newAvailable > 0)
                val actionLabel = when {
                    !canStudy -> "Limit reached"
                    due > 0 -> "Review"
                    newAvailable == 0 -> "Review set"
                    else -> "Study"
                }
                DeckSetSummary(
                    setNumber = index + 1,
                    offset = batchOffset,
                    batchSize = batch.size,
                    totalInSet = batch.size,
                    learned = learned,
                    due = due,
                    newAvailable = newAvailable,
                    canStudy = canStudy,
                    actionLabel = actionLabel,
                    leadCharacter = batch.firstOrNull()?.character.orEmpty(),
                    kanjiItems = batch,
                )
            }
            SequenceSetsState.Ready(
                family = family,
                level = level,
                levelTitle = family.deckTitle(level),
                totalKanji = cards.size,
                sets = sets,
                remainingNew = remainingNew,
                dailyNew = prefs.dailyNew,
            ) as SequenceSetsState
        }.emitLoadingOnce(SequenceSetsState.Loading)
            .catch { emit(SequenceSetsState.Error(it.message ?: "Could not load study sets.")) }
    }

    fun observeWordDecks(): Flow<WordDecksState> {
        val refsFlow = cachedOneShot { reference.listJlptWordRefs() }
        return combine(refsFlow, store.reviews, clockTick) { refsByLevel, reviews, now ->
            val wordReviews = reviews.filter { it.type == ReviewType.WORD }.associateBy { it.id }
            val levels = (5 downTo 1).mapNotNull { level ->
                val ids = refsByLevel[level].orEmpty()
                if (ids.isEmpty()) return@mapNotNull null
                val learned = ids.count { it.toString() in wordReviews }
                val due = ids.count { wordReviews[it.toString()]?.dueAt?.let { dueAt -> dueAt <= now } == true }
                WordLevelSummary(
                    level = level,
                    totalWords = ids.size,
                    learned = learned,
                    due = due,
                )
            }
            WordDecksState.Ready(levels) as WordDecksState
        }.emitLoadingOnce(WordDecksState.Loading)
            .catch { emit(WordDecksState.Error(it.message ?: "Could not load JLPT word decks.")) }
    }

    fun observeWordDeckSets(level: Int): Flow<WordDeckSetsState> {
        val wordsFlow = cachedOneShot { reference.listJlptWords(level, offset = 0, limit = 5000) }
        return combine(wordsFlow, store.reviews, clockTick) { words, reviews, now ->
            val wordReviews = reviews.filter { it.type == ReviewType.WORD }.associateBy { it.id }
            var learnedTotal = 0
            var dueTotal = 0
            val sets = words.chunked(10).mapIndexed { index, batch ->
                val learned = batch.count { it.id.toString() in wordReviews }
                val due = batch.count { wordReviews[it.id.toString()]?.dueAt?.let { dueAt -> dueAt <= now } == true }
                learnedTotal += learned
                dueTotal += due
                val actionLabel = when {
                    due > 0 -> "Review"
                    learned < batch.size -> "Study"
                    else -> "Review set"
                }
                val leadWord = batch.firstOrNull()?.let {
                    it.forms.firstOrNull()?.takeIf(String::isNotBlank) ?: it.readings.firstOrNull()
                }.orEmpty()
                WordDeckSetSummary(
                    setNumber = index + 1,
                    offset = index * 10,
                    batchSize = batch.size,
                    totalInSet = batch.size,
                    learned = learned,
                    due = due,
                    actionLabel = actionLabel,
                    leadWord = leadWord,
                )
            }
            WordDeckSetsState.Ready(
                level = level,
                totalWords = words.size,
                learnedTotal = learnedTotal,
                dueTotal = dueTotal,
                sets = sets,
            ) as WordDeckSetsState
        }.emitLoadingOnce(WordDeckSetsState.Loading)
            .catch { emit(WordDeckSetsState.Error(it.message ?: "Could not load word sets.")) }
    }

    fun observeCollections(): Flow<CollectionsState> = combine(store.sets, store.favorites) { sets, favorites ->
        CollectionsState.Ready(
            sets = sets,
            favoriteKanjiCount = favorites.count { it.type == ReviewType.KANJI },
            favoriteWordCount = favorites.count { it.type == ReviewType.WORD },
        ) as CollectionsState
    }.emitLoadingOnce(CollectionsState.Loading)

    fun observeCollectionDetail(setId: String): Flow<CollectionDetailState> {
        val labelCache = mutableMapOf<String, ResolvedSetMember>()
        return combine(store.sets, store.observeSetItems(setId)) { sets, members ->
            val set = sets.firstOrNull { it.id == setId } ?: return@combine CollectionDetailState.NotFound
            val missingKanji = mutableListOf<String>()
            val missingWordIds = mutableListOf<Long>()
            for (member in members) {
                val key = "${member.type.name}:${member.itemId}"
                if (key !in labelCache) {
                    when (member.type) {
                        ReviewType.KANJI -> missingKanji += member.itemId
                        ReviewType.WORD -> member.itemId.toLongOrNull()?.let { missingWordIds += it }
                    }
                }
            }
            if (missingKanji.isNotEmpty()) {
                val fetched = reference.getKanjiSummaries(missingKanji)
                missingKanji.forEach { ch ->
                    val summary = fetched[ch]
                    val key = "${ReviewType.KANJI.name}:$ch"
                    labelCache[key] = ResolvedSetMember(
                        type = ReviewType.KANJI,
                        itemId = ch,
                        title = summary?.character ?: ch,
                        subtitle = summary?.meaning?.ifBlank { "Meaning unavailable" } ?: "Reference entry unavailable",
                        kanjiCode = summary?.code,
                    )
                }
            }
            if (missingWordIds.isNotEmpty()) {
                val fetched = reference.getWords(missingWordIds)
                missingWordIds.forEach { wordId ->
                    val word = fetched[wordId]
                    val key = "${ReviewType.WORD.name}:$wordId"
                    labelCache[key] = ResolvedSetMember(
                        type = ReviewType.WORD,
                        itemId = wordId.toString(),
                        title = word?.let { it.forms.firstOrNull() ?: it.readings.firstOrNull() } ?: wordId.toString(),
                        subtitle = word?.let { it.glosses.firstOrNull() ?: it.translation } ?: "Reference entry unavailable",
                        wordId = if (word != null) wordId else null,
                    )
                }
            }
            val resolved = members.map { member ->
                val key = "${member.type.name}:${member.itemId}"
                labelCache[key] ?: ResolvedSetMember(
                    type = member.type,
                    itemId = member.itemId,
                    title = member.itemId,
                    subtitle = "Reference entry unavailable",
                )
            }
            CollectionDetailState.Ready(set = set, members = resolved) as CollectionDetailState
        }.emitLoadingOnce(CollectionDetailState.Loading)
    }

    private data class KanjiReferenceBundle(
        val detail: KanjiDetail?,
        val similar: List<KanjiSummary> = emptyList(),
        val outlier: List<OutlierSummary> = emptyList(),
        val relatives: List<com.kanjiforge.app.data.reference.model.ComponentKanjiCandidate> = emptyList(),
    )

    private data class KanjiUserSnapshot(
        val favorites: List<FavoriteRecord>,
        val reviews: List<ReviewRecord>,
        val sets: List<StudySetSummary>,
        val memberSetIds: Set<String>,
        val note: String,
        val cardState: CardState?,
        val allCardStates: List<CardState>,
    )

    fun observeKanjiDetail(code: Int): Flow<KanjiDetailState> {
        val character = String(Character.toChars(code))
        val detailFlow = cachedOneShot {
            val detail = reference.getKanjiByCode(code)
            if (detail == null) {
                KanjiReferenceBundle(null)
            } else {
                KanjiReferenceBundle(
                    detail = detail,
                    similar = runCatching { reference.findSimilarKanji(detail, limit = 8) }.getOrDefault(emptyList()),
                    outlier = runCatching { reference.findOutlierForKanji(detail.summary.character, limit = 4) }.getOrDefault(emptyList()),
                    relatives = runCatching { reference.findComponentRelatives(detail, limit = 40) }.getOrDefault(emptyList()),
                )
            }
        }
        val membershipAndNoteFlow = combine(
            store.sets,
            store.observeContainingSetIds(ReviewType.KANJI, character),
            store.observeNote(ReviewType.KANJI, character),
            store.observeCardState(ReviewType.KANJI, character),
            store.cardStates,
        ) { sets, memberSetIds, note, cardState, allCardStates ->
            listOf(sets, memberSetIds, note.orEmpty(), cardState, allCardStates)
        }
        val userSnapshotFlow = combine(
            store.favorites,
            store.reviews,
            membershipAndNoteFlow,
        ) { favorites, reviews, extra ->
            @Suppress("UNCHECKED_CAST")
            KanjiUserSnapshot(
                favorites = favorites,
                reviews = reviews,
                sets = extra[0] as List<StudySetSummary>,
                memberSetIds = extra[1] as Set<String>,
                note = extra[2] as String,
                cardState = extra[3] as CardState?,
                allCardStates = extra[4] as List<CardState>,
            )
        }
        return combine(detailFlow, userSnapshotFlow, clockTick, store.preferences) { bundle, user, now, prefs ->
            val detail = bundle.detail ?: return@combine KanjiDetailState.NotFound
            val kanjiReviewsByChar = user.reviews.filter { it.type == ReviewType.KANJI }.associateBy { it.id }
            val suspendedChars = user.allCardStates
                .filter { it.type == ReviewType.KANJI && it.suspended }
                .map { it.id }
                .toSet()
            val isSaved = user.favorites.any { it.type == ReviewType.KANJI && it.id == detail.summary.character }
            val review = kanjiReviewsByChar[detail.summary.character]
            val dueText = review?.let { formatDueStatus(it.dueAt, now, clock.zone) }
            val recallPct = review?.let {
                (scheduler.currentRetrievability(it, now) * 100.0).roundToInt().coerceIn(0, 100)
            }
            val choices = user.sets.map { set ->
                CollectionChoice(id = set.id, name = set.name, containsItem = set.id in user.memberSetIds)
            }
            val familyAnalysis = PhoneticFamilyAnalyzer.analyze(
                detail = detail,
                candidates = bundle.relatives,
                reviewsByChar = kanjiReviewsByChar,
                suspendedChars = suspendedChars,
            )
            KanjiDetailState.Ready(
                detail = detail,
                isSaved = isSaved,
                review = review,
                dueText = dueText,
                collectionChoices = choices,
                note = user.note,
                retrievabilityPercent = recallPct,
                cardState = user.cardState,
                similarKanji = bundle.similar,
                outlierEntries = bundle.outlier,
                practice = ForgeProfileCodec.decode(prefs.gamificationJson).practice[detail.summary.character],
                familyAnalysis = familyAnalysis,
            ) as KanjiDetailState
        }.emitLoadingOnce(KanjiDetailState.Loading)
            .catch { emit(KanjiDetailState.Error(it.message ?: "Could not open this character.")) }
    }

    private data class WordUserSnapshot(
        val favorites: List<FavoriteRecord>,
        val sets: List<StudySetSummary>,
        val memberSetIds: Set<String>,
        val note: String,
        val cardState: CardState?,
        val review: ReviewRecord?,
    )

    fun observeWordDetail(id: Long): Flow<WordDetailState> {
        val wordAndKanjiFlow = cachedOneShot {
            val word = reference.getWord(id)
            val contained = if (word != null) {
                val chars = extractKanjiCharacters(word.forms.joinToString(" "))
                if (chars.isEmpty()) emptyList()
                else {
                    val map = reference.getKanjiSummaries(chars)
                    chars.mapNotNull { map[it] }
                }
            } else {
                emptyList()
            }
            word to contained
        }
        val extraFlow = combine(
            store.observeContainingSetIds(ReviewType.WORD, id.toString()),
            store.observeNote(ReviewType.WORD, id.toString()),
            store.observeCardState(ReviewType.WORD, id.toString()),
            store.reviews,
        ) { memberSetIds, note, cardState, reviews ->
            val review = reviews.firstOrNull { it.type == ReviewType.WORD && it.id == id.toString() }
            listOf(memberSetIds, note.orEmpty(), cardState, review)
        }
        val userSnapshotFlow = combine(
            store.favorites,
            store.sets,
            extraFlow,
        ) { favorites, sets, extra ->
            @Suppress("UNCHECKED_CAST")
            WordUserSnapshot(
                favorites = favorites,
                sets = sets,
                memberSetIds = extra[0] as Set<String>,
                note = extra[1] as String,
                cardState = extra[2] as CardState?,
                review = extra[3] as ReviewRecord?,
            )
        }
        return combine(
            wordAndKanjiFlow,
            userSnapshotFlow,
        ) { (word, containedKanji), user ->
            if (word == null) return@combine WordDetailState.NotFound
            val isSaved = user.favorites.any { it.type == ReviewType.WORD && it.id == id.toString() }
            val choices = user.sets.map { set ->
                CollectionChoice(id = set.id, name = set.name, containsItem = set.id in user.memberSetIds)
            }
            WordDetailState.Ready(
                word = word,
                isSaved = isSaved,
                collectionChoices = choices,
                note = user.note,
                containedKanji = containedKanji,
                cardState = user.cardState,
                review = user.review,
            ) as WordDetailState
        }.emitLoadingOnce(WordDetailState.Loading)
            .catch { emit(WordDetailState.Error(it.message ?: "Could not open this word.")) }
    }

    suspend fun searchKanjiPage(
        query: String,
        filter: KanjiFilter,
        offset: Int,
        limit: Int,
    ): PagedResult<KanjiSummary> {
        val now = clock.millis()
        val favorites = store.favorites.first()
        val reviews = store.reviews.first()
        val savedCodes = favorites.asSequence()
            .filter { it.type == ReviewType.KANJI }
            .mapNotNull { it.id.codePointAtOrNull() }
            .toSet()
        val kanjiReviews = reviews.filter { it.type == ReviewType.KANJI }
        val dueCodes = kanjiReviews.asSequence()
            .filter { it.dueAt <= now }
            .mapNotNull { it.id.codePointAtOrNull() }
            .toSet()
        val reviewCodesByRating = kanjiReviews.groupBy { it.lastRating }
            .mapValues { (_, items) -> items.mapNotNull { it.id.codePointAtOrNull() }.toSet() }
        val reviewedCodes = kanjiReviews.asSequence()
            .mapNotNull { it.id.codePointAtOrNull() }
            .toSet()
        return reference.searchKanji(
            query = query,
            filters = filter,
            offset = offset,
            limit = limit,
            savedCodes = savedCodes,
            dueCodes = dueCodes,
            reviewCodesByRating = reviewCodesByRating,
            reviewedCodes = reviewedCodes,
        )
    }

    suspend fun searchWordsPage(
        query: String,
        filter: WordFilter,
        offset: Int,
        limit: Int,
    ): PagedResult<WordSummary> {
        val parsed = WordSearchQueryParser.parse(query, filter)
        val savedIds = if (parsed.effectiveFilter.savedOnly) {
            store.favorites.first()
                .asSequence()
                .filter { it.type == ReviewType.WORD }
                .mapNotNull { it.id.toLongOrNull() }
                .toSet()
        } else {
            emptySet()
        }
        return reference.searchWords(
            query = parsed.text,
            filters = parsed.effectiveFilter,
            offset = offset,
            limit = limit,
            savedWordIds = savedIds,
        )
    }

    suspend fun countWordsMatching(
        query: String,
        filter: WordFilter,
        cap: Int = 1001,
    ): Int {
        val parsed = WordSearchQueryParser.parse(query, filter)
        val savedIds = if (parsed.effectiveFilter.savedOnly) {
            store.favorites.first()
                .asSequence()
                .filter { it.type == ReviewType.WORD }
                .mapNotNull { it.id.toLongOrNull() }
                .toSet()
        } else {
            emptySet()
        }
        return reference.countMatchingWords(
            query = parsed.text,
            filters = parsed.effectiveFilter,
            savedWordIds = savedIds,
            cap = cap,
        )
    }

    suspend fun recordRecentActivity(
        entry: RecentActivityEntry,
        addedStudyMillis: Long = 0L,
    ) {
        val now = clock.millis()
        store.updatePreferences { prefs ->
            val current = RecentActivityCodec.decode(prefs.recentActivityJson)
            val merged = RecentActivityCodec.mergeActivity(
                existing = current,
                entry = entry,
                addedStudyMillis = addedStudyMillis,
                nowMillis = now,
            )
            prefs.copy(recentActivityJson = RecentActivityCodec.encode(merged))
        }
    }

    suspend fun toggleFavorite(type: ReviewType, id: String, saved: Boolean) =
        store.toggleFavorite(type, id, saved)

    suspend fun saveNote(type: ReviewType, id: String, text: String) =
        store.saveNote(type, id, text)

    suspend fun setSuspended(type: ReviewType, id: String, suspended: Boolean) =
        store.setSuspended(type, id, suspended)

    suspend fun buryUntilTomorrow(type: ReviewType, id: String) {
        val zone = clock.zone
        val tomorrowStart = Instant.ofEpochMilli(clock.millis())
            .atZone(zone)
            .toLocalDate()
            .plusDays(1)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()
        store.buryUntil(type, id, tomorrowStart)
    }

    suspend fun resetReview(type: ReviewType, id: String) =
        store.resetReview(type, id)

    suspend fun analyzeText(text: String): TextAnalysisResult = TextAnalyzer.analyze(
        text = text,
        catalog = reference,
        reviews = store.reviews.first(),
        favorites = store.favorites.first(),
        cardStates = store.cardStates.first(),
        now = clock.millis(),
    )

    suspend fun createCollectionWithKanji(name: String, kanjiChars: List<String>): String =
        store.createSet(name, kanjiChars.distinct(), emptyList())

    suspend fun createCollectionWithWords(name: String, wordIds: List<Long>): String =
        store.createSet(name, emptyList(), wordIds.distinct())

    suspend fun exportCollectionAnkiTsv(setId: String): String {
        val setSummary = store.sets.first().firstOrNull { it.id == setId }
        val members = store.getSetItems(setId)
        val kanjiDetails = members.filter { it.type == ReviewType.KANJI }
            .mapNotNull { reference.getKanji(it.itemId) }
        val wordIds = members.filter { it.type == ReviewType.WORD }
            .mapNotNull { it.itemId.toLongOrNull() }
        val words = if (wordIds.isEmpty()) emptyList() else {
            val map = reference.getWords(wordIds)
            wordIds.mapNotNull { map[it] }
        }
        val notesMap = store.notes.first()
            .associate { "${it.type.name.lowercase()}:${it.id}" to it.text }
        return CollectionTransfer.exportAnkiTsv(
            kanji = kanjiDetails,
            words = words,
            notes = notesMap,
            deckTag = setSummary?.name ?: "Collection",
        )
    }

    suspend fun exportTroubleKanjiAnkiTsv(): String {
        val now = clock.millis()
        val suspendedChars = store.cardStates.first()
            .filter { it.type == ReviewType.KANJI && it.suspended }
            .map { it.id }
            .toSet()
        val troubleReviews = store.reviews.first()
            .filter { it.type == ReviewType.KANJI && it.id !in suspendedChars && ReviewScheduler.isTroubleReview(it) }
            .sortedWith(
                compareByDescending<ReviewRecord> { it.lapses }
                    .thenByDescending { it.difficulty ?: 0.0 }
                    .thenBy { it.stability ?: it.intervalDays },
            )
            .take(50)
        val kanjiDetails = troubleReviews.mapNotNull { reference.getKanji(it.id) }
        val notesMap = store.notes.first()
            .associate { "${it.type.name.lowercase()}:${it.id}" to it.text }
        return CollectionTransfer.exportAnkiTsv(
            kanji = kanjiDetails,
            words = emptyList(),
            notes = notesMap,
            deckTag = "Trouble_Kanji",
        )
    }

    suspend fun setCollectionMembership(setId: String, type: ReviewType, itemId: String, member: Boolean) {
        if (member) store.addSetItem(setId, type, itemId)
        else store.removeSetItem(setId, type, itemId)
    }

    suspend fun createCollectionWithItem(name: String, type: ReviewType, itemId: String): String = when (type) {
        ReviewType.KANJI -> store.createSet(name, listOf(itemId), emptyList())
        ReviewType.WORD -> store.createSet(name, emptyList(), listOf(itemId.toLong()))
    }

    suspend fun createCollectionFromFavorites(name: String): String {
        val favorites = store.favorites.first()
        val kanji = favorites.filter { it.type == ReviewType.KANJI }.map { it.id }
        val words = favorites.filter { it.type == ReviewType.WORD }.mapNotNull { it.id.toLongOrNull() }
        return store.createSet(name, kanji, words)
    }

    suspend fun moveCollectionMember(setId: String, type: ReviewType, itemId: String, direction: Int) =
        store.moveSetItem(setId, type, itemId, direction)

    suspend fun removeCollectionMember(setId: String, type: ReviewType, itemId: String) =
        store.removeSetItem(setId, type, itemId)

    suspend fun deleteCollection(setId: String) = store.deleteSet(setId)

    suspend fun setVacationMode(enabled: Boolean) = store.setVacationMode(enabled)

    suspend fun updateDailyNew(dailyNew: Int) {
        store.updatePreferences { it.copy(dailyNew = dailyNew.coerceIn(5, 200)) }
    }

    suspend fun clearConfusions() = store.clearConfusions()

    fun observeKanjiWall(family: StudySequenceFamily): Flow<KanjiWallState> {
        val deckFlow = cachedOneShot {
            val refsByLevel = reference.listStudyDeckRefs(family)
            val allChars = refsByLevel.values.flatten().map { it.character }.distinct()
            val summaries = reference.getKanjiSummaries(allChars)
            refsByLevel to summaries
        }
        return combine(deckFlow, store.reviews, store.cardStates, clockTick, store.preferences) { (refsByLevel, summaries), reviews, cardStates, now, prefs ->
            val practice = ForgeProfileCodec.decode(prefs.gamificationJson).practice
            val kanjiReviews = reviews.filter { it.type == ReviewType.KANJI }.associateBy { it.id }
            val suspended = cardStates.filter { it.type == ReviewType.KANJI && it.suspended }.map { it.id }.toSet()
            val buried = cardStates.filter { it.type == ReviewType.KANJI && it.isBuried(now) }.map { it.id }.toSet()

            val tiles = refsByLevel.entries.flatMap { (level, refs) ->
                refs.map { ref ->
                    val review = kanjiReviews[ref.character]
                    val tier = KanjiWallClassifier.classify(review, ref.character in suspended, practice[ref.character])
                    val isDue = review != null && review.dueAt <= now && ref.character !in suspended && ref.character !in buried
                    KanjiWallTile(
                        code = ref.code,
                        character = ref.character,
                        meaning = summaries[ref.character]?.meaning.orEmpty(),
                        level = level,
                        tier = tier,
                        isDue = isDue,
                    )
                }
            }.distinctBy { it.code }

            KanjiWallState.Ready(
                family = family,
                tiles = tiles,
                totalCount = tiles.size,
                studiedCount = tiles.count { it.tier != KanjiMasteryTier.UNSEEN },
                matureCount = tiles.count { it.tier == KanjiMasteryTier.MATURE },
                dueCount = tiles.count { it.isDue },
            ) as KanjiWallState
        }.emitLoadingOnce(KanjiWallState.Loading)
            .catch { emit(KanjiWallState.Error(it.message ?: "Could not load Kanji Wall.")) }
    }

    fun observeSentenceReader(jlpt: Int? = null): Flow<SentenceReaderState> {
        val sentencesFlow = cachedOneShot {
            if (jlpt != null) return@cachedOneShot readingCatalog().levels[jlpt].orEmpty()
            val reviewedCodes = store.reviews.first()
                .filter { it.type == ReviewType.KANJI }
                .mapNotNull { it.id.codePointAtOrNull() }
            reference.listCandidateSentencesForKanji(reviewedCodes, limit = 100)
        }
        return combine(sentencesFlow, store.reviews) { sentences, reviews ->
            val knownKanji = reviews
                .filter { it.type == ReviewType.KANJI }
                .map { it.id }
                .toSet()
            val ranked = SentenceImmersionEngine.rankSentences(sentences, knownKanji)
            SentenceReaderState.Ready(
                sentences = ranked,
                knownKanjiCount = knownKanji.size,
                oneUnknownCount = ranked.count { it.readability == SentenceReadability.ONE_UNKNOWN },
                fullyReadableCount = ranked.count { it.readability == SentenceReadability.FULLY_READABLE },
            ) as SentenceReaderState
        }.emitLoadingOnce(SentenceReaderState.Loading)
            .catch { emit(SentenceReaderState.Error(it.message ?: "Could not load sentences.")) }
    }

    suspend fun loadQuickInspectKanji(character: String): QuickInspectKanji? {
        val detail = reference.getKanji(character) ?: return null
        val reviews = store.reviews.first()
        val favorites = store.favorites.first()
        val cardState = store.observeCardState(ReviewType.KANJI, detail.summary.character).first()
        val review = reviews.firstOrNull { it.type == ReviewType.KANJI && it.id == detail.summary.character }
        val isSaved = favorites.any { it.type == ReviewType.KANJI && it.id == detail.summary.character }
        val tier = KanjiWallClassifier.classify(review, cardState?.suspended == true)
        val dueText = review?.let { formatDueStatus(it.dueAt, clock.millis(), clock.zone) }
        return QuickInspectKanji(
            detail = detail,
            isSaved = isSaved,
            tier = tier,
            dueText = dueText,
        )
    }

    suspend fun loadCommuteCards(source: CommuteSource, limit: Int = 25): List<CommuteCard> {
        val now = clock.millis()
        val reviews = store.reviews.first()
        val cardStates = store.cardStates.first()
        val hiddenIds = cardStates
            .filter { (it.suspended || it.isBuried(now)) }
            .map { "${it.type.name}:${it.id}" }
            .toSet()

        return when (source) {
            CommuteSource.KANJI -> {
                val kanjiReviews = reviews
                    .filter { it.type == ReviewType.KANJI && "${ReviewType.KANJI.name}:${it.id}" !in hiddenIds }
                val dueChars = kanjiReviews.filter { it.dueAt <= now }.sortedBy { it.dueAt }.map { it.id }
                val recentChars = kanjiReviews.sortedBy { it.lastReviewedAt }.map { it.id }
                val chars = (dueChars + recentChars).distinct().take(limit).ifEmpty {
                    reference.searchStudyDeck(StudySequenceFamily.JLPT, level = 5, limit = limit)
                        .map { it.character }
                }
                chars.mapNotNull { ch ->
                    val detail = reference.getKanji(ch) ?: return@mapNotNull null
                    val readingList = (detail.on + detail.kun).filter(String::isNotBlank).distinct()
                    val spoken = readingList.firstOrNull() ?: detail.summary.character
                    val sentence = detail.sentences.firstOrNull()
                    CommuteCard(
                        id = detail.summary.character,
                        headline = detail.summary.character,
                        reading = readingList.take(3).joinToString(" · "),
                        spokenText = spoken,
                        meaning = detail.summary.meaning.ifBlank { detail.translation },
                        exampleJapanese = sentence?.plainText,
                        exampleEnglish = sentence?.translation,
                    )
                }
            }
            CommuteSource.WORDS -> {
                val wordReviews = reviews
                    .filter { it.type == ReviewType.WORD && "${ReviewType.WORD.name}:${it.id}" !in hiddenIds }
                val dueIds = wordReviews.filter { it.dueAt <= now }.sortedBy { it.dueAt }.mapNotNull { it.id.toLongOrNull() }
                val recentIds = wordReviews.sortedBy { it.lastReviewedAt }.mapNotNull { it.id.toLongOrNull() }
                val ids = (dueIds + recentIds).distinct().take(limit)
                val words = if (ids.isNotEmpty()) {
                    val map = reference.getWords(ids)
                    ids.mapNotNull { map[it] }
                } else {
                    reference.listJlptWords(level = 5, limit = limit)
                }
                words.map { w ->
                    val head = w.forms.firstOrNull()?.takeIf(String::isNotBlank)
                        ?: w.readings.firstOrNull().orEmpty()
                    val reading = w.readings.firstOrNull().orEmpty()
                    CommuteCard(
                        id = w.id.toString(),
                        headline = head,
                        reading = reading,
                        spokenText = reading.ifBlank { head },
                        meaning = w.glosses.take(3).joinToString("; ").ifBlank { w.translation },
                    )
                }
            }
        }
    }

    private fun <T> Flow<T>.emitLoadingOnce(loading: T): Flow<T> {
        var emitted = false
        return onStart {
            if (!emitted) {
                emitted = true
                emit(loading)
            }
        }
    }

    private fun <T> cachedOneShot(loader: suspend () -> T): Flow<T> {
        var loaded = false
        var cached: T? = null
        return flow {
            if (!loaded) {
                cached = loader()
                loaded = true
            }
            @Suppress("UNCHECKED_CAST")
            emit(cached as T)
        }
    }

    private fun String.codePointAtOrNull(): Int? =
        if (isEmpty()) null else codePointAt(0).takeIf { it > 0 }
}
