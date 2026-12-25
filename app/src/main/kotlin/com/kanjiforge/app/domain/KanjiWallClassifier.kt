package com.kanjiforge.app.domain

@kotlinx.serialization.Serializable
data class PracticeResult(val at: Long, val correct: Boolean, val source: String)

val KanjiMasteryTier.studyLabel: String get() = when (this) {
    KanjiMasteryTier.MATURE -> "Learned"
    KanjiMasteryTier.TROUBLE -> "Needs work"
    KanjiMasteryTier.LEARNING -> "Learning"
    KanjiMasteryTier.YOUNG -> "Building"
    KanjiMasteryTier.SUSPENDED -> "Suspended"
    KanjiMasteryTier.UNSEEN -> "New"
}

object KanjiWallClassifier {
    fun classify(review: ReviewRecord?, isSuspended: Boolean, practice: PracticeResult? = null): KanjiMasteryTier = when {
        isSuspended -> KanjiMasteryTier.SUSPENDED
        practice != null && !practice.correct && (review == null || practice.at > review.lastReviewedAt) -> KanjiMasteryTier.TROUBLE
        review == null && practice != null -> KanjiMasteryTier.LEARNING
        review == null -> KanjiMasteryTier.UNSEEN
        ReviewScheduler.isTroubleReview(review) -> KanjiMasteryTier.TROUBLE
        review.intervalDays >= 21.0 -> KanjiMasteryTier.MATURE
        review.intervalDays >= 3.0 -> KanjiMasteryTier.YOUNG
        else -> KanjiMasteryTier.LEARNING
    }
}
