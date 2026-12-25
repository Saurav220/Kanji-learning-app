package com.kanjiforge.app.data.user

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.room.withTransaction
import com.kanjiforge.app.domain.BackupPayload
import com.kanjiforge.app.domain.CardDirection
import com.kanjiforge.app.domain.CardState
import com.kanjiforge.app.domain.CharacterFontStyle
import com.kanjiforge.app.domain.ConfusionPair
import com.kanjiforge.app.domain.FavoriteRecord
import com.kanjiforge.app.domain.QuizPrompt
import com.kanjiforge.app.domain.Rating
import com.kanjiforge.app.domain.ReviewRecord
import com.kanjiforge.app.domain.ReviewScheduler
import com.kanjiforge.app.domain.ReviewType
import com.kanjiforge.app.domain.ScreenOrientationMode
import com.kanjiforge.app.domain.SessionMode
import com.kanjiforge.app.domain.SessionRecord
import com.kanjiforge.app.domain.StrokeAnimationSpeed
import com.kanjiforge.app.domain.StudyPreferences
import com.kanjiforge.app.domain.StudySet
import com.kanjiforge.app.domain.StudySetMember
import com.kanjiforge.app.domain.StudySetSummary
import com.kanjiforge.app.domain.StudyStore
import com.kanjiforge.app.domain.ThemeMode
import com.kanjiforge.app.domain.UserNote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Clock
import java.util.UUID

private val Context.studyPreferences by preferencesDataStore(name = "study_preferences")

class StudyRepository(
    private val database: AppDatabase,
    private val context: Context,
    private val scheduler: ReviewScheduler = ReviewScheduler(),
    private val clock: Clock = Clock.systemDefaultZone(),
    private val onDataChanged: () -> Unit = {},
) : StudyStore {
    private val dao = database.studyDao()
    private val dailyNewKey = intPreferencesKey("daily_new")
    private val cardDirectionKey = stringPreferencesKey("card_direction")
    private val quizPromptKey = stringPreferencesKey("quiz_prompt")
    private val repeatWrongKey = booleanPreferencesKey("repeat_wrong_answers")
    private val autoPlayAudioKey = booleanPreferencesKey("auto_play_audio")
    private val amoledDarkKey = booleanPreferencesKey("amoled_dark")
    private val themeModeKey = stringPreferencesKey("theme_mode")
    private val desiredRetentionKey = doublePreferencesKey("desired_retention")
    private val reminderEnabledKey = booleanPreferencesKey("reminder_enabled")
    private val reminderHourKey = intPreferencesKey("reminder_hour")
    private val reminderMinuteKey = intPreferencesKey("reminder_minute")
    private val guidedStrokeCheckKey = booleanPreferencesKey("guided_stroke_check")
    private val showFuriganaKey = booleanPreferencesKey("show_furigana")
    private val speechRateKey = floatPreferencesKey("speech_rate")
    private val brushStyleKey = booleanPreferencesKey("brush_style")
    private val smartDistractorsKey = booleanPreferencesKey("smart_distractors")
    private val vacationModeKey = booleanPreferencesKey("vacation_mode")
    private val vacationStartedAtKey = longPreferencesKey("vacation_started_at")
    private val recentActivityKey = stringPreferencesKey("recent_activity_json")
    private val extendedPrefsKey = stringPreferencesKey("extended_preferences_json")

    @Serializable
    private data class ExtendedPreferencesDto(
        val characterFont: String = CharacterFontStyle.SERIF.name,
        val screenOrientation: String = ScreenOrientationMode.SYSTEM.name,
        val strokeAnimationSpeed: String = StrokeAnimationSpeed.NORMAL.name,
        val autoplayStrokeAnimations: Boolean = false,
        val keepScreenOn: Boolean = false,
        val removeTransitions: Boolean = false,
        val removeStrokeTransitions: Boolean = false,
        val showNotesInLists: Boolean = true,
        val drawingPadMaxDp: Int = 300,
        val drawingPadGridLines: Int = 2,
        val largeExampleText: Boolean = false,
        val colorblindSupport: Boolean = false,
        val leftHanded: Boolean = false,
        val showRomaji: Boolean = true,
        val simplifyReadings: Boolean = false,
        val simplifyMeanings: Boolean = false,
        val disableVibrations: Boolean = false,
        val dailyTargetMinutes: Int = 10,
        val streakRequiresTarget: Boolean = false,
        val quizTimerSeconds: Int = 0,
        val maxSessionSize: Int = 20,
        val prioritizeNewKanji: Boolean = false,
        val hideQuizReadingHints: Boolean = false,
        val autoAdvanceQuiz: Boolean = true,
        val reminderRequireStreak: Boolean = false,
        val reminderUseStudyTarget: Boolean = false,
        val reminderCustomMessage: String = "",
        val targetReachedNotification: Boolean = false,
        val includeSettingsInBackup: Boolean = true,
        val useUnderscoreBlank: Boolean = false,
        val ignoreSystemReduceMotion: Boolean = false,
        val soundEffectsEnabled: Boolean = true,
        val gamificationJson: String = "",
    )

    private val extendedJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    override val preferences: Flow<StudyPreferences> = context.studyPreferences.data.map(::readPreferences)

    override val favorites: Flow<List<FavoriteRecord>> = dao.observeAllFavorites().map { rows ->
        rows.map { it.toModel() }
    }

    override val reviews: Flow<List<ReviewRecord>> = dao.observeReviews().map { rows ->
        rows.map { it.toModel() }
    }

    override val sessions: Flow<List<SessionRecord>> = dao.observeSessions(200).map { rows ->
        rows.map { it.toModel() }
    }

    override val notes: Flow<List<UserNote>> = dao.observeNotes().map { rows ->
        rows.map { it.toModel() }
    }

    override val cardStates: Flow<List<CardState>> = dao.observeCardStates().map { rows ->
        rows.map { it.toModel() }
    }

    override val confusionPairs: Flow<List<ConfusionPair>> = dao.observeConfusionPairs(30).map { rows ->
        rows.map { it.toModel() }
    }

    override val sets: Flow<List<StudySetSummary>> =
        combine(dao.observeSets(), dao.observeAllSetItems()) { setRows, itemRows ->
            val bySet = itemRows.groupBy { it.setId }
            setRows.map { set ->
                val members = bySet[set.id].orEmpty()
                StudySetSummary(
                    id = set.id,
                    name = set.name,
                    createdAt = set.createdAt,
                    kanjiCount = members.count { it.type == "kanji" },
                    wordCount = members.count { it.type == "word" },
                )
            }
        }

    override fun observeSetItems(setId: String): Flow<List<StudySetMember>> =
        dao.observeSetItems(setId).map { rows -> rows.map { it.toModel() } }

    override fun observeContainingSetIds(type: ReviewType, itemId: String): Flow<Set<String>> =
        dao.observeContainingSetIds(type.name.lowercase(), itemId).map { it.toSet() }

    override fun observeNote(type: ReviewType, id: String): Flow<String?> =
        dao.observeNote(type.name.lowercase(), id).map { it?.text }

    override fun observeCardState(type: ReviewType, id: String): Flow<CardState?> =
        dao.observeCardState(type.name.lowercase(), id).map { it?.toModel() }

    override suspend fun getSetItems(setId: String): List<StudySetMember> =
        dao.setItems(setId).map { it.toModel() }

    override suspend fun recordReview(
        type: ReviewType,
        id: String,
        rating: Rating,
        now: Long?,
    ): ReviewRecord {
        val timestamp = now ?: clock.millis()
        val desiredRetention = preferences.first().desiredRetention.coerceIn(0.70, 0.99)
        val saved = database.withTransaction {
            val kind = type.name.lowercase()
            val previous = dao.findReview(kind, id)?.toModel()
            val updated = scheduler.schedule(
                previous = previous,
                rating = rating,
                now = timestamp,
                type = type,
                id = id,
                desiredRetention = desiredRetention,
            )
            dao.saveReview(updated.toEntity())
            updated
        }
        onDataChanged()
        return saved
    }

    override suspend fun restoreReview(type: ReviewType, id: String, record: ReviewRecord?) {
        val kind = type.name.lowercase()
        database.withTransaction {
            if (record == null) {
                dao.deleteReview(kind, id)
            } else {
                dao.saveReview(record.copy(type = type, id = id).toEntity())
            }
        }
        onDataChanged()
    }

    override suspend fun resetReview(type: ReviewType, id: String) {
        dao.deleteReview(type.name.lowercase(), id)
        if (type == ReviewType.KANJI) clearPractice(id)

        onDataChanged()
    }

    override suspend fun setSuspended(type: ReviewType, id: String, suspended: Boolean, now: Long?) {
        val kind = type.name.lowercase()
        val timestamp = now ?: clock.millis()
        database.withTransaction {
            val existing = dao.findCardState(kind, id)
            val buried = existing?.buriedUntil ?: 0L
            if (!suspended && buried <= timestamp) {
                dao.deleteCardState(kind, id)
            } else {
                dao.saveCardState(
                    CardStateEntity(
                        type = kind,
                        itemId = id,
                        suspended = suspended,
                        buriedUntil = buried,
                        updatedAt = timestamp,
                    ),
                )
            }
        }
        onDataChanged()
    }

    override suspend fun buryUntil(type: ReviewType, id: String, untilEpochMs: Long, now: Long?) {
        val kind = type.name.lowercase()
        val timestamp = now ?: clock.millis()
        database.withTransaction {
            val existing = dao.findCardState(kind, id)
            val suspended = existing?.suspended ?: false
            if (!suspended && untilEpochMs <= timestamp) {
                dao.deleteCardState(kind, id)
            } else {
                dao.saveCardState(
                    CardStateEntity(
                        type = kind,
                        itemId = id,
                        suspended = suspended,
                        buriedUntil = untilEpochMs,
                        updatedAt = timestamp,
                    ),
                )
            }
        }
        onDataChanged()
    }

    override suspend fun recordConfusion(targetChar: String, confusedChar: String, now: Long?) {
        val target = targetChar.trim()
        val confused = confusedChar.trim()
        if (target.isEmpty() || confused.isEmpty() || target == confused) return
        val timestamp = now ?: clock.millis()
        database.withTransaction {
            val existing = dao.findConfusionPair(target, confused)
            dao.saveConfusionPair(
                ConfusionPairEntity(
                    targetChar = target,
                    confusedChar = confused,
                    count = (existing?.count ?: 0) + 1,
                    lastConfusedAt = timestamp,
                ),
            )
        }
    }

    override suspend fun clearConfusions() {
        dao.clearConfusionPairs()
    }

    override suspend fun setVacationMode(enabled: Boolean, now: Long?) {
        val timestamp = now ?: clock.millis()
        val current = preferences.first()
        if (enabled == current.vacationMode) return
        if (enabled) {
            updatePreferences { it.copy(vacationMode = true, vacationStartedAt = timestamp) }
        } else {
            val deltaMs = if (current.vacationStartedAt > 0L) {
                (timestamp - current.vacationStartedAt).coerceAtLeast(0L)
            } else {
                0L
            }
            if (deltaMs > 0L) {
                database.withTransaction {
                    dao.shiftAllReviewDueDates(deltaMs)
                }
            }
            updatePreferences { it.copy(vacationMode = false, vacationStartedAt = 0L) }
            onDataChanged()
        }
    }

    override suspend fun saveNote(type: ReviewType, id: String, text: String, now: Long?) {
        val kind = type.name.lowercase()
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            dao.deleteNote(kind, id)
        } else {
            dao.saveNote(UserNoteEntity(kind, id, trimmed, now ?: clock.millis()))
        }
    }

    override suspend fun finishSession(session: SessionRecord) {
        database.withTransaction {
            dao.insertSession(session.toEntity())
            dao.trimSessions()
        }
        onDataChanged()
    }

    override suspend fun toggleFavorite(type: ReviewType, id: String, saved: Boolean, now: Long?) {
        val kind = type.name.lowercase()
        val timestamp = now ?: clock.millis()
        if (saved) dao.saveFavorite(FavoriteEntity(kind, id, timestamp))
        else dao.deleteFavorite(kind, id)
    }

    override suspend fun createSet(name: String, kanjiIds: List<String>, wordIds: List<Long>): String {
        require(name.isNotBlank()) { "Collection name cannot be empty." }
        val id = UUID.randomUUID().toString()
        val distinctKanji = kanjiIds.distinct()
        val distinctWords = wordIds.distinct()
        database.withTransaction {
            dao.insertSet(StudySetEntity(id, name.trim(), clock.millis()))
            val entries = buildList {
                distinctKanji.forEachIndexed { index, itemId ->
                    add(StudySetItemEntity(id, "kanji", itemId, index))
                }
                distinctWords.forEachIndexed { index, itemId ->
                    add(StudySetItemEntity(id, "word", itemId.toString(), distinctKanji.size + index))
                }
            }
            dao.insertSetItems(entries)
        }
        return id
    }

    override suspend fun addSetItem(setId: String, type: ReviewType, itemId: String) {
        require(itemId.isNotBlank())
        val kind = type.name.lowercase()
        database.withTransaction {
            require(setId in dao.existingSetIds()) { "This collection no longer exists." }
            val items = dao.setItems(setId)
            if (items.none { it.type == kind && it.itemId == itemId }) {
                dao.insertSetItem(
                    StudySetItemEntity(setId, kind, itemId, (items.maxOfOrNull { it.position } ?: -1) + 1),
                )
            }
        }
    }

    override suspend fun removeSetItem(setId: String, type: ReviewType, itemId: String) {
        dao.deleteSetItem(setId, type.name.lowercase(), itemId)
    }

    override suspend fun moveSetItem(setId: String, type: ReviewType, itemId: String, direction: Int) {
        require(direction == -1 || direction == 1)
        val kind = type.name.lowercase()
        database.withTransaction {
            val items = dao.setItems(setId).toMutableList()
            val current = items.indexOfFirst { it.type == kind && it.itemId == itemId }
            val target = current + direction
            if (current >= 0 && target in items.indices) {
                val moved = items.removeAt(current)
                items.add(target, moved)
                dao.updateSetItems(items.mapIndexed { index, item -> item.copy(position = index) })
            }
        }
    }

    override suspend fun deleteSet(setId: String) {
        dao.deleteSet(setId)
    }

    override suspend fun clearSessions() {
        dao.clearSessions()
        onDataChanged()
    }

    override suspend fun clearNotes() {
        dao.clearNotes()
    }

    private suspend fun clearPractice(id: String? = null) {
        updatePreferences { prefs ->
            val profile = com.kanjiforge.app.domain.ForgeProfileCodec.decode(prefs.gamificationJson)
            val remaining = if (id == null) emptyMap() else profile.practice - id
            prefs.copy(gamificationJson = com.kanjiforge.app.domain.ForgeProfileCodec.encode(profile.copy(practice = remaining)))
        }
    }

    override suspend fun resetAllProgress() {
        clearPractice()
        database.withTransaction {
            dao.clearReviews()
            dao.clearSessions()
            dao.clearCardStates()
            dao.clearConfusionPairs()
        }
        onDataChanged()
    }

    override suspend fun resetPreferences() {
        updatePreferences { current ->
            StudyPreferences(recentActivityJson = current.recentActivityJson)
        }
    }

    override suspend fun updatePreferences(transform: (StudyPreferences) -> StudyPreferences) {
        context.studyPreferences.edit { settings ->
            val updated = transform(readPreferences(settings))
            val resolvedTheme = updated.effectiveThemeMode
            settings[dailyNewKey] = updated.dailyNew.coerceIn(1, 100)
            settings[cardDirectionKey] = updated.cardDirection.name
            settings[quizPromptKey] = updated.quizPrompt.name
            settings[repeatWrongKey] = updated.repeatWrongAnswers
            settings[autoPlayAudioKey] = updated.autoPlayAudio
            settings[amoledDarkKey] = resolvedTheme == ThemeMode.AMOLED
            settings[themeModeKey] = resolvedTheme.name
            settings[desiredRetentionKey] = updated.desiredRetention.coerceIn(0.70, 0.99)
            settings[reminderEnabledKey] = updated.reminderEnabled
            settings[reminderHourKey] = updated.reminderHour.coerceIn(0, 23)
            settings[reminderMinuteKey] = updated.reminderMinute.coerceIn(0, 59)
            settings[guidedStrokeCheckKey] = updated.guidedStrokeCheck
            settings[showFuriganaKey] = updated.showFurigana
            settings[speechRateKey] = updated.speechRate.coerceIn(0.5f, 1.5f)
            settings[brushStyleKey] = updated.brushStyle
            settings[smartDistractorsKey] = updated.smartDistractors
            settings[vacationModeKey] = updated.vacationMode
            settings[vacationStartedAtKey] = updated.vacationStartedAt.coerceAtLeast(0L)
            settings[recentActivityKey] = updated.recentActivityJson
            settings[extendedPrefsKey] = extendedJson.encodeToString(
                ExtendedPreferencesDto(
                    characterFont = updated.characterFont.name,
                    screenOrientation = updated.screenOrientation.name,
                    strokeAnimationSpeed = updated.strokeAnimationSpeed.name,
                    autoplayStrokeAnimations = updated.autoplayStrokeAnimations,
                    keepScreenOn = updated.keepScreenOn,
                    removeTransitions = updated.removeTransitions,
                    removeStrokeTransitions = updated.removeStrokeTransitions,
                    showNotesInLists = updated.showNotesInLists,
                    drawingPadMaxDp = updated.drawingPadMaxDp.coerceIn(200, 500),
                    drawingPadGridLines = updated.drawingPadGridLines.coerceIn(0, 4),
                    largeExampleText = updated.largeExampleText,
                    colorblindSupport = updated.colorblindSupport,
                    leftHanded = updated.leftHanded,
                    showRomaji = updated.showRomaji,
                    simplifyReadings = updated.simplifyReadings,
                    simplifyMeanings = updated.simplifyMeanings,
                    disableVibrations = updated.disableVibrations,
                    dailyTargetMinutes = updated.dailyTargetMinutes.coerceIn(1, 240),
                    streakRequiresTarget = updated.streakRequiresTarget,
                    quizTimerSeconds = updated.quizTimerSeconds.coerceIn(0, 120),
                    maxSessionSize = updated.maxSessionSize.coerceIn(5, 200),
                    prioritizeNewKanji = updated.prioritizeNewKanji,
                    hideQuizReadingHints = updated.hideQuizReadingHints,
                    autoAdvanceQuiz = updated.autoAdvanceQuiz,
                    reminderRequireStreak = updated.reminderRequireStreak,
                    reminderUseStudyTarget = updated.reminderUseStudyTarget,
                    reminderCustomMessage = updated.reminderCustomMessage.take(140),
                    targetReachedNotification = updated.targetReachedNotification,
                    includeSettingsInBackup = updated.includeSettingsInBackup,
                    useUnderscoreBlank = updated.useUnderscoreBlank,
                    ignoreSystemReduceMotion = updated.ignoreSystemReduceMotion,
                    soundEffectsEnabled = updated.soundEffectsEnabled,
                    gamificationJson = updated.gamificationJson,
                ),
            )
        }
    }

    override suspend fun exportSnapshot(): BackupPayload {
        val prefs = preferences.first()
        return database.withTransaction {
            val saved = dao.allFavorites()
            val sets = dao.allSets()
            val itemsBySet = dao.allSetItems().groupBy { it.setId }
            val reviewRows = dao.allReviews().associate { row ->
                val model = row.toModel()
                "${model.type.name.lowercase()}:${model.id}" to model
            }
            val noteRows = dao.allNotes()
                .filter { it.text.isNotBlank() }
                .associate { "${it.type.lowercase()}:${it.itemId}" to it.text }
            val suspendedRows = dao.allCardStates()
                .filter { it.suspended }
                .map { "${it.type.lowercase()}:${it.itemId}" }
                .distinct()
            BackupPayload(
                favorites = saved.filter { it.type == "kanji" }.map { it.itemId }.distinct(),
                favoriteWords = saved.filter { it.type == "word" }.mapNotNull { it.itemId.toLongOrNull() }.distinct(),
                sets = sets.map { set ->
                    val members = itemsBySet[set.id].orEmpty()
                    StudySet(
                        set.id,
                        set.name,
                        members.filter { it.type == "kanji" }.map { it.itemId },
                        members.filter { it.type == "word" }.mapNotNull { it.itemId.toLongOrNull() },
                        set.createdAt,
                    )
                },
                reviews = reviewRows,
                sessions = dao.allSessions().take(200).map { it.toModel() },
                preferences = prefs,
                notes = noteRows,
                suspended = suspendedRows,
            )
        }
    }

    override suspend fun mergeSnapshot(value: BackupPayload) {
        val now = clock.millis()
        database.withTransaction {
            value.favorites.forEach { dao.saveFavorite(FavoriteEntity("kanji", it, now)) }
            value.favoriteWords.forEach { dao.saveFavorite(FavoriteEntity("word", it.toString(), now)) }
            val existingSetIds = dao.existingSetIds().toHashSet()
            value.sets.filter { it.id !in existingSetIds }.forEach { set ->
                dao.insertSet(StudySetEntity(set.id, set.name, set.createdAt))
                val distinctKanji = set.kanji.distinct()
                val distinctWords = set.words.distinct()
                val members = buildList {
                    distinctKanji.forEachIndexed { index, itemId ->
                        add(StudySetItemEntity(set.id, "kanji", itemId, index))
                    }
                    distinctWords.forEachIndexed { index, itemId ->
                        add(StudySetItemEntity(set.id, "word", itemId.toString(), distinctKanji.size + index))
                    }
                }
                dao.insertSetItems(members)
            }
            val existingReviews = dao.allReviews().associateBy { "${it.type}:${it.itemId}" }
            value.reviews.values.forEach { incoming ->
                val key = "${incoming.type.name.lowercase()}:${incoming.id}"
                val existing = existingReviews[key]
                if (existing == null || incoming.lastReviewedAt >= existing.lastReviewedAt) {
                    dao.saveReview(incoming.toEntity())
                }
            }
            value.notes.forEach { (key, text) ->
                val parts = key.split(":", limit = 2)
                if (parts.size == 2 && parts[1].isNotBlank() && text.isNotBlank()) {
                    val type = if (parts[0].equals("word", ignoreCase = true)) "word" else "kanji"
                    dao.saveNote(UserNoteEntity(type, parts[1], text.trim(), now))
                }
            }
            val existingCardStates = dao.allCardStates().associateBy { "${it.type}:${it.itemId}" }
            value.suspended.forEach { key ->
                val parts = key.split(":", limit = 2)
                if (parts.size == 2 && parts[1].isNotBlank()) {
                    val type = if (parts[0].equals("word", ignoreCase = true)) "word" else "kanji"
                    val existing = existingCardStates["$type:${parts[1]}"]
                    dao.saveCardState(
                        CardStateEntity(
                            type = type,
                            itemId = parts[1],
                            suspended = true,
                            buriedUntil = existing?.buriedUntil ?: 0L,
                            updatedAt = now,
                        ),
                    )
                }
            }
            val sessionRows = (dao.allSessions().map { it.toModel() } + value.sessions)
                .distinctBy { it.id }
                .sortedByDescending { it.finishedAt }
                .take(200)
            dao.clearSessions()
            sessionRows.forEach { dao.insertSession(it.toEntity()) }
        }
        val shouldMergePrefs = preferences.first().includeSettingsInBackup
        if (shouldMergePrefs) {
            updatePreferences { value.preferences }
        }
        onDataChanged()
    }

    private fun readPreferences(values: Preferences): StudyPreferences {
        val amoled = values[amoledDarkKey] ?: false
        val savedTheme = values[themeModeKey]?.let { raw ->
            runCatching { ThemeMode.valueOf(raw) }.getOrNull()
        } ?: if (amoled) ThemeMode.AMOLED else ThemeMode.DARK
        val ext = values[extendedPrefsKey]?.let { raw ->
            runCatching { extendedJson.decodeFromString<ExtendedPreferencesDto>(raw) }.getOrNull()
        } ?: ExtendedPreferencesDto()
        return StudyPreferences(
            dailyNew = values[dailyNewKey]?.coerceIn(1, 100) ?: StudyPreferences().dailyNew,
            cardDirection = runCatching {
                CardDirection.valueOf(values[cardDirectionKey] ?: "MEANING")
            }.getOrDefault(CardDirection.MEANING),
            quizPrompt = runCatching {
                QuizPrompt.valueOf(values[quizPromptKey] ?: QuizPrompt.MEANING.name)
            }.getOrDefault(QuizPrompt.MEANING),
            repeatWrongAnswers = values[repeatWrongKey] ?: false,
            autoPlayAudio = values[autoPlayAudioKey] ?: false,
            amoledDark = savedTheme == ThemeMode.AMOLED,
            themeMode = savedTheme,
            desiredRetention = (values[desiredRetentionKey] ?: ReviewScheduler.DEFAULT_DESIRED_RETENTION)
                .coerceIn(0.70, 0.99),
            reminderEnabled = values[reminderEnabledKey] ?: false,
            reminderHour = (values[reminderHourKey] ?: 20).coerceIn(0, 23),
            reminderMinute = (values[reminderMinuteKey] ?: 0).coerceIn(0, 59),
            guidedStrokeCheck = values[guidedStrokeCheckKey] ?: true,
            showFurigana = values[showFuriganaKey] ?: true,
            speechRate = (values[speechRateKey] ?: 1.0f).coerceIn(0.5f, 1.5f),
            brushStyle = values[brushStyleKey] ?: true,
            smartDistractors = values[smartDistractorsKey] ?: true,
            vacationMode = values[vacationModeKey] ?: false,
            vacationStartedAt = (values[vacationStartedAtKey] ?: 0L).coerceAtLeast(0L),
            recentActivityJson = values[recentActivityKey] ?: "",
            characterFont = runCatching { CharacterFontStyle.valueOf(ext.characterFont) }.getOrDefault(CharacterFontStyle.SERIF),
            screenOrientation = runCatching { ScreenOrientationMode.valueOf(ext.screenOrientation) }.getOrDefault(ScreenOrientationMode.SYSTEM),
            strokeAnimationSpeed = runCatching { StrokeAnimationSpeed.valueOf(ext.strokeAnimationSpeed) }.getOrDefault(StrokeAnimationSpeed.NORMAL),
            autoplayStrokeAnimations = ext.autoplayStrokeAnimations,
            keepScreenOn = ext.keepScreenOn,
            removeTransitions = ext.removeTransitions,
            removeStrokeTransitions = ext.removeStrokeTransitions,
            showNotesInLists = ext.showNotesInLists,
            drawingPadMaxDp = ext.drawingPadMaxDp.coerceIn(200, 500),
            drawingPadGridLines = ext.drawingPadGridLines.coerceIn(0, 4),
            largeExampleText = ext.largeExampleText,
            colorblindSupport = ext.colorblindSupport,
            leftHanded = ext.leftHanded,
            showRomaji = ext.showRomaji,
            simplifyReadings = ext.simplifyReadings,
            simplifyMeanings = ext.simplifyMeanings,
            disableVibrations = ext.disableVibrations,
            dailyTargetMinutes = ext.dailyTargetMinutes.coerceIn(1, 240),
            streakRequiresTarget = ext.streakRequiresTarget,
            quizTimerSeconds = ext.quizTimerSeconds.coerceIn(0, 120),
            maxSessionSize = ext.maxSessionSize.coerceIn(5, 200),
            prioritizeNewKanji = ext.prioritizeNewKanji,
            hideQuizReadingHints = ext.hideQuizReadingHints,
            autoAdvanceQuiz = ext.autoAdvanceQuiz,
            reminderRequireStreak = ext.reminderRequireStreak,
            reminderUseStudyTarget = ext.reminderUseStudyTarget,
            reminderCustomMessage = ext.reminderCustomMessage,
            targetReachedNotification = ext.targetReachedNotification,
            includeSettingsInBackup = ext.includeSettingsInBackup,
            useUnderscoreBlank = ext.useUnderscoreBlank,
            ignoreSystemReduceMotion = ext.ignoreSystemReduceMotion,
            soundEffectsEnabled = ext.soundEffectsEnabled,
            gamificationJson = ext.gamificationJson,
        )
    }

    private fun ConfusionPairEntity.toModel() = ConfusionPair(
        targetChar = targetChar,
        confusedChar = confusedChar,
        count = count,
        lastConfusedAt = lastConfusedAt,
    )

    private fun CardStateEntity.toModel() = CardState(
        type = if (type.equals("word", ignoreCase = true)) ReviewType.WORD else ReviewType.KANJI,
        id = itemId,
        suspended = suspended,
        buriedUntil = buriedUntil,
        updatedAt = updatedAt,
    )

    private fun UserNoteEntity.toModel() = UserNote(
        type = if (type.equals("word", ignoreCase = true)) ReviewType.WORD else ReviewType.KANJI,
        id = itemId,
        text = text,
        updatedAt = updatedAt,
    )

    private fun FavoriteEntity.toModel() = FavoriteRecord(
        type = if (type.equals("word", ignoreCase = true)) ReviewType.WORD else ReviewType.KANJI,
        id = itemId,
        savedAt = savedAt,
    )

    private fun StudySetItemEntity.toModel() = StudySetMember(
        setId = setId,
        type = if (type.equals("word", ignoreCase = true)) ReviewType.WORD else ReviewType.KANJI,
        itemId = itemId,
        position = position,
    )

    private fun ReviewEntity.toModel() = ReviewRecord(
        type = runCatching { ReviewType.valueOf(type.uppercase()) }.getOrDefault(ReviewType.KANJI),
        id = itemId,
        repetitions = repetitions,
        intervalDays = intervalDays,
        dueAt = dueAt,
        lastReviewedAt = lastReviewedAt,
        firstReviewedAt = firstReviewedAt,
        lastRating = runCatching { Rating.valueOf(lastRating.uppercase()) }.getOrDefault(Rating.AGAIN),
        stability = stability,
        difficulty = difficulty,
        lapses = lapses,
    )

    private fun ReviewRecord.toEntity() = ReviewEntity(
        type = type.name.lowercase(),
        itemId = id,
        repetitions = repetitions,
        intervalDays = intervalDays,
        dueAt = dueAt,
        lastReviewedAt = lastReviewedAt,
        firstReviewedAt = firstReviewedAt,
        lastRating = lastRating.name.lowercase(),
        stability = stability,
        difficulty = difficulty,
        lapses = lapses,
    )

    private fun SessionEntity.toModel() = SessionRecord(
        id,
        runCatching { SessionMode.valueOf(mode.uppercase()) }.getOrDefault(SessionMode.CARDS),
        startedAt,
        finishedAt,
        total,
        correct,
    )

    private fun SessionRecord.toEntity() = SessionEntity(
        id, mode.name.lowercase(), startedAt, finishedAt, total, correct,
    )
}
