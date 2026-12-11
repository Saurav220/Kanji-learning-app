package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.SentenceSummary

enum class SentenceReadability(val label: String) {
    ONE_UNKNOWN("i+1 (1 new)"),
    FULLY_READABLE("100% readable"),
    CHALLENGE("Challenge"),
}

data class ImmersionSentence(
    val sentence: SentenceSummary,
    val kanjiChars: List<String>,
    val knownCount: Int,
    val unknownChars: List<String>,
    val readability: SentenceReadability,
)

object SentenceImmersionEngine {
    fun rankSentences(
        sentences: List<SentenceSummary>,
        knownKanji: Set<String>,
    ): List<ImmersionSentence> {
        val ranked = sentences
            .distinctBy { it.id }
            .mapNotNull { sentence ->
                val kanjiChars = extractKanjiCharacters(sentence.plainText)
                if (kanjiChars.isEmpty()) return@mapNotNull null
                val unknown = kanjiChars.filter { it !in knownKanji }
                val knownCount = kanjiChars.size - unknown.size
                val readability = when (unknown.size) {
                    0 -> SentenceReadability.FULLY_READABLE
                    1 -> SentenceReadability.ONE_UNKNOWN
                    else -> SentenceReadability.CHALLENGE
                }
                ImmersionSentence(
                    sentence = sentence,
                    kanjiChars = kanjiChars,
                    knownCount = knownCount,
                    unknownChars = unknown,
                    readability = readability,
                )
            }

        return ranked.sortedWith(
            compareBy<ImmersionSentence> {
                when (it.readability) {
                    SentenceReadability.ONE_UNKNOWN -> 0
                    SentenceReadability.FULLY_READABLE -> 1
                    SentenceReadability.CHALLENGE -> 2
                }
            }
                .thenBy { it.unknownChars.size }
                .thenByDescending { it.knownCount }
                .thenBy { it.sentence.plainText.length },
        )
    }
}
