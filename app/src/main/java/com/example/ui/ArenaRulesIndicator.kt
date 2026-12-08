package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.ArenaBehavioralHealth
import com.example.ui.theme.AmberFallacy
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.CobaltJudo
import com.example.ui.theme.CobaltSurface
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.SageCalm
import com.example.ui.theme.SageSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArenaRulesBanner(
    health: ArenaBehavioralHealth,
    onOpenRulesModal: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    val standingColor = arenaAccentColor(health.arenaLevel)

    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, standingColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("arena_rules_component")
    ) {
        Column(
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .testTag("arena_rules_expand_toggle"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = standingColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.arena_rules_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary,
                        maxLines = 1
                    )
                    Surface(
                        color = standingColor.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, standingColor.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("arena_rules_standing")
                    ) {
                        Text(
                            text = "${health.standingTier.shortLabel} • ${health.arenaLevel}/10",
                            style = MaterialTheme.typography.labelSmall,
                            color = standingColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "${health.healthStatusLabel} • ${health.logicalClarityPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Icon(
                        imageVector = if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                        contentDescription = if (expanded) {
                            stringResource(R.string.arena_rules_cd_collapse)
                        } else {
                            stringResource(R.string.arena_rules_cd_expand)
                        },
                        tint = TextSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            ArenaTenSegmentBar(
                currentLevel = health.arenaLevel,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
                    .testTag("arena_health_metrics"),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HealthMetricPill(
                    icon = Icons.Filled.Psychology,
                    label = "Clarity ${health.logicalClarityPercent}%",
                    tint = metricToneColor(health.logicalClarityPercent),
                    containerColor = ObsidianBg
                )
                HealthMetricPill(
                    icon = Icons.Filled.WarningAmber,
                    label = "Fallacies ${health.fallaciesCaught}",
                    tint = if (health.fallaciesCaught > 0) AmberFallacy else TextSecondary,
                    containerColor = if (health.fallaciesCaught > 0) AmberSurface else ObsidianBg
                )
                HealthMetricPill(
                    icon = Icons.Filled.Autorenew,
                    label = "Loops ${health.circularLoops}",
                    tint = if (health.circularLoops > 0) CrimsonAccent else TextSecondary,
                    containerColor = if (health.circularLoops > 0) CrimsonDim else ObsidianBg
                )
                HealthMetricPill(
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    label = "Pivots ${health.genuinePivots}",
                    tint = if (health.genuinePivots > 0) CobaltJudo else TextSecondary,
                    containerColor = if (health.genuinePivots > 0) CobaltSurface else ObsidianBg
                )
                if (health.stickyHoldActive) {
                    HealthMetricPill(
                        icon = Icons.Filled.Shield,
                        label = "Hold ${health.turnsAtLevel.coerceAtMost(2)}/2",
                        tint = AmberFallacy,
                        containerColor = AmberSurface
                    )
                }
            }

            AnimatedVisibility(
                visible = expanded,
                enter = expandVertically(tween(200)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180)) + fadeOut(tween(140))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(color = ObsidianBorder)

                    Text(
                        text = "${health.standingTier.title}: ${health.standingTier.guidance}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HealthGaugeColumn(
                            title = "Logical Clarity",
                            percent = health.logicalClarityPercent,
                            color = metricToneColor(health.logicalClarityPercent),
                            modifier = Modifier.weight(1f)
                        )
                        HealthGaugeColumn(
                            title = "Stoic Composure",
                            percent = health.composurePercent,
                            color = metricToneColor(health.composurePercent),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (health.recentFallacies.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "FLAGGED IN DIALOGUE",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberFallacy
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                health.recentFallacies.forEach { fallacy ->
                                    Surface(
                                        color = AmberSurface,
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = fallacy,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = AmberFallacy,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (health.userTurns == 0) {
                                "Awaiting opening premise across 0 turns."
                            } else {
                                "No fallacies flagged across ${health.userTurns} turns."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = SageCalm
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.arena_rules_mechanics_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            modifier = Modifier.weight(1f)
                        )
                        if (onOpenRulesModal != null) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                onClick = onOpenRulesModal,
                                color = CrimsonDim,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.6f)),
                                modifier = Modifier.testTag("open_arena_rules_from_banner")
                            ) {
                                Text(
                                    text = "Full Codex",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArenaRulesTelemetryCard(
    health: ArenaBehavioralHealth,
    onOpenRulesModal: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val standingColor = arenaAccentColor(health.arenaLevel)

    Surface(
        color = ObsidianElevated,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, standingColor.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("arena_rules_telemetry_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = standingColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.arena_rules_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
                Surface(
                    color = standingColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, standingColor.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${health.standingTier.shortLabel} • ${health.arenaLevel}/10",
                        style = MaterialTheme.typography.labelSmall,
                        color = standingColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            ArenaTenSegmentBar(currentLevel = health.arenaLevel)

            Text(
                text = health.standingTier.guidance,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            HealthGaugeColumn(
                title = "Logical Clarity (${health.healthStatusLabel})",
                percent = health.logicalClarityPercent,
                color = metricToneColor(health.logicalClarityPercent)
            )

            HealthGaugeColumn(
                title = "Stoic Composure",
                percent = health.composurePercent,
                color = metricToneColor(health.composurePercent)
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                HealthMetricPill(
                    icon = Icons.Filled.WarningAmber,
                    label = "Fallacies ${health.fallaciesCaught}",
                    tint = if (health.fallaciesCaught > 0) AmberFallacy else TextSecondary,
                    containerColor = if (health.fallaciesCaught > 0) AmberSurface else ObsidianBg
                )
                HealthMetricPill(
                    icon = Icons.Filled.Autorenew,
                    label = "Loops ${health.circularLoops}",
                    tint = if (health.circularLoops > 0) CrimsonAccent else TextSecondary,
                    containerColor = if (health.circularLoops > 0) CrimsonDim else ObsidianBg
                )
                HealthMetricPill(
                    icon = Icons.AutoMirrored.Filled.TrendingDown,
                    label = "Pivots ${health.genuinePivots}",
                    tint = if (health.genuinePivots > 0) CobaltJudo else TextSecondary,
                    containerColor = if (health.genuinePivots > 0) CobaltSurface else ObsidianBg
                )
            }

            if (health.recentFallacies.isNotEmpty()) {
                Text(
                    text = "Recent flags: ${health.recentFallacies.joinToString(", ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberFallacy
                )
            }

            Text(
                text = if (health.stickyHoldActive) {
                    "2-turn hold progress: ${health.turnsAtLevel.coerceAtMost(2)}/2 clean turns"
                } else {
                    "Standing clear • ${health.userTurns} turns logged"
                },
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )

            if (onOpenRulesModal != null) {
                Surface(
                    onClick = onOpenRulesModal,
                    color = ObsidianBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, standingColor.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_arena_rules_from_card")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = null,
                            tint = standingColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "View Rules of the Sage",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ArenaTenSegmentBar(
    currentLevel: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (segment in 1..10) {
            val active = segment <= currentLevel
            val targetColor = if (active) arenaAccentColor(segment) else ObsidianBorder
            val segmentColor by animateColorAsState(
                targetValue = targetColor,
                animationSpec = tween(220),
                label = "arena_segment_$segment"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(segmentColor)
            )
        }
    }
}

@Composable
private fun HealthGaugeColumn(
    title: String,
    percent: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (percent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(260),
        label = "health_gauge_$title"
    )
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "$percent%",
                style = MaterialTheme.typography.labelSmall,
                color = color
            )
        }
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp)),
            color = color,
            trackColor = ObsidianBg
        )
    }
}

@Composable
private fun HealthMetricPill(
    icon: ImageVector,
    label: String,
    tint: Color,
    containerColor: Color
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1
            )
        }
    }
}

private fun metricToneColor(percent: Int): Color = when {
    percent >= 75 -> SageCalm
    percent >= 45 -> AmberFallacy
    else -> CrimsonAccent
}
