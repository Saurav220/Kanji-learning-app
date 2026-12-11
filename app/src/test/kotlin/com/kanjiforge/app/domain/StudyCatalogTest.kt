package com.kanjiforge.app.domain

import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.FakeStudyStore
import com.kanjiforge.app.MutableClock
import com.kanjiforge.app.data.reference.SqliteReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.PartOfSpeech
import com.kanjiforge.app.data.reference.model.StudySequenceFamily
import com.kanjiforge.app.data.reference.model.WordSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class StudyCatalogTest {

    @Test
    fun todayDashboardEmitsLoadingThenReadyAndRefreshesOnClockRollover() = runTest {
        val clock = MutableClock(1_700_000_000_000L) // 2023-11-14T22:13:20Z
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val studyCatalog = StudyCatalog(catalog, store, clock, tickIntervalMs = 0L)

        // Review a kanji with AGAIN -> due in 10 minutes
        store.recordReview(ReviewType.KANJI, "日", Rating.AGAIN, clock.millis())

        val collected = mutableListOf<TodayDashboardState>()
        val job = backgroundScope.launch {
            studyCatalog.observeTodayDashboard().collect { collected += it }
        }
        runCurrent()

        assertTrue(collected.first() is TodayDashboardState.Loading)
        val initialReady = collected.last() as TodayDashboardState.Ready
        assertEquals(0, initialReady.dueKanji)
        assertEquals(1, initialReady.newKanjiToday)
        assertFalse(initialReady.showBeginnerPrompt)

        // Advance 11 minutes -> 10-minute AGAIN review becomes due
        clock.advanceMinutes(11)
        studyCatalog.refreshClock()
        runCurrent()
        val afterTenMin = collected.last() as TodayDashboardState.Ready
        assertEquals(1, afterTenMin.dueKanji)

        // Advance 1 day -> newKanjiToday resets to 0 for the new local date
        clock.advanceDays(1)
        studyCatalog.refreshClock()
        runCurrent()
        val nextDay = collected.last() as TodayDashboardState.Ready
        assertEquals(0, nextDay.newKanjiToday)
        job.cancel()
    }

    @Test
    fun collectionDetailCachesLabelsAcrossReordersAndDetailStatesHandleMissing() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val studyCatalog = StudyCatalog(catalog, store, clock, tickIntervalMs = 0L)

        val d1 = KanjiDetail(
            KanjiSummary(1, "日", "day", 4, 5, 1, 1), "", listOf("ニチ"), emptyList(), emptyList(),
            "", emptyList(), emptyList(), "", null, "", emptyList(), emptyList(), emptyList(),
        )
        val d2 = KanjiDetail(
            KanjiSummary(2, "月", "month", 4, 5, 1, 2), "", listOf("ゲツ"), emptyList(), emptyList(),
            "", emptyList(), emptyList(), "", null, "", emptyList(), emptyList(), emptyList(),
        )
        catalog.addKanji(d1)
        catalog.addKanji(d2)
        catalog.wordsById[10L] = WordSummary(10L, listOf("日本"), listOf("にほん"), listOf("nihon"), listOf("Japan"), listOf("n"), 5, true, "", "")

        val setId = store.createSet("Core", listOf("日", "月"), listOf(10L))

        val states = mutableListOf<CollectionDetailState>()
        val job = backgroundScope.launch {
            studyCatalog.observeCollectionDetail(setId).collect { states += it }
        }
        runCurrent()

        val initial = states.last() as CollectionDetailState.Ready
        assertEquals(listOf("日", "月", "日本"), initial.members.map { it.title })
        val lookupsBeforeReorder = catalog.getKanjiSummariesCalls + catalog.getWordsCalls

        store.moveSetItem(setId, ReviewType.KANJI, "月", -1)
        runCurrent()

        val reordered = states.last() as CollectionDetailState.Ready
        assertEquals(listOf("月", "日", "日本"), reordered.members.map { it.title })
        assertEquals(
            "Reordering existing members must reuse cached labels without querying SQLite again",
            lookupsBeforeReorder,
            catalog.getKanjiSummariesCalls + catalog.getWordsCalls,
        )

        val missingKanji = studyCatalog.observeKanjiDetail(999999).take(2).toList()
        assertEquals(KanjiDetailState.Loading, missingKanji[0])
        assertEquals(KanjiDetailState.NotFound, missingKanji[1])

        val missingWord = studyCatalog.observeWordDetail(999999L).take(2).toList()
        assertEquals(WordDetailState.Loading, missingWord[0])
        assertEquals(WordDetailState.NotFound, missingWord[1])
        job.cancel()
    }

    @Test
    fun sequenceLevelsComputeLearnedAndDueCountsFromRefs() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val studyCatalog = StudyCatalog(catalog, store, clock, tickIntervalMs = 0L)

        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(
            KanjiSummary(1, "一", "one", 1, 5, 1, 1),
            KanjiSummary(2, "二", "two", 2, 5, 1, 2),
        )
        store.recordReview(ReviewType.KANJI, "一", Rating.AGAIN, clock.millis() - 700_000L)

        val states = studyCatalog.observeSequenceLevels(StudySequenceFamily.JLPT).take(2).toList()
        val ready = states[1] as SequenceLevelsState.Ready
        assertEquals(1, ready.levels.size)
        assertEquals(1, ready.levels.first().learned)
        assertEquals(1, ready.levels.first().due)
    }

    @Test
    fun partOfSpeechTagsMatchActualCatalogTagsAndRejectFalsePositives() {
        assertTrue(PartOfSpeech.NOUN.matchesTags(listOf("n", "k1")))
        assertTrue(PartOfSpeech.VERB.matchesTags(listOf("v1", "vt")))
        assertTrue(PartOfSpeech.VERB.matchesTags(listOf("v5r", "vi")))
        assertTrue(PartOfSpeech.VERB.matchesTags(listOf("vs")))
        assertFalse(PartOfSpeech.VERB.matchesTags(listOf("proverb", "vulg")))
        assertTrue(PartOfSpeech.ADJ_I.matchesTags(listOf("adji")))
        assertTrue(PartOfSpeech.ADJ_NA.matchesTags(listOf("adjna")))
        assertTrue(PartOfSpeech.ADVERB.matchesTags(listOf("adv")))

        assertFalse("1-char queries must bypass 2-gram FTS", SqliteReferenceCatalog.wordSearchUsesFts("日"))
        assertFalse("1-char ASCII queries must bypass 2-gram FTS", SqliteReferenceCatalog.wordSearchUsesFts("a"))
        assertTrue("2+ char queries should use FTS", SqliteReferenceCatalog.wordSearchUsesFts("日本"))
    }

    @Test
    fun progressObserveAndDetailNotes_computeStreaksForecastMasteryTroubleAndContainedKanji() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val dayMs = 86_400_000L
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val studyCatalog = StudyCatalog(catalog, store, clock, tickIntervalMs = 0L)

        val d1 = KanjiDetail(
            KanjiSummary(0x65E5, "日", "day", 4, 5, 1, 1), "", listOf("ニチ"), emptyList(), emptyList(),
            "", emptyList(), emptyList(), "", null, "", emptyList(), emptyList(), emptyList(),
        )
        val d2 = KanjiDetail(
            KanjiSummary(0x672C, "本", "book", 5, 5, 1, 2), "", listOf("ホン"), emptyList(), emptyList(),
            "", emptyList(), emptyList(), "", null, "", emptyList(), emptyList(), emptyList(),
        )
        catalog.addKanji(d1)
        catalog.addKanji(d2)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(d1.summary, d2.summary)
        catalog.wordsById[10L] = WordSummary(10L, listOf("日本"), listOf("にほん"), listOf("nihon"), listOf("Japan"), listOf("n"), 5, true, "", "")

        store._reviews.value = listOf(
            ReviewRecord(
                type = ReviewType.KANJI,
                id = "日",
                repetitions = 4,
                intervalDays = 25.0,
                dueAt = clock.millis() + 2 * dayMs,
                lastReviewedAt = clock.millis(),
                firstReviewedAt = clock.millis() - 30 * dayMs,
                lastRating = Rating.GOOD,
                stability = 25.0,
                difficulty = 4.0,
                lapses = 0,
            ),
            ReviewRecord(
                type = ReviewType.KANJI,
                id = "本",
                repetitions = 0,
                intervalDays = 1.0,
                dueAt = clock.millis() - 1000L,
                lastReviewedAt = clock.millis() - dayMs,
                firstReviewedAt = clock.millis() - 2 * dayMs,
                lastRating = Rating.AGAIN,
                stability = 1.0,
                difficulty = 8.2,
                lapses = 2,
            ),
        )
        store._sessions.value = listOf(
            SessionRecord("s1", SessionMode.CARDS, clock.millis() - 2 * dayMs, clock.millis() - 2 * dayMs, 5, 5),
            SessionRecord("s2", SessionMode.CARDS, clock.millis() - dayMs, clock.millis() - dayMs, 5, 4),
            SessionRecord("s3", SessionMode.CARDS, clock.millis(), clock.millis(), 3, 3),
        )

        val progressStates = studyCatalog.observeProgress().take(2).toList()
        val progress = progressStates[1] as ProgressState.Ready
        assertEquals(3, progress.currentStreakDays)
        assertEquals(3, progress.longestStreakDays)
        assertEquals(7, progress.forecastNext7Days.size)
        assertTrue(progress.forecastNext7Days.sumOf { it.dueCount } >= 1)
        assertEquals(1, progress.jlptMastery.size)
        assertEquals(2, progress.jlptMastery.first().studied)
        assertEquals(1, progress.jlptMastery.first().mature)
        assertEquals(1, progress.troubleKanjiCount)
        assertEquals("本", progress.troubleKanji.first().character)

        studyCatalog.saveNote(ReviewType.KANJI, "日", "Sun mnemonic")
        studyCatalog.saveNote(ReviewType.WORD, "10", "Country name")

        val kanjiDetail = studyCatalog.observeKanjiDetail(0x65E5).take(2).toList()[1] as KanjiDetailState.Ready
        assertEquals("Sun mnemonic", kanjiDetail.note)
        assertTrue((kanjiDetail.retrievabilityPercent ?: 0) in 90..100)

        val wordDetail = studyCatalog.observeWordDetail(10L).take(2).toList()[1] as WordDetailState.Ready
        assertEquals("Country name", wordDetail.note)
        assertEquals(listOf("日", "本"), wordDetail.containedKanji.map { it.character })
    }

    @Test
    fun suspendedAndBuriedCardsAreExcludedFromDueCountsAndExportTsvWorks() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val studyCatalog = StudyCatalog(catalog, store, clock, tickIntervalMs = 0L)

        val d1 = KanjiDetail(
            KanjiSummary(0x65E5, "日", "day", 4, 5, 1, 1), "", listOf("ニチ"), listOf("ひ"), emptyList(),
            "nichi", emptyList(), emptyList(), "", 72, "Sun", emptyList(), emptyList(), emptyList(),
        )
        val d2 = KanjiDetail(
            KanjiSummary(0x65E9, "早", "early", 6, 4, 1, 2), "", listOf("ソウ"), listOf("はやい"), emptyList(),
            "sou", emptyList(), emptyList(), "", 72, "", emptyList(), emptyList(), emptyList(),
        )
        catalog.addKanji(d1)
        catalog.addKanji(d2)
        store._reviews.value = listOf(
            ReviewRecord(ReviewType.KANJI, "日", 1, 1.0, dueAt = clock.millis() - 5000L, lastReviewedAt = clock.millis() - 86_400_000L, firstReviewedAt = clock.millis() - 86_400_000L, lastRating = Rating.GOOD),
            ReviewRecord(ReviewType.KANJI, "早", 1, 1.0, dueAt = clock.millis() - 5000L, lastReviewedAt = clock.millis() - 86_400_000L, firstReviewedAt = clock.millis() - 86_400_000L, lastRating = Rating.GOOD),
        )
        store.setSuspended(ReviewType.KANJI, "日", true)
        studyCatalog.buryUntilTomorrow(ReviewType.KANJI, "早")

        val dashStates = studyCatalog.observeTodayDashboard().take(2).toList()
        val dash = dashStates[1] as TodayDashboardState.Ready
        assertEquals(0, dash.dueKanji)

        val detail = studyCatalog.observeKanjiDetail(0x65E5).take(2).toList()[1] as KanjiDetailState.Ready
        assertEquals(true, detail.cardState?.suspended)
        assertTrue(detail.similarKanji.any { it.character == "早" })

        val setId = store.createSet("Solar", listOf("日"), emptyList())
        store.saveNote(ReviewType.KANJI, "日", "Core character")
        val tsv = studyCatalog.exportCollectionAnkiTsv(setId)
        assertTrue(tsv.startsWith("Front\tReading\tMeaning\tNotes\tTags"))
        assertTrue(tsv.contains("日\tニチ · ひ\tday"))
        assertTrue(tsv.contains("Core character"))
    }

    @Test
    fun vacationModeShiftsDueDatesKanjiWallAndSentenceReaderAndConfusionsWork() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val studyCatalog = StudyCatalog(catalog, store, clock, tickIntervalMs = 0L)

        val dSun = KanjiDetail(
            KanjiSummary(0x65E5, "日", "day", 4, 5, 1, 1), "day", listOf("ニチ"), listOf("ひ"), emptyList(),
            "nichi", emptyList(), emptyList(), "", null, "", emptyList(),
            listOf(com.kanjiforge.app.data.reference.model.SentenceSummary(10L, "日[ひ]と月[つき]が出[で]る。", "Sun and moon appear.")),
            emptyList(),
        )
        val dMoon = KanjiDetail(
            KanjiSummary(0x6708, "月", "moon", 4, 5, 1, 2), "moon", listOf("ゲツ"), listOf("つき"), emptyList(),
            "getsu", emptyList(), emptyList(), "", null, "", emptyList(), emptyList(), emptyList(),
        )
        catalog.addKanji(dSun)
        catalog.addKanji(dMoon)
        catalog.sequenceDecks[StudySequenceFamily.JLPT to 5] = listOf(dSun.summary, dMoon.summary)

        val initialDueAt = clock.millis() + 86_400_000L
        store._reviews.value = listOf(
            ReviewRecord(ReviewType.KANJI, "日", 3, 25.0, initialDueAt, clock.millis() - 10_000L, clock.millis() - 100_000L, Rating.GOOD),
        )
        store.recordConfusion("日", "月", clock.millis())

        // Vacation mode pauses and shifts dueAt forward on resume
        studyCatalog.setVacationMode(true)
        assertTrue(store._preferences.value.vacationMode)
        clock.advanceDays(5)
        studyCatalog.setVacationMode(false)
        assertFalse(store._preferences.value.vacationMode)
        assertEquals(initialDueAt + 5 * 86_400_000L, store._reviews.value.first().dueAt)

        // Kanji Wall reflects Mature for 日 and Unseen for 月
        val wall = studyCatalog.observeKanjiWall(StudySequenceFamily.JLPT).take(2).toList()[1] as KanjiWallState.Ready
        assertEquals(2, wall.totalCount)
        assertEquals(1, wall.studiedCount)
        assertEquals(1, wall.matureCount)
        assertEquals(KanjiMasteryTier.MATURE, wall.tiles.first { it.character == "日" }.tier)
        assertEquals(KanjiMasteryTier.UNSEEN, wall.tiles.first { it.character == "月" }.tier)

        // Sentence Reader ranks "日と月が出る" (出 unknown? no: 日 known, 月/出 unknown -> 2 unknown -> challenge, or with 月 known -> 1 unknown)
        val reader = studyCatalog.observeSentenceReader().take(2).toList()[1] as SentenceReaderState.Ready
        assertEquals(1, reader.sentences.size)

        // Progress includes 16-week heatmap + topConfusions + summaries
        val progress = studyCatalog.observeProgress().take(2).toList()[1] as ProgressState.Ready
        assertEquals(112, progress.heatmap.size)
        assertEquals(1, progress.topConfusions.size)
        assertEquals("月", progress.topConfusions.first().confusedChar)
        assertEquals(0x6708, progress.confusionSummaries["月"]?.code)

        // Quick inspect & Audio commute loader
        val quick = studyCatalog.loadQuickInspectKanji("日")
        assertEquals(KanjiMasteryTier.MATURE, quick?.tier)
        val commute = studyCatalog.loadCommuteCards(CommuteSource.KANJI, limit = 10)
        assertTrue(commute.any { it.headline == "日" })
    }

    @Test
    fun partitionIntoStudySetsMergesTinyTailAndJlptShortTitlesMatchExpectedLabels() {
        val items103 = (1..103).toList()
        val sets103 = partitionIntoStudySets(items103, 10)
        assertEquals(10, sets103.size)
        assertEquals(90, sets103.last().first)
        assertEquals(13, sets103.last().second.size)

        val items106 = (1..106).toList()
        val sets106 = partitionIntoStudySets(items106, 10)
        assertEquals(11, sets106.size)
        assertEquals(100, sets106.last().first)
        assertEquals(6, sets106.last().second.size)

        val items100 = (1..100).toList()
        val sets100 = partitionIntoStudySets(items100, 10)
        assertEquals(10, sets100.size)
        assertEquals(10, sets100.last().second.size)

        val items7 = (1..7).toList()
        val sets7 = partitionIntoStudySets(items7, 10)
        assertEquals(1, sets7.size)
        assertEquals(0, sets7.first().first)
        assertEquals(7, sets7.first().second.size)

        assertEquals("Beginner", StudySequenceFamily.JLPT.shortDeckTitle(5))
        assertEquals("Basic", StudySequenceFamily.JLPT.shortDeckTitle(4))
        assertEquals("Intermediate", StudySequenceFamily.JLPT.shortDeckTitle(3))
        assertEquals("Advanced", StudySequenceFamily.JLPT.shortDeckTitle(2))
        assertEquals("Expert", StudySequenceFamily.JLPT.shortDeckTitle(1))
    }
}
