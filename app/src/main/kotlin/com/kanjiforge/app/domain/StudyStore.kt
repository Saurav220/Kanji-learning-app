package com.kanjiforge.app.domain

import kotlinx.coroutines.flow.Flow

interface StudyStore {
    val preferences: Flow<StudyPreferences>
    val favorites: Flow<List<FavoriteRecord>>
    val reviews: Flow<List<ReviewRecord>>
    val sessions: Flow<List<SessionRecord>>
    val sets: Flow<List<StudySetSummary>>
    val notes: Flow<List<UserNote>>
    val cardStates: Flow<List<CardState>>
    val confusionPairs: Flow<List<ConfusionPair>>

    fun observeSetItems(setId: String): Flow<List<StudySetMember>>
    fun observeContainingSetIds(type: ReviewType, itemId: String): Flow<Set<String>>
    fun observeNote(type: ReviewType, id: String): Flow<String?>
    fun observeCardState(type: ReviewType, id: String): Flow<CardState?>
    suspend fun getSetItems(setId: String): List<StudySetMember>

    suspend fun recordReview(type: ReviewType, id: String, rating: Rating, now: Long? = null): ReviewRecord
    suspend fun restoreReview(type: ReviewType, id: String, record: ReviewRecord?)
    suspend fun resetReview(type: ReviewType, id: String)
    suspend fun setSuspended(type: ReviewType, id: String, suspended: Boolean, now: Long? = null)
    suspend fun buryUntil(type: ReviewType, id: String, untilEpochMs: Long, now: Long? = null)
    suspend fun recordConfusion(targetChar: String, confusedChar: String, now: Long? = null)
    suspend fun clearConfusions()
    suspend fun setVacationMode(enabled: Boolean, now: Long? = null)
    suspend fun saveNote(type: ReviewType, id: String, text: String, now: Long? = null)
    suspend fun finishSession(session: SessionRecord)
    suspend fun toggleFavorite(type: ReviewType, id: String, saved: Boolean, now: Long? = null)

    suspend fun createSet(name: String, kanjiIds: List<String>, wordIds: List<Long>): String
    suspend fun addSetItem(setId: String, type: ReviewType, itemId: String)
    suspend fun removeSetItem(setId: String, type: ReviewType, itemId: String)
    suspend fun moveSetItem(setId: String, type: ReviewType, itemId: String, direction: Int)
    suspend fun deleteSet(setId: String)

    suspend fun clearSessions()
    suspend fun clearNotes()
    suspend fun resetAllProgress()
    suspend fun resetPreferences()

    suspend fun updatePreferences(transform: (StudyPreferences) -> StudyPreferences)
    suspend fun exportSnapshot(): BackupPayload
    suspend fun mergeSnapshot(value: BackupPayload)
}
