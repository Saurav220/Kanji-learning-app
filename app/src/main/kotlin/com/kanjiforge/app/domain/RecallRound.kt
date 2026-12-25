package com.kanjiforge.app.domain

import com.kanjiforge.app.data.reference.model.KanjiDetail
import com.kanjiforge.app.data.reference.model.KanjiSummary
import kotlin.random.Random

data class RecallCard(
    val detail: KanjiDetail,
    val hook: KanjiMemoryHook,
    val options: List<KanjiSummary>,
    val isNew: Boolean,
) {
    val summary get() = detail.summary
    val character get() = summary.character
    val readings = listOfNotNull(detail.kun.firstOrNull(), detail.on.firstOrNull()).filter(String::isNotBlank)
    private val cues = readings.map { RomajiConverter.katakanaToHiragana(it) }
    val example = detail.words.filter { word ->
        word.forms.firstOrNull()?.contains(character) == true &&
            !word.readings.firstOrNull().isNullOrBlank() && !word.glosses.firstOrNull().isNullOrBlank()
    }.maxByOrNull { word ->
        // Favor familiar compounds that actually demonstrate one of the readings on screen.
        val form = word.forms.first()
        val kana = RomajiConverter.katakanaToHiragana(word.readings.first())
        (word.jlpt ?: 0) * 20 + (if (word.common) 10 else 0) +
            (if (cues.any { kana.contains(it) }) 8 else 0) +
            (if (form.length > character.length) 4 else 0) - form.length
    }
    val hint = example?.let {
        it.forms.first().replace(character, "□") + "  " + it.readings.first()
    } ?: readings.joinToString("  ·  ")

    companion object {
        fun create(
            detail: KanjiDetail,
            note: String,
            isNew: Boolean,
            alternatives: List<KanjiSummary>,
            random: Random = Random.Default,
        ): RecallCard {
            // Avoid marking a shared gloss as wrong, even when it isn't the first gloss.
            fun glosses(item: KanjiSummary) = item.meaning.lowercase().split(',', ';')
                .map { it.trim() }.filter { it.isNotBlank() }
            val taken = glosses(detail.summary).toMutableSet()
            val choices = mutableListOf(detail.summary)
            for (other in alternatives.shuffled(random)) {
                if (other.character == detail.summary.character) continue
                val meanings = glosses(other)
                if (meanings.isEmpty() || meanings.any { it in taken }) continue
                choices.add(other)
                taken.addAll(meanings)
                if (choices.size == 4) break
            }
            return RecallCard(
                detail, MnemonicStoryEngine.buildMemoryHook(detail, userNote = note),
                choices.shuffled(random), isNew,
            )
        }
    }
}

enum class RecallStep { LEARN, MEANING, WRITE, RETRY }

data class RecallTurn(val card: RecallCard, val step: RecallStep)

data class RecallResult(
    val card: RecallCard,
    val recognized: Boolean,
    val recalled: Boolean,
    val assisted: Boolean = false,
    val recovered: Boolean = false,
    val review: ReviewRecord? = null,
) {
    val clean get() = recognized && recalled && !assisted
    val rating get() = when {
        !recognized || !recalled -> Rating.AGAIN
        assisted -> Rating.HARD
        else -> Rating.GOOD
    }
}

/** Recognition and production are two checks of one memory. Only WRITE schedules a review. */
data class RecallRound(
    val cards: List<RecallCard>,
    val practiceOnly: Boolean,
    val turns: List<RecallTurn> = buildTurns(cards),
    val index: Int = 0,
    val choice: KanjiSummary? = null,
    val revealed: Boolean = false,
    val hinted: Boolean = false,
    val missedMeanings: Set<String> = emptySet(),
    val results: List<RecallResult> = emptyList(),
    val combo: Int = 0,
    val bestCombo: Int = 0,
    val written: Int = 0,
) {
    val turn get() = turns.getOrNull(index)
    val finished get() = index >= turns.size
    val cleanCount get() = results.count { it.clean }

    fun choose(option: KanjiSummary): RecallRound {
        val target = turn?.card ?: return this
        if (turn?.step != RecallStep.MEANING || choice != null || option !in target.options) return this
        val correct = option == target.summary
        return score(correct).copy(
            choice = option,
            missedMeanings = if (correct) missedMeanings else missedMeanings + target.character,
        )
    }

    fun advance(): RecallRound = when (turn?.step) {
        RecallStep.LEARN -> next()
        RecallStep.MEANING -> if (choice != null) next() else this
        RecallStep.WRITE, RecallStep.RETRY -> copy(revealed = true)
        null -> this
    }

    fun hint(): RecallRound {
        val current = turn ?: return this
        if (revealed || current.card.hint.isBlank()) return this
        return when (current.step) {
            RecallStep.WRITE, RecallStep.RETRY -> copy(hinted = true)
            else -> this
        }
    }

    fun grade(recalled: Boolean, drew: Boolean): RecallRound {
        val current = turn ?: return this
        if (!revealed) return this
        val card = current.card
        val scored = score(recalled).next()
        if (current.step == RecallStep.RETRY) {
            return scored.copy(results = results.map {
                if (it.card == card) it.copy(recovered = recalled) else it
            })
        }
        val result = RecallResult(card, card.character !in missedMeanings, recalled, assisted = hinted)
        return scored.copy(
            results = results + result,
            written = written + if (drew && recalled) 1 else 0,
            // Space the second chance behind the remaining cards. Never loop on a miss.
            turns = if (recalled) turns else turns + RecallTurn(card, RecallStep.RETRY),
        )
    }

    private fun score(correct: Boolean): RecallRound {
        val nextCombo = if (correct) combo + 1 else 0
        return copy(combo = nextCombo, bestCombo = maxOf(bestCombo, nextCombo))
    }

    private fun next() = copy(index = index + 1, choice = null, revealed = false, hinted = false)

    companion object {
        // Interleave introductions and meaning checks. A due card always gets a cold prompt.
        private fun buildTurns(cards: List<RecallCard>): List<RecallTurn> = buildList {
            val waiting = ArrayDeque<RecallCard>()
            for (card in cards) {
                if (card.isNew) add(RecallTurn(card, RecallStep.LEARN))
                if (card.options.size < 2) continue
                if (card.isNew) waiting.addLast(card) else add(RecallTurn(card, RecallStep.MEANING))
                if (waiting.size >= 2) add(RecallTurn(waiting.removeFirst(), RecallStep.MEANING))
            }
            for (card in waiting) add(RecallTurn(card, RecallStep.MEANING))
            val last = lastOrNull()?.card
            val order = if (last == cards.firstOrNull() && cards.size > 1) cards.drop(1) + cards.first() else cards
            for (card in order) add(RecallTurn(card, RecallStep.WRITE))
        }
    }
}
