package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ai.ArenaStandingTier
import com.example.data.ai.DialProfiles
import com.example.data.ai.NarcistosMode
import com.example.ui.theme.AmberFallacy
import com.example.ui.theme.AmberSurface
import com.example.ui.theme.CobaltJudo
import com.example.ui.theme.CobaltSurface
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SageCalm
import com.example.ui.theme.SageSurface
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class FafoBracketInfo(
    val levelRange: String,
    val tier: ArenaStandingTier,
    val triggerRule: String,
    val deltaEffect: String,
    val accent: Color
)

private val FafoBoundaryBrackets = listOf(
    FafoBracketInfo(
        levelRange = "LV 1–2",
        tier = ArenaStandingTier.HONOR,
        triggerRule = "Good-faith curiosity, sharp definitions, and falsifiable claims.",
        deltaEffect = "0 / -1",
        accent = SageCalm
    ),
    FafoBracketInfo(
        levelRange = "LV 3–4",
        tier = ArenaStandingTier.WATCH,
        triggerRule = "Sloppy logic, evasive excuses, or circular repetition.",
        deltaEffect = "+1",
        accent = AmberFallacy
    ),
    FafoBracketInfo(
        levelRange = "LV 5–7",
        tier = ArenaStandingTier.FRICTION,
        triggerRule = "Hostility, ad hominem deflection, or emotional defensiveness.",
        deltaEffect = "+1 / +2",
        accent = AmberFallacy
    ),
    FafoBracketInfo(
        levelRange = "LV 8–9",
        tier = ArenaStandingTier.BRINK,
        triggerRule = "Relentless bad faith or spamming; clinical autopsy & final warning.",
        deltaEffect = "+1 / +2",
        accent = CrimsonAccent
    ),
    FafoBracketInfo(
        levelRange = "LV 10",
        tier = ArenaStandingTier.EXILE,
        triggerRule = "FAFO Maximum Breach: input & thread resets locked for 20 minutes.",
        deltaEffect = "EXILE",
        accent = CrimsonAccent
    )
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RulesOfTheArenaModal(
    uiState: SparringUiState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onDismiss() }

    val health = uiState.behavioralHealth
    val standingColor = arenaAccentColor(health.arenaLevel)
    val dialProfile = DialProfiles.forLevel(uiState.personalityDial)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xD906070A))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 18.dp)
            .testTag("rules_of_arena_modal"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, standingColor.copy(alpha = 0.65f)),
            shadowElevation = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 600.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
            ) {
                // Header Strip
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    standingColor.copy(alpha = 0.16f),
                                    ObsidianElevated,
                                    CrimsonDim.copy(alpha = 0.25f)
                                )
                            )
                        )
                        .padding(horizontal = 18.dp, vertical = 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = standingColor.copy(alpha = 0.18f),
                                shape = CircleShape,
                                border = BorderStroke(1.dp, standingColor.copy(alpha = 0.65f)),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Gavel,
                                        contentDescription = null,
                                        tint = standingColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = stringResource(R.string.rules_modal_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = stringResource(R.string.rules_modal_subtitle),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_arena_rules_modal")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cd_close_rules_modal),
                                tint = TextSecondary
                            )
                        }
                    }
                }

                HorizontalDivider(color = ObsidianBorder)

                // Scrollable Body
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Live FAFO Boundary Telemetry Card
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, standingColor.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("rules_modal_live_status")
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
                                        text = "CURRENT FAFO STANDING",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                }
                                Surface(
                                    color = standingColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(6.dp),
                                    border = BorderStroke(1.dp, standingColor.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "${health.standingTier.title} • ${health.arenaLevel}/10",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = standingColor,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { (health.arenaLevel / 10f).coerceIn(0.1f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = standingColor,
                                trackColor = ObsidianBg
                            )

                            Text(
                                text = health.standingTier.guidance,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ConstraintChip(
                                    label = "Clarity ${health.logicalClarityPercent}%",
                                    accent = if (health.logicalClarityPercent >= 75) SageCalm else AmberFallacy,
                                    surface = ObsidianBg
                                )
                                ConstraintChip(
                                    label = "Composure ${health.composurePercent}%",
                                    accent = if (health.composurePercent >= 75) SageCalm else AmberFallacy,
                                    surface = ObsidianBg
                                )
                                ConstraintChip(
                                    label = if (health.stickyHoldActive) {
                                        "Sticky Hold ${health.turnsAtLevel.coerceAtMost(2)}/2"
                                    } else {
                                        "Baseline Standing"
                                    },
                                    accent = if (health.stickyHoldActive) AmberFallacy else CobaltJudo,
                                    surface = ObsidianBg
                                )
                            }
                        }
                    }

                    // Section 1: FAFO Boundary Guidelines (Levels 1-10)
                    Text(
                        text = "FAFO BOUNDARY GUIDELINES (1–10)",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonAccent,
                        fontWeight = FontWeight.Bold
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FafoBoundaryBrackets.forEach { bracket ->
                            val isActiveBracket = health.standingTier == bracket.tier
                            Surface(
                                color = if (isActiveBracket) bracket.accent.copy(alpha = 0.10f) else ObsidianBg,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isActiveBracket) 1.5.dp else 1.dp,
                                    color = if (isActiveBracket) bracket.accent.copy(alpha = 0.7f) else ObsidianBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        color = bracket.accent.copy(alpha = 0.16f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, bracket.accent.copy(alpha = 0.45f))
                                    ) {
                                        Text(
                                            text = bracket.levelRange,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = bracket.accent,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = bracket.tier.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isActiveBracket) bracket.accent else TextPrimary
                                            )
                                            Text(
                                                text = if (isActiveBracket) "ACTIVE • ${bracket.deltaEffect}" else bracket.deltaEffect,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isActiveBracket) bracket.accent else TextMuted
                                            )
                                        }
                                        Text(
                                            text = bracket.triggerRule,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Hysteresis & De-escalation Mechanics
                    Surface(
                        color = AmberSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = AmberFallacy,
                                modifier = Modifier
                                    .size(18.dp)
                                    .padding(top = 2.dp)
                            )
                            Text(
                                text = "De-escalation Hysteresis: Once above Level 1, stepping down requires 2 consecutive clean turns unless you make an explicit good-faith concession (definite redirect). Reaching Level 10 triggers a 20-minute Arena Exile.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }

                    HorizontalDivider(color = ObsidianBorder)

                    // Section 2: Philosophical Constraints & Active Rules
                    Text(
                        text = "PHILOSOPHICAL CONSTRAINTS",
                        style = MaterialTheme.typography.labelMedium,
                        color = CobaltJudo,
                        fontWeight = FontWeight.Bold
                    )

                    // Active session constraint summary
                    Surface(
                        color = ObsidianElevated,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ObsidianBorder)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ConstraintChip(
                                    label = "Mode: ${uiState.mode.title}",
                                    accent = CobaltJudo,
                                    surface = CobaltSurface
                                )
                                ConstraintChip(
                                    label = "Dial ${dialProfile.level}/10 • ${dialProfile.title}",
                                    accent = CrimsonAccent,
                                    surface = CrimsonDim
                                )
                                ConstraintChip(
                                    label = if (uiState.unfilteredLanguageEnabled) {
                                        "Unfiltered Edge (18+)"
                                    } else {
                                        "Clean Stoic Wit"
                                    },
                                    accent = if (uiState.unfilteredLanguageEnabled) CrimsonAccent else SageCalm,
                                    surface = if (uiState.unfilteredLanguageEnabled) CrimsonDim else SageSurface
                                )
                            }

                            val modeConstraint = when (uiState.mode) {
                                NarcistosMode.ARENA_SPARRING ->
                                    "Adversarial Word Judo: flawed premises get inverted, fallacies named, and strong claims steelmanned before strike."
                                NarcistosMode.STUDY_GUIDE ->
                                    "2 AM Library Rigor: peels topics layer by layer, checks footing with a sharp question first, and never fabricates certainty."
                                NarcistosMode.PERSONAL_ASSISTANT ->
                                    "Stoic Execution: zero-fluff prioritization, debugging, and life logistics—calling out false dilemmas and procrastination."
                            }
                            Text(
                                text = modeConstraint,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ConstraintPillarRow(
                            icon = Icons.Filled.Balance,
                            title = "Steelman Before Strike",
                            detail = "Charitably reconstruct the strongest version of an opponent's premise before dismantling its weak joint.",
                            tint = CobaltJudo
                        )
                        ConstraintPillarRow(
                            icon = Icons.Filled.Psychology,
                            title = "Zero Circular Loops & Zero Fluff",
                            detail = "Repeating an already-refuted claim without new evidence or reasoning escalates your boundary level.",
                            tint = AmberFallacy
                        )
                        ConstraintPillarRow(
                            icon = Icons.Filled.VerifiedUser,
                            title = "Epistemic Honesty & Clean Boundaries",
                            detail = "Unknowns are admitted directly alongside how to verify them. Even in 18+ Unfiltered Edge, hate speech, slurs, and harassment are barred.",
                            tint = SageCalm
                        )
                    }
                }

                HorizontalDivider(color = ObsidianBorder)

                // Footer Action
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAccent,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("acknowledge_arena_rules_button")
                    ) {
                        Text(
                            text = stringResource(R.string.rules_modal_dismiss_cta),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConstraintChip(
    label: String,
    accent: Color,
    surface: Color
) {
    Surface(
        color = surface,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ConstraintPillarRow(
    icon: ImageVector,
    title: String,
    detail: String,
    tint: Color
) {
    Surface(
        color = ObsidianBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(11.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier
                    .size(18.dp)
                    .padding(top = 2.dp)
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }
    }
}
