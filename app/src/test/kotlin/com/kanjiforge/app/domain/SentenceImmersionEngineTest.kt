package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.SentenceSummary
import org.junit.Assert.assertEquals
import org.junit.Test

class SentenceImmersionEngineTest {

    @Test
    fun ranksOneUnknownBeforeReadableAndChallengeWhileSkippingKanjiFreeSentences() {
        val known = setOf("日", "本")
        val sentences = listOf(
            SentenceSummary(1L, "これはテストです。", "This is a test."),
            SentenceSummary(2L, "日本[にほん]語[ご]を勉強する。", "Study Japanese."), // unknown: 語, 勉, 強 (3) -> challenge
            SentenceSummary(3L, "日本[にほん]に居る。", "In Japan."), // 居 unknown -> i+1!
            SentenceSummary(4L, "日本[にほん]です。", "It is Japan."), // 0 unknown -> 100% readable
            SentenceSummary(3L, "日本[にほん]に居る。", "Duplicate."), // duplicate id skipped
        )

        val ranked = SentenceImmersionEngine.rankSentences(sentences, known)
        assertEquals(listOf(3L, 4L, 2L), ranked.map { it.sentence.id })
        assertEquals(SentenceReadability.ONE_UNKNOWN, ranked[0].readability)
        assertEquals(listOf("居"), ranked[0].unknownChars)
        assertEquals(2, ranked[0].knownCount)
        assertEquals(SentenceReadability.FULLY_READABLE, ranked[1].readability)
        assertEquals(SentenceReadability.CHALLENGE, ranked[2].readability)
    }
}
