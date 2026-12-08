package com.example.data.ai

import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole

enum class ArenaStandingTier(
    val title: String,
    val shortLabel: String,
    val guidance: String
) {
    HONOR(
        title = "Honor Standing",
        shortLabel = "Honor",
        guidance = "Good-faith inquiry and sound premises."
    ),
    WATCH(
        title = "Premise Watch",
        shortLabel = "Watch",
        guidance = "Sloppy logic or circular repetition flagged under Sage's Rules."
    ),
    FRICTION(
        title = "Defensive Friction",
        shortLabel = "Friction",
        guidance = "Emotional defensiveness detected; Stoic scrutiny active."
    ),
    BRINK(
        title = "Brink of Exile",
        shortLabel = "Brink",
        guidance = "Sustained bad faith. Level 10 Sage Exile is imminent."
    ),
    EXILE(
        title = "Sage Exile",
        shortLabel = "Exile",
        guidance = "Sage's Rules breached. 20-minute cooldown enforced."
    );

    companion object {
        fun fromLevel(level: Int): ArenaStandingTier = when {
            level <= 2 -> HONOR
            level <= 4 -> WATCH
            level <= 7 -> FRICTION
            level <= 9 -> BRINK
            else -> EXILE
        }
    }
}

data class ArenaBehavioralHealth(
    val arenaLevel: Int = 1,
    val turnsAtLevel: Int = 0,
    val standingTier: ArenaStandingTier = ArenaStandingTier.HONOR,
    val logicalClarityPercent: Int = 100,
    val composurePercent: Int = 100,
    val healthStatusLabel: String = "Stoic Composure",
    val userTurns: Int = 0,
    val fallaciesCaught: Int = 0,
    val circularLoops: Int = 0,
    val genuinePivots: Int = 0,
    val recentFallacies: List<String> = emptyList(),
    val stickyHoldActive: Boolean = false,
    val lastMoveLabel: String? = null
)

fun computeArenaBehavioralHealth(
    messages: List<MessageEntity>,
    arenaLevel: Int,
    turnsAtLevel: Int
): ArenaBehavioralHealth {
    val clampedLevel = arenaLevel.coerceIn(1, 10)
    val clampedTurns = turnsAtLevel.coerceAtLeast(0)
    val tier = ArenaStandingTier.fromLevel(clampedLevel)

    val userTurns = messages.count { it.parsedRole == MessageRole.USER }
    val aiMessages = messages.filter { it.parsedRole == MessageRole.NARCISTOS }

    val allFallacies = aiMessages.flatMap { it.parsedFallacies }
    val fallaciesCaught = allFallacies.size
    val recentFallacies = allFallacies.asReversed().distinct().take(3)
    val circularLoops = aiMessages.count { it.isRepetition }
    val genuinePivots = aiMessages.count { it.isDefiniteRedirect }
    val lastMoveLabel = aiMessages.lastOrNull {
        val tech = it.judoTechnique
        !tech.isNullOrBlank() &&
            tech != "Sage Opening" &&
            tech != "Arena Opening" &&
            tech != "Stoic Reset"
    }?.judoTechnique

    val logicalClarityPercent = if (clampedLevel >= 10) {
        0
    } else if (userTurns == 0 && fallaciesCaught == 0 && circularLoops == 0) {
        ((100 - (clampedLevel - 1) * 7)).coerceIn(5, 100)
    } else {
        val fallacyPenalty = fallaciesCaught * 7
        val loopPenalty = circularLoops * 10
        val escalationPenalty = (clampedLevel - 1) * 7
        val pivotRecovery = genuinePivots * 8
        (100 - fallacyPenalty - loopPenalty - escalationPenalty + pivotRecovery).coerceIn(5, 100)
    }

    val composurePercent = if (clampedLevel >= 10) {
        0
    } else {
        val base = ((10 - clampedLevel) * 100) / 9
        val recoveryBonus = (clampedTurns.coerceAtMost(2)) * 3
        val loopDrag = (circularLoops * 3).coerceAtMost(15)
        (base + recoveryBonus - loopDrag).coerceIn(5, 100)
    }

    val avgHealth = (logicalClarityPercent + composurePercent) / 2
    val healthStatusLabel = when {
        clampedLevel >= 10 -> "Exiled"
        avgHealth >= 82 -> "Stoic Composure"
        avgHealth >= 62 -> "Sharp Scrutiny"
        avgHealth >= 38 -> "Volatile Logic"
        else -> "Critical Breach"
    }

    return ArenaBehavioralHealth(
        arenaLevel = clampedLevel,
        turnsAtLevel = clampedTurns,
        standingTier = tier,
        logicalClarityPercent = logicalClarityPercent,
        composurePercent = composurePercent,
        healthStatusLabel = healthStatusLabel,
        userTurns = userTurns,
        fallaciesCaught = fallaciesCaught,
        circularLoops = circularLoops,
        genuinePivots = genuinePivots,
        recentFallacies = recentFallacies,
        stickyHoldActive = clampedLevel in 2..9,
        lastMoveLabel = lastMoveLabel
    )
}

data class ArenaTransitionOutcome(
    val newLevel: Int,
    val newTurnsAtLevel: Int,
    val heldSticky: Boolean,
    val triggerLockout: Boolean
)

fun evaluateArenaTransition(
    currentLevel: Int,
    turnsAtLevel: Int,
    arenaDelta: Int,
    definiteRedirect: Boolean
): ArenaTransitionOutcome {
    val clampedCurrent = currentLevel.coerceIn(1, 10)
    val clampedTurns = turnsAtLevel.coerceAtLeast(0)
    val proposedLevel = (clampedCurrent + arenaDelta).coerceIn(1, 10)

    val shouldHoldSticky = clampedCurrent in 2..9 &&
        proposedLevel < clampedCurrent &&
        !definiteRedirect &&
        clampedTurns < 1

    val finalLevel = if (shouldHoldSticky) clampedCurrent else proposedLevel
    val finalTurns = if (finalLevel == clampedCurrent) {
        clampedTurns + 1
    } else {
        0
    }

    return ArenaTransitionOutcome(
        newLevel = finalLevel,
        newTurnsAtLevel = finalTurns,
        heldSticky = shouldHoldSticky,
        triggerLockout = finalLevel >= 10
    )
}
