package com.example.ui.colosseum

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.colosseum.BadgeEvolutionTier
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.ColosseumRanks
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun badgeIconForLevel(level: Int): ImageVector = when (BadgeEvolutionTier.forLevel(level)) {
    BadgeEvolutionTier.AUXILIARY_BRONZE -> Icons.Filled.Shield
    BadgeEvolutionTier.VANGUARD_IRON -> Icons.Filled.Bolt
    BadgeEvolutionTier.CENTURION_GOLD -> Icons.Filled.MilitaryTech
    BadgeEvolutionTier.LEGATE_CRIMSON -> Icons.Filled.LocalFireDepartment
    BadgeEvolutionTier.INVICTUS_CROWN -> Icons.Filled.EmojiEvents
}

/**
 * Evolving emblem badge whose crest icon, border glow, color tier, and level pill
 * visually advance from Level 1 (Initiate Crest) through Level 20 (Invictus Crown).
 */
@Composable
fun UserProgressionCrest(
    level: Int,
    isPaidTier: Boolean,
    size: Dp = 60.dp,
    modifier: Modifier = Modifier
) {
    val evolution = BadgeEvolutionTier.forLevel(level)
    val icon = badgeIconForLevel(level)
    val ringColor = evolution.primaryColor
    val bgBrush = Brush.radialGradient(
        colors = listOf(
            evolution.glowColor,
            ObsidianElevated
        )
    )

    Box(
        modifier = modifier
            .size(size)
            .testTag("user_progression_crest"),
        contentAlignment = Alignment.Center
    ) {
        // Outer metallic/crimson evolved crest circle
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(bgBrush)
                .border(
                    width = evolution.borderWidthDp.dp,
                    brush = Brush.linearGradient(
                        colors = if (level >= 20) {
                            listOf(ringColor, CrimsonAccent, ringColor)
                        } else {
                            listOf(ringColor, ringColor.copy(alpha = 0.45f))
                        }
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Level $level ${evolution.tierName}",
                tint = ringColor,
                modifier = Modifier.size(size * 0.48f)
            )
        }

        // Paid Mental Gladiator star crown at top-right if paid tier
        if (isPaidTier) {
            Surface(
                shape = CircleShape,
                color = CrimsonAccent,
                border = BorderStroke(1.5.dp, ObsidianBg),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 2.dp, y = (-2).dp)
                    .size(20.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Mental Gladiator Badge of Honor",
                        tint = ObsidianBg,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }

        // Level pill anchored at bottom center of crest
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (level >= 20) ringColor else ObsidianBg,
            border = BorderStroke(1.dp, ringColor),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 4.dp)
        ) {
            Text(
                text = if (level >= 20) "INVICTUS" else "LV $level",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Black,
                color = if (level >= 20) ObsidianBg else ringColor,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
            )
        }
    }
}

/**
 * Compact clickable profile badge shown in the main TopBar so the user's Level 1..20 rank,
 * evolved badge color, and Paid Honor status remain visible everywhere.
 */
@Composable
fun CompactUserBadgePill(
    profile: ColosseumProfile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val evolution = profile.badgeEvolutionTier
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = ObsidianBg,
        border = BorderStroke(1.dp, evolution.primaryColor.copy(alpha = 0.75f)),
        modifier = modifier.testTag("compact_user_badge_pill")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = badgeIconForLevel(profile.level),
                contentDescription = null,
                tint = evolution.primaryColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Lv.${profile.level}/20 • ${profile.rankTitle}",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (profile.isInvictus) evolution.primaryColor else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (profile.tier.isPaid) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = CrimsonAccent
                ) {
                    Text(
                        text = "★",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = ObsidianBg,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Visual 5-stage milestone stepper showing progression from Level 1 through Level 20 (Invictus).
 */
@Composable
fun LevelMilestoneTrack(
    currentLevel: Int,
    modifier: Modifier = Modifier
) {
    val milestones = listOf(
        1 to "Lv.1",
        5 to "Lv.5",
        10 to "Lv.10",
        15 to "Lv.15",
        20 to "Invictus"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "BADGE EVOLUTION (LV 1 → LV 20 INVICTUS)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
            Text(
                text = BadgeEvolutionTier.forLevel(currentLevel).tierName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = BadgeEvolutionTier.forLevel(currentLevel).primaryColor
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            milestones.forEachIndexed { idx, (milestoneLevel, label) ->
                val tier = BadgeEvolutionTier.forLevel(milestoneLevel)
                val unlocked = currentLevel >= milestoneLevel
                val isCurrentStage = BadgeEvolutionTier.forLevel(currentLevel) == tier

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.testTag("milestone_node_$milestoneLevel")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (unlocked) tier.glowColor else ObsidianBg,
                        border = BorderStroke(
                            width = if (isCurrentStage) 2.dp else 1.dp,
                            color = if (unlocked) tier.primaryColor else ObsidianBorder
                        ),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = badgeIconForLevel(milestoneLevel),
                                contentDescription = "$label milestone",
                                tint = if (unlocked) tier.primaryColor else TextMuted.copy(alpha = 0.45f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isCurrentStage || milestoneLevel == 20) FontWeight.Bold else FontWeight.Normal,
                        color = when {
                            isCurrentStage -> tier.primaryColor
                            unlocked -> TextPrimary
                            else -> TextMuted
                        }
                    )
                }

                if (idx < milestones.lastIndex) {
                    val nextMilestone = milestones[idx + 1].first
                    val segmentFilled = currentLevel >= nextMilestone
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp)
                            .padding(bottom = 14.dp)
                            .height(2.dp)
                            .background(
                                if (segmentFilled) tier.primaryColor else ObsidianBorder
                            )
                    )
                }
            }
        }
    }
}

/**
 * Evolved inline author badge tag used on Axiom cards and Duel turns.
 */
@Composable
fun InlineUserRankBadge(
    level: Int,
    isPaidTier: Boolean,
    modifier: Modifier = Modifier
) {
    val evolution = BadgeEvolutionTier.forLevel(level)
    val rankTitle = ColosseumRanks.rankTitleForLevel(level)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(4.dp),
            color = evolution.glowColor,
            border = BorderStroke(1.dp, evolution.primaryColor.copy(alpha = 0.7f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = badgeIconForLevel(level),
                    contentDescription = null,
                    tint = evolution.primaryColor,
                    modifier = Modifier.size(11.dp)
                )
                Text(
                    text = if (level >= 20) "Lv.20 Invictus" else "Lv.$level $rankTitle",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = evolution.primaryColor
                )
            }
        }

        if (isPaidTier) {
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = CrimsonAccent
            ) {
                Text(
                    text = "★ GLADIATOR",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Black,
                    color = ObsidianBg,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }
    }
}
