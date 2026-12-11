package com.kanjiforge.app.data.user

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(tableName = "favorites", primaryKeys = ["type", "itemId"])
data class FavoriteEntity(val type: String, val itemId: String, val savedAt: Long)

@Entity(tableName = "study_sets", primaryKeys = ["id"])
data class StudySetEntity(val id: String, val name: String, val createdAt: Long)

@Entity(
    tableName = "study_set_items",
    primaryKeys = ["setId", "type", "itemId"],
    foreignKeys = [ForeignKey(entity = StudySetEntity::class, parentColumns = ["id"], childColumns = ["setId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("setId"), Index(value = ["setId", "position"])],
)
data class StudySetItemEntity(val setId: String, val type: String, val itemId: String, val position: Int)

@Entity(tableName = "reviews", primaryKeys = ["type", "itemId"], indices = [Index("dueAt")])
data class ReviewEntity(
    val type: String,
    val itemId: String,
    val repetitions: Int,
    val intervalDays: Double,
    val dueAt: Long,
    val lastReviewedAt: Long,
    val firstReviewedAt: Long,
    val lastRating: String,
    val stability: Double? = null,
    val difficulty: Double? = null,
    val lapses: Int = 0,
)

@Entity(tableName = "sessions", primaryKeys = ["id"], indices = [Index("finishedAt")])
data class SessionEntity(
    val id: String,
    val mode: String,
    val startedAt: Long,
    val finishedAt: Long,
    val total: Int,
    val correct: Int,
)

@Entity(tableName = "user_notes", primaryKeys = ["type", "itemId"])
data class UserNoteEntity(
    val type: String,
    val itemId: String,
    val text: String,
    val updatedAt: Long,
)

@Entity(tableName = "card_states", primaryKeys = ["type", "itemId"])
data class CardStateEntity(
    val type: String,
    val itemId: String,
    val suspended: Boolean = false,
    val buriedUntil: Long = 0L,
    val updatedAt: Long = 0L,
)

@Entity(tableName = "confusion_pairs", primaryKeys = ["targetChar", "confusedChar"])
data class ConfusionPairEntity(
    val targetChar: String,
    val confusedChar: String,
    val count: Int = 1,
    val lastConfusedAt: Long = 0L,
)
