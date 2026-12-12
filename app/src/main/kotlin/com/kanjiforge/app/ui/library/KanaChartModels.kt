package com.kanjiforge.app.ui.library

import com.kanjiforge.app.data.reference.model.KanaSummary

enum class KanaChartScript(val label: String) {
    HIRAGANA("Hiragana"),
    KATAKANA("Katakana"),
    BOTH("Hiragana & Katakana");

    fun next(): KanaChartScript = when (this) {
        HIRAGANA -> KATAKANA
        KATAKANA -> BOTH
        BOTH -> HIRAGANA
    }

    fun toPracticeFilter(): KanaScriptFilter = when (this) {
        HIRAGANA -> KanaScriptFilter.HIRAGANA
        KATAKANA -> KanaScriptFilter.KATAKANA
        BOTH -> KanaScriptFilter.ALL
    }
}

data class KanaChartCell(
    val primary: KanaSummary,
    val secondary: KanaSummary?,
)

fun buildKanaChartRows(
    allKana: List<KanaSummary>,
    script: KanaChartScript,
    includeArchaic: Boolean = false,
): List<List<KanaChartCell?>> {
    val active = allKana.filter { includeArchaic || !it.archaic }
    if (active.isEmpty()) return emptyList()

    val hiraByReading = active.filter { !it.katakana }.groupBy { it.reading }.mapValues { it.value.first() }
    val kataByReading = active.filter { it.katakana }.groupBy { it.reading }.mapValues { it.value.first() }

    return when (script) {
        KanaChartScript.HIRAGANA -> buildScriptRows(
            primaryList = active.filter { !it.katakana },
            secondaryByReading = kataByReading,
        )
        KanaChartScript.KATAKANA -> buildScriptRows(
            primaryList = active.filter { it.katakana },
            secondaryByReading = hiraByReading,
        )
        KanaChartScript.BOTH -> {
            buildScriptRows(
                primaryList = active.filter { !it.katakana },
                secondaryByReading = kataByReading,
            ) + buildScriptRows(
                primaryList = active.filter { it.katakana },
                secondaryByReading = hiraByReading,
            )
        }
    }
}

private fun buildScriptRows(
    primaryList: List<KanaSummary>,
    secondaryByReading: Map<String, KanaSummary>,
): List<List<KanaChartCell?>> {
    if (primaryList.isEmpty()) return emptyList()

    fun cell(item: KanaSummary?) = item?.let {
        KanaChartCell(
            primary = it,
            secondary = secondaryByReading[it.reading],
        )
    }

    val rows = mutableListOf<List<KanaChartCell?>>()
    var i = 0
    while (i < primaryList.size) {
        val item = primaryList[i]
        when {
            item.reading == "ya" &&
                i + 2 < primaryList.size &&
                primaryList[i + 1].reading == "yu" &&
                primaryList[i + 2].reading == "yo" -> {
                rows += listOf(
                    cell(primaryList[i]),
                    null,
                    cell(primaryList[i + 1]),
                    null,
                    cell(primaryList[i + 2]),
                )
                i += 3
            }
            item.reading == "wa" &&
                i + 1 < primaryList.size &&
                primaryList[i + 1].reading == "wo" -> {
                rows += listOf(
                    cell(primaryList[i]),
                    null,
                    null,
                    null,
                    cell(primaryList[i + 1]),
                )
                i += 2
            }
            item.reading == "n" && i == primaryList.lastIndex -> {
                rows += listOf(cell(item), null, null, null, null)
                i += 1
            }
            else -> {
                val row = List(5) { offset ->
                    val next = primaryList.getOrNull(i + offset)
                    if (offset > 0 && next != null && (next.reading == "ya" || next.reading == "wa" || (next.reading == "n" && i + offset == primaryList.lastIndex))) {
                        null
                    } else {
                        next
                    }
                }
                val consumed = row.count { it != null }.coerceAtLeast(1)
                rows += row.map(::cell)
                i += consumed
            }
        }
    }
    return rows
}

fun resolveKanaStudyCharacters(
    allKana: List<KanaSummary>,
    script: KanaChartScript,
    selectedChars: Set<String>,
): List<String> {
    val active = allKana.filter { !it.archaic }
    val matchingScript = active.filter { item ->
        when (script) {
            KanaChartScript.HIRAGANA -> !item.katakana
            KanaChartScript.KATAKANA -> item.katakana
            KanaChartScript.BOTH -> true
        }
    }
    val orderedVisible = matchingScript.map { it.character }
    if (selectedChars.isEmpty()) return orderedVisible
    val inOrder = orderedVisible.filter { it in selectedChars }
    return if (inOrder.isNotEmpty()) inOrder else selectedChars.toList()
}
