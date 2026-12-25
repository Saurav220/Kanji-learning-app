package com.kanjiforge.app.domain

/** A short, fixed selection. Extra practice must never pull a future review forward. */
data class RecallPlan(
    val characters: List<String> = emptyList(),
    val newCharacters: Set<String> = emptySet(),
    val practiceOnly: Boolean = false,
) {
    val size get() = characters.size
    val dueCount get() = if (practiceOnly) 0 else size - newCharacters.size

    companion object {
        const val MAX_SIZE = 5

        fun select(
            available: Set<String>,
            curriculum: Sequence<String>,
            kanjiReviews: List<ReviewRecord>,
            hidden: Set<String>,
            remainingNew: Int,
            prefs: StudyPreferences,
            now: Long,
        ): RecallPlan {
            val limit = prefs.maxSessionSize.coerceIn(1, MAX_SIZE)
            val active = kanjiReviews.filter { it.id in available && it.id !in hidden }
            val practice = ForgeProfileCodec.decode(prefs.gamificationJson).practice
            fun missed(review: ReviewRecord): Boolean = practice[review.id]?.let {
                !it.correct && it.at > review.lastReviewedAt
            } == true
            val scheduler = ReviewScheduler()
            val due = active.filter { it.dueAt <= now }
                .sortedWith(compareByDescending<ReviewRecord> { missed(it) }.thenBy { scheduler.currentRetrievability(it, now) }.thenBy { it.dueAt })
                .take(limit).map { it.id }
            val newLimit = if (prefs.prioritizeNewKanji) limit else limit - due.size
            val seen = active.mapTo(mutableSetOf()) { it.id }
            // Missed practice items can fill a new slot, never exceed the daily budget.
            val missedNew = practice.entries.filterNot { it.value.correct }
                .sortedByDescending { it.value.at }.asSequence().map { it.key }
            val fresh = (missedNew + curriculum + available.asSequence())
                .filter { it in available && it !in hidden && it !in seen }
                .distinct()
                .take(remainingNew.coerceIn(0, newLimit))
                .toList()
            val queue = if (prefs.prioritizeNewKanji) fresh + due else due + fresh
            if (queue.isNotEmpty() && !prefs.vacationMode) {
                return RecallPlan(queue.take(limit), fresh.toSet())
            }
            val weakest = active.sortedWith(
                compareByDescending<ReviewRecord> { missed(it) }
                    .thenByDescending { ReviewScheduler.isTroubleReview(it) }
                    .thenBy { scheduler.currentRetrievability(it, now) }
                    .thenByDescending { it.lapses },
            ).take(limit)
            return RecallPlan(weakest.map { it.id }, practiceOnly = true)
        }
    }
}
