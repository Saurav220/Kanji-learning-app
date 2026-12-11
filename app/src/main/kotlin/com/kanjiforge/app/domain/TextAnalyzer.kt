package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.ReferenceCatalog
import com.kanjiforge.app.data.reference.model.KanjiSummary

enum class AnalyzedKanjiStatus(val label: String) {
    UNSTUDIED("New"),
    DUE("Due"),
    LEARNING("Learning"),
    MATURE("Mature"),
    SUSPENDED("Suspended"),
}

data class AnalyzedKanjiEntry(
    val summary: KanjiSummary,
    val status: AnalyzedKanjiStatus,
    val occurrences: Int,
    val isFavorite: Boolean,
)

data class TextAnalysisResult(
    val totalKanjiOccurrences: Int,
    val uniqueCatalogCount: Int,
    val entries: List<AnalyzedKanjiEntry>,
)

object TextAnalyzer {
    suspend fun analyze(
        text: String,
        catalog: ReferenceCatalog,
        reviews: Collection<ReviewRecord>,
        favorites: Collection<FavoriteRecord>,
        cardStates: Collection<CardState>,
        now: Long,
    ): TextAnalysisResult {
        val occurrences = linkedMapOf<String, Int>()
        var total = 0
        var index = 0
        while (index < text.length) {
            val cp = text.codePointAt(index)
            val count = Character.charCount(cp)
            if (cp in 0x4E00..0x9FFF || cp in 0x3400..0x4DBF) {
                val ch = text.substring(index, index + count)
                occurrences[ch] = (occurrences[ch] ?: 0) + 1
                total += 1
            }
            index += count
        }
        if (occurrences.isEmpty()) {
            return TextAnalysisResult(totalKanjiOccurrences = 0, uniqueCatalogCount = 0, entries = emptyList())
        }

        val summaries = catalog.getKanjiSummaries(occurrences.keys)
        val reviewByChar = reviews.filter { it.type == ReviewType.KANJI }.associateBy { it.id }
        val favChars = favorites.filter { it.type == ReviewType.KANJI }.map { it.id }.toSet()
        val stateByChar = cardStates.filter { it.type == ReviewType.KANJI }.associateBy { it.id }

        val entries = occurrences.mapNotNull { (ch, count) ->
            val summary = summaries[ch] ?: return@mapNotNull null
            val cs = stateByChar[ch]
            val rev = reviewByChar[ch]
            val status = when {
                cs?.suspended == true -> AnalyzedKanjiStatus.SUSPENDED
                rev == null -> AnalyzedKanjiStatus.UNSTUDIED
                rev.dueAt <= now -> AnalyzedKanjiStatus.DUE
                rev.intervalDays >= 21.0 -> AnalyzedKanjiStatus.MATURE
                else -> AnalyzedKanjiStatus.LEARNING
            }
            AnalyzedKanjiEntry(
                summary = summary,
                status = status,
                occurrences = count,
                isFavorite = ch in favChars,
            )
        }
        return TextAnalysisResult(
            totalKanjiOccurrences = total,
            uniqueCatalogCount = entries.size,
            entries = entries,
        )
    }
}
