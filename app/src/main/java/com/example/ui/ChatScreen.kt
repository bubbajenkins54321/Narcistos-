package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SportsKabaddi
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import com.example.data.ai.PhilosophicalArchetype
import com.example.data.local.DebateSessionEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.ai.DialProfiles
import com.example.data.ai.NarcistosMode
import com.example.data.ai.VoicePresets
import com.example.data.colosseum.MainNavigationTab
import com.example.ui.colosseum.ColosseumDuelScreen
import com.example.ui.colosseum.ColosseumScreen
import com.example.ui.colosseum.CompactUserBadgePill
import com.example.ui.market.BattleSetupDialog
import com.example.ui.market.MarketAndOrdersModal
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

private enum class PendingVoiceAction {
    NONE,
    MIC_TOGGLE,
    LIVE_TOGGLE,
    INTERRUPT_AND_LISTEN
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(viewModel: SparringViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPlayPurchases()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val unlockCrucibleAction: () -> Unit = {
        context.findActivity()?.let { activity ->
            viewModel.unlockCrucibleAccess(activity)
        }
    }

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()
    BackHandler(enabled = drawerState.isOpen) {
        coroutineScope.launch { drawerState.close() }
    }

    var inputText by rememberSaveable { mutableStateOf("") }
    var showSettingsSheet by rememberSaveable { mutableStateOf(false) }
    var showArenaRulesModal by rememberSaveable { mutableStateOf(false) }
    var showAgeGateDialog by rememberSaveable { mutableStateOf(false) }
    var showBattleSetupDialog by rememberSaveable { mutableStateOf(false) }
    var showMarketAndOrdersModal by rememberSaveable { mutableStateOf(false) }
    var showVoicePickerDialog by rememberSaveable { mutableStateOf(false) }
    var showPrivacyInfoDialog by rememberSaveable { mutableStateOf(false) }
    var micPermissionError by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingVoiceAction by rememberSaveable { mutableStateOf(PendingVoiceAction.NONE) }

    val micDeniedMsg = stringResource(R.string.error_mic_permission)
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingVoiceAction
        pendingVoiceAction = PendingVoiceAction.NONE
        if (granted) {
            micPermissionError = null
            when (action) {
                PendingVoiceAction.MIC_TOGGLE -> viewModel.toggleVoiceListening()
                PendingVoiceAction.LIVE_TOGGLE -> viewModel.toggleLiveConversation()
                PendingVoiceAction.INTERRUPT_AND_LISTEN -> viewModel.interruptAndListen()
                PendingVoiceAction.NONE -> viewModel.toggleVoiceListening()
            }
        } else {
            micPermissionError = micDeniedMsg
        }
    }

    val runWithMicPermission: (PendingVoiceAction, () -> Unit) -> Unit = { action, block ->
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            micPermissionError = null
            block()
        } else {
            pendingVoiceAction = action
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val handleMicClick: () -> Unit = {
        runWithMicPermission(PendingVoiceAction.MIC_TOGGLE) {
            viewModel.toggleVoiceListening()
        }
    }

    val handleLiveToggleClick: () -> Unit = {
        if (uiState.isLiveConversationActive) {
            viewModel.stopLiveConversation()
        } else {
            runWithMicPermission(PendingVoiceAction.LIVE_TOGGLE) {
                viewModel.startLiveConversation()
            }
        }
    }

    val handleInterruptClick: () -> Unit = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            micPermissionError = null
            viewModel.interruptAndListen()
        } else {
            viewModel.stopSpeaking()
            pendingVoiceAction = PendingVoiceAction.INTERRUPT_AND_LISTEN
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val handleUnfilteredToggle: (Boolean) -> Unit = { enable ->
        if (enable && !uiState.ageVerified18Plus) {
            showAgeGateDialog = true
        } else {
            viewModel.setUnfilteredLanguage(enable)
        }
    }

    val listState = rememberLazyListState()
    LaunchedEffect(uiState.messages.size, uiState.aiTurnState) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianBg, Color(0xFF0E1118), ObsidianBg)
                )
            )
    ) {
        if (uiState.activeDuel != null) {
            ColosseumDuelScreen(
                duelState = uiState.activeDuel!!,
                profile = uiState.colosseumProfile,
                onSendArgument = viewModel::sendDuelArgument,
                onExitDuel = viewModel::exitDuel
            )
        } else if (uiState.currentMainTab == MainNavigationTab.COLOSSEUM) {
            ColosseumScreen(
                profile = uiState.colosseumProfile,
                billingState = uiState.billingState,
                onStartDuel = viewModel::startDuel,
                onUnlockCruciblePlay = unlockCrucibleAction,
                onRestorePurchases = viewModel::restorePlayPurchases,
                onOpenRandomBattle = { showBattleSetupDialog = true },
                onOpenMarket = { showMarketAndOrdersModal = true },
                onSubmitAxiom = viewModel::submitAxiomChallenge,
                onUpdateUsername = viewModel::setColosseumUsername,
                onBackToChat = { viewModel.selectMainTab(MainNavigationTab.MENTOR_CHAT) },
                noticeText = uiState.axiomNotice,
                onDismissNotice = viewModel::dismissAxiomNotice
            )
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                gesturesEnabled = !uiState.isLockedOut,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = ObsidianSurface,
                        drawerContentColor = TextPrimary,
                        modifier = Modifier.widthIn(max = 330.dp)
                    ) {
                        DebateHistoryDrawerContent(
                            sessions = uiState.sessions,
                            activeSessionId = uiState.messages.firstOrNull()?.sessionId,
                            onNewSession = {
                                coroutineScope.launch { drawerState.close() }
                                viewModel.startNewDebateSession()
                            },
                            onSelectSession = { sessionId ->
                                coroutineScope.launch { drawerState.close() }
                                viewModel.switchSession(sessionId)
                            },
                            onDeleteSession = { sessionId ->
                                viewModel.deleteSession(sessionId)
                            },
                            onCloseDrawer = {
                                coroutineScope.launch { drawerState.close() }
                            }
                        )
                    }
                }
            ) {
                Scaffold(
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        NarcistosTopBar(
                            uiState = uiState,
                            onSelectMainTab = viewModel::selectMainTab,
                            onModeSelected = viewModel::setMode,
                            onToggleUnfiltered = handleUnfilteredToggle,
                            onOpenBattleSetup = { showBattleSetupDialog = true },
                            onOpenMarket = { showMarketAndOrdersModal = true },
                            onOpenVoicePicker = { showVoicePickerDialog = true },
                            onOpenArenaRules = { showArenaRulesModal = true },
                            onOpenSettings = { showSettingsSheet = true },
                            onInterrupt = handleInterruptClick,
                            onOpenHistorySidebar = {
                                coroutineScope.launch { drawerState.open() }
                            },
                            onArchetypeSelected = viewModel::setPhilosophicalArchetype,
                            onOpenTurnQuotaPaywall = viewModel::openTurnQuotaPaywall
                        )
                    },
                    bottomBar = {
                        if (!uiState.isLockedOut) {
                            ChatInputDock(
                                inputText = inputText,
                                onInputChange = { inputText = it },
                                isEvaluating = uiState.aiTurnState is AiTurnState.Evaluating,
                                isListening = uiState.voiceState.isListening,
                                isSynthesizingVoice = uiState.voiceState.isSynthesizingVoice,
                                isSpeaking = uiState.voiceState.isSpeaking,
                                isLiveConversationActive = uiState.isLiveConversationActive,
                                activeEngineLabel = uiState.voiceState.activeEngineLabel,
                                partialTranscript = uiState.voiceState.partialTranscript,
                                onSend = {
                                    if (inputText.isNotBlank()) {
                                        viewModel.sendMessage(inputText)
                                        inputText = ""
                                    }
                                },
                                onMicTap = handleMicClick,
                                onToggleLiveConversation = handleLiveToggleClick,
                                onInterrupt = handleInterruptClick,
                                remainingFreeTurns = uiState.colosseumProfile.remainingFreeTurnsToday,
                                dailyFreeLimit = uiState.colosseumProfile.dailyFreeTurnsLimit,
                                isPassSubscribed = uiState.colosseumProfile.isSubscribed,
                                onOpenTurnQuotaPaywall = viewModel::openTurnQuotaPaywall
                            )
                        }
                    }
                ) { innerPadding ->
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        val isWideLayout = maxWidth >= 900.dp

                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .widthIn(max = 840.dp)
                                    .fillMaxHeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                if (!isWideLayout) {
                                    ArenaRulesBanner(
                                        health = uiState.behavioralHealth,
                                        onOpenRulesModal = { showArenaRulesModal = true },
                                        modifier = Modifier
                                            .padding(horizontal = 16.dp, vertical = 8.dp)
                                            .widthIn(max = 840.dp)
                                    )
                                }

                                val activeVoiceError = micPermissionError ?: uiState.voiceState.voiceError
                                AnimatedVisibility(visible = activeVoiceError != null) {
                                    activeVoiceError?.let { err ->
                                        InlineErrorBanner(
                                            message = err,
                                            onRetry = null,
                                            onDismiss = {
                                                micPermissionError = null
                                                viewModel.clearVoiceError()
                                            }
                                        )
                                    }
                                }

                                val turnError = uiState.aiTurnState as? AiTurnState.Error
                                AnimatedVisibility(visible = turnError != null) {
                                    turnError?.let { err ->
                                        InlineErrorBanner(
                                            message = err.message,
                                            onRetry = viewModel::retryLastFailedMessage,
                                            onDismiss = viewModel::dismissError
                                        )
                                    }
                                }

                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .widthIn(max = 840.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    items(
                                        items = uiState.messages,
                                        key = { it.id }
                                    ) { message ->
                                        MessageRow(message = message)
                                    }

                                    if (uiState.aiTurnState is AiTurnState.Evaluating) {
                                        item(key = "evaluating_indicator") {
                                            EvaluatingIndicatorCard()
                                        }
                                    }
                                }
                            }

                            if (isWideLayout) {
                                TacticalSidePane(
                                    uiState = uiState,
                                    onOpenSettings = { showSettingsSheet = true },
                                    onOpenRulesModal = { showArenaRulesModal = true },
                                    modifier = Modifier
                                        .width(300.dp)
                                        .fillMaxHeight()
                                        .padding(end = 16.dp, top = 16.dp, bottom = 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showArenaRulesModal && !uiState.isLockedOut,
            enter = fadeIn(animationSpec = tween(220)) + scaleIn(
                initialScale = 0.94f,
                animationSpec = tween(220)
            ),
            exit = fadeOut(animationSpec = tween(180)) + scaleOut(
                targetScale = 0.96f,
                animationSpec = tween(180)
            )
        ) {
            RulesOfTheArenaModal(
                uiState = uiState,
                onDismiss = { showArenaRulesModal = false }
            )
        }

        AnimatedVisibility(
            visible = uiState.isLockedOut,
            enter = fadeIn(animationSpec = tween(250)),
            exit = fadeOut(animationSpec = tween(250))
        ) {
            LockoutOverlay(remainingSeconds = uiState.lockoutRemainingSeconds)
        }

        if (showSettingsSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showSettingsSheet = false },
                sheetState = sheetState,
                containerColor = ObsidianSurface,
                contentColor = TextPrimary
            ) {
                SettingsSheetContent(
                    uiState = uiState,
                    onModeSelected = viewModel::setMode,
                    onDialChange = viewModel::setPersonalityDial,
                    onRequestToggleUnfiltered = handleUnfilteredToggle,
                    onAutoSpeakToggle = viewModel::setAutoSpeakEnabled,
                    onVoiceEngineModeSelected = viewModel::setVoiceEngineMode,
                    onVoicePresetSelected = viewModel::setVoicePreset,
                    onVoiceSelected = viewModel::setPreferredVoiceName,
                    onTestVoice = viewModel::testVoiceSample,
                    onRefreshVoiceEngine = viewModel::refreshVoiceEngine,
                    onOpenTtsSettings = { viewModel.openSystemTtsSettings(context) },
                    onUnlockCruciblePlay = unlockCrucibleAction,
                    onRestorePurchases = viewModel::restorePlayPurchases,
                    onOpenMarket = {
                        showSettingsSheet = false
                        showMarketAndOrdersModal = true
                    },
                    onResetThread = {
                        viewModel.resetSparringThread()
                        showSettingsSheet = false
                    },
                    onClose = { showSettingsSheet = false },
                    onArchetypeSelected = viewModel::setPhilosophicalArchetype,
                    onPurchaseMonthlyPass = {
                        context.findActivity()?.let { viewModel.purchaseMonthlyPass(it) }
                    },
                    onPurchaseCredits100 = {
                        context.findActivity()?.let { viewModel.purchaseCredits100(it) }
                    },
                    onPurchaseCredits500 = {
                        context.findActivity()?.let { viewModel.purchaseCredits500(it) }
                    },
                    onPurchaseCredits1500 = {
                        context.findActivity()?.let { viewModel.purchaseCredits1500(it) }
                    },
                    onOpenPrivacyInfo = {
                        showSettingsSheet = false
                        showPrivacyInfoDialog = true
                    }
                )
            }
        }

        if (showBattleSetupDialog) {
            BattleSetupDialog(
                profile = uiState.colosseumProfile,
                onStartBattle = { persona, source, axiomText ->
                    val started = viewModel.startRandomPersonaBattle(persona, source, axiomText)
                    if (started) {
                        showBattleSetupDialog = false
                    }
                    started
                },
                onDismiss = { showBattleSetupDialog = false }
            )
        }

        if (showMarketAndOrdersModal) {
            MarketAndOrdersModal(
                profile = uiState.colosseumProfile,
                arenaRulesLevel = uiState.arenaRulesLevel,
                marketNotice = uiState.marketNotice,
                onPurchaseItem = viewModel::purchaseMarketItem,
                onEquipTitle = viewModel::equipMarketTitle,
                onUseComposureTonic = viewModel::useComposureTonic,
                onFoundOrder = viewModel::foundPhilosophicalOrder,
                onJoinOrder = viewModel::joinPhilosophicalOrder,
                onLeaveOrder = viewModel::leavePhilosophicalOrder,
                onDismissNotice = viewModel::dismissMarketNotice,
                onDismiss = { showMarketAndOrdersModal = false },
                billingState = uiState.billingState,
                isShieldArmed = uiState.isDialecticalShieldArmed,
                isLensArmed = uiState.isSocraticLensArmed,
                onUseDialecticalShield = viewModel::useDialecticalShield,
                onUseSocraticLens = viewModel::useSocraticLens,
                onPurchaseCredits100 = {
                    context.findActivity()?.let { viewModel.purchaseCredits100(it) }
                },
                onPurchaseCredits500 = {
                    context.findActivity()?.let { viewModel.purchaseCredits500(it) }
                },
                onPurchaseCredits1500 = {
                    context.findActivity()?.let { viewModel.purchaseCredits1500(it) }
                },
                onPurchaseMonthlyPass = {
                    context.findActivity()?.let { viewModel.purchaseMonthlyPass(it) }
                }
            )
        }

        if (showVoicePickerDialog) {
            NeuralVoicesDialog(
                uiState = uiState,
                onVoicePresetSelected = viewModel::setVoicePreset,
                onTestVoice = viewModel::testVoiceSample,
                onOpenTtsSettings = { viewModel.openSystemTtsSettings(context) },
                onDismiss = { showVoicePickerDialog = false }
            )
        }

        if (showAgeGateDialog) {
            AgeVerificationDialog(
                onVerifyBirthYear = viewModel::verifyBirthYearAndEnableUnfiltered,
                onDismiss = { showAgeGateDialog = false }
            )
        }

        if (showPrivacyInfoDialog) {
            PrivacyAndPlayInfoDialog(
                onDismiss = { showPrivacyInfoDialog = false }
            )
        }

        if (uiState.showTurnQuotaPaywall) {
            TurnQuotaPaywallDialog(
                profile = uiState.colosseumProfile,
                billingState = uiState.billingState,
                hasPendingInput = !uiState.pendingQuotaInput.isNullOrBlank(),
                onSpendCreditsForTurn = viewModel::confirmSpendCreditsForPendingTurn,
                onPurchaseMonthlyPass = {
                    context.findActivity()?.let { viewModel.purchaseMonthlyPass(it) }
                },
                onPurchaseCredits100 = {
                    context.findActivity()?.let { viewModel.purchaseCredits100(it) }
                },
                onPurchaseCredits500 = {
                    context.findActivity()?.let { viewModel.purchaseCredits500(it) }
                },
                onDismiss = viewModel::dismissTurnQuotaPaywall
            )
        }
    }
}

@Composable
private fun NarcistosTopBar(
    uiState: SparringUiState,
    onSelectMainTab: (MainNavigationTab) -> Unit,
    onModeSelected: (NarcistosMode) -> Unit,
    onToggleUnfiltered: (Boolean) -> Unit,
    onOpenBattleSetup: () -> Unit,
    onOpenMarket: () -> Unit,
    onOpenVoicePicker: () -> Unit,
    onOpenArenaRules: () -> Unit,
    onOpenSettings: () -> Unit,
    onInterrupt: () -> Unit,
    onOpenHistorySidebar: () -> Unit = {},
    onArchetypeSelected: (PhilosophicalArchetype) -> Unit = {},
    onOpenTurnQuotaPaywall: () -> Unit = {}
) {
    val dialProfile = DialProfiles.forLevel(uiState.personalityDial)
    val arenaTint = arenaAccentColor(uiState.arenaRulesLevel)
    val canInterrupt = uiState.aiTurnState is AiTurnState.Evaluating ||
        uiState.voiceState.isSpeaking ||
        uiState.voiceState.isSynthesizingVoice
    var showArchetypeMenu by remember { mutableStateOf(false) }

    Surface(
        color = ObsidianSurface.copy(alpha = 0.96f),
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onOpenHistorySidebar,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("history_sidebar_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = "Open debate transcript history",
                        tint = TextPrimary
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenSettings)
                        .padding(vertical = 2.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_narcistos_emblem),
                        contentDescription = stringResource(R.string.cd_narcistos_emblem),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, CrimsonAccent.copy(alpha = 0.75f), CircleShape)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Dial ${dialProfile.level}/10 • ${dialProfile.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CompactUserBadgePill(
                        profile = uiState.colosseumProfile,
                        onClick = onOpenMarket
                    )

                    if (canInterrupt) {
                        IconButton(
                            onClick = onInterrupt,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("stop_speaking_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Stop,
                                contentDescription = stringResource(R.string.cd_stop_speaking),
                                tint = CrimsonAccent
                            )
                        }
                    }

                    IconButton(
                        onClick = onOpenArenaRules,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_arena_rules_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = stringResource(R.string.cd_open_rules_modal),
                            tint = arenaTint
                        )
                    }

                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Tune,
                            contentDescription = stringResource(R.string.cd_open_settings),
                            tint = TextPrimary
                        )
                    }
                }
            }

            // Main Action & Navigation Strip: Cynical Sage, Distinct Battle Button, Market/Orders, Crucible
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { onSelectMainTab(MainNavigationTab.MENTOR_CHAT) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (uiState.currentMainTab == MainNavigationTab.MENTOR_CHAT) CrimsonDim else ObsidianBg,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.currentMainTab == MainNavigationTab.MENTOR_CHAT) CrimsonAccent else ObsidianBorder
                    ),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("tab_mentor_sparring")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Psychology,
                            contentDescription = null,
                            tint = if (uiState.currentMainTab == MainNavigationTab.MENTOR_CHAT) CrimsonAccent else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "SAGE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.currentMainTab == MainNavigationTab.MENTOR_CHAT) CrimsonAccent else TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOpenBattleSetup,
                    shape = RoundedCornerShape(10.dp),
                    color = CrimsonAccent,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_battle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = "Battle random persona",
                            tint = ObsidianBg,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "BATTLE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Black,
                            color = ObsidianBg,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOpenMarket,
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianBg,
                    border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("open_market_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Storefront,
                            contentDescription = "Open Agora Market and Orders",
                            tint = AmberFallacy,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "MARKET",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = AmberFallacy,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = { onSelectMainTab(MainNavigationTab.COLOSSEUM) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (uiState.currentMainTab == MainNavigationTab.COLOSSEUM) CrimsonDim else ObsidianBg,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.currentMainTab == MainNavigationTab.COLOSSEUM) CrimsonAccent else ObsidianBorder
                    ),
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("tab_the_colosseum")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SportsKabaddi,
                            contentDescription = null,
                            tint = if (uiState.currentMainTab == MainNavigationTab.COLOSSEUM) CrimsonAccent else TextSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = "CRUCIBLE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (uiState.currentMainTab == MainNavigationTab.COLOSSEUM) CrimsonAccent else TextSecondary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Quick Archetype + Mode + Unfiltered Tone Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box {
                    Surface(
                        onClick = { showArchetypeMenu = true },
                        shape = RoundedCornerShape(12.dp),
                        color = CrimsonDim,
                        border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.85f)),
                        modifier = Modifier.testTag("archetype_selector")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Tone: ${uiState.philosophicalArchetype.shortLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = CrimsonAccent
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = "Switch philosophical archetype",
                                tint = CrimsonAccent,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = showArchetypeMenu,
                        onDismissRequest = { showArchetypeMenu = false },
                        containerColor = ObsidianElevated
                    ) {
                        PhilosophicalArchetype.entries.forEach { archetype ->
                            val isSelected = archetype == uiState.philosophicalArchetype
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = archetype.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) CrimsonAccent else TextPrimary
                                        )
                                        Text(
                                            text = archetype.tagline,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                },
                                onClick = {
                                    showArchetypeMenu = false
                                    onArchetypeSelected(archetype)
                                },
                                modifier = Modifier.testTag("archetype_option_${archetype.id}")
                            )
                        }
                    }
                }

                NarcistosMode.entries.forEach { mode ->
                    val selected = uiState.mode == mode
                    Surface(
                        onClick = { onModeSelected(mode) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) CrimsonDim else ObsidianBg,
                        border = BorderStroke(
                            1.dp,
                            if (selected) CrimsonAccent else ObsidianBorder
                        ),
                        modifier = Modifier.testTag("top_mode_${mode.name.lowercase()}")
                    ) {
                        Text(
                            text = mode.title,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) CrimsonAccent else TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Surface(
                    onClick = { onToggleUnfiltered(!uiState.unfilteredLanguageEnabled) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (uiState.unfilteredLanguageEnabled) CrimsonDim else ObsidianBg,
                    border = BorderStroke(
                        1.dp,
                        if (uiState.unfilteredLanguageEnabled) CrimsonAccent else ObsidianBorder
                    ),
                    modifier = Modifier.testTag("quick_unfiltered_chip")
                ) {
                    Text(
                        text = if (uiState.unfilteredLanguageEnabled) {
                            "Edge: Raw (18+)"
                        } else {
                            "Edge: Clean"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (uiState.unfilteredLanguageEnabled) CrimsonAccent else TextMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }

                val activeVoicePreset = VoicePresets.byId(uiState.preferredVoicePresetId)
                Surface(
                    onClick = onOpenVoicePicker,
                    shape = RoundedCornerShape(12.dp),
                    color = CobaltJudo.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, CobaltJudo.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("quick_voice_picker_chip")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RecordVoiceOver,
                            contentDescription = "Select voice preset",
                            tint = CobaltJudo,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Voice: ${activeVoicePreset.label}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = CobaltJudo
                        )
                    }
                }

                val quotaProfile = uiState.colosseumProfile
                val quotaColor = when {
                    quotaProfile.isSubscribed -> AmberFallacy
                    quotaProfile.remainingFreeTurnsToday <= 0 -> CrimsonAccent
                    quotaProfile.remainingFreeTurnsToday <= 2 -> AmberFallacy
                    else -> SageCalm
                }
                Surface(
                    onClick = onOpenTurnQuotaPaywall,
                    shape = RoundedCornerShape(12.dp),
                    color = quotaColor.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, quotaColor.copy(alpha = 0.65f)),
                    modifier = Modifier.testTag("daily_quota_chip")
                ) {
                    Text(
                        text = if (quotaProfile.isSubscribed) {
                            "PASS ∞"
                        } else {
                            "${quotaProfile.remainingFreeTurnsToday}/${quotaProfile.dailyFreeTurnsLimit} Free"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = quotaColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            AxiomBanner(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )

            HorizontalDivider(color = ObsidianBorder)
        }
    }
}

@Composable
fun ChatInputDock(
    inputText: String,
    onInputChange: (String) -> Unit,
    isEvaluating: Boolean,
    isListening: Boolean,
    isSynthesizingVoice: Boolean,
    isSpeaking: Boolean,
    isLiveConversationActive: Boolean,
    activeEngineLabel: String,
    partialTranscript: String,
    onSend: () -> Unit,
    onMicTap: () -> Unit,
    onToggleLiveConversation: () -> Unit,
    onInterrupt: () -> Unit,
    remainingFreeTurns: Int? = null,
    dailyFreeLimit: Int = 8,
    isPassSubscribed: Boolean = false,
    onOpenTurnQuotaPaywall: () -> Unit = {}
) {
    val pulseTransition = rememberInfiniteTransition(label = "voice_mic_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = if (isListening) 1.08f else 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(500),
            repeatMode = RepeatMode.Reverse
        ),
        label = "voice_mic_scale"
    )

    val voiceActive = isSpeaking || isSynthesizingVoice
    val canInterrupt = isEvaluating || voiceActive
    val micBgColor = when {
        isListening -> CrimsonAccent
        voiceActive -> CrimsonDim
        else -> ObsidianElevated
    }
    val micBorderColor = when {
        isListening -> CrimsonAccent
        voiceActive -> CrimsonAccent
        else -> ObsidianBorder
    }
    val micIconTint = when {
        isListening -> ObsidianBg
        voiceActive -> CrimsonAccent
        else -> CrimsonAccent
    }

    val liveStatusText = when {
        isListening && partialTranscript.isNotBlank() -> "\"$partialTranscript\""
        isListening -> "Listening on-device…"
        isEvaluating -> "Cynical Sage is thinking…"
        voiceActive -> "Speaking • $activeEngineLabel"
        isLiveConversationActive -> "Live hands-free active"
        activeEngineLabel.isNotBlank() -> activeEngineLabel
        else -> "Sherpa-ONNX Ready"
    }

    Surface(
        color = ObsidianSurface,
        border = BorderStroke(1.dp, ObsidianBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Live Conversation Control + Prominent Interrupt HUD Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp)
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onToggleLiveConversation,
                    shape = RoundedCornerShape(10.dp),
                    color = if (isLiveConversationActive) CrimsonDim else ObsidianBg,
                    border = BorderStroke(
                        1.dp,
                        if (isLiveConversationActive) CrimsonAccent else ObsidianBorder
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("live_conversation_toggle_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = stringResource(R.string.cd_toggle_live),
                            tint = if (isLiveConversationActive) CrimsonAccent else TextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = stringResource(
                                if (isLiveConversationActive) R.string.live_mode_stop else R.string.live_mode_start
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isLiveConversationActive) CrimsonAccent else TextPrimary
                        )
                    }
                }

                Text(
                    text = liveStatusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isListening || canInterrupt -> CrimsonAccent
                        isLiveConversationActive -> SageCalm
                        else -> CobaltJudo
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("live_status_text")
                )

                if (!canInterrupt && remainingFreeTurns != null) {
                    val pillColor = when {
                        isPassSubscribed -> AmberFallacy
                        remainingFreeTurns <= 0 -> CrimsonAccent
                        remainingFreeTurns <= 2 -> AmberFallacy
                        else -> TextSecondary
                    }
                    Surface(
                        onClick = onOpenTurnQuotaPaywall,
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, pillColor.copy(alpha = 0.55f)),
                        modifier = Modifier.testTag("dock_quota_pill")
                    ) {
                        Text(
                            text = if (isPassSubscribed) "PASS ∞" else "$remainingFreeTurns/$dailyFreeLimit",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = pillColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = canInterrupt) {
                    Button(
                        onClick = onInterrupt,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonAccent,
                            contentColor = ObsidianBg
                        ),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("interrupt_conversation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Stop,
                            contentDescription = stringResource(R.string.cd_interrupt_reply),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.interrupt_cta),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Input Dock Row: [Persistent Voice Icon Button] [OutlinedTextField] [Send Button]
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Persistent Voice Input Button
                Surface(
                    onClick = if (canInterrupt) onInterrupt else onMicTap,
                    shape = CircleShape,
                    color = micBgColor,
                    border = BorderStroke(1.5.dp, micBorderColor),
                    shadowElevation = if (isListening) 6.dp else 2.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .scale(pulseScale)
                        .testTag("voice_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = when {
                                isListening -> Icons.Filled.Stop
                                voiceActive -> Icons.Filled.GraphicEq
                                else -> Icons.Filled.Mic
                            },
                            contentDescription = if (isListening) {
                                stringResource(R.string.cd_mic_stop)
                            } else {
                                stringResource(R.string.cd_mic_start)
                            },
                            tint = micIconTint,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // OutlinedTextField for user messages
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.input_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    },
                    singleLine = false,
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSend() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CrimsonAccent,
                        unfocusedBorderColor = ObsidianBorder,
                        focusedContainerColor = ObsidianBg,
                        unfocusedContainerColor = ObsidianBg,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = CrimsonAccent
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("premise_input_field")
                )

                // Send Button
                Surface(
                    onClick = onSend,
                    enabled = inputText.isNotBlank() && !isEvaluating,
                    shape = CircleShape,
                    color = if (inputText.isNotBlank() && !isEvaluating) {
                        CrimsonAccent
                    } else {
                        ObsidianElevated
                    },
                    border = BorderStroke(
                        1.dp,
                        if (inputText.isNotBlank() && !isEvaluating) CrimsonAccent else ObsidianBorder
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_argument_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (inputText.isNotBlank() && !isEvaluating) {
                                ObsidianBg
                            } else {
                                TextMuted
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EvaluatingIndicatorCard() {
    val transition = rememberInfiniteTransition(label = "evaluating_pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 700),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_alpha"
    )

    Surface(
        color = ObsidianSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = alpha * 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Psychology,
                contentDescription = null,
                tint = CrimsonAccent.copy(alpha = alpha),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = "Cynical Sage is dissecting your premise…",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun InlineErrorBanner(
    message: String,
    onRetry: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    Surface(
        color = CrimsonDim,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, CrimsonAccent.copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            if (onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.testTag("retry_error_button")
                ) {
                    Text(
                        text = stringResource(R.string.retry_label),
                        color = CrimsonAccent
                    )
                }
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.dismiss_label),
                    tint = TextSecondary
                )
            }
        }
    }
}

@Composable
fun DebateHistoryDrawerContent(
    sessions: List<DebateSessionEntity>,
    activeSessionId: String?,
    onNewSession: () -> Unit,
    onSelectSession: (String) -> Unit,
    onDeleteSession: (String) -> Unit,
    onCloseDrawer: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()) }
    var expandedSessionId by rememberSaveable { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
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
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.History,
                    contentDescription = null,
                    tint = CrimsonAccent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "DEBATE ARCHIVES",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = TextPrimary
                )
            }
            IconButton(
                onClick = onCloseDrawer,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close history drawer",
                    tint = TextSecondary
                )
            }
        }

        Button(
            onClick = onNewSession,
            colors = ButtonDefaults.buttonColors(
                containerColor = CrimsonAccent,
                contentColor = ObsidianBg
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("new_debate_session_button")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "New Sparring Bout",
                fontWeight = FontWeight.Bold
            )
        }

        HorizontalDivider(color = ObsidianBorder)

        if (sessions.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No past bouts recorded yet.\nEvery argument and detected fallacy is saved here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items = sessions, key = { it.id }) { session ->
                    val isCurrent = session.isActive || session.id == activeSessionId
                    val isExpanded = expandedSessionId == session.id
                    val fallacies = session.parsedFallaciesSummary
                    val archetype = PhilosophicalArchetype.fromName(session.archetype)

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isCurrent) CrimsonDim.copy(alpha = 0.5f) else ObsidianElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isCurrent) CrimsonAccent else ObsidianBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                expandedSessionId = if (isExpanded) null else session.id
                            }
                            .testTag("session_card_${session.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = session.title.ifBlank { "Sparring Session" },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) CrimsonAccent else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (session.fallacyCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = AmberFallacy.copy(alpha = 0.2f),
                                        border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.7f))
                                    ) {
                                        Text(
                                            text = "${session.fallacyCount} Fallacies",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = AmberFallacy,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "${archetype.shortLabel} • ${session.messageCount} msgs • ${dateFormatter.format(Date(session.updatedAtMs))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )

                            if (session.lastMessagePreview.isNotBlank()) {
                                Text(
                                    text = session.lastMessagePreview,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextMuted,
                                    maxLines = if (isExpanded) 4 else 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            if (fallacies.isNotEmpty() && (isExpanded || isCurrent)) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    fallacies.forEach { fallacy ->
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = ObsidianBg,
                                            border = BorderStroke(1.dp, AmberFallacy.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = fallacy,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberFallacy,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                TextButton(
                                    onClick = { onSelectSession(session.id) },
                                    modifier = Modifier.testTag("resume_session_${session.id}")
                                ) {
                                    Text(
                                        text = if (isCurrent) "Active Bout" else "Load Transcript",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isCurrent) SageCalm else CobaltJudo
                                    )
                                }

                                IconButton(
                                    onClick = { onDeleteSession(session.id) },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("delete_session_${session.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Delete,
                                        contentDescription = "Delete session",
                                        tint = TextMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
