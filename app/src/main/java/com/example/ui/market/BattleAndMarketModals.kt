package com.example.ui.market

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.billing.BillingUiState
import com.example.data.colosseum.AxiomSource
import com.example.data.colosseum.BattlePersona
import com.example.data.colosseum.BattlePersonas
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.DefaultPhilosophicalOrders
import com.example.data.colosseum.MarketCatalog
import com.example.data.colosseum.MarketItem
import com.example.data.colosseum.MarketItemCategory
import com.example.data.colosseum.OrderEmblem
import com.example.data.colosseum.PhilosophicalOrder
import com.example.ui.SparringViewModel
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BattleSetupDialog(
    profile: ColosseumProfile,
    onStartBattle: (BattlePersona, AxiomSource, String?) -> Boolean,
    onDismiss: () -> Unit
) {
    var selectedPersonaId by rememberSaveable {
        mutableStateOf(BattlePersonas.random().id)
    }
    val persona = BattlePersonas.byId(selectedPersonaId)

    var axiomSource by rememberSaveable { mutableStateOf(AxiomSource.OPPONENT_CHOSEN) }
    var customAxiom by rememberSaveable { mutableStateOf("") }

    val quickSuggestions = listOf(
        "Moral rules are habits mistaken for cosmic law.",
        "Discipline outlasts motivation in every arena.",
        "Most consensus exists only to protect fragile egos."
    )

    val winCreditsPreview = if (profile.doubleCreditsTokens > 0) {
        SparringViewModel.BATTLE_WIN_CREDITS * 2
    } else {
        SparringViewModel.BATTLE_WIN_CREDITS
    }
    val canStart = axiomSource == AxiomSource.OPPONENT_CHOSEN || customAxiom.isNotBlank()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, CrimsonAccent.copy(alpha = 0.7f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 560.dp)
                .testTag("battle_setup_dialog")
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsKabaddi,
                            contentDescription = null,
                            tint = CrimsonAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "RANDOM PERSONA BATTLE",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                            Text(
                                text = "Free-to-Play • Win +$winCreditsPreview Credits",
                                style = MaterialTheme.typography.labelSmall,
                                color = AmberFallacy
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close battle setup",
                            tint = TextSecondary
                        )
                    }
                }

                // Randomly Selected Persona Card
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = persona.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${persona.archetype} • ${persona.rankLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrimsonAccent
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    selectedPersonaId = BattlePersonas.random(excludingId = persona.id).id
                                },
                                border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.7f)),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("reroll_persona_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Casino,
                                    contentDescription = null,
                                    tint = CrimsonAccent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Reroll",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CrimsonAccent
                                )
                            }
                        }

                        Text(
                            text = persona.styleSummary,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }

                Text(
                    text = "WHO SETS THE AXIOM?",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextSecondary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AxiomChoiceCard(
                        title = "Choose My Axiom",
                        subtitle = "You set the premise; opponent waits for your opening strike",
                        selected = axiomSource == AxiomSource.USER_CHOSEN,
                        onClick = { axiomSource = AxiomSource.USER_CHOSEN },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("axiom_source_user_button")
                    )

                    AxiomChoiceCard(
                        title = "Opponent Chooses",
                        subtitle = "${persona.name} picks the axiom & opens first",
                        selected = axiomSource == AxiomSource.OPPONENT_CHOSEN,
                        onClick = { axiomSource = AxiomSource.OPPONENT_CHOSEN },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("axiom_source_opponent_button")
                    )
                }

                if (axiomSource == AxiomSource.USER_CHOSEN) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customAxiom,
                            onValueChange = { customAxiom = it },
                            label = { Text("Your Battle Axiom", color = TextSecondary) },
                            placeholder = {
                                Text(
                                    text = "Enter a claim to debate (opponent waits until you strike)...",
                                    color = TextMuted,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CrimsonAccent,
                                unfocusedBorderColor = ObsidianBorder,
                                focusedContainerColor = ObsidianBg,
                                unfocusedContainerColor = ObsidianBg,
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("battle_custom_axiom_input")
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickSuggestions.forEach { sample ->
                                Surface(
                                    onClick = { customAxiom = sample },
                                    shape = RoundedCornerShape(8.dp),
                                    color = ObsidianBg,
                                    border = BorderStroke(1.dp, ObsidianBorder)
                                ) {
                                    Text(
                                        text = sample,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        Surface(
                            color = CobaltJudo.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, CobaltJudo.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = "Opening Rule: Because you chose the axiom, ${persona.name} will NOT start the conversation. You deliver the opening move.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                } else {
                    Surface(
                        color = ObsidianBg,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, ObsidianBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "${persona.name.uppercase()} SELECTED AXIOM:",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonAccent
                            )
                            Text(
                                text = "“${persona.signatureAxiom}”",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        onStartBattle(
                            persona,
                            axiomSource,
                            if (axiomSource == AxiomSource.USER_CHOSEN) customAxiom else null
                        )
                    },
                    enabled = canStart,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CrimsonAccent,
                        contentColor = ObsidianBg,
                        disabledContainerColor = ObsidianElevated,
                        disabledContentColor = TextMuted
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("start_battle_confirm_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canStart) {
                            "ENTER BATTLE VS ${persona.name.uppercase()}"
                        } else {
                            "ENTER AN AXIOM TO BEGIN"
                        },
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AxiomChoiceCard(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) CrimsonDim else ObsidianBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) CrimsonAccent else ObsidianBorder
        ),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) CrimsonAccent else TextPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

private enum class MarketFilterTab(val label: String) {
    ALL("All"),
    TITLES("Titles"),
    RELICS("Relics"),
    VAULT("Play Vault")
}

@Composable
fun MarketAndOrdersModal(
    profile: ColosseumProfile,
    arenaRulesLevel: Int,
    marketNotice: String?,
    onPurchaseItem: (MarketItem) -> Unit,
    onEquipTitle: (String?) -> Unit,
    onUseComposureTonic: () -> Unit,
    onFoundOrder: (String, String, OrderEmblem) -> Unit,
    onJoinOrder: (PhilosophicalOrder) -> Unit,
    onLeaveOrder: () -> Unit,
    onDismissNotice: () -> Unit,
    onDismiss: () -> Unit,
    billingState: BillingUiState = BillingUiState(),
    isShieldArmed: Boolean = false,
    isLensArmed: Boolean = false,
    onUseDialecticalShield: () -> Unit = {},
    onUseSocraticLens: () -> Unit = {},
    onPurchaseCredits100: () -> Unit = {},
    onPurchaseCredits500: () -> Unit = {},
    onPurchaseCredits1500: () -> Unit = {},
    onPurchaseMonthlyPass: () -> Unit = {}
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = ObsidianSurface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, AmberFallacy.copy(alpha = 0.65f)),
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
                .widthIn(max = 680.dp)
                .testTag("market_and_orders_modal")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = null,
                            tint = AmberFallacy,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = "AGORA MARKET & ORDERS",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Black,
                                color = TextPrimary
                            )
                            Text(
                                text = "Spend Battle Credits on titles, relics & philosophical Orders",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Surface(
                        color = AmberFallacy.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, AmberFallacy)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MonetizationOn,
                                contentDescription = null,
                                tint = AmberFallacy,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${profile.credits} CR",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black,
                                color = AmberFallacy,
                                modifier = Modifier.testTag("market_credits_balance")
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close Market",
                            tint = TextSecondary
                        )
                    }
                }

                marketNotice?.let { notice ->
                    Surface(
                        color = CrimsonDim,
                        border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onDismissNotice) {
                                Text("OK", color = CrimsonAccent, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = ObsidianBg,
                    contentColor = AmberFallacy,
                    divider = { HorizontalDivider(color = ObsidianBorder) }
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                text = "BLACK MARKET",
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab == 0) AmberFallacy else TextSecondary
                            )
                        },
                        modifier = Modifier.testTag("market_tab_agora")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Text(
                                text = "ORDERS (GUILDS)",
                                fontWeight = FontWeight.Bold,
                                color = if (selectedTab == 1) AmberFallacy else TextSecondary
                            )
                        },
                        modifier = Modifier.testTag("market_tab_orders")
                    )
                }

                if (selectedTab == 0) {
                    AgoraMarketList(
                        profile = profile,
                        arenaRulesLevel = arenaRulesLevel,
                        billingState = billingState,
                        isShieldArmed = isShieldArmed,
                        isLensArmed = isLensArmed,
                        onPurchaseItem = onPurchaseItem,
                        onEquipTitle = onEquipTitle,
                        onUseComposureTonic = onUseComposureTonic,
                        onUseDialecticalShield = onUseDialecticalShield,
                        onUseSocraticLens = onUseSocraticLens,
                        onPurchaseCredits100 = onPurchaseCredits100,
                        onPurchaseCredits500 = onPurchaseCredits500,
                        onPurchaseCredits1500 = onPurchaseCredits1500,
                        onPurchaseMonthlyPass = onPurchaseMonthlyPass,
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    PhilosophicalOrdersPane(
                        profile = profile,
                        onFoundOrder = onFoundOrder,
                        onJoinOrder = onJoinOrder,
                        onLeaveOrder = onLeaveOrder,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgoraMarketList(
    profile: ColosseumProfile,
    arenaRulesLevel: Int,
    billingState: BillingUiState,
    isShieldArmed: Boolean,
    isLensArmed: Boolean,
    onPurchaseItem: (MarketItem) -> Unit,
    onEquipTitle: (String?) -> Unit,
    onUseComposureTonic: () -> Unit,
    onUseDialecticalShield: () -> Unit,
    onUseSocraticLens: () -> Unit,
    onPurchaseCredits100: () -> Unit,
    onPurchaseCredits500: () -> Unit,
    onPurchaseCredits1500: () -> Unit,
    onPurchaseMonthlyPass: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(MarketFilterTab.ALL) }
    val isPassActive = billingState.isPassSubscribed || profile.isSubscribed

    val filteredItems = when (selectedFilter) {
        MarketFilterTab.ALL -> MarketCatalog.all
        MarketFilterTab.TITLES -> MarketCatalog.all.filter { it.category == MarketItemCategory.TITLE }
        MarketFilterTab.RELICS -> MarketCatalog.all.filter { it.category == MarketItemCategory.RELIC }
        MarketFilterTab.VAULT -> emptyList()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("agora_market_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pass_perk_banner") {
            Surface(
                color = if (isPassActive) AmberFallacy.copy(alpha = 0.14f) else ObsidianBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (isPassActive) AmberFallacy else CobaltJudo.copy(alpha = 0.55f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("market_pass_perk_banner")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (isPassActive) {
                                "SPARRING PASS ACTIVE"
                            } else {
                                "MONTHLY SPARRING PASS PERKS"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = if (isPassActive) AmberFallacy else CobaltJudo
                        )
                        Text(
                            text = "+25% Battle Credit wins • 50% off Order Founding (50 CR) • Full Crucible Access",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    if (!isPassActive) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onPurchaseMonthlyPass,
                            enabled = !billingState.isPurchasePending,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberFallacy,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("vault_buy_pass")
                        ) {
                            Text(
                                text = billingState.displayPassPrice,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }

        item(key = "active_relics_inventory") {
            Surface(
                color = ObsidianElevated,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "YOUR ACTIVE INVENTORY",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = AmberFallacy
                    )
                    Text(
                        text = "2x Ledgers: ${profile.doubleCreditsTokens} • XP Elixir Turns: ${profile.xpBoostTurns} • Rules Lv.$arenaRulesLevel/10",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onUseComposureTonic,
                            enabled = profile.composureTonics > 0 && arenaRulesLevel > 1,
                            border = BorderStroke(
                                1.dp,
                                if (profile.composureTonics > 0 && arenaRulesLevel > 1) SageCalm else ObsidianBorder
                            ),
                            modifier = Modifier.testTag("use_composure_tonic_button")
                        ) {
                            Text(
                                text = "Tonic (${profile.composureTonics})",
                                color = if (profile.composureTonics > 0 && arenaRulesLevel > 1) SageCalm else TextMuted,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onUseDialecticalShield,
                            enabled = !isShieldArmed && profile.dialecticalShields > 0,
                            border = BorderStroke(
                                1.dp,
                                if (isShieldArmed || profile.dialecticalShields > 0) CobaltJudo else ObsidianBorder
                            ),
                            modifier = Modifier.testTag("arm_dialectical_shield_button")
                        ) {
                            Text(
                                text = if (isShieldArmed) {
                                    "Shield ARMED"
                                } else {
                                    "Arm Shield (${profile.dialecticalShields})"
                                },
                                color = if (isShieldArmed || profile.dialecticalShields > 0) CobaltJudo else TextMuted,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        OutlinedButton(
                            onClick = onUseSocraticLens,
                            enabled = !isLensArmed && profile.insightTokens > 0,
                            border = BorderStroke(
                                1.dp,
                                if (isLensArmed || profile.insightTokens > 0) AmberFallacy else ObsidianBorder
                            ),
                            modifier = Modifier.testTag("arm_socratic_lens_button")
                        ) {
                            Text(
                                text = if (isLensArmed) {
                                    "Lens ARMED (+2)"
                                } else {
                                    "Arm Lens (${profile.insightTokens})"
                                },
                                color = if (isLensArmed || profile.insightTokens > 0) AmberFallacy else TextMuted,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item(key = "market_filter_row") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MarketFilterTab.entries.forEach { tab ->
                    val selected = selectedFilter == tab
                    val tag = when (tab) {
                        MarketFilterTab.ALL -> "market_filter_all"
                        MarketFilterTab.TITLES -> "market_filter_titles"
                        MarketFilterTab.RELICS -> "market_filter_relics"
                        MarketFilterTab.VAULT -> "market_filter_vault"
                    }
                    Surface(
                        onClick = { selectedFilter = tab },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) AmberFallacy.copy(alpha = 0.2f) else ObsidianBg,
                        border = BorderStroke(
                            1.dp,
                            if (selected) AmberFallacy else ObsidianBorder
                        ),
                        modifier = Modifier.testTag(tag)
                    ) {
                        Text(
                            text = tab.label.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) AmberFallacy else TextSecondary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        items(filteredItems, key = { it.id }) { item ->
            val owned = !item.isConsumable && item.id in profile.ownedMarketItemIds
            val equipped = !item.isConsumable && profile.equippedTitle == item.badgeText
            val canAfford = profile.credits >= item.priceCredits

            Card(
                colors = CardDefaults.cardColors(containerColor = ObsidianBg),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(
                    1.dp,
                    if (equipped) AmberFallacy else ObsidianBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("market_item_${item.id}")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = TextPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = AmberFallacy.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = item.category.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AmberFallacy,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = item.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    if (owned) {
                        OutlinedButton(
                            onClick = {
                                onEquipTitle(if (equipped) null else item.badgeText)
                            },
                            border = BorderStroke(1.dp, if (equipped) AmberFallacy else CrimsonAccent),
                            modifier = Modifier.testTag("equip_market_item_${item.id}")
                        ) {
                            Text(
                                text = if (equipped) "Equipped" else "Equip",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (equipped) AmberFallacy else CrimsonAccent
                            )
                        }
                    } else {
                        Button(
                            onClick = { onPurchaseItem(item) },
                            enabled = canAfford,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberFallacy,
                                contentColor = ObsidianBg,
                                disabledContainerColor = ObsidianElevated,
                                disabledContentColor = TextMuted
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("buy_market_item_${item.id}")
                        ) {
                            Text(
                                text = "${item.priceCredits} CR",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }

        if (selectedFilter == MarketFilterTab.ALL || selectedFilter == MarketFilterTab.VAULT) {
            item(key = "play_vault_bundles") {
                Surface(
                    color = ObsidianElevated,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, CobaltJudo.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("play_vault_bundles_section")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "CREDIT VAULT (GOOGLE PLAY)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = CobaltJudo
                        )
                        Text(
                            text = "Top up Battle Credits directly through Google Play Billing to forge Orders, equip Sovereign titles, or stock tactical relics.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPurchaseCredits100,
                                enabled = !billingState.isPurchasePending,
                                border = BorderStroke(1.dp, ObsidianBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_buy_100")
                            ) {
                                Text(
                                    text = "+100 CR • ${billingState.display100Price}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary
                                )
                            }
                            OutlinedButton(
                                onClick = onPurchaseCredits500,
                                enabled = !billingState.isPurchasePending,
                                border = BorderStroke(1.dp, CobaltJudo),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("vault_buy_500")
                            ) {
                                Text(
                                    text = "+500 CR • ${billingState.display500Price}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CobaltJudo,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Button(
                            onClick = onPurchaseCredits1500,
                            enabled = !billingState.isPurchasePending,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AmberFallacy,
                                contentColor = ObsidianBg
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("vault_buy_1500")
                        ) {
                            Text(
                                text = "SOVEREIGN VAULT: +1,500 CR • ${billingState.display1500Price}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhilosophicalOrdersPane(
    profile: ColosseumProfile,
    onFoundOrder: (String, String, OrderEmblem) -> Unit,
    onJoinOrder: (PhilosophicalOrder) -> Unit,
    onLeaveOrder: () -> Unit,
    modifier: Modifier = Modifier
) {
    var orderNameInput by rememberSaveable { mutableStateOf("") }
    var orderMottoInput by rememberSaveable { mutableStateOf("") }
    var selectedEmblem by rememberSaveable { mutableStateOf(OrderEmblem.STOIC_PILLAR) }
    val foundCost = profile.effectiveFoundOrderCost
    val canAffordFound = profile.credits >= foundCost
    val canAffordJoin = profile.credits >= DefaultPhilosophicalOrders.JOIN_ORDER_COST_CREDITS

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        profile.currentOrder?.let { order ->
            item(key = "active_order_card") {
                Surface(
                    color = CrimsonDim.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, CrimsonAccent),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("current_order_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = iconForEmblem(order.emblem),
                                    contentDescription = null,
                                    tint = AmberFallacy,
                                    modifier = Modifier.size(26.dp)
                                )
                                Column {
                                    Text(
                                        text = order.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Black,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = "${order.emblem.label} • Founder: ${order.founderName}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberFallacy
                                    )
                                }
                            }
                            TextButton(
                                onClick = onLeaveOrder,
                                modifier = Modifier.testTag("leave_order_button")
                            ) {
                                Text("Leave", color = TextSecondary)
                            }
                        }

                        Text(
                            text = "“${order.motto}”",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "Members: ${order.memberCount}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Order Victories: ${order.treasuryWins}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SageCalm,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        item(key = "found_order_form") {
            Surface(
                color = ObsidianBg,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = AmberFallacy,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "ESTABLISH AN ORDER (GUILD)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Black,
                                color = AmberFallacy
                            )
                        }
                        Text(
                            text = if (profile.isSubscribed) "$foundCost CR (50% Pass)" else "$foundCost CR",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Black,
                            color = if (canAffordFound) AmberFallacy else TextMuted
                        )
                    }

                    Text(
                        text = "Establish your own school of thought with Battle Credits. Your Order crest tracks your victories.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = orderNameInput,
                        onValueChange = { orderNameInput = it },
                        label = { Text("Order Name", color = TextSecondary) },
                        placeholder = { Text("e.g., Order of Obsidian Reason", color = TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AmberFallacy,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("found_order_name_input")
                    )

                    OutlinedTextField(
                        value = orderMottoInput,
                        onValueChange = { orderMottoInput = it },
                        label = { Text("Creed Motto", color = TextSecondary) },
                        placeholder = { Text("e.g., Spare no weak premise.", color = TextMuted) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = AmberFallacy,
                            unfocusedBorderColor = ObsidianBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("found_order_motto_input")
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrderEmblem.entries.forEach { emblem ->
                            val selected = selectedEmblem == emblem
                            Surface(
                                onClick = { selectedEmblem = emblem },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) AmberFallacy.copy(alpha = 0.2f) else ObsidianElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) AmberFallacy else ObsidianBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = iconForEmblem(emblem),
                                        contentDescription = null,
                                        tint = if (selected) AmberFallacy else TextSecondary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = emblem.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) AmberFallacy else TextSecondary
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            onFoundOrder(orderNameInput, orderMottoInput, selectedEmblem)
                        },
                        enabled = canAffordFound && orderNameInput.trim().length >= 3 && orderMottoInput.trim().length >= 4,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AmberFallacy,
                            contentColor = ObsidianBg,
                            disabledContainerColor = ObsidianElevated,
                            disabledContentColor = TextMuted
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("found_order_submit_button")
                    ) {
                        Text(
                            text = if (canAffordFound) {
                                "ESTABLISH ORDER • $foundCost CR"
                            } else {
                                "NEED $foundCost CREDITS TO ESTABLISH"
                            },
                            fontWeight = FontWeight.Black
                        )
                    }
                }
            }
        }

        item(key = "existing_orders_header") {
            Text(
                text = "JOIN AN EXISTING ORDER (${DefaultPhilosophicalOrders.JOIN_ORDER_COST_CREDITS} CR)",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TextSecondary
            )
        }

        items(DefaultPhilosophicalOrders.all, key = { it.id }) { presetOrder ->
            val isMember = profile.currentOrder?.id == presetOrder.id
            Surface(
                color = ObsidianBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (isMember) SageCalm else ObsidianBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = iconForEmblem(presetOrder.emblem),
                        contentDescription = null,
                        tint = AmberFallacy,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = presetOrder.name,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary
                        )
                        Text(
                            text = presetOrder.motto,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "${presetOrder.memberCount} members • ${presetOrder.treasuryWins} wins",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }

                    if (isMember) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Member",
                            tint = SageCalm,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        OutlinedButton(
                            onClick = { onJoinOrder(presetOrder) },
                            enabled = canAffordJoin,
                            border = BorderStroke(1.dp, if (canAffordJoin) CrimsonAccent else ObsidianBorder),
                            modifier = Modifier.testTag("join_order_${presetOrder.id}")
                        ) {
                            Text(
                                text = "${DefaultPhilosophicalOrders.JOIN_ORDER_COST_CREDITS} CR",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (canAffordJoin) CrimsonAccent else TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun iconForEmblem(emblem: OrderEmblem): ImageVector = when (emblem) {
    OrderEmblem.STOIC_PILLAR -> Icons.Filled.AccountBalance
    OrderEmblem.CYNIC_LANTERN -> Icons.Filled.Lightbulb
    OrderEmblem.NIETZSCHEAN_HAMMER -> Icons.Filled.Construction
    OrderEmblem.JUDO_BLADE -> Icons.Filled.AutoAwesome
}
