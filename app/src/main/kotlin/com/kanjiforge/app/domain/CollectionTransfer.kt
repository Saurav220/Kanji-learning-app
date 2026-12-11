package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.WordSummary

object CollectionTransfer {
    fun exportAnkiTsv(
        kanji: List<KanjiDetail>,
        words: List<WordSummary>,
        notes: Map<String, String>,
        deckTag: String,
    ): String {
        val sb = StringBuilder()
        val cleanTag = deckTag.trim()
            .replace(Regex("""\s+"""), "_")
            .replace("\t", "_")
            .ifEmpty { "KanjiForge" }

        sb.append("Front\tReading\tMeaning\tNotes\tTags\n")
        for (item in kanji) {
            val ch = item.summary.character
            val reading = (item.on + item.kun).filter(String::isNotBlank).joinToString(" · ")
            val meaning = item.summary.meaning.ifBlank { item.translation }
            val userNote = notes["kanji:$ch"].orEmpty()
            val refNote = item.notes
            val combinedNotes = listOf(userNote, refNote).filter(String::isNotBlank).joinToString(" | ")
            val jlptTag = item.summary.jlpt?.let { " JLPT_N$it" }.orEmpty()
            sb.append(escapeField(ch)).append('\t')
                .append(escapeField(reading)).append('\t')
                .append(escapeField(meaning)).append('\t')
                .append(escapeField(combinedNotes)).append('\t')
                .append(escapeField("$cleanTag kanji$jlptTag")).append('\n')
        }
        for (word in words) {
            val front = word.forms.firstOrNull(String::isNotBlank)
                ?: word.readings.firstOrNull(String::isNotBlank)
                ?: continue
            val reading = word.readings.filter(String::isNotBlank).joinToString(" · ")
            val meaning = word.glosses.filter(String::isNotBlank).joinToString("; ")
                .ifBlank { word.translation }
            val userNote = notes["word:${word.id}"].orEmpty()
            val combinedNotes = listOf(userNote, word.notes).filter(String::isNotBlank).joinToString(" | ")
            val jlptTag = word.jlpt?.let { " JLPT_N$it" }.orEmpty()
            sb.append(escapeField(front)).append('\t')
                .append(escapeField(reading)).append('\t')
                .append(escapeField(meaning)).append('\t')
                .append(escapeField(combinedNotes)).append('\t')
                .append(escapeField("$cleanTag word$jlptTag")).append('\n')
        }
        return sb.toString()
    }

    fun extractImportKanji(rawText: String): List<String> = extractKanjiCharacters(rawText)

    private fun escapeField(raw: String): String = raw
        .replace('\t', ' ')
        .replace("\r\n", "<br>")
        .replace("\n", "<br>")
        .trim()
}
