package com.kanjiforge.app.domain

import java.util.UUID

// Keep the activity in the opaque session key so existing databases and backups
// can carry it. Legacy sessions still use their original mode and scoring.
enum class SessionActivity(private val prefix: String, val label: String, val arcade: Boolean = false) {
    RECALL("recall", "Daily recall"),
    PRACTICE("practice", "Free practice"),
    BLITZ("blitz", "Kanji Blitz", true),
    FORGE("forge", "Radical Forge", true),
    DUEL("duel", "Twin Duel", true);

    fun newId() = "$prefix:${UUID.randomUUID()}"

    companion object {
        fun fromId(id: String) = entries.firstOrNull { id.startsWith("${it.prefix}:") }
    }
}

// Arcade already awards its full score through the profile.
val SessionRecord.studyXp: Int
    get() = if (SessionActivity.fromId(id)?.arcade == true) 0 else correct.coerceAtLeast(0) * 2

class ArcadeSession(private val activity: SessionActivity) {
    private val results = mutableMapOf<String, PracticeResult>()

    fun answer(character: String, correct: Boolean, now: Long) {
        results[character] = PracticeResult(now, correct, activity.label)
    }

    fun withResults(profile: ForgeProfileState) = profile.copy(practice = profile.practice + results)

    private var startedAt: Long? = null

    fun start(now: Long) {
        results.clear()
        startedAt = now
    }

    fun finish(now: Long, total: Int, correct: Int): SessionRecord? {
        val start = startedAt ?: return null
        startedAt = null
        return SessionRecord(activity.newId(), SessionMode.QUIZ, start, now, total, correct)
    }
}
