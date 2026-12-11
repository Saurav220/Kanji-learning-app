package com.kanjiforge.app.domain

object KanjiWallClassifier {
    fun classify(review: ReviewRecord?, isSuspended: Boolean): KanjiMasteryTier = when {
        isSuspended -> KanjiMasteryTier.SUSPENDED
        review == null -> KanjiMasteryTier.UNSEEN
        ReviewScheduler.isTroubleReview(review) -> KanjiMasteryTier.TROUBLE
        review.intervalDays >= 21.0 -> KanjiMasteryTier.MATURE
        review.intervalDays >= 3.0 -> KanjiMasteryTier.YOUNG
        else -> KanjiMasteryTier.LEARNING
    }
}
