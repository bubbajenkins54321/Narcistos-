package com.example.ui.colosseum

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.billing.BillingUiState
import com.example.data.colosseum.AxiomChallenge
import com.example.data.colosseum.BadgeEvolutionTier
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.ColosseumRanks
import com.example.data.colosseum.ColosseumRoom
import com.example.data.colosseum.ColosseumRooms
import com.example.data.colosseum.DefaultAxiomChallenges
import com.example.ui.theme.AmberFallacy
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

private enum class ColosseumLobbySubTab(val title: String) {
    CHAMBERS("Chambers (1v1)"),
    AXIOM_BOARD("Open Axiom Board"),
    INVICTUS_RANKS("Ranks (1–20)")
}

@Composable
fun ColosseumScreen(
    profile: ColosseumProfile,
    billingState: BillingUiState = BillingUiState(),
    onStartDuel: (ColosseumRoom, String?) -> Unit,
    onUnlockCruciblePlay: () -> Unit = {},
    onRestorePurchases: () -> Unit = {},
    onOpenRandomBattle: () -> Unit = {},
    onOpenMarket: () -> Unit = {},
    onSubmitAxiom: (String) -> Boolean,
    onUpdateUsername: (String) -> Unit,
    onBackToChat: () -> Unit,
    noticeText: String? = null,
    onDismissNotice: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler {
        onBackToChat()
    }

    var selectedSubTab by rememberSaveable { mutableIntStateOf(0) }
    var showSubmitAxiomDialog by rememberSaveable { mutableStateOf(false) }
    var showEditUsernameDialog by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBg, Color(0xFF130E14), ObsidianBg)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            ColosseumTopAppBar(
                profile = profile,
                onBack = onBackToChat,
                onOpenMarket = onOpenMarket
            )

            AnimatedVisibility(visible = noticeText != null) {
                noticeText?.let { msg ->
                    Surface(
                        color = CrimsonDim,
                        border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = onDismissNotice,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss notice",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (!profile.hasCrucibleAccess) {
                CruciblePlayAccessGate(
                    profile = profile,
                    billingState = billingState,
                    onUnlockCruciblePlay = onUnlockCruciblePlay,
                    onRestorePurchases = onRestorePurchases,
                    onOpenRandomBattle = onOpenRandomBattle,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    item(key = "gladiator_honor_card") {
                        GladiatorHonorCard(
                            profile = profile,
                            onEditUsername = { showEditUsernameDialog = true },
                            onOpenMarket = onOpenMarket
                        )
                    }

                    item(key = "lobby_subtabs") {
                        ScrollableTabRow(
                            selectedTabIndex = selectedSubTab,
                            containerColor = ObsidianSurface,
                            contentColor = CrimsonAccent,
                            edgePadding = 16.dp,
                            divider = { HorizontalDivider(color = ObsidianBorder) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 840.dp)
                        ) {
                            ColosseumLobbySubTab.entries.forEachIndexed { index, tab ->
                                Tab(
                                    selected = selectedSubTab == index,
                                    onClick = { selectedSubTab = index },
                                    text = {
                                        Text(
                                            text = tab.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selectedSubTab == index) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedSubTab == index) CrimsonAccent else TextSecondary
                                        )
                                    },
                                    modifier = Modifier.testTag("colosseum_subtab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    when (ColosseumLobbySubTab.entries[selectedSubTab]) {
                        ColosseumLobbySubTab.CHAMBERS -> {
                            item(key = "chambers_heading") {
                                SectionHeader(
                                    title = "THE CRUCIBLE CHAMBERS",
                                    subtitle = "All 6 dialectic chambers unlocked via Google Play"
                                )
                            }
                            items(ColosseumRooms.all, key = { it.id }) { room ->
                                RoomCard(
                                    room = room,
                                    onEnterRoom = { onStartDuel(room, null) }
                                )
                            }
                        }

                        ColosseumLobbySubTab.AXIOM_BOARD -> {
                            item(key = "axiom_board_header") {
                                AxiomBoardHeader(
                                    onOpenSubmitDialog = { showSubmitAxiomDialog = true }
                                )
                            }

                            val combinedAxioms = profile.customAxioms + DefaultAxiomChallenges.initial
                            items(combinedAxioms, key = { it.id }) { axiom ->
                                AxiomChallengeCard(
                                    axiom = axiom,
                                    onChallenge = {
                                        val targetRoom = ColosseumRooms.all.first()
                                        onStartDuel(targetRoom, axiom.axiom)
                                    }
                                )
                            }
                        }

                        ColosseumLobbySubTab.INVICTUS_RANKS -> {
                            item(key = "ranks_ladder_header") {
                                SectionHeader(
                                    title = "THE 20 RANKS OF REASON",
                                    subtitle = "Ascend from Auxiliary Recruit (Lv.1) to Invictus (Lv.20) through victorious dialectic"
                                )
                            }
                            items((1..20).toList(), key = { it }) { level ->
                                RankLadderItem(
                                    level = level,
                                    currentLevel = profile.level
                                )
                            }
                        }
                    }
                }
            }
        }

        if (showSubmitAxiomDialog) {
            SubmitAxiomDialog(
                onSubmit = {
                    val success = onSubmitAxiom(it)
                    if (success) showSubmitAxiomDialog = false
                },
                onDismiss = { showSubmitAxiomDialog = false }
            )
        }

        if (showEditUsernameDialog) {
            EditUsernameDialog(
                currentUsername = profile.username,
                onConfirm = {
                    onUpdateUsername(it)
                    showEditUsernameDialog = false
                },
                onDismiss = { showEditUsernameDialog = false }
            )
        }
    }
}

@Composable
private fun CruciblePlayAccessGate(
    profile: ColosseumProfile,
    billingState: BillingUiState,
    onUnlockCruciblePlay: () -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenRandomBattle: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, CrimsonAccent.copy(alpha = 0.75f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .testTag("crucible_paywall_gate")
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CrimsonDim,
                        border = BorderStroke(1.dp, CrimsonAccent),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = null,
                                tint = CrimsonAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column {
                        Text(
                            text = "THE CRUCIBLE • GOOGLE PLAY UNLOCK",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Black,
                            color = TextPrimary
                        )
                        Text(
                            text = "${billingState.displayPrice} • One-Time Unlock via Google Play (No Subscriptions)",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberFallacy
                        )
                    }
                }

                Text(
                    text = "Cynical Sage sparring, Live Voice, Random Persona Battles, Credits, the Black Market, and Philosophical Orders are 100% Free to Play. Unlock The Crucible once through Google Play to enter all 6 themed Championship Chambers, publish custom Axioms, and climb the Invictus ladder.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )

                Surface(
                    color = ObsidianBg,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "INCLUDED IN THE CRUCIBLE:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = CrimsonAccent
                        )
                        Text(
                            text = "• All 6 Curated Dialectic Chambers & The High Council Sanctum\n• Publish custom Axioms onto the Crucible Board\n• Full Level 1–20 Invictus Rank & Crest Ladder\n• Zero recurring subscriptions — pay once via Google Play",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }

                billingState.statusMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonAccent
                    )
                }

                Button(
                    onClick = onUnlockCruciblePlay,
                    enabled = !billingState.isPurchasePending,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonAccent,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("unlock_crucible_play_button")
                ) {
                    Text(
                        text = if (billingState.isPurchasePending) {
                            "Purchase Pending…"
                        } else {
                            "UNLOCK THE CRUCIBLE • ${billingState.displayPrice}"
                        },
                        fontWeight = FontWeight.Black
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRestorePurchases,
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("restore_crucible_button")
                    ) {
                        Text("Restore Purchase", color = TextPrimary, style = MaterialTheme.typography.labelSmall)
                    }

                    OutlinedButton(
                        onClick = onOpenRandomBattle,
                        border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("gate_free_battle_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = AmberFallacy,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Free Battle (${profile.credits} CR)", color = AmberFallacy, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun ColosseumTopAppBar(
    profile: ColosseumProfile,
    onBack: () -> Unit,
    onOpenMarket: () -> Unit
) {
    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("colosseum_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Return to mentor sparring",
                        tint = TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Column {
                    Text(
                        text = "THE CRUCIBLE",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Black,
                        color = TextPrimary
                    )
                    Text(
                        text = "Cynical Sage Dialectic Chambers",
                        style = MaterialTheme.typography.labelSmall,
                        color = CrimsonAccent
                    )
                }
            }

            Surface(
                onClick = onOpenMarket,
                shape = RoundedCornerShape(20.dp),
                color = AmberFallacy.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AmberFallacy),
                modifier = Modifier.testTag("colosseum_market_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MonetizationOn,
                        contentDescription = null,
                        tint = AmberFallacy,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${profile.credits} CR",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = AmberFallacy
                    )
                }
            }
        }
    }
}

@Composable
private fun GladiatorHonorCard(
    profile: ColosseumProfile,
    onEditUsername: () -> Unit,
    onOpenMarket: () -> Unit
) {
    val evolution = profile.badgeEvolutionTier

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, profile.badgeBorderColor),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("gladiator_honor_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    UserProgressionCrest(
                        level = profile.level,
                        hasCrucibleAccess = profile.hasCrucibleAccess,
                        size = 62.dp
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = profile.username,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = onEditUsername,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Edit,
                                    contentDescription = "Edit username",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CrimsonAccent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = ObsidianBg,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = profile.badgeOfHonorText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Black,
                                        color = ObsidianBg
                                    )
                                }
                            }

                            profile.currentOrder?.let { order ->
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = ObsidianElevated,
                                    border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = order.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberFallacy,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                OutlinedButton(
                    onClick = onOpenMarket,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AmberFallacy),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = AmberFallacy)
                ) {
                    Text(
                        text = "${profile.credits} CR",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider(color = ObsidianBorder)

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "LEVEL ${profile.level}/20 • ${profile.rankTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (profile.isInvictus) evolution.primaryColor else TextPrimary
                        )
                        if (profile.isInvictus) {
                            Text(
                                text = "SUPREME RANK ACHIEVED: Invictus",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = evolution.primaryColor
                            )
                        }
                    }
                    Text(
                        text = "${profile.wins}W - ${profile.losses}L",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextSecondary
                    )
                }

                LinearProgressIndicator(
                    progress = { profile.progressPercent },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = evolution.primaryColor,
                    trackColor = ObsidianElevated
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (profile.isInvictus) {
                            "Max Level Reached (Invictus)"
                        } else {
                            "${profile.xp} / ${profile.nextLevelXp} XP"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = if (profile.isInvictus) {
                            "Rank 20 / 20"
                        } else {
                            "Next: Lv.${profile.level + 1} (${ColosseumRanks.rankTitleForLevel(profile.level + 1)})"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                HorizontalDivider(color = ObsidianBorder.copy(alpha = 0.6f))
                LevelMilestoneTrack(currentLevel = profile.level)
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, subtitle: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Black,
            color = CrimsonAccent
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun RoomCard(
    room: ColosseumRoom,
    onEnterRoom: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .testTag("colosseum_room_${room.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = room.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Whatshot,
                        contentDescription = null,
                        tint = CrimsonAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${room.activeFighters} bouts logged",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Text(
                text = room.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = CrimsonAccent
            )

            Surface(
                color = ObsidianBg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = "CORE TOPIC:",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = room.topic,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Resident: ${room.defaultOpponentName}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )

                Button(
                    onClick = onEnterRoom,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonAccent,
                        contentColor = ObsidianBg
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("enter_match_button_${room.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SportsKabaddi,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Enter 1-on-1 Match",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun AxiomBoardHeader(
    onOpenSubmitDialog: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "OPEN AXIOM BOARD",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Black,
                    color = CrimsonAccent
                )
                Text(
                    text = "Challenge classic philosophical axioms or publish your own.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Button(
                onClick = onOpenSubmitDialog,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAccent,
                    contentColor = ObsidianBg
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("submit_axiom_board_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "+ SUBMIT AXIOM",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AxiomChallengeCard(
    axiom: AxiomChallenge,
    onChallenge: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ObsidianBorder),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = axiom.authorUsername,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    InlineUserRankBadge(level = axiom.authorLevel)
                }

                Text(
                    text = "${axiom.challengesCount} fought",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Surface(
                color = ObsidianBg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.FormatQuote,
                        contentDescription = null,
                        tint = CrimsonAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = axiom.axiom,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Button(
                    onClick = onChallenge,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonDim,
                        contentColor = CrimsonAccent
                    ),
                    border = BorderStroke(1.dp, CrimsonAccent),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("challenge_axiom_button_${axiom.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.SportsKabaddi,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Challenge This Axiom",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun RankLadderItem(
    level: Int,
    currentLevel: Int
) {
    val isCurrent = level == currentLevel
    val isPast = level < currentLevel
    val isInvictus = level == 20
    val title = ColosseumRanks.rankTitleForLevel(level)
    val evolution = BadgeEvolutionTier.forLevel(level)

    Surface(
        color = when {
            isCurrent -> evolution.glowColor
            isPast -> ObsidianSurface.copy(alpha = 0.55f)
            else -> ObsidianSurface
        },
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = if (isCurrent) 1.5.dp else 1.dp,
            color = when {
                isCurrent -> evolution.primaryColor
                isInvictus -> evolution.primaryColor.copy(alpha = 0.7f)
                else -> ObsidianBorder
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 840.dp)
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .testTag("rank_ladder_item_$level")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (isCurrent || isInvictus) evolution.primaryColor else evolution.glowColor,
                    border = BorderStroke(1.dp, evolution.primaryColor),
                    modifier = Modifier.size(34.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = badgeIconForLevel(level),
                            contentDescription = null,
                            tint = if (isCurrent || isInvictus) ObsidianBg else evolution.primaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column {
                    Text(
                        text = "Lv.$level • $title",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (isCurrent || isInvictus) FontWeight.Bold else FontWeight.Medium,
                        color = if (isCurrent || isInvictus) evolution.primaryColor else TextPrimary
                    )
                    Text(
                        text = if (isInvictus) {
                            "Supreme Rank of The Crucible • ${evolution.tierName}"
                        } else {
                            evolution.tierName
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isInvictus) evolution.primaryColor else TextMuted
                    )
                }
            }

            if (isCurrent) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = evolution.primaryColor
                ) {
                    Text(
                        text = "CURRENT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Black,
                        color = ObsidianBg,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            } else if (isPast) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Unlocked",
                    tint = evolution.primaryColor.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun SubmitAxiomDialog(
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var axiomInput by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = "Submit Crucible Axiom",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Enter a bold philosophical premise or axiom to post on your Crucible Axiom Board.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = axiomInput,
                    onValueChange = { axiomInput = it },
                    placeholder = {
                        Text(
                            "e.g., Determinism obliterates moral blame...",
                            color = TextMuted,
                            style = MaterialTheme.typography.bodySmall
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonAccent,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .testTag("dialog_axiom_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (axiomInput.isNotBlank()) {
                        onSubmit(axiomInput)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAccent,
                    contentColor = ObsidianBg
                ),
                modifier = Modifier.testTag("confirm_submit_axiom_button")
            ) {
                Text("Publish Axiom", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
private fun EditUsernameDialog(
    currentUsername: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var newName by rememberSaveable { mutableStateOf(currentUsername) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ObsidianSurface,
        title = {
            Text(
                text = "Edit Challenger Name",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
        },
        text = {
            OutlinedTextField(
                value = newName,
                onValueChange = { newName = it },
                label = { Text("Challenger Name", color = TextSecondary) },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CrimsonAccent,
                    unfocusedBorderColor = ObsidianBorder,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    if (newName.isNotBlank()) onConfirm(newName.trim())
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonAccent,
                    contentColor = ObsidianBg
                )
            ) {
                Text("Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
