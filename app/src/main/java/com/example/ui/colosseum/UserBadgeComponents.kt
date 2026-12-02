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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEvents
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.colosseum.BadgeEvolutionTier
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.ColosseumRanks
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonGlow
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

fun badgeIconForLevel(level: Int): ImageVector {
    return when {
        level >= 20 -> Icons.Filled.EmojiEvents
        level >= 15 -> Icons.Filled.Diamond
        level >= 10 -> Icons.Filled.MilitaryTech
        level >= 5 -> Icons.Filled.Shield
        else -> Icons.Filled.Star
    }
}

@Composable
fun UserProgressionCrest(
    level: Int,
    isPaidTier: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val evolution = BadgeEvolutionTier.forLevel(level)
    val ringColor = evolution.primaryColor
    val glowColor = evolution.glowColor

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(12.dp))
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(glowColor, ObsidianBg)
                )
            )
            .border(
                border = BorderStroke(
                    width = evolution.borderWidthDp.dp,
                    color = if (level >= 20) CrimsonGlow.copy(alpha = 0.9f) else ringColor
                ),
                shape = RoundedCornerShape(12.dp)
            )
            .testTag("user_progression_crest_lv_$level"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = badgeIconForLevel(level),
                contentDescription = "Badge Crest Level $level",
                tint = ringColor,
                modifier = Modifier.size((size.value * 0.42f).dp)
            )
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = if (level >= 20) CrimsonAccent else ObsidianBg.copy(alpha = 0.85f)
            ) {
                Text(
                    text = if (level >= 20) "INVICTUS" else "LV.$level",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    color = if (level >= 20) ObsidianBg else ringColor,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}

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
