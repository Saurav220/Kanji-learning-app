package com.kanjiforge.app.ui.arcade

import com.kanjiforge.app.domain.SessionActivity
import com.kanjiforge.app.domain.studyXp
import com.kanjiforge.app.FakeReferenceCatalog
import com.kanjiforge.app.FakeStudyStore
import com.kanjiforge.app.MutableClock
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import com.kanjiforge.app.data.reference.model.RadicalLink
import com.kanjiforge.app.data.reference.model.RadicalSummary
import com.kanjiforge.app.domain.ForgeProfileCodec
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ArcadeControllersTest {

    private fun makeKanji(
        code: Int,
        char: String,
        meaning: String,
        reading: String,
        radicals: List<RadicalLink> = emptyList(),
    ): KanjiDetail = KanjiDetail(
        summary = KanjiSummary(code, char, meaning, strokeCount = 6, jlpt = 5, grade = 1, sequence = code),
        translation = meaning,
        on = listOf(reading),
        kun = emptyList(),
        nanori = emptyList(),
        romanizedReading = reading,
        strokePaths = listOf("M 10 10 L 90 90"),
        radicals = radicals,
        decomposition = "",
        classicalRadical = radicals.firstOrNull()?.code,
        notes = "",
        words = emptyList(),
        sentences = emptyList(),
        names = emptyList(),
    )

    @Test
    fun kanjiBlitzTracksScoreComboTimeAndSavesBest() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        listOf(
            makeKanji(1, "日", "sun", "ニチ"),
            makeKanji(2, "月", "moon", "ゲツ"),
            makeKanji(3, "木", "tree", "モク"),
            makeKanji(4, "火", "fire", "カ"),
            makeKanji(5, "水", "water", "スイ"),
            makeKanji(6, "山", "mountain", "サン"),
        ).forEach(catalog::addKanji)

        val controller = KanjiBlitzController(
            catalog = catalog,
            store = store,
            clock = clock,
            scope = this,
            autoRunTimer = false,
            randomSeed = 42L,
        )
        advanceUntilIdle()
        assertTrue(controller.state.value is KanjiBlitzUiState.Setup)

        controller.startRound()
        advanceUntilIdle()
        val playing = controller.state.value as KanjiBlitzUiState.Playing
        controller.answer(playing.question.correctOption)
        advanceUntilIdle()

        val afterHit = controller.state.value as KanjiBlitzUiState.Playing
        assertEquals(1, afterHit.correctCount)
        assertEquals(1, afterHit.combo)
        assertEquals(10, afterHit.score)

        val wrongOpt = afterHit.question.options.first { it != afterHit.question.correctOption }
        controller.answer(wrongOpt)
        advanceUntilIdle()

        val afterMiss = controller.state.value as KanjiBlitzUiState.Playing
        assertEquals(1, afterMiss.wrongCount)
        assertEquals(0, afterMiss.combo)

        controller.expireTimerForTest()
        advanceUntilIdle()
        val finished = controller.state.value as KanjiBlitzUiState.Finished
        val session = store._sessions.value.single()
        assertEquals(SessionActivity.BLITZ, SessionActivity.fromId(session.id))
        assertEquals(0, session.studyXp)
        assertEquals(finished.correctCount + finished.wrongCount, session.total)
        assertEquals(finished.correctCount, session.correct)
        assertTrue(finished.isNewBest)
        assertEquals(10, finished.score)
        val savedProfile = ForgeProfileCodec.decode(store._preferences.value.gamificationJson)
        assertEquals(10, savedProfile.blitzBestScore)
    }

    @Test
    fun radicalForgeValidatesCombinationLocksHintAndSavesSolvedCount() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        val rSun = RadicalLink(1, "日", "sun", 1)
        val rMoon = RadicalLink(2, "月", "moon", 1)
        val rTree = RadicalLink(3, "木", "tree", 1)
        catalog.radicalsList = listOf(
            RadicalSummary(1, "日", "sun", "hi", 4, 1, emptyList()),
            RadicalSummary(2, "月", "moon", "tsuki", 4, 2, emptyList()),
            RadicalSummary(3, "木", "tree", "ki", 4, 3, emptyList()),
            RadicalSummary(4, "火", "fire", "hi", 4, 4, emptyList()),
            RadicalSummary(5, "水", "water", "mizu", 4, 5, emptyList()),
            RadicalSummary(6, "口", "mouth", "kuchi", 3, 6, emptyList()),
        )
        catalog.addKanji(makeKanji(10, "明", "bright", "メイ", listOf(rSun, rMoon)))
        catalog.addKanji(makeKanji(11, "休", "rest", "キュウ", listOf(RadicalLink(7, "亻", "person", 1), rTree)))

        val controller = RadicalForgeController(
            catalog = catalog,
            store = store,
            clock = clock,
            scope = this,
            puzzleCount = 1,
            randomSeed = 7L,
        )
        advanceUntilIdle()
        val playing = controller.state.value as RadicalForgeUiState.Playing
        val reqCodes = playing.puzzle.requiredRadicals.map { it.code }.toSet()
        val wrongOption = playing.puzzle.trayOptions.first { it.code !in reqCodes }

        controller.selectTrayRadical(wrongOption.code)
        controller.selectTrayRadical(reqCodes.first())
        val afterWrong = controller.state.value as RadicalForgeUiState.Playing
        assertFalse(afterWrong.solved)
        assertEquals(1, afterWrong.mistakesOnCard)
        assertEquals(0, afterWrong.combo)

        // Use hint then solve
        controller.revealHintPiece()
        val hinted = controller.state.value as RadicalForgeUiState.Playing
        assertEquals(1, hinted.lockedHintCodes.size)
        val remainingCode = reqCodes.first { it !in hinted.lockedHintCodes }
        controller.selectTrayRadical(remainingCode)
        val solved = controller.state.value as RadicalForgeUiState.Playing
        assertTrue(solved.solved)

        controller.nextPuzzle()
        advanceUntilIdle()
        val finished = controller.state.value as RadicalForgeUiState.Finished
        val session = store._sessions.value.single()
        assertEquals(SessionActivity.FORGE, SessionActivity.fromId(session.id))
        assertEquals(0, session.studyXp)
        assertEquals(finished.total, session.total)
        assertEquals(finished.perfectCount, session.correct)
        val practice = ForgeProfileCodec.decode(store._preferences.value.gamificationJson).practice
        assertEquals(false, practice[playing.puzzle.detail.summary.character]?.correct)
        assertEquals(1, finished.forgedCount)
        assertEquals(1, ForgeProfileCodec.decode(store._preferences.value.gamificationJson).radicalForgeSolved)
    }

    @Test
    fun twinDuelPrioritizesConfusionsAndShowsDifferenceSpotlight() = runTest {
        val clock = MutableClock(1_700_000_000_000L)
        val catalog = FakeReferenceCatalog()
        val store = FakeStudyStore(clock)

        catalog.addKanji(makeKanji(1, "待", "wait", "タイ", listOf(RadicalLink(1, "彳", "step", 1), RadicalLink(2, "寺", "temple", 1))))
        catalog.addKanji(makeKanji(2, "持", "hold", "ジ", listOf(RadicalLink(3, "扌", "hand", 1), RadicalLink(2, "寺", "temple", 1))))
        store.recordConfusion("待", "持", clock.millis())

        val controller = TwinDuelController(
            catalog = catalog,
            store = store,
            clock = clock,
            scope = this,
            focusConfusions = true,
            roundCount = 1,
        )
        advanceUntilIdle()
        val playing = controller.state.value as TwinDuelUiState.Playing
        assertTrue(playing.round.isFromUserConfusion)
        assertEquals("待", playing.round.target.summary.character)

        controller.pickKanji("待")
        val answered = controller.state.value as TwinDuelUiState.Playing
        assertTrue(answered.wasCorrect)
        assertTrue(answered.contrastSpotlight.orEmpty().contains("持"))

        controller.nextRound()
        advanceUntilIdle()
        val finished = controller.state.value as TwinDuelUiState.Finished
        val session = store._sessions.value.single()
        assertEquals(SessionActivity.DUEL, SessionActivity.fromId(session.id))
        assertEquals(0, session.studyXp)
        assertEquals(finished.total, session.total)
        assertEquals(finished.wins, session.correct)
        val practice = ForgeProfileCodec.decode(store._preferences.value.gamificationJson).practice
        assertEquals(true, practice["待"]?.correct)
        assertEquals(1, finished.wins)
        assertEquals(1, ForgeProfileCodec.decode(store._preferences.value.gamificationJson).twinDuelWins)
    }
}
