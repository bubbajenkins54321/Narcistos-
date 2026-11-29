package com.example.data.colosseum

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberFallacy
import com.example.ui.theme.CobaltJudo
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.TextSecondary

enum class MainNavigationTab(val label: String) {
    MENTOR_CHAT("Mentor Sparring"),
    COLOSSEUM("The Colosseum")
}

enum class SubscriptionTier(
    val title: String,
    val shortLabel: String,
    val isPaid: Boolean,
    val badgeLabel: String,
    val perkDescription: String
) {
    FAILED_AUXILIARY(
        title = "Failed Auxiliary",
        shortLabel = "Auxiliary",
        isPaid = false,
        badgeLabel = "AUXILIARY",
        perkDescription = "Free tier. Standard sparring rooms only. Cannot submit custom axioms to the Colosseum board."
    ),
    MENTAL_GLADIATORS(
        title = "Mental Gladiators",
        shortLabel = "Gladiator",
        isPaid = true,
        badgeLabel = "★ MENTAL GLADIATOR",
        perkDescription = "Paid tier. Badge of Honor on username, VIP High Council room access, ability to submit axioms for anyone to challenge, and 2x XP boost toward Invictus."
    );

    companion object {
        fun fromName(name: String?): SubscriptionTier =
            entries.firstOrNull { it.name == name } ?: FAILED_AUXILIARY
    }
}

enum class BadgeEvolutionTier(
    val tierName: String,
    val minLevel: Int,
    val maxLevel: Int,
    val primaryColor: Color,
    val glowColor: Color,
    val borderWidthDp: Float
) {
    AUXILIARY_BRONZE(
        tierName = "Initiate Crest",
        minLevel = 1,
        maxLevel = 4,
        primaryColor = Color(0xFFCD7F32),
        glowColor = Color(0xFF4A2E14),
        borderWidthDp = 1.5f
    ),
    VANGUARD_IRON(
        tierName = "Vanguard Crest",
        minLevel = 5,
        maxLevel = 9,
        primaryColor = CobaltJudo,
        glowColor = Color(0xFF152942),
        borderWidthDp = 2.0f
    ),
    CENTURION_GOLD(
        tierName = "Centurion Crest",
        minLevel = 10,
        maxLevel = 14,
        primaryColor = AmberFallacy,
        glowColor = Color(0xFF3A2D12),
        borderWidthDp = 2.0f
    ),
    LEGATE_CRIMSON(
        tierName = "Legate Crest",
        minLevel = 15,
        maxLevel = 19,
        primaryColor = CrimsonAccent,
        glowColor = Color(0xFF47161E),
        borderWidthDp = 2.5f
    ),
    INVICTUS_CROWN(
        tierName = "Invictus Crown",
        minLevel = 20,
        maxLevel = 20,
        primaryColor = Color(0xFFFFD166),
        glowColor = CrimsonGlow.copy(alpha = 0.32f),
        borderWidthDp = 3.0f
    );

    companion object {
        fun forLevel(level: Int): BadgeEvolutionTier {
            val clamped = level.coerceIn(1, 20)
            return entries.firstOrNull { clamped in it.minLevel..it.maxLevel } ?: AUXILIARY_BRONZE
        }
    }
}

object ColosseumRanks {
    const val MIN_LEVEL = 1
    const val MAX_LEVEL = 20

    private val rankTitles = listOf(
        "Auxiliary Recruit",       // 1
        "Socratic Initiate",       // 2
        "Premise Challenger",      // 3
        "Logic Scout",             // 4
        "Dialectic Striker",       // 5
        "Fallacy Slayer",          // 6
        "Iron Cynic",              // 7
        "Word Judoka",             // 8
        "Stoic Vanguard",          // 9
        "Arena Veteran",           // 10
        "Nietzschean Hammer",      // 11
        "Axiom Breaker",           // 12
        "Master of Paradox",       // 13
        "Sardonic Tribune",        // 14
        "Centurion of Reason",     // 15
        "Apex Inquisitor",         // 16
        "Legate of Truth",         // 17
        "Champion of the Citadel", // 18
        "Übermensch",              // 19
        "Invictus"                 // 20
    )

    fun rankTitleForLevel(level: Int): String {
        val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return rankTitles[clamped - 1]
    }

    fun xpRequiredForLevel(level: Int): Int {
        val clamped = level.coerceIn(MIN_LEVEL, MAX_LEVEL)
        return clamped * 150
    }
}

data class ColosseumRoom(
    val id: String,
    val title: String,
    val subtitle: String,
    val topic: String,
    val defaultOpponentName: String,
    val defaultOpponentRank: String,
    val requiresPaidTier: Boolean = false,
    val activeFighters: Int = 12
)

object ColosseumRooms {
    val all: List<ColosseumRoom> = listOf(
        ColosseumRoom(
            id = "pit_first_principles",
            title = "The Pit of First Principles",
            subtitle = "Epistemology, Axioms & Truth",
            topic = "Are all human beliefs ultimately circular, or does foundational objective truth exist?",
            defaultOpponentName = "Cassius the Skeptic",
            defaultOpponentRank = "Level 6 • Fallacy Slayer",
            requiresPaidTier = false,
            activeFighters = 18
        ),
        ColosseumRoom(
            id = "stoic_citadel",
            title = "The Stoic Citadel",
            subtitle = "Apatheia, Discipline & Amor Fati",
            topic = "Is emotional detachment a shield of supreme strength or a cowardly flight from suffering?",
            defaultOpponentName = "Tiberius Vance",
            defaultOpponentRank = "Level 9 • Stoic Vanguard",
            requiresPaidTier = false,
            activeFighters = 24
        ),
        ColosseumRoom(
            id = "nihilist_abyss",
            title = "The Nihilist Abyss",
            subtitle = "Moral Deconstruction & Overman",
            topic = "Does the death of universal moral dogma liberate the Overman or doom civilization to hedonism?",
            defaultOpponentName = "Zarathustra's Echo",
            defaultOpponentRank = "Level 11 • Nietzschean Hammer",
            requiresPaidTier = false,
            activeFighters = 15
        ),
        ColosseumRoom(
            id = "word_judo_dojo",
            title = "Word Judo Dojo",
            subtitle = "High-Speed Rhetorical Inversion",
            topic = "Steelman your opponent's claim before flipping their underlying premise on its head.",
            defaultOpponentName = "Lyra the Blade",
            defaultOpponentRank = "Level 8 • Word Judoka",
            requiresPaidTier = false,
            activeFighters = 31
        ),
        ColosseumRoom(
            id = "mental_gymnastics",
            title = "Mental Gymnastics Chamber",
            subtitle = "Paradoxes, Trolleys & Moral Dilemmas",
            topic = "Can utilitarian calculus ever justify the conscious sacrifice of an innocent truth?",
            defaultOpponentName = "Felix of Megara",
            defaultOpponentRank = "Level 13 • Master of Paradox",
            requiresPaidTier = false,
            activeFighters = 19
        ),
        ColosseumRoom(
            id = "high_council_vip",
            title = "The High Council (VIP Sanctum)",
            subtitle = "Grand Metaphysical Synthesis",
            topic = "Exclusive 1-on-1 championship: Reconcile radical determinism with moral responsibility.",
            defaultOpponentName = "Grand Inquisitor Solomon",
            defaultOpponentRank = "Level 18 • Champion of the Citadel",
            requiresPaidTier = true,
            activeFighters = 8
        )
    )

    fun byId(id: String): ColosseumRoom =
        all.firstOrNull { it.id == id } ?: all.first()
}

data class AxiomChallenge(
    val id: String,
    val axiom: String,
    val authorUsername: String,
    val authorTier: SubscriptionTier,
    val authorLevel: Int,
    val challengesCount: Int = 0,
    val timestampMs: Long = System.currentTimeMillis()
)

object DefaultAxiomChallenges {
    val initial: List<AxiomChallenge> = listOf(
        AxiomChallenge(
            id = "axiom_1",
            axiom = "Objective morality is a comforting fairy tale invented by the weak to restrain the strong.",
            authorUsername = "Marcus_Aurelius",
            authorTier = SubscriptionTier.MENTAL_GLADIATORS,
            authorLevel = 15,
            challengesCount = 28
        ),
        AxiomChallenge(
            id = "axiom_2",
            axiom = "Free will is a necessary cognitive illusion: every decision is chained to biology and prior causes.",
            authorUsername = "Hypatia_Prime",
            authorTier = SubscriptionTier.MENTAL_GLADIATORS,
            authorLevel = 18,
            challengesCount = 42
        ),
        AxiomChallenge(
            id = "axiom_3",
            axiom = "Pain is biologically inevitable, but emotional suffering is strictly a failure of judgment.",
            authorUsername = "Seneca_The_Younger",
            authorTier = SubscriptionTier.MENTAL_GLADIATORS,
            authorLevel = 12,
            challengesCount = 19
        ),
        AxiomChallenge(
            id = "axiom_4",
            axiom = "Empathy without logical boundary is not compassion; it is reckless emotional contagion.",
            authorUsername = "Diogenes_Lantern",
            authorTier = SubscriptionTier.MENTAL_GLADIATORS,
            authorLevel = 16,
            challengesCount = 35
        )
    )
}

data class ColosseumProfile(
    val username: String = "Gladiator_Alpha",
    val tier: SubscriptionTier = SubscriptionTier.FAILED_AUXILIARY,
    val level: Int = 1,
    val xp: Int = 40,
    val wins: Int = 0,
    val losses: Int = 0,
    val customAxioms: List<AxiomChallenge> = emptyList()
) {
    val rankTitle: String
        get() = ColosseumRanks.rankTitleForLevel(level)

    val badgeEvolutionTier: BadgeEvolutionTier
        get() = BadgeEvolutionTier.forLevel(level)

    val nextLevelXp: Int
        get() = ColosseumRanks.xpRequiredForLevel(level)

    val progressPercent: Float
        get() = if (isInvictus) 1f else (xp.toFloat() / nextLevelXp.toFloat()).coerceIn(0f, 1f)

    val overallRankProgress: Float
        get() = if (isInvictus) {
            1f
        } else {
            (((level - 1) + progressPercent) / (ColosseumRanks.MAX_LEVEL - 1).toFloat()).coerceIn(0f, 1f)
        }

    val isInvictus: Boolean
        get() = level >= ColosseumRanks.MAX_LEVEL

    val badgeOfHonorText: String
        get() = tier.badgeLabel

    val badgeBorderColor: Color
        get() = if (tier.isPaid || level >= 5) badgeEvolutionTier.primaryColor else ObsidianBorder

    val secondaryBadgeText: String
        get() = "Lv.$level • $rankTitle"
}

data class DuelTurn(
    val turnNumber: Int,
    val speakerName: String,
    val isUser: Boolean,
    val argumentText: String,
    val judoFeedback: String? = null,
    val scoreDelta: Int = 0
)

data class ColosseumDuelState(
    val room: ColosseumRoom,
    val challengeAxiom: String,
    val opponentName: String,
    val opponentRank: String,
    val turns: List<DuelTurn> = emptyList(),
    val currentRound: Int = 1,
    val maxRounds: Int = 3,
    val userScore: Int = 0,
    val opponentScore: Int = 0,
    val isFinished: Boolean = false,
    val userWon: Boolean = false,
    val isEvaluatingTurn: Boolean = false
)
