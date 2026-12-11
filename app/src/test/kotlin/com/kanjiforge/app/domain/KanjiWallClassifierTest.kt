package com.kanjiforge.app.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class KanjiWallClassifierTest {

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

        val trouble = learning.copy(intervalDays = 30.0, lapses = 3)
        assertEquals(KanjiMasteryTier.TROUBLE, KanjiWallClassifier.classify(trouble, isSuspended = false))
    }
}
