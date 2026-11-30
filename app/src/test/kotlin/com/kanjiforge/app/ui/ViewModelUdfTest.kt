package com.kanjiforge.app.ui

import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.FakeStudyStore
import com.kanjiforge.app.MutableClock
import com.kanjiforge.app.data.backup.BackupManager
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.OutlierCharacterSummary
import com.kanjiforge.app.domain.CollectionsState
import com.kanjiforge.app.domain.KanjiDetailState
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.StudyCatalog
import com.kanjiforge.app.ui.kanji.KanjiDetailViewModel
import com.kanjiforge.app.ui.library.OutlierLibraryViewModel
import com.kanjiforge.app.ui.library.StaticLibraryState
import com.kanjiforge.app.ui.sets.CollectionDetailViewModel
import com.kanjiforge.app.ui.sets.CollectionsViewModel
import com.kanjiforge.app.ui.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.ByteArrayOutputStream

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelUdfTest {
    private val mainDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(mainDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun settingsViewModel_updatesPreferencesAndConsumesBackupSnackbar() = runTest(mainDispatcher) {
        val store = FakeStudyStore()
        val viewModel = SettingsViewModel(
            store = store,
            backup = BackupManager(store, ioDispatcher = mainDispatcher),
            ioDispatcher = mainDispatcher,
        )
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.updatePreferences { it.copy(amoledDark = true, quizPrompt = QuizPrompt.READING) }
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.preferences.amoledDark)
        assertEquals(QuizPrompt.READING, viewModel.uiState.value.preferences.quizPrompt)

        val out = ByteArrayOutputStream()
        viewModel.exportBackup { out }
        advanceUntilIdle()

        val result = viewModel.uiState.value.lastBackupResult
        assertNotNull(result)
        assertTrue(result!!.success)
        assertEquals(result, viewModel.uiState.value.pendingSnackbarResult)

        viewModel.onBackupSnackbarShown()
        advanceUntilIdle()

        assertNull(viewModel.uiState.value.pendingSnackbarResult)
        assertEquals(result, viewModel.uiState.value.lastBackupResult)
        collector.cancel()
    }

    @Test
    fun collectionsViewModel_createsSetFromFavoritesAndResetsDraftName() = runTest(mainDispatcher) {
        val clock = MutableClock(1_700_000_000_000L)
        val reference = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        store.toggleFavorite(ReviewType.KANJI, "日", true)
        val catalog = StudyCatalog(reference = reference, store = store, clock = clock, tickIntervalMs = 0L)
        val viewModel = CollectionsViewModel(catalog)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onDraftNameChange("  JLPT N5 Starter  ")
        viewModel.createFromFavorites()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("", state.draftName)
        assertEquals(true, state.statusMessage?.first)
        val ready = state.content as CollectionsState.Ready
        assertEquals(1, ready.sets.size)
        assertEquals("JLPT N5 Starter", ready.sets.first().name)
        collector.cancel()
    }

    @Test
    fun collectionDetailViewModel_deleteSetUpdatesStateWithoutUiCallback() = runTest(mainDispatcher) {
        val clock = MutableClock(1_700_000_000_000L)
        val reference = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)
        val setId = store.createSet("Core", listOf("日"), emptyList())
        val catalog = StudyCatalog(reference = reference, store = store, clock = clock, tickIntervalMs = 0L)
        val viewModel = CollectionDetailViewModel(setId, catalog)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.deleteSet()
        advanceUntilIdle()
        assertTrue(viewModel.uiState.value.isDeleted)

        viewModel.onDeletionHandled()
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isDeleted)
        collector.cancel()
    }

    @Test
    fun kanjiDetailViewModel_togglesFavoriteAndCollectionViaUdfActions() = runTest(mainDispatcher) {
        val clock = MutableClock(1_700_000_000_000L)
        val reference = FakeReferenceCatalog().apply {
            addKanji(
                KanjiDetail(
                    summary = KanjiSummary(
                        code = '日'.code,
                        character = "日",
                        meaning = "day, sun",
                        jlpt = 5,
                        grade = 1,
                        strokeCount = 4,
                        sequence = 1,
                    ),
                    translation = "day, sun",
                    on = listOf("ニチ"),
                    kun = listOf("ひ"),
                    nanori = emptyList(),
                    romanizedReading = "nichi",
                    strokePaths = emptyList(),
                    radicals = emptyList(),
                    decomposition = "",
                    classicalRadical = null,
                    notes = "",
                    words = emptyList(),
                    sentences = emptyList(),
                    names = emptyList(),
                ),
            )
        }
        val store = FakeStudyStore(clock)
        val catalog = StudyCatalog(reference = reference, store = store, clock = clock, tickIntervalMs = 0L)
        val viewModel = KanjiDetailViewModel('日'.code, catalog)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()
        viewModel.toggleFavorite("日", true)
        viewModel.createCollection("Favorites", "日")
        advanceUntilIdle()

        val ready = viewModel.uiState.value.content as KanjiDetailState.Ready
        assertTrue(ready.isSaved)
        assertEquals(1, ready.collectionChoices.size)
        assertTrue(ready.collectionChoices.first().containsItem)
        assertNull(viewModel.uiState.value.collectionError)
        collector.cancel()
    }

    @Test
    fun outlierLibraryViewModel_switchesTabAndFiltersCharactersInUnifiedState() = runTest(mainDispatcher) {
        val reference = FakeReferenceCatalog().apply {
            outlierCharacters = listOf(
                OutlierCharacterSummary(id = 1, name = "sun", viewBox = "0 0 100 100", paths = emptyList()),
                OutlierCharacterSummary(id = 2, name = "moon", viewBox = "0 0 100 100", paths = emptyList()),
            )
        }
        val viewModel = OutlierLibraryViewModel(reference)
        val collector = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        advanceUntilIdle()
        viewModel.selectTab(ancientForms = true)
        viewModel.onCharacterQueryChange("sun")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.showAncientForms)
        assertEquals("sun", state.characterQuery)
        val ready = state.characterState as StaticLibraryState.Ready
        assertEquals(listOf("sun"), ready.items.map { it.name })
        collector.cancel()
    }
}
