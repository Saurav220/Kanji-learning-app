package com.kanjiforge.app.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

@Serializable
data class ForgeProfileState(
    val practice: Map<String, PracticeResult> = emptyMap(),
    val bonusXp: Int = 0,
    val bestComboEver: Int = 0,
    val blitzBestScore: Int = 0,
    val blitzBestCombo: Int = 0,
    val radicalForgeSolved: Int = 0,
    val twinDuelWins: Int = 0,
    val streakShields: Int = 1,
    val protectedDates: List<String> = emptyList(),
    val lastShieldGrantStreak: Int = 0,
    val questDate: String = "",
    val questReviewedCount: Int = 0,
    val questMaxComboToday: Int = 0,
    val questForgeOrWriteCount: Int = 0,
    val claimedQuestIds: List<String> = emptyList(),
    val unlockedBadgeIds: List<String> = emptyList(),
)

object ForgeProfileCodec {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(raw: String): ForgeProfileState {
        if (raw.isBlank()) return ForgeProfileState()
        return runCatching { json.decodeFromString<ForgeProfileState>(raw) }
            .getOrDefault(ForgeProfileState())
    }

    fun encode(state: ForgeProfileState): String = json.encodeToString(state)
}

enum class KanjiMemoryStage(
    val sealKanji: String,
    val label: String,
    val rankOrder: Int,
) {
    UNSEEN("未", "Unseen", 0),
    SEED("種", "Seed", 1),
    SPROUT("芽", "Sprout", 2),
    FORGED("鍛", "Forged", 3),
    MASTERED("極", "Mastered", 4),
    BURNED("聖", "Burned", 5),
}

data class KanjiStagePromotion(
    val character: String,
    val meaning: String,
    val fromStage: KanjiMemoryStage,
    val toStage: KanjiMemoryStage,
)

data class ForgeRank(
    val kanjiTitle: String,
    val englishTitle: String,
    val minXp: Int,
    val nextMinXp: Int?,
) {
    val label: String get() = "$kanjiTitle · $englishTitle"

    fun progressForXp(totalXp: Int): Float {
        val next = nextMinXp ?: return 1f
        val span = (next - minXp).coerceAtLeast(1)
        return ((totalXp - minXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

enum class DailyQuestKind { CARDS, COMBO, CRAFT }

data class DailyForgeQuest(
    val id: String,
    val kind: DailyQuestKind,
    val title: String,
    val sealKanji: String,
    val current: Int,
    val target: Int,
    val rewardXp: Int,
    val completed: Boolean,
) {
    val progress: Float
        get() = if (target <= 0) 0f else (current.toFloat() / target.toFloat()).coerceIn(0f, 1f)
}

data class ForgeMilestoneBadge(
    val id: String,
    val sealKanji: String,
    val title: String,
    val requirement: String,
    val unlocked: Boolean,
)

data class ForgeUpdateResult(
    val updatedProfile: ForgeProfileState,
    val newlyClaimedQuests: List<DailyForgeQuest>,
    val newlyUnlockedBadges: List<ForgeMilestoneBadge>,
    val shieldEarned: Boolean,
    val totalBonusXpAwarded: Int,
)

enum class TanukiMood { CALM, CHEERING, FIRE, ENCOURAGING, PROUD, SLEEPY }

object ForgeGamificationEngine {
    const val MAX_STREAK_SHIELDS = 3
    const val DAILY_CLEAR_BONUS_XP = 100
    const val QUEST_CARDS_ID = "daily_cards"
    const val QUEST_COMBO_ID = "daily_combo"
    const val QUEST_CRAFT_ID = "daily_craft"
    const val QUEST_ALL_ID = "daily_all"

    private const val QUEST_CARDS_TARGET = 10
    private const val QUEST_COMBO_TARGET = 5
    private const val QUEST_CRAFT_TARGET = 5

    private const val QUEST_CARDS_REWARD = 40
    private const val QUEST_COMBO_REWARD = 50
    private const val QUEST_CRAFT_REWARD = 60

    val RANKS: List<ForgeRank> = listOf(
        ForgeRank("見習い", "Apprentice", 0, 250),
        ForgeRank("入門", "Initiate", 250, 700),
        ForgeRank("門下生", "Disciple", 700, 1_500),
        ForgeRank("筆士", "Brush Scribe", 1_500, 3_000),
        ForgeRank("職人", "Kanji Artisan", 3_000, 5_500),
        ForgeRank("鍛冶", "Blade Forger", 5_500, 9_500),
        ForgeRank("師範", "Dojo Instructor", 9_500, 16_000),
        ForgeRank("達人", "Grandmaster", 16_000, 26_000),
        ForgeRank("免許皆伝", "True Master", 26_000, 42_000),
        ForgeRank("書聖", "Kanji Sage", 42_000, null),
    )

    private data class BadgeDef(
        val id: String,
        val sealKanji: String,
        val title: String,
        val requirement: String,
    )

    private val BADGE_DEFS: List<BadgeDef> = listOf(
        BadgeDef("first_forge", "初", "First Strike", "Review your first kanji"),
        BadgeDef("combo_10", "炎", "Flow State", "Hit a 10× recall combo"),
        BadgeDef("combo_25", "無双", "Unstoppable", "Hit a 25× recall combo"),
        BadgeDef("streak_7", "七", "Seven Sunrises", "Reach a 7-day streak"),
        BadgeDef("streak_30", "月", "Full Moon", "Reach a 30-day streak"),
        BadgeDef("kanji_50", "百", "Half Century", "Study 50 unique kanji"),
        BadgeDef("mature_25", "極", "Iron Memory", "Master 25+ kanji (21d+)"),
        BadgeDef("blitz_150", "迅", "Lightning Ink", "Score 150+ in Kanji Blitz"),
        BadgeDef("radical_20", "錬", "Alchemist", "Forge 20 kanji from radicals"),
        BadgeDef("twin_15", "双", "Eagle Eye", "Win 15 Twin Duel rounds"),
    )

    fun stageFor(record: ReviewRecord?): KanjiMemoryStage {
        if (record == null) return KanjiMemoryStage.UNSEEN
        val days = record.intervalDays
        return when {
            days >= 90.0 -> KanjiMemoryStage.BURNED
            days >= 21.0 -> KanjiMemoryStage.MASTERED
            days >= 7.0 -> KanjiMemoryStage.FORGED
            days >= 1.0 -> KanjiMemoryStage.SPROUT
            else -> KanjiMemoryStage.SEED
        }
    }

    fun rankForXp(totalXp: Int): ForgeRank {
        val safeXp = totalXp.coerceAtLeast(0)
        return RANKS.lastOrNull { safeXp >= it.minXp } ?: RANKS.first()
    }

    fun comboMultiplier(combo: Int): Float = when {
        combo >= 20 -> 2.5f
        combo >= 10 -> 2.0f
        combo >= 5 -> 1.5f
        combo >= 3 -> 1.25f
        else -> 1.0f
    }

    fun xpForAction(baseXp: Int, combo: Int): Int =
        (baseXp.coerceAtLeast(0) * comboMultiplier(combo)).roundToInt()

    fun totalXp(
        kanjiReviews: List<ReviewRecord>,
        sessions: List<SessionRecord>,
        profile: ForgeProfileState,
    ): Int = (kanjiReviews.sumOf { it.repetitions.coerceAtLeast(1) * 10 } +
        sessions.sumOf { it.studyXp } +
        profile.bonusXp.coerceAtLeast(0)).coerceAtLeast(0)

    fun computeGuidedLevel(totalXp: Int): GuidedLevelSummary {
        val xpPerLevel = 100
        val subLevelsPerTier = 5
        val safeXp = totalXp.coerceAtLeast(0)
        val completedLevels = safeXp / xpPerLevel
        val tier = (completedLevels / subLevelsPerTier) + 1
        val subLevel = (completedLevels % subLevelsPerTier) + 1
        val xpInCurrentLevel = safeXp % xpPerLevel
        return GuidedLevelSummary(
            tier = tier,
            subLevel = subLevel,
            totalXp = safeXp,
            xpInCurrentLevel = xpInCurrentLevel,
            xpToNextLevel = xpPerLevel - xpInCurrentLevel,
            levelProgress = xpInCurrentLevel.toFloat() / xpPerLevel.toFloat(),
        )
    }

    fun protectedDatesSet(profile: ForgeProfileState): Set<LocalDate> =
        profile.protectedDates.mapNotNull { raw ->
            runCatching { LocalDate.parse(raw) }.getOrNull()
        }.toSet()

    fun dailyQuestsFor(profile: ForgeProfileState, today: LocalDate): List<DailyForgeQuest> {
        val isToday = profile.questDate == today.toString()
        val reviewed = if (isToday) profile.questReviewedCount else 0
        val combo = if (isToday) profile.questMaxComboToday else 0
        val craft = if (isToday) profile.questForgeOrWriteCount else 0
        val claimed = if (isToday) profile.claimedQuestIds.toSet() else emptySet()

        return listOf(
            DailyForgeQuest(
                id = QUEST_CARDS_ID,
                kind = DailyQuestKind.CARDS,
                title = "Study $QUEST_CARDS_TARGET kanji",
                sealKanji = "習",
                current = reviewed.coerceAtMost(QUEST_CARDS_TARGET),
                target = QUEST_CARDS_TARGET,
                rewardXp = QUEST_CARDS_REWARD,
                completed = reviewed >= QUEST_CARDS_TARGET || QUEST_CARDS_ID in claimed,
            ),
            DailyForgeQuest(
                id = QUEST_COMBO_ID,
                kind = DailyQuestKind.COMBO,
                title = "Hit a $QUEST_COMBO_TARGET× recall combo",
                sealKanji = "連",
                current = combo.coerceAtMost(QUEST_COMBO_TARGET),
                target = QUEST_COMBO_TARGET,
                rewardXp = QUEST_COMBO_REWARD,
                completed = combo >= QUEST_COMBO_TARGET || QUEST_COMBO_ID in claimed,
            ),
            DailyForgeQuest(
                id = QUEST_CRAFT_ID,
                kind = DailyQuestKind.CRAFT,
                title = "Clear $QUEST_CRAFT_TARGET in Blitz, Forge, Duel, or Writing",
                sealKanji = "鍛",
                current = craft.coerceAtMost(QUEST_CRAFT_TARGET),
                target = QUEST_CRAFT_TARGET,
                rewardXp = QUEST_CRAFT_REWARD,
                completed = craft >= QUEST_CRAFT_TARGET || QUEST_CRAFT_ID in claimed,
            ),
        )
    }

    fun milestoneBadgesFor(
        profile: ForgeProfileState,
        totalStudiedKanji: Int,
        matureKanjiCount: Int,
        bestStreakDays: Int,
    ): List<ForgeMilestoneBadge> {
        val persisted = profile.unlockedBadgeIds.toSet()
        return BADGE_DEFS.map { def ->
            val earnedNow = when (def.id) {
                "first_forge" -> totalStudiedKanji >= 1
                "combo_10" -> profile.bestComboEver >= 10
                "combo_25" -> profile.bestComboEver >= 25
                "streak_7" -> bestStreakDays >= 7
                "streak_30" -> bestStreakDays >= 30
                "kanji_50" -> totalStudiedKanji >= 50
                "mature_25" -> matureKanjiCount >= 25
                "blitz_150" -> profile.blitzBestScore >= 150
                "radical_20" -> profile.radicalForgeSolved >= 20
                "twin_15" -> profile.twinDuelWins >= 15
                else -> false
            }
            ForgeMilestoneBadge(
                id = def.id,
                sealKanji = def.sealKanji,
                title = def.title,
                requirement = def.requirement,
                unlocked = earnedNow || def.id in persisted,
            )
        }
    }

    /**
     * Automatically consumes 1 Streak Shield if yesterday was missed while the day before
     * yesterday had study activity (or was already protected), preserving the learner's streak.
     */
    fun evaluateStreakShield(
        profile: ForgeProfileState,
        reviews: List<ReviewRecord>,
        sessions: List<SessionRecord>,
        today: LocalDate,
        zone: ZoneId,
        minStudyMillisPerDay: Long = 0L,
    ): Pair<ForgeProfileState, Boolean> {
        if (profile.streakShields <= 0) return profile to false
        val yesterday = today.minusDays(1)
        val dayBefore = today.minusDays(2)
        val protected = protectedDatesSet(profile)
        if (yesterday in protected) return profile to false

        val durationByDate = mutableMapOf<LocalDate, Long>()
        val activeDates = mutableSetOf<LocalDate>()
        sessions.forEach { session ->
            val date = Instant.ofEpochMilli(session.finishedAt).atZone(zone).toLocalDate()
            if (!date.isAfter(today)) {
                val dur = (session.finishedAt - session.startedAt).coerceAtLeast(0L)
                durationByDate[date] = (durationByDate[date] ?: 0L) + dur
                if (minStudyMillisPerDay <= 0L && (session.total > 0 || dur > 0L)) {
                    activeDates.add(date)
                }
            }
        }
        if (minStudyMillisPerDay > 0L) {
            durationByDate.forEach { (date, ms) ->
                if (ms >= minStudyMillisPerDay) activeDates.add(date)
            }
        } else {
            reviews.forEach { review ->
                val date = Instant.ofEpochMilli(review.lastReviewedAt).atZone(zone).toLocalDate()
                if (!date.isAfter(today)) activeDates.add(date)
            }
        }

        val yesterdayActive = yesterday in activeDates
        val dayBeforeKept = dayBefore in activeDates || dayBefore in protected
        if (!yesterdayActive && dayBeforeKept) {
            val updatedProtected = (profile.protectedDates + yesterday.toString())
                .distinct()
                .sorted()
                .takeLast(60)
            return profile.copy(
                streakShields = (profile.streakShields - 1).coerceAtLeast(0),
                protectedDates = updatedProtected,
            ) to true
        }
        return profile to false
    }

    fun recordActivity(
        currentProfile: ForgeProfileState,
        today: LocalDate,
        reviewedDelta: Int = 0,
        maxComboHit: Int = 0,
        craftDelta: Int = 0,
        bonusXpDelta: Int = 0,
        blitzScore: Int = 0,
        blitzCombo: Int = 0,
        radicalSolvedDelta: Int = 0,
        twinWinsDelta: Int = 0,
        totalReviews: Int = 0,
        matureCount: Int = 0,
        currentStreak: Int = 0,
        bestStreak: Int = currentStreak,
    ): ForgeUpdateResult {
        val todayKey = today.toString()
        val sameDay = currentProfile.questDate == todayKey

        val nextReviewed = (if (sameDay) currentProfile.questReviewedCount else 0) + reviewedDelta.coerceAtLeast(0)
        val nextMaxComboToday = maxOf(if (sameDay) currentProfile.questMaxComboToday else 0, maxComboHit.coerceAtLeast(0))
        val nextCraft = (if (sameDay) currentProfile.questForgeOrWriteCount else 0) + craftDelta.coerceAtLeast(0)
        val claimedSet = (if (sameDay) currentProfile.claimedQuestIds else emptyList()).toMutableSet()

        val baseUpdated = currentProfile.copy(
            bestComboEver = maxOf(currentProfile.bestComboEver, maxComboHit.coerceAtLeast(0), blitzCombo.coerceAtLeast(0)),
            blitzBestScore = maxOf(currentProfile.blitzBestScore, blitzScore.coerceAtLeast(0)),
            blitzBestCombo = maxOf(currentProfile.blitzBestCombo, blitzCombo.coerceAtLeast(0)),
            radicalForgeSolved = currentProfile.radicalForgeSolved + radicalSolvedDelta.coerceAtLeast(0),
            twinDuelWins = currentProfile.twinDuelWins + twinWinsDelta.coerceAtLeast(0),
            questDate = todayKey,
            questReviewedCount = nextReviewed,
            questMaxComboToday = nextMaxComboToday,
            questForgeOrWriteCount = nextCraft,
        )

        val evaluatedQuests = dailyQuestsFor(baseUpdated.copy(claimedQuestIds = claimedSet.toList()), today)
        val newlyClaimed = mutableListOf<DailyForgeQuest>()
        var questBonusXp = 0
        evaluatedQuests.forEach { quest ->
            if (quest.completed && quest.id !in claimedSet) {
                claimedSet.add(quest.id)
                newlyClaimed.add(quest)
                questBonusXp += quest.rewardXp
            }
        }
        if (evaluatedQuests.all { it.completed } && QUEST_ALL_ID !in claimedSet) {
            claimedSet.add(QUEST_ALL_ID)
            questBonusXp += DAILY_CLEAR_BONUS_XP
        }

        // Earn 1 Streak Shield every 7-day streak milestone (capped at MAX_STREAK_SHIELDS)
        val milestoneStreak = (currentStreak / 7) * 7
        var shieldEarned = false
        var nextShields = baseUpdated.streakShields.coerceIn(0, MAX_STREAK_SHIELDS)
        var nextLastGrant = baseUpdated.lastShieldGrantStreak
        if (milestoneStreak >= 7 && milestoneStreak > nextLastGrant) {
            nextLastGrant = milestoneStreak
            if (nextShields < MAX_STREAK_SHIELDS) {
                nextShields += 1
                shieldEarned = true
            }
        }

        val previousBadgeIds = currentProfile.unlockedBadgeIds.toSet()
        val evaluatedBadges = milestoneBadgesFor(
            profile = baseUpdated,
            totalStudiedKanji = totalReviews,
            matureKanjiCount = matureCount,
            bestStreakDays = maxOf(currentStreak, bestStreak),
        )
        val newlyUnlockedBadges = evaluatedBadges.filter { it.unlocked && it.id !in previousBadgeIds }
        val nextBadgeIds = (previousBadgeIds + evaluatedBadges.filter { it.unlocked }.map { it.id }).toList()

        val totalBonusAdded = bonusXpDelta.coerceAtLeast(0) + questBonusXp
        val finalProfile = baseUpdated.copy(
            bonusXp = currentProfile.bonusXp + totalBonusAdded,
            streakShields = nextShields,
            lastShieldGrantStreak = nextLastGrant,
            claimedQuestIds = claimedSet.toList(),
            unlockedBadgeIds = nextBadgeIds,
        )

        return ForgeUpdateResult(
            updatedProfile = finalProfile,
            newlyClaimedQuests = newlyClaimed,
            newlyUnlockedBadges = newlyUnlockedBadges,
            shieldEarned = shieldEarned,
            totalBonusXpAwarded = totalBonusAdded,
        )
    }
}

object TanukiVoiceEngine {
    fun homeGreeting(
        hourOfDay: Int,
        dueKanji: Int,
        remainingNew: Int,
        streakDays: Int,
        questsRemaining: Int,
        shieldedYesterday: Boolean,
        petTapCount: Int = 0,
    ): Pair<TanukiMood, String> {
        if (petTapCount > 0) {
            val petLines = listOf(
                TanukiMood.CHEERING to "Ehehe! Ready to forge some kanji?",
                TanukiMood.PROUD to "Your strokes are getting sharper every day!",
                TanukiMood.FIRE to "Let's light up that combo flame!",
                TanukiMood.CHEERING to "Tap-tap! Even a 60s Blitz counts today.",
            )
            return petLines[(petTapCount - 1) % petLines.size]
        }
        if (shieldedYesterday) {
            return TanukiMood.ENCOURAGING to "My Streak Shield saved yesterday! Your $streakDays-day streak lives on — let's keep it bright."
        }
        val salutation = when (hourOfDay) {
            in 5..11 -> "Ohayo!"
            in 12..17 -> "Konnichiwa!"
            in 18..22 -> "Konbanwa!"
            else -> "Late-night dojo!"
        }
        return when {
            dueKanji == 0 && remainingNew == 0 -> TanukiMood.PROUD to
                "$salutation You’re caught up on kanji for now. Take a break or try a round of Kanji Blitz."
            streakDays >= 7 && dueKanji > 0 -> TanukiMood.FIRE to
                "$salutation $streakDays-day streak roaring! Clear $dueKanji due kanji to stay unstoppable."
            dueKanji > 0 -> TanukiMood.CHEERING to
                "$salutation $dueKanji kanji are ready to lock in. $questsRemaining daily quest${if (questsRemaining == 1) "" else "s"} left!"
            else -> TanukiMood.CALM to
                "$salutation Fresh slate today — $remainingNew new kanji waiting. Start small, stay steady."
        }
    }

    fun sessionLine(
        isNewCard: Boolean,
        revealed: Boolean,
        combo: Int,
        justMissed: Boolean = false,
        promotion: KanjiStagePromotion? = null,
    ): Pair<TanukiMood, String> = when {
        promotion != null -> TanukiMood.PROUD to
            "STAMPED! ${promotion.character} leveled up to ${promotion.toStage.label}!"
        justMissed -> TanukiMood.ENCOURAGING to
            "Good catch! Read the memory hook below — you'll nail it next time."
        combo >= 10 -> TanukiMood.FIRE to
            "$combo× IN A ROW! Unstoppable focus — keep riding the wave!"
        combo >= 5 -> TanukiMood.FIRE to
            "$combo× combo! Your brain is earning 1.5×+ XP right now!"
        combo >= 3 -> TanukiMood.CHEERING to
            "$combo× streak! You're locking these deep into memory."
        isNewCard -> TanukiMood.CALM to
            "New kanji! Picture the memory story below, then tap NEXT to forge it."
        !revealed -> TanukiMood.CALM to
            "Hold the meaning and reading in mind, then swipe right if you nailed it!"
        else -> TanukiMood.CALM to
            "Be honest with your recall — FSRS schedules each kanji at the exact right moment."
    }

    fun victoryLine(
        accuracyPct: Int,
        maxCombo: Int,
        promotedCount: Int,
    ): Pair<TanukiMood, String> = when {
        accuracyPct == 100 -> TanukiMood.PROUD to
            "Perfection! Not a single slip — hanko seal earned!"
        promotedCount > 0 -> TanukiMood.PROUD to
            "Brilliant session! You leveled up $promotedCount kanji today!"
        maxCombo >= 10 -> TanukiMood.FIRE to
            "What a run! A $maxCombo× combo proves those kanji are sticking!"
        accuracyPct >= 80 -> TanukiMood.CHEERING to
            "Crisp recall! Your memory paths just grew stronger."
        else -> TanukiMood.ENCOURAGING to
            "Every miss feeds memory. Drill the missed set once and watch them click!"
    }
}
