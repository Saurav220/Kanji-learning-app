package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.ComponentKanjiCandidate
import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary

data class PhoneticFamilyMember(
    val summary: KanjiSummary,
    val sharedOnReading: String,
    val masteryTier: KanjiMasteryTier,
)

data class ParentComponentMember(
    val summary: KanjiSummary,
    val masteryTier: KanjiMasteryTier,
)

data class KanjiFamilyAnalysis(
    val phoneticGroupReading: String?,
    val phoneticFamily: List<PhoneticFamilyMember>,
    val buildsInto: List<ParentComponentMember>,
    val mnemonicScaffold: String,
)

object PhoneticFamilyAnalyzer {
    fun analyze(
        detail: KanjiDetail,
        candidates: List<ComponentKanjiCandidate>,
        reviewsByChar: Map<String, ReviewRecord>,
        suspendedChars: Set<String>,
    ): KanjiFamilyAnalysis {
        val targetChar = detail.summary.character
        val targetCode = detail.summary.code
        val targetRadCodes = buildSet {
            add(targetCode)
            detail.classicalRadical?.let { add(it) }
            detail.radicals.forEach { add(it.code) }
        }
        val targetOns = detail.on.mapNotNull { normalizeOn(it).takeIf(String::isNotEmpty) }.distinct()
        val targetOnSet = targetOns.toSet()

        val deduped = candidates
            .filter { it.summary.code != targetCode && it.summary.character != targetChar }
            .distinctBy { it.summary.code }

        val bySharedOn = linkedMapOf<String, MutableList<ComponentKanjiCandidate>>()
        if (targetOnSet.isNotEmpty()) {
            for (cand in deduped) {
                val sharesStructure = cand.decomposition.contains(targetChar) ||
                    detail.decomposition.contains(cand.summary.character) ||
                    cand.radicalCodes.any { it in targetRadCodes }
                if (!sharesStructure) continue
                val candOns = cand.onReadings.mapNotNull { normalizeOn(it).takeIf(String::isNotEmpty) }.distinct()
                val match = targetOns.firstOrNull { it in candOns }
                if (match != null) {
                    bySharedOn.getOrPut(match) { mutableListOf() }.add(cand)
                }
            }
        }

        val bestGroup = bySharedOn.entries.maxByOrNull { it.value.size }
        val phoneticReading = bestGroup?.key
        val phoneticMembers = bestGroup?.value.orEmpty()
            .take(12)
            .map { cand ->
                val ch = cand.summary.character
                PhoneticFamilyMember(
                    summary = cand.summary,
                    sharedOnReading = phoneticReading.orEmpty(),
                    masteryTier = KanjiWallClassifier.classify(reviewsByChar[ch], ch in suspendedChars),
                )
            }

        val buildsInto = deduped
            .filter { cand ->
                cand.decomposition.contains(targetChar) || targetCode in cand.radicalCodes
            }
            .take(16)
            .map { cand ->
                val ch = cand.summary.character
                ParentComponentMember(
                    summary = cand.summary,
                    masteryTier = KanjiWallClassifier.classify(reviewsByChar[ch], ch in suspendedChars),
                )
            }

        val scaffoldParts = detail.radicals
            .filter { it.character.isNotBlank() && it.character != targetChar }
            .distinctBy { it.character }
            .take(4)
            .map { rad ->
                val m = rad.meaning.trim()
                if (m.isNotEmpty()) "${rad.character} ($m)" else rad.character
            }

        val mnemonicScaffold = if (scaffoldParts.isNotEmpty()) {
            "$targetChar = ${scaffoldParts.joinToString(" + ")} → "
        } else {
            val meaning = detail.summary.meaning.trim()
            if (meaning.isNotEmpty()) "$targetChar ($meaning) → " else "$targetChar → "
        }

        return KanjiFamilyAnalysis(
            phoneticGroupReading = phoneticReading,
            phoneticFamily = phoneticMembers,
            buildsInto = buildsInto,
            mnemonicScaffold = mnemonicScaffold,
        )
    }

    internal fun normalizeOn(raw: String): String {
        val sb = StringBuilder()
        for (ch in raw.trim()) {
            if (ch == '.' || ch == '-' || ch == 'ー' && sb.isEmpty() || ch.isWhitespace()) continue
            val mapped = when (ch) {
                in '\u3041'..'\u3096' -> (ch.code + 0x60).toChar()
                else -> ch
            }
            sb.append(mapped)
        }
        return sb.toString()
    }
}
