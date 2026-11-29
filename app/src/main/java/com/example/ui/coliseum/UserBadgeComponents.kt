package com.example.ui.coliseum

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.colosseum.BadgeEvolutionTier
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.SubscriptionTier
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun UserProgressionCrest(
    level: Int,
    isPaidTier: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp
) {
    val evolution = BadgeEvolutionTier.forLevel(level)
    val isInvictus = level >= 20

    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        evolution.glowColor,
                        ObsidianBg
                    )
                )
            )
            .border(
                border = BorderStroke(
                    width = if (isPaidTier || isInvictus) evolution.borderWidthDp.dp else 1.dp,
                    color = evolution.primaryColor
                ),
                shape = RoundedCornerShape(14.dp)
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (isPaidTier) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = "Mental Gladiators Honor Badge",
                    tint = evolution.primaryColor,
                    modifier = Modifier.size(16.dp)
                )
            } else {
                Text(
                    text = "LV",
                    style = MaterialTheme.typography.labelSmall,
                    fontSize = 9.sp,
                    color = evolution.primaryColor
                )
            }
            Text(
                text = "$level",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        }
    }
}

@Composable
fun UserProfileHeaderCard(
    profile: ColosseumProfile,
    modifier: Modifier = Modifier
) {
    val isPaid = profile.tier.isPaid
    val evolution = profile.badgeEvolutionTier

    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(
            1.5.dp,
            if (isPaid) evolution.primaryColor else ObsidianBorder
        ),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            UserProgressionCrest(
                level = profile.level,
                isPaidTier = isPaid,
                size = 56.dp
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = profile.username,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    if (isPaid) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            color = CrimsonAccent.copy(alpha = 0.2f),
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CrimsonAccent)
                        ) {
                            Text(
                                text = " ★ ",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrimsonAccent,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "Tier: ${profile.tier.title}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isPaid) evolution.primaryColor else TextSecondary
                )

                Text(
                    text = "Rank: Lv.${profile.level} • ${profile.rankTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
        }
    }
}
