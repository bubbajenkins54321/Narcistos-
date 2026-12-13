package com.example.data.colosseum

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AmberFallacy
import com.example.ui.theme.CobaltJudo
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.ObsidianBorder

enum class MainNavigationTab(val label: String) {
    MENTOR_CHAT("Cynical Sage"),
    COLOSSEUM("The Crucible")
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
    val requiresCrucibleUnlock: Boolean = true,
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
            requiresCrucibleUnlock = true,
            activeFighters = 18
        ),
        ColosseumRoom(
            id = "stoic_citadel",
            title = "The Stoic Citadel",
            subtitle = "Apatheia, Discipline & Amor Fati",
            topic = "Is emotional detachment a shield of supreme strength or a cowardly flight from suffering?",
            defaultOpponentName = "Tiberius Vance",
            defaultOpponentRank = "Level 9 • Stoic Vanguard",
            requiresCrucibleUnlock = true,
            activeFighters = 24
        ),
        ColosseumRoom(
            id = "nihilist_abyss",
            title = "The Nihilist Abyss",
            subtitle = "Moral Deconstruction & Overman",
            topic = "Does the death of universal moral dogma liberate the Overman or doom civilization to hedonism?",
            defaultOpponentName = "Zarathustra's Echo",
            defaultOpponentRank = "Level 11 • Nietzschean Hammer",
            requiresCrucibleUnlock = true,
            activeFighters = 15
        ),
        ColosseumRoom(
            id = "word_judo_dojo",
            title = "Word Judo Dojo",
            subtitle = "High-Speed Rhetorical Inversion",
            topic = "Steelman your opponent's claim before flipping their underlying premise on its head.",
            defaultOpponentName = "Lyra the Blade",
            defaultOpponentRank = "Level 8 • Word Judoka",
            requiresCrucibleUnlock = true,
            activeFighters = 31
        ),
        ColosseumRoom(
            id = "mental_gymnastics",
            title = "Mental Gymnastics Chamber",
            subtitle = "Paradoxes, Trolleys & Moral Dilemmas",
            topic = "Can utilitarian calculus ever justify the conscious sacrifice of an innocent truth?",
            defaultOpponentName = "Felix of Megara",
            defaultOpponentRank = "Level 13 • Master of Paradox",
            requiresCrucibleUnlock = true,
            activeFighters = 19
        ),
        ColosseumRoom(
            id = "high_council_vip",
            title = "The High Council Sanctum",
            subtitle = "Grand Metaphysical Synthesis",
            topic = "Championship 1-on-1: Reconcile radical determinism with moral responsibility.",
            defaultOpponentName = "Grand Inquisitor Solomon",
            defaultOpponentRank = "Level 18 • Champion of the Citadel",
            requiresCrucibleUnlock = true,
            activeFighters = 8
        )
    )

    fun byId(id: String): ColosseumRoom =
        all.firstOrNull { it.id == id } ?: all.first()
}

data class BattlePersona(
    val id: String,
    val name: String,
    val archetype: String,
    val rankLabel: String,
    val styleSummary: String,
    val signatureAxiom: String,
    val openingLine: String,
    val chamberTitle: String,
    val chamberSubtitle: String
)

object BattlePersonas {
    val all: List<BattlePersona> = listOf(
        BattlePersona(
            id = "diogenes",
            name = "Diogenes of the Gutter",
            archetype = "Radical Cynic",
            rankLabel = "Level 12 • Axiom Breaker",
            styleSummary = "Strips away social prestige and exposes comfortable hypocrisy with blunt wit.",
            signatureAxiom = "Polite society is just cowardice wearing good manners.",
            openingLine = "Drop the gilded vocabulary and defend your crutch. My axiom stands: \"Polite society is just cowardice wearing good manners.\"",
            chamberTitle = "Cynic's Lantern",
            chamberSubtitle = "Anti-Dogma & Stripped Truth"
        ),
        BattlePersona(
            id = "seneca",
            name = "Seneca the Ironist",
            archetype = "Cold Stoic Tactician",
            rankLabel = "Level 14 • Sardonic Tribune",
            styleSummary = "Dissects emotional reactivity using crisp paradoxes and ruthless self-command.",
            signatureAxiom = "People suffer more from their cowardly interpretations than from actual reality.",
            openingLine = "Compose yourself before speaking. My axiom: \"People suffer more from their cowardly interpretations than from actual reality.\"",
            chamberTitle = "Stoic Porch",
            chamberSubtitle = "Discipline, Judgment & Amor Fati"
        ),
        BattlePersona(
            id = "zarathustra",
            name = "Zarathustra's Hammer",
            archetype = "Nietzschean Iconoclast",
            rankLabel = "Level 16 • Apex Inquisitor",
            styleSummary = "Tests whether your convictions are self-forged or borrowed herd morality.",
            signatureAxiom = "Altruism is often vanity disguised as self-sacrifice.",
            openingLine = "Strike with your own hammer or step aside. My axiom: \"Altruism is often vanity disguised as self-sacrifice.\"",
            chamberTitle = "Hammer & Peak",
            chamberSubtitle = "Value Creation & Herd Critique"
        ),
        BattlePersona(
            id = "hypatia",
            name = "Hypatia of Alexandria",
            archetype = "First-Principles Logician",
            rankLabel = "Level 15 • Centurion of Reason",
            styleSummary = "Hunts hidden circularities and collapses vague assertions into strict necessity.",
            signatureAxiom = "Any claim you refuse to formalize is just poetry pretending to be proof.",
            openingLine = "Show me axioms, not adjectives. My thesis: \"Any claim you refuse to formalize is just poetry pretending to be proof.\"",
            chamberTitle = "Alexandrian Vault",
            chamberSubtitle = "Formal Logic & Epistemic Rigor"
        ),
        BattlePersona(
            id = "socrates",
            name = "Socrates Unchained",
            archetype = "Relentless Elenchus",
            rankLabel = "Level 13 • Master of Paradox",
            styleSummary = "Turns your own definitions against your conclusion until contradiction surfaces.",
            signatureAxiom = "Confidence without cross-examination is indistinguishable from delusion.",
            openingLine = "Define your terms cleanly before swinging. My premise: \"Confidence without cross-examination is indistinguishable from delusion.\"",
            chamberTitle = "Athenian Agora",
            chamberSubtitle = "Cross-Examination & Contradiction"
        ),
        BattlePersona(
            id = "machiavelli",
            name = "Machiavelli's Shadow",
            archetype = "Realpolitik Realist",
            rankLabel = "Level 11 • Incentive Auditor",
            styleSummary = "Separates stated ideals from real-world incentives and power dynamics.",
            signatureAxiom = "Ideals survive only to the exact degree that power can enforce them.",
            openingLine = "Leave fairy tales in the nursery. My premise: \"Ideals survive only to the exact degree that power can enforce them.\"",
            chamberTitle = "Florentine Ledger",
            chamberSubtitle = "Power, Incentives & Realism"
        )
    )

    fun random(excludingId: String? = null): BattlePersona {
        val pool = if (excludingId != null && all.size > 1) {
            all.filterNot { it.id == excludingId }
        } else {
            all
        }
        return pool.random()
    }

    fun byId(id: String): BattlePersona = all.firstOrNull { it.id == id } ?: all.first()
}

enum class AxiomSource {
    USER_CHOSEN,
    OPPONENT_CHOSEN
}

enum class MarketItemCategory(val label: String) {
    TITLE("Titles"),
    RELIC("Battle Relics")
}

data class MarketItem(
    val id: String,
    val title: String,
    val description: String,
    val priceCredits: Int,
    val category: MarketItemCategory,
    val badgeText: String,
    val isConsumable: Boolean
)

object MarketCatalog {
    val all: List<MarketItem> = listOf(
        MarketItem(
            id = "title_iron_sophist",
            title = "Iron Sophist",
            description = "Equip the 'IRON SOPHIST' battle title across your profile and duel banners.",
            priceCredits = 35,
            category = MarketItemCategory.TITLE,
            badgeText = "IRON SOPHIST",
            isConsumable = false
        ),
        MarketItem(
            id = "title_shadow_stoic",
            title = "Shadow Stoic",
            description = "Equip the 'SHADOW STOIC' title signaling cold precision under pressure.",
            priceCredits = 75,
            category = MarketItemCategory.TITLE,
            badgeText = "SHADOW STOIC",
            isConsumable = false
        ),
        MarketItem(
            id = "title_overman_seal",
            title = "Overman Seal",
            description = "Equip the prestigious 'OVERMAN SEAL' distinction earned through relentless bouts.",
            priceCredits = 140,
            category = MarketItemCategory.TITLE,
            badgeText = "OVERMAN SEAL",
            isConsumable = false
        ),
        MarketItem(
            id = "title_cynic_sovereign",
            title = "Cynic Sovereign",
            description = "Equip the defiant 'CYNIC SOVEREIGN' banner—unbowed by dogma or herd applause.",
            priceCredits = 220,
            category = MarketItemCategory.TITLE,
            badgeText = "CYNIC SOVEREIGN",
            isConsumable = false
        ),
        MarketItem(
            id = "title_stoic_tribune",
            title = "Stoic Tribune",
            description = "Equip the imperial 'STOIC TRIBUNE' crest forged in relentless discipline.",
            priceCredits = 300,
            category = MarketItemCategory.TITLE,
            badgeText = "STOIC TRIBUNE",
            isConsumable = false
        ),
        MarketItem(
            id = "title_apex_dialectician",
            title = "Apex Dialectician",
            description = "Equip the grandmaster 'APEX DIALECTICIAN' title reserved for Citadel veterans.",
            priceCredits = 450,
            category = MarketItemCategory.TITLE,
            badgeText = "APEX DIALECTICIAN",
            isConsumable = false
        ),
        MarketItem(
            id = "relic_double_credits",
            title = "Double-Edge Ledger",
            description = "Consumable relic: automatically doubles Credits won on your next Battle victory.",
            priceCredits = 45,
            category = MarketItemCategory.RELIC,
            badgeText = "2x CREDITS",
            isConsumable = true
        ),
        MarketItem(
            id = "relic_composure_tonic",
            title = "Composure Tonic",
            description = "Consumable relic: reduces Sage's Rules elevation by 2 levels during intense sparring.",
            priceCredits = 30,
            category = MarketItemCategory.RELIC,
            badgeText = "-2 ELEVATION",
            isConsumable = true
        ),
        MarketItem(
            id = "relic_dialectical_shield",
            title = "Dialectical Shield",
            description = "Tactical relic: arm before sparring to negate your next Sage Rules escalation penalty.",
            priceCredits = 40,
            category = MarketItemCategory.RELIC,
            badgeText = "BLOCK ESCALATION",
            isConsumable = true
        ),
        MarketItem(
            id = "relic_overman_elixir",
            title = "Overman Elixir",
            description = "Tactical relic: grants +50% XP boost across your next 3 Crucible duels.",
            priceCredits = 55,
            category = MarketItemCategory.RELIC,
            badgeText = "+50% XP (3x)",
            isConsumable = true
        ),
        MarketItem(
            id = "relic_socratic_insight",
            title = "Socratic Lens",
            description = "Tactical relic: arm before a duel turn to gain +2 dialectical strike score.",
            priceCredits = 35,
            category = MarketItemCategory.RELIC,
            badgeText = "+2 DUEL SCORE",
            isConsumable = true
        )
    )

    fun byId(id: String): MarketItem? = all.firstOrNull { it.id == id }
}

enum class OrderEmblem(val label: String) {
    STOIC_PILLAR("Stoic Pillar"),
    CYNIC_LANTERN("Cynic Lantern"),
    NIETZSCHEAN_HAMMER("Iron Hammer"),
    JUDO_BLADE("Judo Blade");

    companion object {
        fun fromName(name: String?): OrderEmblem =
            entries.firstOrNull { it.name == name } ?: STOIC_PILLAR
    }
}

data class PhilosophicalOrder(
    val id: String,
    val name: String,
    val motto: String,
    val emblem: OrderEmblem,
    val founderName: String,
    val isCustomFounded: Boolean = false,
    val memberCount: Int = 1,
    val treasuryWins: Int = 0
)

object DefaultPhilosophicalOrders {
    const val FOUND_ORDER_COST_CREDITS = 100
    const val JOIN_ORDER_COST_CREDITS = 20

    val all: List<PhilosophicalOrder> = listOf(
        PhilosophicalOrder(
            id = "order_stoic_porch",
            name = "The Stoic Porch",
            motto = "Amor Fati. Command your impulse before commanding anything else.",
            emblem = OrderEmblem.STOIC_PILLAR,
            founderName = "Seneca_The_Younger",
            isCustomFounded = false,
            memberCount = 42,
            treasuryWins = 318
        ),
        PhilosophicalOrder(
            id = "order_cynic_lantern",
            name = "Lantern of Diogenes",
            motto = "Carry a lamp at noon; burn every hollow platitude on sight.",
            emblem = OrderEmblem.CYNIC_LANTERN,
            founderName = "Diogenes_Lantern",
            isCustomFounded = false,
            memberCount = 29,
            treasuryWins = 214
        ),
        PhilosophicalOrder(
            id = "order_iron_hammer",
            name = "Anvil of Zarathustra",
            motto = "Smash borrowed idols and philosophize with a hammer.",
            emblem = OrderEmblem.NIETZSCHEAN_HAMMER,
            founderName = "Hypatia_Prime",
            isCustomFounded = false,
            memberCount = 35,
            treasuryWins = 276
        )
    )
}

data class AxiomChallenge(
    val id: String,
    val axiom: String,
    val authorUsername: String,
    val authorHasCrucible: Boolean,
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
            authorHasCrucible = true,
            authorLevel = 15,
            challengesCount = 28
        ),
        AxiomChallenge(
            id = "axiom_2",
            axiom = "Free will is a necessary cognitive illusion: every decision is chained to biology and prior causes.",
            authorUsername = "Hypatia_Prime",
            authorHasCrucible = true,
            authorLevel = 18,
            challengesCount = 42
        ),
        AxiomChallenge(
            id = "axiom_3",
            axiom = "Pain is biologically inevitable, but emotional suffering is strictly a failure of judgment.",
            authorUsername = "Seneca_The_Younger",
            authorHasCrucible = true,
            authorLevel = 12,
            challengesCount = 19
        ),
        AxiomChallenge(
            id = "axiom_4",
            axiom = "Empathy without logical boundary is not compassion; it is reckless emotional contagion.",
            authorUsername = "Diogenes_Lantern",
            authorHasCrucible = true,
            authorLevel = 16,
            challengesCount = 35
        )
    )
}

data class ColosseumProfile(
    val username: String = "Challenger_Alpha",
    val hasCrucibleAccess: Boolean = false,
    val level: Int = 1,
    val xp: Int = 40,
    val wins: Int = 0,
    val losses: Int = 0,
    val credits: Int = 50,
    val ownedMarketItemIds: Set<String> = emptySet(),
    val equippedTitle: String? = null,
    val doubleCreditsTokens: Int = 0,
    val composureTonics: Int = 0,
    val dialecticalShields: Int = 0,
    val xpBoostTurns: Int = 0,
    val insightTokens: Int = 0,
    val isSubscribed: Boolean = false,
    val currentOrder: PhilosophicalOrder? = null,
    val customAxioms: List<AxiomChallenge> = emptyList(),
    val dailyFreeTurnsUsed: Int = 0,
    val dailyFreeTurnsLimit: Int = DAILY_FREE_SPARRING_TURNS
) {
    val rankTitle: String
        get() = ColosseumRanks.rankTitleForLevel(level)

    val badgeEvolutionTier: BadgeEvolutionTier
        get() = BadgeEvolutionTier.forLevel(level)

    val nextLevelXp: Int
        get() = ColosseumRanks.xpRequiredForLevel(level)

    val progressPercent: Float
        get() = if (isInvictus) 1f else (xp.toFloat() / nextLevelXp.toFloat()).coerceIn(0f, 1f)

    val isInvictus: Boolean
        get() = level >= ColosseumRanks.MAX_LEVEL

    val badgeOfHonorText: String
        get() = equippedTitle ?: if (hasCrucibleAccess) "CRUCIBLE SEEKER" else "FREE CHALLENGER"

    val badgeBorderColor: Color
        get() = if (hasCrucibleAccess || level >= 5) badgeEvolutionTier.primaryColor else ObsidianBorder

    val passCreditBonusMultiplier: Float
        get() = if (isSubscribed) 1.25f else 1.0f

    val effectiveFoundOrderCost: Int
        get() = if (isSubscribed) {
            DefaultPhilosophicalOrders.FOUND_ORDER_COST_CREDITS / 2
        } else {
            DefaultPhilosophicalOrders.FOUND_ORDER_COST_CREDITS
        }

    val remainingFreeTurnsToday: Int
        get() = if (isSubscribed) Int.MAX_VALUE else (dailyFreeTurnsLimit - dailyFreeTurnsUsed).coerceAtLeast(0)

    val hasRemainingFreeTurns: Boolean
        get() = isSubscribed || dailyFreeTurnsUsed < dailyFreeTurnsLimit

    val canAffordCreditTurn: Boolean
        get() = credits >= CREDIT_COST_PER_EXTRA_TURN

    companion object {
        const val DAILY_FREE_SPARRING_TURNS = 8
        const val CREDIT_COST_PER_EXTRA_TURN = 10
    }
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
    val isRandomBattle: Boolean = false,
    val axiomSource: AxiomSource = AxiomSource.OPPONENT_CHOSEN,
    val persona: BattlePersona? = null,
    val turns: List<DuelTurn> = emptyList(),
    val currentRound: Int = 1,
    val maxRounds: Int = 3,
    val userScore: Int = 0,
    val opponentScore: Int = 0,
    val isFinished: Boolean = false,
    val userWon: Boolean = false,
    val creditsEarned: Int = 0,
    val xpEarned: Int = 0,
    val isEvaluatingTurn: Boolean = false,
    val errorMessage: String? = null
)
