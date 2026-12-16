package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.billing.BillingUiState
import com.example.data.ai.DialProfiles
import com.example.data.ai.EmbeddedTtsStatus
import com.example.data.ai.NarcistosMode
import com.example.data.ai.PhilosophicalArchetype
import com.example.data.ai.VoiceEngineMode
import com.example.data.ai.VoicePreset
import com.example.data.ai.VoicePresets
import com.example.data.colosseum.ColosseumProfile
import com.example.ui.colosseum.UserProgressionCrest
import com.example.ui.theme.AmberFallacy
import com.example.ui.theme.CobaltJudo
import com.example.ui.theme.CrimsonAccent
import com.example.ui.theme.CrimsonDim
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.ObsidianBorder
import com.example.ui.theme.ObsidianElevated
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.SageCalm
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.roundToInt

@Composable
fun TacticalSidePane(
    uiState: SparringUiState,
    onOpenSettings: () -> Unit,
    onOpenRulesModal: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val dial = DialProfiles.forLevel(uiState.personalityDial)
    val voicePreset = VoicePresets.byId(uiState.preferredVoicePresetId)

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "SAGE TELEMETRY",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            ArenaRulesTelemetryCard(
                health = uiState.behavioralHealth,
                onOpenRulesModal = onOpenRulesModal
            )

            Surface(
                color = ObsidianElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "MODE • ${uiState.mode.title.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CobaltJudo
                    )
                    Text(
                        text = uiState.mode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            Surface(
                color = ObsidianElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "DIAL ${dial.level}/10 • ${dial.title.uppercase()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonAccent
                    )
                    Text(
                        text = "Voice: ${voicePreset.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    Text(
                        text = "Engine: ${uiState.voiceState.activeEngineLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CobaltJudo
                    )
                    Text(
                        text = "Mode: ${uiState.voiceEngineMode.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = if (uiState.unfilteredLanguageEnabled) {
                            "Tone: Unfiltered Edge (18+)"
                        } else {
                            "Tone: Clean Stoic Wit"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.unfilteredLanguageEnabled) CrimsonAccent else SageCalm
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            OutlinedButton(
                onClick = onOpenSettings,
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.Tune,
                    contentDescription = null,
                    tint = TextPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Sage Mode & Voice", color = TextPrimary)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSheetContent(
    uiState: SparringUiState,
    onModeSelected: (NarcistosMode) -> Unit,
    onDialChange: (Int) -> Unit,
    onRequestToggleUnfiltered: (Boolean) -> Unit,
    onAutoSpeakToggle: (Boolean) -> Unit,
    onVoiceEngineModeSelected: (VoiceEngineMode) -> Unit = {},
    onVoicePresetSelected: (String) -> Unit,
    onVoiceSelected: (String?) -> Unit,
    onTestVoice: () -> Unit,
    onRefreshVoiceEngine: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onUnlockCruciblePlay: () -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenMarket: () -> Unit,
    onResetThread: () -> Unit,
    onClose: () -> Unit,
    onArchetypeSelected: (PhilosophicalArchetype) -> Unit = {},
    onPurchaseMonthlyPass: () -> Unit = {},
    onPurchaseCredits100: () -> Unit = {},
    onPurchaseCredits500: () -> Unit = {},
    onPurchaseCredits1500: () -> Unit = {},
    onOpenPrivacyInfo: () -> Unit = {}
) {
    val currentDial = DialProfiles.forLevel(uiState.personalityDial)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineSmall,
                color = TextPrimary
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.cd_close_sheet),
                    tint = TextSecondary
                )
            }
        }

        // Google Play Store: Subscriptions, Consumable Credits & Crucible Unlock
        val profile = uiState.colosseumProfile
        val billing = uiState.billingState
        val hasCrucible = profile.hasCrucibleAccess
        val isPassActive = billing.isPassSubscribed || profile.isSubscribed
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, if (isPassActive || hasCrucible) CrimsonAccent else ObsidianBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                        UserProgressionCrest(
                            level = profile.level,
                            hasCrucibleAccess = hasCrucible || isPassActive,
                            size = 48.dp
                        )
                        Column {
                            Text(
                                text = "${profile.credits} Sparring Credits",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Lv.${profile.level}/20 • ${profile.rankTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (profile.isInvictus) CrimsonAccent else TextSecondary
                            )
                            Text(
                                text = if (isPassActive) "⭐ Sparring Pass Active (Unlimited)" else "Free Tier Sparring",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isPassActive) AmberFallacy else TextMuted
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isPassActive) AmberFallacy.copy(alpha = 0.2f) else if (hasCrucible) CrimsonDim else ObsidianBg,
                        border = BorderStroke(1.dp, if (isPassActive) AmberFallacy else if (hasCrucible) CrimsonAccent else ObsidianBorder)
                    ) {
                        Text(
                            text = if (isPassActive) "PASS ACTIVE" else if (hasCrucible) "CRUCIBLE" else "FREE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isPassActive) AmberFallacy else if (hasCrucible) CrimsonAccent else TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = if (isPassActive) {
                        "You hold the Monthly Sparring Pass via Google Play. You enjoy unlimited sparring turns, all Crucible chambers, and priority AI gateway routing."
                    } else {
                        "All payments and subscriptions stay strictly within Google Play. Unlock unlimited sparring with the Monthly Pass or recharge instant credits below."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                billing.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonAccent
                    )
                }

                // Monthly Subscription Pass
                if (!isPassActive) {
                    Button(
                        onClick = onPurchaseMonthlyPass,
                        enabled = !billing.isPurchasePending,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberFallacy,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("purchase_monthly_pass_button")
                    ) {
                        Text(
                            text = "⭐ Monthly Sparring Pass • ${billing.displayPassPrice}",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }

                // Consumable Credit Packs
                Text(
                    text = "Refill Sparring Credits (Google Play Consumable):",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPurchaseCredits100,
                        enabled = !billing.isPurchasePending,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("purchase_credits_100_button")
                    ) {
                        Text(
                            text = "+100 Credits • ${billing.display100Price}",
                            color = TextPrimary,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                    OutlinedButton(
                        onClick = onPurchaseCredits500,
                        enabled = !billing.isPurchasePending,
                        border = BorderStroke(1.dp, CobaltJudo),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("purchase_credits_500_button")
                    ) {
                        Text(
                            text = "+500 Credits • ${billing.display500Price}",
                            color = CobaltJudo,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                OutlinedButton(
                    onClick = onPurchaseCredits1500,
                    enabled = !billing.isPurchasePending,
                    border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("purchase_credits_1500_button")
                ) {
                    Text(
                        text = "+1,500 Sovereign Vault • ${billing.display1500Price}",
                        color = AmberFallacy,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelSmall
                    )
                }

                // Lifetime Crucible Unlock & Restore
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasCrucible || isPassActive) {
                        OutlinedButton(
                            onClick = onOpenMarket,
                            border = BorderStroke(1.dp, CrimsonAccent),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("settings_open_market_button")
                        ) {
                            Text(
                                text = "Open Market & Orders",
                                color = CrimsonAccent,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    } else {
                        Button(
                            onClick = onUnlockCruciblePlay,
                            enabled = !billing.isPurchasePending,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CrimsonAccent,
                                contentColor = ObsidianBg
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("unlock_crucible_settings_button")
                        ) {
                            Text(
                                text = if (billing.isPurchasePending) {
                                    stringResource(R.string.billing_pending_label)
                                } else {
                                    "Crucible Lifetime • ${billing.displayPrice}"
                                },
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    TextButton(
                        onClick = onRestorePurchases,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("restore_purchases_button")
                    ) {
                        Text(
                            text = "Refresh",
                            color = TextSecondary,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }

        // Philosophical Archetype Section
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Philosophical Archetype",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Switch Cynical Sage's core tone and philosophical perspective:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PhilosophicalArchetype.entries.forEach { arc ->
                        val isSelected = arc == uiState.philosophicalArchetype
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) CrimsonDim else ObsidianBg,
                            border = BorderStroke(
                                1.5.dp,
                                if (isSelected) CrimsonAccent else ObsidianBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onArchetypeSelected(arc) }
                                .testTag("archetype_pill_${arc.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = arc.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) CrimsonAccent else TextPrimary
                                    )
                                    Text(
                                        text = arc.tagline,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                                if (isSelected) {
                                    Surface(
                                        shape = CircleShape,
                                        color = CrimsonAccent,
                                        modifier = Modifier.size(8.dp)
                                    ) {}
                                }
                            }
                        }
                    }
                }
            }
        }

        // Operating Mode Section
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = stringResource(R.string.settings_mode_heading),
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NarcistosMode.entries.forEach { mode ->
                        val selected = uiState.mode == mode
                        Surface(
                            onClick = { onModeSelected(mode) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) CrimsonDim else ObsidianBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) CrimsonAccent else ObsidianBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("sheet_mode_${mode.name.lowercase()}")
                        ) {
                            Text(
                                text = mode.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) CrimsonAccent else TextSecondary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
                Text(
                    text = uiState.mode.description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Personality Dial Section
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_dial_heading),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "${currentDial.level}/10",
                        style = MaterialTheme.typography.titleSmall,
                        color = CrimsonAccent
                    )
                }

                Text(
                    text = "${currentDial.title} — ${currentDial.summary}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Slider(
                    value = uiState.personalityDial.toFloat(),
                    onValueChange = { onDialChange(it.roundToInt()) },
                    valueRange = 1f..10f,
                    steps = 8,
                    colors = SliderDefaults.colors(
                        thumbColor = CrimsonAccent,
                        activeTrackColor = CrimsonAccent,
                        inactiveTrackColor = ObsidianBorder
                    ),
                    modifier = Modifier.testTag("personality_dial_slider")
                )
            }
        }

        // Age-Gated Unfiltered Language Toggle
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(
                1.dp,
                if (uiState.unfilteredLanguageEnabled) CrimsonAccent.copy(alpha = 0.6f) else ObsidianBorder
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = if (uiState.ageVerified18Plus) {
                                Icons.Filled.VerifiedUser
                            } else {
                                Icons.Filled.Lock
                            },
                            contentDescription = null,
                            tint = if (uiState.ageVerified18Plus) SageCalm else AmberFallacy,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = stringResource(R.string.settings_language_heading),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Switch(
                        checked = uiState.unfilteredLanguageEnabled,
                        onCheckedChange = onRequestToggleUnfiltered,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = CrimsonAccent,
                            uncheckedTrackColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("unfiltered_language_switch")
                    )
                }
                Text(
                    text = if (uiState.ageVerified18Plus) {
                        if (uiState.unfilteredLanguageEnabled) {
                            "Age verified (18+). Unfiltered colloquial edge is ON."
                        } else {
                            "Age verified (18+). Currently using Clean Stoic Wit."
                        }
                    } else {
                        stringResource(R.string.settings_language_subtitle)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Voice Models (Male & Female + Accents)
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ObsidianBorder)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_voice_heading),
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    TextButton(
                        onClick = onTestVoice,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("test_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            tint = CobaltJudo,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.settings_test_voice),
                            color = CobaltJudo
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.settings_auto_speak),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = uiState.autoSpeakEnabled,
                        onCheckedChange = onAutoSpeakToggle,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = CrimsonAccent,
                            uncheckedTrackColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("auto_speak_switch")
                    )
                }

                HorizontalDivider(color = ObsidianBorder)

                // Unified Sherpa-ONNX Engine Status (Kokoro TTS + Zipformer STT) + System Fallback
                val voiceState = uiState.voiceState
                val sherpaTtsOk = uiState.voiceEngineMode == VoiceEngineMode.SHERPA_PRIMARY &&
                    (voiceState.isEmbeddedKokoroActive || voiceState.isKokoroBundled) &&
                    voiceState.embeddedStatus != EmbeddedTtsStatus.FAILED_FALLBACK
                val sherpaSttOk = (voiceState.isEmbeddedSttActive || voiceState.isSttBundled) &&
                    voiceState.sttStatus != EmbeddedTtsStatus.FAILED_FALLBACK
                val statusOk = sherpaTtsOk || voiceState.isTtsReady
                Surface(
                    color = ObsidianBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (statusOk) SageCalm.copy(alpha = 0.5f) else AmberFallacy.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.testTag("sherpa_engine_status_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = when {
                                uiState.voiceEngineMode == VoiceEngineMode.SHERPA_PRIMARY &&
                                    voiceState.isEmbeddedKokoroActive ->
                                    "Sherpa-ONNX Active (Kokoro TTS + Zipformer STT)"
                                uiState.voiceEngineMode == VoiceEngineMode.SHERPA_PRIMARY &&
                                    voiceState.embeddedStatus == EmbeddedTtsStatus.PREPARING ->
                                    "Loading Kokoro INT8… (System Fallback Standby)"
                                sherpaTtsOk && sherpaSttOk ->
                                    "Sherpa-ONNX Ready (Kokoro TTS + Zipformer STT)"
                                sherpaTtsOk ->
                                    "Kokoro INT8 Ready • System Mic Fallback"
                                uiState.voiceEngineMode == VoiceEngineMode.SYSTEM_TTS ->
                                    "Android System TTS Active"
                                else ->
                                    "Fallback: Android System TTS & Speech"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (statusOk) SageCalm else AmberFallacy
                        )
                        Text(
                            text = when {
                                uiState.voiceEngineMode == VoiceEngineMode.SHERPA_PRIMARY &&
                                    voiceState.embeddedStatus != EmbeddedTtsStatus.FAILED_FALLBACK &&
                                    (voiceState.isEmbeddedKokoroActive || voiceState.isKokoroBundled) ->
                                    "On-device Kokoro-82M INT8 voices (4 male, 4 female) paired with streaming Zipformer EN-20M mic STT, with automatic Android System fallback."
                                uiState.voiceEngineMode == VoiceEngineMode.SYSTEM_TTS ->
                                    "Speech output is routed directly through Android System TTS; mic STT remains on-device unless unavailable."
                                else ->
                                    "Embedded Sherpa-ONNX neural weights unavailable here; using built-in Android System TTS and SpeechRecognizer."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onOpenTtsSettings,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("open_tts_settings_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_open_tts),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                            TextButton(
                                onClick = onRefreshVoiceEngine,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("refresh_tts_engine_button")
                            ) {
                                Text(
                                    text = stringResource(R.string.settings_refresh_tts),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CobaltJudo
                                )
                            }
                        }
                    }
                }

                Text(
                    text = "Voice Synthesis Routing",
                    style = MaterialTheme.typography.labelMedium,
                    color = CobaltJudo
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoiceEngineMode.entries.forEach { engineMode ->
                        val selected = uiState.voiceEngineMode == engineMode
                        Surface(
                            onClick = { onVoiceEngineModeSelected(engineMode) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) CobaltJudo.copy(alpha = 0.16f) else ObsidianBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) CobaltJudo else ObsidianBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("voice_engine_mode_${engineMode.name.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = engineMode.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) CobaltJudo else TextPrimary
                                )
                                Text(
                                    text = engineMode.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = ObsidianBorder)

                NeuralVoiceGroupSection(
                    heading = "Male Neural Voices (${VoicePresets.maleVoices.size})",
                    presets = VoicePresets.maleVoices,
                    selectedPresetId = uiState.preferredVoicePresetId,
                    onVoicePresetSelected = onVoicePresetSelected,
                    sectionTestTag = "male_voices_section"
                )

                NeuralVoiceGroupSection(
                    heading = "Female Neural Voices (${VoicePresets.femaleVoices.size})",
                    presets = VoicePresets.femaleVoices,
                    selectedPresetId = uiState.preferredVoicePresetId,
                    onVoicePresetSelected = onVoicePresetSelected,
                    sectionTestTag = "female_voices_section"
                )

                if (uiState.voiceState.availableVoices.isNotEmpty() &&
                    uiState.voiceEngineMode == VoiceEngineMode.SYSTEM_TTS
                ) {
                    HorizontalDivider(color = ObsidianBorder)
                    Text(
                        text = "System TTS Voice Override",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        uiState.voiceState.availableVoices.take(6).forEach { voice ->
                            val selected = uiState.preferredVoiceName == voice.name
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        onVoiceSelected(if (selected) null else voice.name)
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,
                                    onClick = {
                                        onVoiceSelected(if (selected) null else voice.name)
                                    },
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = CrimsonAccent,
                                        unselectedColor = TextSecondary
                                    )
                                )
                                Text(
                                    text = voice.displayLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Sage Rules Policy Note & Thread Reset
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = TextMuted,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Sage's Rules hold elevated levels for at least 2 consecutive turns unless you make a genuine concession or pivot. Level 10 triggers a 20-minute Sage Exile.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }

        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, CobaltJudo.copy(alpha = 0.55f)),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_gateway_cascade_card")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "AI GATEWAY CASCADE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Black,
                    color = CobaltJudo
                )
                Text(
                    text = "1. Groq -> 2. OpenRouter -> 3. Vercel AI -> 4. OpenAI -> 5. Gemini (Firebase AI Logic)",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                val configuredGateways = com.example.data.ai.NarcistosAiClient.configuredClientGateways()
                Text(
                    text = if (configuredGateways.isNotEmpty()) {
                        "Secrets Panel Active: ${configuredGateways.joinToString(", ")} • Proxy & Gemini standby"
                    } else {
                        "Secrets Panel: None set • App Check Proxy & Keyless Gemini active"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (configuredGateways.isNotEmpty()) SageCalm else TextSecondary
                )
                Text(
                    text = if (uiState.colosseumProfile.isSubscribed) {
                        "Tier: Monthly Pass Priority • 60 req / 10 min gateway burst"
                    } else {
                        "Tier: Free (${uiState.colosseumProfile.remainingFreeTurnsToday}/${uiState.colosseumProfile.dailyFreeTurnsLimit} turns left today)"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (uiState.colosseumProfile.isSubscribed) AmberFallacy else TextSecondary
                )
            }
        }

        OutlinedButton(
            onClick = onOpenPrivacyInfo,
            border = BorderStroke(1.dp, ObsidianBorder),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("open_privacy_info_button")
        ) {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
                tint = CobaltJudo,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Privacy, Billing & AI Transparency",
                color = TextPrimary,
                style = MaterialTheme.typography.labelMedium
            )
        }

        Button(
            onClick = onResetThread,
            enabled = !uiState.isLockedOut,
            colors = ButtonDefaults.buttonColors(
                containerColor = CrimsonDim,
                contentColor = CrimsonAccent,
                disabledContainerColor = ObsidianElevated,
                disabledContentColor = TextMuted
            ),
            border = BorderStroke(
                1.dp,
                if (uiState.isLockedOut) ObsidianBorder else CrimsonAccent.copy(alpha = 0.5f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("reset_thread_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (uiState.isLockedOut) {
                    stringResource(R.string.settings_reset_locked)
                } else {
                    stringResource(R.string.settings_reset_thread)
                }
            )
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
fun PrivacyAndPlayInfoDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        modifier = Modifier.testTag("privacy_play_info_dialog"),
        title = {
            Text(
                text = "Privacy, Billing & AI Transparency",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Black,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "VOICE & LOCAL DEVICE STORAGE",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = SageCalm
                )
                Text(
                    text = "Voice output uses fast Android System Voice by default (with optional on-device Sherpa-ONNX Kokoro INT8 / Zipformer neural weights when installed locally). Sparring transcripts, arena progression, and daily turn counters stay in local device storage and can be deleted anytime from the Debate Archives drawer.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                HorizontalDivider(color = ObsidianBorder)

                Text(
                    text = "AI GATEWAY ROUTING",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = CobaltJudo
                )
                Text(
                    text = "Debate prompts route through Groq, OpenRouter, Vercel AI, and OpenAI (via your configured gateway secrets or App Check Cloud Proxy) with automatic keyless Gemini fallback via Firebase AI Logic.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                HorizontalDivider(color = ObsidianBorder)

                Text(
                    text = "DAILY FREE QUOTA & GOOGLE PLAY BILLING",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = AmberFallacy
                )
                Text(
                    text = "Challengers receive 8 free AI sparring turns each UTC day, or can continue anytime using earned Sparring Credits (10 CR/turn). The Monthly Sparring Pass ($4.99/mo), lifetime Crucible unlock ($2.99), and consumable Credit packs are processed strictly by Google Play and verified server-side. Manage or cancel subscriptions anytime in Google Play Store > Subscriptions.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAccent,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("close_privacy_info_button")
            ) {
                Text("Close", fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
fun TurnQuotaPaywallDialog(
    profile: ColosseumProfile,
    billingState: BillingUiState,
    hasPendingInput: Boolean,
    onSpendCreditsForTurn: () -> Unit,
    onPurchaseMonthlyPass: () -> Unit,
    onPurchaseCredits100: () -> Unit,
    onPurchaseCredits500: () -> Unit,
    onDismiss: () -> Unit
) {
    val isPending = billingState.isPurchasePending

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, AmberFallacy.copy(alpha = 0.85f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 520.dp)
                .testTag("turn_quota_paywall_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                profile.isSubscribed -> "PASS ACTIVE • UNLIMITED SPARRING"
                                profile.hasRemainingFreeTurns ->
                                    "${profile.remainingFreeTurnsToday}/${profile.dailyFreeTurnsLimit} FREE TURNS LEFT TODAY"
                                else -> "DAILY FREE LIMIT REACHED"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = if (profile.isSubscribed) SageCalm else AmberFallacy
                        )
                        Text(
                            text = if (hasPendingInput) {
                                "Your premise is queued. Spend 10 Sparring Credits or unlock the Monthly Pass to fire immediately."
                            } else {
                                "Free challengers receive ${profile.dailyFreeTurnsLimit} AI turns per UTC day. Upgrade for unlimited dialectic."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("quota_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = stringResource(R.string.quota_modal_dismiss),
                            tint = TextSecondary
                        )
                    }
                }

                // Monthly Sparring Pass Hero Card
                Surface(
                    color = AmberFallacy.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.VerifiedUser,
                                contentDescription = null,
                                tint = AmberFallacy,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "MONTHLY SPARRING PASS • ${billingState.displayPassPrice}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = AmberFallacy
                            )
                        }
                        Text(
                            text = "• Unlimited daily AI turns (Sage + Crucible Duels)\n" +
                                "• Full Crucible Chambers & Axiom Board unlocked\n" +
                                "• Priority AI Gateway routing + 25% bonus Credits\n" +
                                "• 50% discount on founding Philosophical Orders",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        Button(
                            onClick = onPurchaseMonthlyPass,
                            enabled = !profile.isSubscribed && !isPending,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberFallacy,
                                contentColor = ObsidianBg,
                                disabledContainerColor = ObsidianElevated,
                                disabledContentColor = TextMuted
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("quota_buy_pass_button")
                        ) {
                            Text(
                                text = when {
                                    profile.isSubscribed -> "Monthly Pass Active"
                                    isPending -> "Google Play Checkout Pending…"
                                    else -> "Subscribe • ${billingState.displayPassPrice}"
                                },
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                if (!profile.isSubscribed && hasPendingInput) {
                    Button(
                        onClick = onSpendCreditsForTurn,
                        enabled = profile.canAffordCreditTurn && !isPending,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAccent,
                            contentColor = ObsidianBg,
                            disabledContainerColor = ObsidianElevated,
                            disabledContentColor = TextMuted
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("quota_spend_credits_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (profile.canAffordCreditTurn) {
                                "Spend ${ColosseumProfile.CREDIT_COST_PER_EXTRA_TURN} CR & Send (${profile.credits} CR left)"
                            } else {
                                "Need ${ColosseumProfile.CREDIT_COST_PER_EXTRA_TURN} CR to Send (${profile.credits} CR left)"
                            },
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                HorizontalDivider(color = ObsidianBorder)

                Text(
                    text = "OR TOP UP SPARRING CREDITS (${profile.credits} CR AVAILABLE)",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = CobaltJudo
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onPurchaseCredits100,
                        enabled = !isPending,
                        border = BorderStroke(1.dp, CobaltJudo.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("quota_buy_100_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "100 CR",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = billingState.display100Price,
                                style = MaterialTheme.typography.labelSmall,
                                color = CobaltJudo
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onPurchaseCredits500,
                        enabled = !isPending,
                        border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.8f)),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("quota_buy_500_button")
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "500 CR",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Text(
                                text = billingState.display500Price,
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberFallacy
                            )
                        }
                    }
                }

                billingState.statusMessage?.takeIf { it.isNotBlank() }?.let { status ->
                    Text(
                        text = status,
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberFallacy
                    )
                }

                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = if (hasPendingInput) "Wait for Daily UTC Reset" else "Close",
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NeuralVoiceGroupSection(
    heading: String,
    presets: List<VoicePreset>,
    selectedPresetId: String,
    onVoicePresetSelected: (String) -> Unit,
    sectionTestTag: String
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.testTag(sectionTestTag)
    ) {
        Text(
            text = heading,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = CobaltJudo
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { preset ->
                val isSelected = selectedPresetId == preset.id
                Surface(
                    onClick = { onVoicePresetSelected(preset.id) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) CobaltJudo.copy(alpha = 0.16f) else ObsidianBg,
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) CobaltJudo else ObsidianBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("voice_preset_${preset.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RecordVoiceOver,
                            contentDescription = null,
                            tint = if (isSelected) CobaltJudo else TextSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                        Column {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) CobaltJudo else TextPrimary
                            )
                            Text(
                                text = preset.voiceCharacteristic,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NeuralVoicesDialog(
    uiState: SparringUiState,
    onVoicePresetSelected: (String) -> Unit,
    onTestVoice: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    val voiceState = uiState.voiceState

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, CobaltJudo.copy(alpha = 0.7f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 580.dp)
                .testTag("neural_voices_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "SHERPA-ONNX KOKORO VOICES",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary
                        )
                        Text(
                            text = when {
                                uiState.voiceEngineMode == VoiceEngineMode.SHERPA_PRIMARY &&
                                    voiceState.isEmbeddedKokoroActive ->
                                    "Kokoro INT8 Active • 4 Male & 4 Female Speakers"
                                uiState.voiceEngineMode == VoiceEngineMode.SHERPA_PRIMARY &&
                                    voiceState.embeddedStatus == EmbeddedTtsStatus.PREPARING ->
                                    "Loading Kokoro INT8… (System Fallback Standby)"
                                uiState.voiceEngineMode == VoiceEngineMode.SHERPA_PRIMARY &&
                                    voiceState.isKokoroBundled &&
                                    voiceState.embeddedStatus != EmbeddedTtsStatus.FAILED_FALLBACK ->
                                    "Kokoro INT8 Ready • 4 Male & 4 Female Speakers"
                                else ->
                                    "System TTS Fallback • Calibrated for 4 Male & 4 Female Voices"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (voiceState.isEmbeddedKokoroActive || voiceState.isKokoroBundled) SageCalm else CobaltJudo
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close voice picker",
                            tint = TextSecondary
                        )
                    }
                }

                NeuralVoiceGroupSection(
                    heading = "Male Neural Voices (${VoicePresets.maleVoices.size})",
                    presets = VoicePresets.maleVoices,
                    selectedPresetId = uiState.preferredVoicePresetId,
                    onVoicePresetSelected = onVoicePresetSelected,
                    sectionTestTag = "dialog_male_voices_section"
                )

                HorizontalDivider(color = ObsidianBorder)

                NeuralVoiceGroupSection(
                    heading = "Female Neural Voices (${VoicePresets.femaleVoices.size})",
                    presets = VoicePresets.femaleVoices,
                    selectedPresetId = uiState.preferredVoicePresetId,
                    onVoicePresetSelected = onVoicePresetSelected,
                    sectionTestTag = "dialog_female_voices_section"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onTestVoice,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CobaltJudo,
                            contentColor = ObsidianBg
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("dialog_test_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Preview Voice", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onOpenTtsSettings,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("TTS Settings", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
fun AgeVerificationDialog(
    onVerifyBirthYear: (String) -> Boolean,
    onDismiss: () -> Unit
) {
    var birthYearInput by rememberSaveable { mutableStateOf("") }
    var confirmedCheckbox by rememberSaveable { mutableStateOf(false) }
    var showError by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        titleContentColor = TextPrimary,
        textContentColor = TextSecondary,
        title = {
            Text(
                text = stringResource(R.string.age_gate_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(R.string.age_gate_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = birthYearInput,
                    onValueChange = { updated ->
                        if (updated.length <= 4 && updated.all { it.isDigit() }) {
                            birthYearInput = updated
                            showError = false
                        }
                    },
                    label = {
                        Text(
                            text = stringResource(R.string.age_gate_birth_year_hint),
                            color = TextMuted
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonAccent,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = CrimsonAccent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("age_gate_birth_year_input")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            confirmedCheckbox = !confirmedCheckbox
                            showError = false
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Checkbox(
                        checked = confirmedCheckbox,
                        onCheckedChange = {
                            confirmedCheckbox = it
                            showError = false
                        },
                        colors = CheckboxDefaults.colors(
                            checkedColor = CrimsonAccent,
                            uncheckedColor = TextSecondary,
                            checkmarkColor = ObsidianBg
                        ),
                        modifier = Modifier.testTag("age_gate_checkbox")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.age_gate_checkbox),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
                if (showError) {
                    Text(
                        text = stringResource(R.string.age_gate_error_invalid),
                        style = MaterialTheme.typography.labelMedium,
                        color = CrimsonAccent
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val valid = confirmedCheckbox && onVerifyBirthYear(birthYearInput)
                    if (valid) {
                        onDismiss()
                    } else {
                        showError = true
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAccent,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("age_gate_confirm_button")
            ) {
                Text(text = stringResource(R.string.age_gate_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.age_gate_cancel),
                    color = TextSecondary
                )
            }
        }
    )
}

@Composable
fun LockoutOverlay(remainingSeconds: Int) {
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val formattedTimer = "%02d:%02d".format(mins, secs)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF508090C))
            .clickable(enabled = false) {}
            .padding(28.dp)
            .testTag("lockout_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Surface(
                color = CrimsonDim,
                shape = CircleShape,
                border = BorderStroke(1.dp, CrimsonAccent),
                modifier = Modifier.size(72.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = CrimsonAccent,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }

            Text(
                text = stringResource(R.string.lockout_title),
                style = MaterialTheme.typography.headlineSmall,
                color = CrimsonAccent,
                textAlign = TextAlign.Center
            )

            Text(
                text = stringResource(R.string.lockout_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = TextSecondary,
                textAlign = TextAlign.Center
            )

            Surface(
                color = ObsidianSurface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.6f))
            ) {
                Text(
                    text = formattedTimer,
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    modifier = Modifier
                        .padding(horizontal = 32.dp, vertical = 16.dp)
                        .testTag("lockout_countdown_timer")
                )
            }
        }
    }
}

fun arenaAccentColor(level: Int): Color = when {
    level <= 3 -> SageCalm
    level <= 7 -> AmberFallacy
    else -> CrimsonAccent
}
