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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.VolumeUp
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
import com.example.R
import com.example.data.ai.DialProfiles
import com.example.data.ai.MarmaladeModelFamily
import com.example.data.ai.NarcistosMode
import com.example.data.ai.VoicePresets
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
                        text = "Model: ${uiState.marmaladeModelFamily.displayName}",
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
    onMarmaladeModelSelected: (MarmaladeModelFamily) -> Unit,
    onVoicePresetSelected: (String) -> Unit,
    onVoiceSelected: (String?) -> Unit,
    onTestVoice: () -> Unit,
    onRefreshVoiceEngine: () -> Unit,
    onOpenTtsSettings: () -> Unit,
    onUnlockCruciblePlay: () -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenMarket: () -> Unit,
    onResetThread: () -> Unit,
    onClose: () -> Unit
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

        // Free-to-Play Profile, Credits & One-Time Crucible Access Card (Google Play)
        val profile = uiState.colosseumProfile
        val billing = uiState.billingState
        val hasCrucible = profile.hasCrucibleAccess
        Surface(
            color = ObsidianElevated,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.5.dp, if (hasCrucible) CrimsonAccent else ObsidianBorder)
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
                            hasCrucibleAccess = hasCrucible,
                            size = 48.dp
                        )
                        Column {
                            Text(
                                text = "Free-to-Play • ${profile.credits} Credits",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Text(
                                text = "Lv.${profile.level}/20 • ${profile.rankTitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (profile.isInvictus) CrimsonAccent else TextSecondary
                            )
                            Text(
                                text = profile.currentOrder?.let { "Order: ${it.name}" }
                                    ?: "No Philosophical Order joined yet",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (hasCrucible) CrimsonDim else ObsidianBg,
                        border = BorderStroke(1.dp, if (hasCrucible) CrimsonAccent else ObsidianBorder)
                    ) {
                        Text(
                            text = stringResource(
                                if (hasCrucible) R.string.billing_active_badge else R.string.billing_free_badge
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (hasCrucible) CrimsonAccent else TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Text(
                    text = if (hasCrucible) {
                        "The Crucible is permanently unlocked via Google Play. All Chambers, Axiom Board publishing, and Invictus ranks are open."
                    } else {
                        "Cynical Sage, Random Battles, Market, and Orders are Free to Play. Unlock The Crucible once for ${billing.displayPrice} via Google Play (no subscriptions)."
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (hasCrucible) {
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
                                    "Unlock Crucible • ${billing.displayPrice}"
                                },
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        OutlinedButton(
                            onClick = onRestorePurchases,
                            border = BorderStroke(1.dp, ObsidianBorder),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("restore_purchases_button")
                        ) {
                            Text(
                                text = "Restore",
                                color = TextPrimary,
                                style = MaterialTheme.typography.labelMedium
                            )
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

                // Marmalade TTS Engine Status + Fallback Action
                val voiceState = uiState.voiceState
                Surface(
                    color = ObsidianBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        1.dp,
                        if (voiceState.isUsingMarmalade) SageCalm.copy(alpha = 0.5f) else AmberFallacy.copy(alpha = 0.45f)
                    ),
                    modifier = Modifier.testTag("marmalade_engine_status_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = if (voiceState.isUsingMarmalade) {
                                "Marmalade TTS Engine Active"
                            } else if (voiceState.isMarmaladeInstalled) {
                                "Marmalade Detected — Using System Fallback"
                            } else {
                                "Fallback: System TTS (Marmalade Not Installed)"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (voiceState.isUsingMarmalade) SageCalm else AmberFallacy
                        )
                        Text(
                            text = if (voiceState.isUsingMarmalade) {
                                "Routing speech directly through app.marmalade.tts for Kitten Nano, Kokoro TTS, and Pocket TTS synthesis."
                            } else {
                                "Install or enable Marmalade TTS in Android Text-to-Speech settings to unlock Kitten Nano, Kokoro TTS, and Pocket TTS models."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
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
                    text = "Marmalade Voice Model",
                    style = MaterialTheme.typography.labelMedium,
                    color = CobaltJudo
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MarmaladeModelFamily.entries.forEach { family ->
                        val selected = uiState.marmaladeModelFamily == family
                        Surface(
                            onClick = { onMarmaladeModelSelected(family) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) CobaltJudo.copy(alpha = 0.16f) else ObsidianBg,
                            border = BorderStroke(
                                1.dp,
                                if (selected) CobaltJudo else ObsidianBorder
                            ),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("marmalade_model_${family.name.lowercase()}")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                                Text(
                                    text = family.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) CobaltJudo else TextPrimary
                                )
                                Text(
                                    text = family.description,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = ObsidianBorder)

                Text(
                    text = "Persona Voices (Marmalade Model & Accent)",
                    style = MaterialTheme.typography.labelMedium,
                    color = CobaltJudo
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VoicePresets.all.forEach { preset ->
                        val isSelected = uiState.preferredVoicePresetId == preset.id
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

                if (uiState.voiceState.availableVoices.isNotEmpty()) {
                    HorizontalDivider(color = ObsidianBorder)
                    Text(
                        text = if (uiState.voiceState.isUsingMarmalade) {
                            "Marmalade Installed Voice Override"
                        } else {
                            "Installed Engine Voice Override"
                        },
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
