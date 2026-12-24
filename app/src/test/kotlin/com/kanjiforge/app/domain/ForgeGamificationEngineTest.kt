package com.kanjiforge.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class ForgeGamificationEngineTest {

    @Test
    fun codecRoundTripsProfileAndHandlesCorruptJson() {
        val original = ForgeProfileState(
            bonusXp = 320,
            bestComboEver = 14,
            blitzBestScore = 210,
            blitzBestCombo = 12,
            radicalForgeSolved = 18,
            twinDuelWins = 9,
            streakShields = 2,
            protectedDates = listOf("2026-12-20"),
            lastShieldGrantStreak = 7,
            questDate = "2026-12-24",
            questReviewedCount = 10,
            questMaxComboToday = 6,
            questForgeOrWriteCount = 5,
            claimedQuestIds = listOf(ForgeGamificationEngine.QUEST_CARDS_ID),
            unlockedBadgeIds = listOf("first_forge", "combo_10"),
        )
        val encoded = ForgeProfileCodec.encode(original)
        assertEquals(original, ForgeProfileCodec.decode(encoded))
        assertEquals(ForgeProfileState(), ForgeProfileCodec.decode("{invalid json"))
        assertEquals(ForgeProfileState(), ForgeProfileCodec.decode(""))
    }

    @Test
    fun ranksComboMultipliersAndMemoryStagesMatchSpec() {
        assertEquals("Apprentice", ForgeGamificationEngine.rankForXp(0).englishTitle)
        assertEquals("Initiate", ForgeGamificationEngine.rankForXp(250).englishTitle)
        assertEquals("Kanji Sage", ForgeGamificationEngine.rankForXp(50_000).englishTitle)

        assertEquals(1.0f, ForgeGamificationEngine.comboMultiplier(1), 0.001f)
        assertEquals(1.25f, ForgeGamificationEngine.comboMultiplier(3), 0.001f)
        assertEquals(1.5f, ForgeGamificationEngine.comboMultiplier(5), 0.001f)
        assertEquals(2.0f, ForgeGamificationEngine.comboMultiplier(10), 0.001f)
        assertEquals(2.5f, ForgeGamificationEngine.comboMultiplier(20), 0.001f)
        assertEquals(20, ForgeGamificationEngine.xpForAction(10, combo = 10))

        assertEquals(KanjiMemoryStage.UNSEEN, ForgeGamificationEngine.stageFor(null))
        val base = ReviewRecord(ReviewType.KANJI, "日", 1, 0.5, 0L, 0L, 0L, Rating.GOOD)
        assertEquals(KanjiMemoryStage.SEED, ForgeGamificationEngine.stageFor(base.copy(intervalDays = 0.5)))
        assertEquals(KanjiMemoryStage.SPROUT, ForgeGamificationEngine.stageFor(base.copy(intervalDays = 3.0)))
        assertEquals(KanjiMemoryStage.FORGED, ForgeGamificationEngine.stageFor(base.copy(intervalDays = 10.0)))
        assertEquals(KanjiMemoryStage.MASTERED, ForgeGamificationEngine.stageFor(base.copy(intervalDays = 30.0)))
        assertEquals(KanjiMemoryStage.BURNED, ForgeGamificationEngine.stageFor(base.copy(intervalDays = 120.0)))
    }

    @Test
    fun dailyQuestsAwardOnceAndGrantFullClearBonus() {
        val today = LocalDate.of(2026, 12, 24)
        val first = ForgeGamificationEngine.recordActivity(
            currentProfile = ForgeProfileState(),
            today = today,
            reviewedDelta = 10,
            maxComboHit = 6,
            craftDelta = 5,
            bonusXpDelta = 50,
            totalReviews = 10,
            matureCount = 0,
            currentStreak = 7,
        )
        assertEquals(3, first.newlyClaimedQuests.size)
        // 50 action + 40 cards + 50 combo + 60 craft + 100 full clear bonus = 300
        assertEquals(300, first.totalBonusXpAwarded)
        assertTrue(first.shieldEarned)
        assertEquals(2, first.updatedProfile.streakShields)
        assertTrue(first.newlyUnlockedBadges.any { it.id == "first_forge" })
        assertTrue(first.newlyUnlockedBadges.any { it.id == "streak_7" })

        // Re-running on same day must NOT double-claim quests or streak shield
        val second = ForgeGamificationEngine.recordActivity(
            currentProfile = first.updatedProfile,
            today = today,
            reviewedDelta = 5,
            maxComboHit = 6,
            craftDelta = 2,
            bonusXpDelta = 20,
            totalReviews = 15,
            currentStreak = 7,
        )
        assertTrue(second.newlyClaimedQuests.isEmpty())
        assertEquals(20, second.totalBonusXpAwarded)
        assertFalse(second.shieldEarned)
        assertEquals(320, second.updatedProfile.bonusXp)
    }

    @Test
    fun streakShieldProtectsMissedYesterdayAndPreservesStreakMap() {
        val zone = ZoneOffset.UTC
        val today = LocalDate.of(2026, 12, 24)
        val twoDaysAgo = today.minusDays(2).atStartOfDay(zone).plusHours(10).toInstant().toEpochMilli()
        val sessions = listOf(SessionRecord("s1", SessionMode.CARDS, twoDaysAgo, twoDaysAgo + 60_000L, 5, 5))

        val (updated, consumed) = ForgeGamificationEngine.evaluateStreakShield(
            profile = ForgeProfileState(streakShields = 1),
            reviews = emptyList(),
            sessions = sessions,
            today = today,
            zone = zone,
        )
        assertTrue(consumed)
        assertEquals(0, updated.streakShields)
        assertTrue(today.minusDays(1).toString() in updated.protectedDates)

        val streakMap = GuidedStudyMetrics.computeStreakMap(
            reviews = emptyList(),
            sessions = sessions,
            today = today,
            zone = zone,
            protectedDates = ForgeGamificationEngine.protectedDatesSet(updated),
        )
        assertEquals(2, streakMap.currentStreakDays)
        assertTrue(streakMap.days.first { it.date == today.minusDays(1) }.isShielded)
    }
}
