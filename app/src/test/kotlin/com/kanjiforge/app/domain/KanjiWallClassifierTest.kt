package com.kanjiforge.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class KanjiWallClassifierTest {

    @Test
    fun arcadeMissesUseTheNextAvailableSlotAndRespectLimits() {
        val profile = ForgeProfileState(practice = mapOf("月" to PracticeResult(10, false, "Twin Duel")))
        val prefs = StudyPreferences(gamificationJson = ForgeProfileCodec.encode(profile))
        fun plan(limit: Int, hidden: Set<String> = emptySet()) = RecallPlan.select(
            setOf("日", "月"), sequenceOf("日", "月"), emptyList(), hidden, limit, prefs, 20L,
        )
        assertEquals(listOf("月"), plan(1).characters)
        assertEquals(listOf("日"), plan(1, setOf("月")).characters)
        assertEquals(0, plan(0).size)
    }

    @Test
    fun classifiesAllSixMasteryTiersAccurately() {
        assertEquals(KanjiMasteryTier.UNSEEN, KanjiWallClassifier.classify(null, isSuspended = false))
        assertEquals(KanjiMasteryTier.SUSPENDED, KanjiWallClassifier.classify(null, isSuspended = true))

        val learning = ReviewRecord(ReviewType.KANJI, "日", 1, 1.5, 100L, 50L, 50L, Rating.GOOD, stability = 2.0, difficulty = 5.0, lapses = 0)
        assertEquals(KanjiMasteryTier.LEARNING, KanjiWallClassifier.classify(learning, isSuspended = false))
        assertEquals(KanjiMasteryTier.SUSPENDED, KanjiWallClassifier.classify(learning, isSuspended = true))

        val young = learning.copy(intervalDays = 7.0)
        assertEquals(KanjiMasteryTier.YOUNG, KanjiWallClassifier.classify(young, isSuspended = false))

        val mature = learning.copy(intervalDays = 25.0)
        assertEquals(KanjiMasteryTier.MATURE, KanjiWallClassifier.classify(mature, isSuspended = false))

        val missed = PracticeResult(60L, false, "Twin Duel")
        assertEquals(KanjiMasteryTier.TROUBLE, KanjiWallClassifier.classify(mature, false, missed))
        assertEquals(KanjiMasteryTier.MATURE, KanjiWallClassifier.classify(mature.copy(lastReviewedAt = 70L), false, missed))
        assertEquals(KanjiMasteryTier.LEARNING, KanjiWallClassifier.classify(null, false, missed.copy(correct = true)))
        assertEquals(KanjiMasteryTier.TROUBLE, KanjiWallClassifier.classify(null, false, missed))
        val trouble = learning.copy(intervalDays = 30.0, lapses = 3)
        assertEquals(KanjiMasteryTier.TROUBLE, KanjiWallClassifier.classify(trouble, isSuspended = false))
    }
}
