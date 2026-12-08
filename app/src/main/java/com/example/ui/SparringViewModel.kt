package com.example.ui

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.billing.BillingUiState
import com.example.billing.ColosseumBillingManager
import com.example.data.ai.ArenaBehavioralHealth
import com.example.data.ai.MarmaladeModelFamily
import com.example.data.ai.NarcistosAiClient
import com.example.data.ai.NarcistosMode
import com.example.data.ai.VoicePresets
import com.example.data.ai.computeArenaBehavioralHealth
import com.example.data.ai.evaluateArenaTransition
import com.example.data.colosseum.AxiomSource
import com.example.data.colosseum.BattlePersona
import com.example.data.colosseum.ColosseumDuelState
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.ColosseumRoom
import com.example.data.colosseum.DefaultPhilosophicalOrders
import com.example.data.colosseum.DuelTurn
import com.example.data.colosseum.MainNavigationTab
import com.example.data.colosseum.MarketItem
import com.example.data.colosseum.OrderEmblem
import com.example.data.colosseum.PhilosophicalOrder
import com.example.data.local.BoundaryStateEntity
import com.example.data.local.MarketPurchaseStatus
import com.example.data.local.MessageEntity
import com.example.data.local.NarcistosDatabase
import com.example.data.local.NarcistosPreferences
import com.example.data.local.OrderActionStatus
import com.example.data.local.SparringRepository
import com.example.data.local.UserPreferencesDataStore
import com.example.voice.NarcistosVoiceEngine
import com.example.voice.VoiceUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface AiTurnState {
    data object Idle : AiTurnState
    data object Evaluating : AiTurnState
    data class Error(
        val message: String,
        val failedInput: String
    ) : AiTurnState
}

data class SparringUiState(
    val messages: List<MessageEntity> = emptyList(),
    val arenaRulesLevel: Int = 1,
    val turnsAtLevel: Int = 0,
    val behavioralHealth: ArenaBehavioralHealth = ArenaBehavioralHealth(),
    val lockoutRemainingSeconds: Int = 0,
    val personalityDial: Int = 3,
    val mode: NarcistosMode = NarcistosMode.ARENA_SPARRING,
    val autoSpeakEnabled: Boolean = true,
    val preferredVoicePresetId: String = VoicePresets.all.first().id,
    val marmaladeModelFamily: MarmaladeModelFamily = MarmaladeModelFamily.AUTO,
    val preferredVoiceName: String? = null,
    val unfilteredLanguageEnabled: Boolean = false,
    val ageVerified18Plus: Boolean = false,
    val aiTurnState: AiTurnState = AiTurnState.Idle,
    val voiceState: VoiceUiState = VoiceUiState(),
    val isLiveConversationActive: Boolean = false,
    val currentMainTab: MainNavigationTab = MainNavigationTab.MENTOR_CHAT,
    val colosseumProfile: ColosseumProfile = ColosseumProfile(),
    val activeDuel: ColosseumDuelState? = null,
    val axiomNotice: String? = null,
    val marketNotice: String? = null,
    val billingState: BillingUiState = BillingUiState()
) {
    val isLockedOut: Boolean
        get() = arenaRulesLevel >= 10 && lockoutRemainingSeconds > 0
}

class SparringViewModel(
    private val repository: SparringRepository,
    private val aiClient: NarcistosAiClient,
    private val voiceEngine: NarcistosVoiceEngine,
    private val billingManager: ColosseumBillingManager? = null
) : ViewModel() {

    private val aiTurnState = MutableStateFlow<AiTurnState>(AiTurnState.Idle)
    private val lockoutRemainingSeconds = MutableStateFlow(0)
    private val isLiveConversationActive = MutableStateFlow(false)
    private val currentMainTab = MutableStateFlow(MainNavigationTab.MENTOR_CHAT)
    private val activeDuel = MutableStateFlow<ColosseumDuelState?>(null)
    private val axiomNotice = MutableStateFlow<String?>(null)
    private val marketNotice = MutableStateFlow<String?>(null)

    private var activeTurnJob: Job? = null
    private var liveAutoListenJob: Job? = null
    private var consecutiveLiveSilenceTimeouts = 0

    private val billingFlow = billingManager?.state ?: flowOf(BillingUiState())

    val uiState: StateFlow<SparringUiState> = combine(
        listOf(
            repository.messages,
            repository.boundaryState,
            repository.preferences,
            aiTurnState,
            voiceEngine.state,
            lockoutRemainingSeconds,
            isLiveConversationActive,
            currentMainTab,
            activeDuel,
            repository.colosseumProfile,
            axiomNotice,
            marketNotice,
            billingFlow
        )
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val messages = values[0] as List<MessageEntity>
        val boundary = values[1] as BoundaryStateEntity
        val prefs = values[2] as NarcistosPreferences
        val turnState = values[3] as AiTurnState
        val voice = values[4] as VoiceUiState
        val lockSeconds = values[5] as Int
        val liveActive = values[6] as Boolean
        val mainTab = values[7] as MainNavigationTab
        val duel = values[8] as? ColosseumDuelState
        val profile = values[9] as ColosseumProfile
        val notice = values[10] as? String
        val marketMsg = values[11] as? String
        val billing = values[12] as BillingUiState

        val behavioralHealth = computeArenaBehavioralHealth(
            messages = messages,
            arenaLevel = boundary.arenaLevel,
            turnsAtLevel = boundary.turnsAtLevel
        )

        SparringUiState(
            messages = messages,
            arenaRulesLevel = boundary.arenaLevel,
            turnsAtLevel = boundary.turnsAtLevel,
            behavioralHealth = behavioralHealth,
            lockoutRemainingSeconds = lockSeconds,
            personalityDial = prefs.personalityDial,
            mode = prefs.mode,
            autoSpeakEnabled = prefs.autoSpeakEnabled,
            preferredVoicePresetId = prefs.preferredVoicePresetId,
            marmaladeModelFamily = prefs.marmaladeModelFamily,
            preferredVoiceName = prefs.preferredVoiceName,
            unfilteredLanguageEnabled = prefs.unfilteredLanguageEnabled,
            ageVerified18Plus = prefs.ageVerified18Plus,
            aiTurnState = turnState,
            voiceState = voice,
            isLiveConversationActive = liveActive,
            currentMainTab = mainTab,
            colosseumProfile = profile,
            activeDuel = duel,
            axiomNotice = notice,
            marketNotice = marketMsg,
            billingState = billing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = SparringUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
        }
        billingManager?.let { manager ->
            viewModelScope.launch {
                manager.state.collect { billing ->
                    if (billing.hasSyncedWithPlayStore) {
                        val currentAccess = repository.colosseumProfile.first().hasCrucibleAccess
                        if (currentAccess != billing.hasCrucibleAccess) {
                            repository.setCrucibleAccess(billing.hasCrucibleAccess)
                            axiomNotice.value = if (billing.hasCrucibleAccess) {
                                "The Crucible unlocked via Google Play!"
                            } else {
                                "Crucible access not active on this Google Play account."
                            }
                        }
                    }
                }
            }
        }
        setupLiveVoiceLoop()
        observeLockoutState()
    }

    private fun setupLiveVoiceLoop() {
        voiceEngine.setOnUtteranceCompletedListener {
            if (isLiveConversationActive.value &&
                !uiState.value.isLockedOut &&
                currentMainTab.value == MainNavigationTab.MENTOR_CHAT &&
                aiTurnState.value !is AiTurnState.Evaluating
            ) {
                scheduleLiveListeningResume(delayMs = LIVE_ECHO_SETTLE_DELAY_MS)
            }
        }
        voiceEngine.setOnListeningTimeoutListener {
            if (!isLiveConversationActive.value) return@setOnListeningTimeoutListener
            if (consecutiveLiveSilenceTimeouts < MAX_LIVE_SILENCE_RETRIES &&
                !uiState.value.isLockedOut &&
                currentMainTab.value == MainNavigationTab.MENTOR_CHAT
            ) {
                consecutiveLiveSilenceTimeouts++
                scheduleLiveListeningResume(delayMs = LIVE_RETRY_DELAY_MS)
            } else {
                consecutiveLiveSilenceTimeouts = 0
                isLiveConversationActive.value = false
            }
        }
    }

    private fun scheduleLiveListeningResume(delayMs: Long) {
        liveAutoListenJob?.cancel()
        liveAutoListenJob = viewModelScope.launch {
            delay(delayMs)
            if (isLiveConversationActive.value &&
                !uiState.value.isLockedOut &&
                currentMainTab.value == MainNavigationTab.MENTOR_CHAT &&
                aiTurnState.value !is AiTurnState.Evaluating
            ) {
                startListeningInternal()
            }
        }
    }

    private fun startListeningInternal() {
        voiceEngine.startListening { text ->
            consecutiveLiveSilenceTimeouts = 0
            if (text.isNotBlank()) {
                submitUserMessage(text)
            }
        }
    }

    private fun observeLockoutState() {
        viewModelScope.launch {
            repository.boundaryState.collectLatest { boundary ->
                if (boundary.lockedUntilWallMs == null) {
                    lockoutRemainingSeconds.value = 0
                } else {
                    while (true) {
                        val rem = repository.computeRemainingLockoutSeconds(boundary)
                        lockoutRemainingSeconds.value = rem
                        if (rem > 0 && isLiveConversationActive.value) {
                            stopLiveConversation()
                        }
                        if (rem <= 0) {
                            repository.clearExpiredLockout()
                            break
                        }
                        delay(1000L)
                    }
                }
            }
        }
    }

    fun sendMessage(userText: String) {
        submitUserMessage(userText)
    }

    fun submitUserMessage(userText: String) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return
        if (uiState.value.isLockedOut) return
        if (aiTurnState.value is AiTurnState.Evaluating) return

        liveAutoListenJob?.cancel()
        activeTurnJob?.cancel()

        activeTurnJob = viewModelScope.launch {
            val currentBoundary = repository.getCurrentBoundaryState()
            if (currentBoundary.arenaLevel >= 10 &&
                repository.computeRemainingLockoutSeconds(currentBoundary) > 0
            ) {
                return@launch
            }

            repository.appendUserMessage(trimmed)
            aiTurnState.value = AiTurnState.Evaluating

            try {
                val prefs = repository.preferences.first()
                val recentMessages = repository.messages.first()
                val profile = repository.colosseumProfile.first()

                val result = aiClient.evaluateTurn(
                    userMessage = trimmed,
                    recentHistory = recentMessages,
                    currentArenaLevel = currentBoundary.arenaLevel,
                    turnsAtLevel = currentBoundary.turnsAtLevel,
                    personalityDial = prefs.personalityDial,
                    mode = prefs.mode,
                    unfilteredLanguage = prefs.unfilteredLanguageEnabled
                )

                val transition = evaluateArenaTransition(
                    currentLevel = currentBoundary.arenaLevel,
                    turnsAtLevel = currentBoundary.turnsAtLevel,
                    arenaDelta = result.arenaDelta,
                    definiteRedirect = result.definiteRedirect
                )

                repository.updateBoundaryState(
                    arenaLevel = transition.newLevel,
                    turnsAtLevel = transition.newTurnsAtLevel,
                    triggerLockout = transition.triggerLockout
                )

                if (transition.triggerLockout) {
                    stopLiveConversation()
                }

                repository.appendNarcistosMessage(
                    content = result.reply,
                    judoTechnique = result.judoTechnique,
                    steelman = result.steelman,
                    fallacies = result.detectedFallacies,
                    isRepetition = result.isRepetition,
                    isDefiniteRedirect = result.definiteRedirect,
                    heldSticky = transition.heldSticky
                )

                if (!transition.triggerLockout) {
                    val baseXp = when {
                        result.definiteRedirect -> 35
                        result.arenaDelta <= 0 -> 20
                        else -> 0
                    }
                    if (baseXp > 0) {
                        repository.awardSparringXp(baseXp)
                    }
                }

                aiTurnState.value = AiTurnState.Idle

                if (prefs.autoSpeakEnabled && !transition.triggerLockout) {
                    voiceEngine.speak(
                        text = result.reply,
                        presetId = prefs.preferredVoicePresetId,
                        preferredVoiceName = prefs.preferredVoiceName,
                        modelFamily = prefs.marmaladeModelFamily,
                        mode = prefs.mode
                    )
                } else if (isLiveConversationActive.value && !transition.triggerLockout) {
                    scheduleLiveListeningResume(delayMs = LIVE_ECHO_SETTLE_DELAY_MS)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI turn timed out", e)
                aiTurnState.value = AiTurnState.Error(
                    message = "Cynical Sage timed out. Please try again.",
                    failedInput = trimmed
                )
            } catch (e: CancellationException) {
                if (aiTurnState.value is AiTurnState.Evaluating) {
                    aiTurnState.value = AiTurnState.Idle
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI turn failed", e)
                aiTurnState.value = AiTurnState.Error(
                    message = e.localizedMessage ?: "Unknown cognitive turbulence",
                    failedInput = trimmed
                )
            }
        }
    }

    fun toggleLiveConversation() {
        if (isLiveConversationActive.value) {
            stopLiveConversation()
        } else {
            startLiveConversation()
        }
    }

    fun startLiveConversation() {
        if (uiState.value.isLockedOut) return
        consecutiveLiveSilenceTimeouts = 0
        isLiveConversationActive.value = true
        liveAutoListenJob?.cancel()
        if (aiTurnState.value is AiTurnState.Error) {
            aiTurnState.value = AiTurnState.Idle
        }
        val voice = voiceEngine.state.value
        if (aiTurnState.value !is AiTurnState.Evaluating &&
            !voice.isSpeaking &&
            !voice.isSynthesizingVoice
        ) {
            startListeningInternal()
        }
    }

    fun stopLiveConversation() {
        consecutiveLiveSilenceTimeouts = 0
        isLiveConversationActive.value = false
        liveAutoListenJob?.cancel()
        liveAutoListenJob = null
        voiceEngine.stopListening()
        voiceEngine.bargeIn()
    }

    /**
     * Interrupt button handler: immediately cancels any active reply/generation,
     * stops speech synthesis, and begins listening right away.
     */
    fun interruptAndListen() {
        if (uiState.value.isLockedOut) return
        consecutiveLiveSilenceTimeouts = 0
        liveAutoListenJob?.cancel()
        liveAutoListenJob = null
        activeTurnJob?.cancel()
        activeTurnJob = null
        if (aiTurnState.value is AiTurnState.Evaluating || aiTurnState.value is AiTurnState.Error) {
            aiTurnState.value = AiTurnState.Idle
        }
        voiceEngine.bargeIn()
        startListeningInternal()
    }

    fun retryLastFailedMessage() {
        retryLastMessage()
    }

    fun retryLastMessage() {
        val st = aiTurnState.value
        if (st is AiTurnState.Error) {
            submitUserMessage(st.failedInput)
        }
    }

    fun dismissError() {
        if (aiTurnState.value is AiTurnState.Error) {
            aiTurnState.value = AiTurnState.Idle
        }
    }

    fun setPersonalityDial(level: Int) {
        viewModelScope.launch {
            repository.setPersonalityDial(level)
        }
    }

    fun setMode(mode: NarcistosMode) {
        viewModelScope.launch {
            repository.setMode(mode)
        }
    }

    fun setAutoSpeakEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAutoSpeakEnabled(enabled)
        }
    }

    fun setVoicePreset(presetId: String) {
        setVoicePresetId(presetId)
    }

    fun setVoicePresetId(presetId: String) {
        viewModelScope.launch {
            repository.setVoicePresetId(presetId)
            val prefs = repository.preferences.first()
            if (prefs.autoSpeakEnabled) {
                val preset = VoicePresets.byId(presetId)
                voiceEngine.speak(
                    text = "Voice preset adjusted to ${preset.label}. Clarity of thought is paramount.",
                    presetId = presetId,
                    preferredVoiceName = null,
                    modelFamily = prefs.marmaladeModelFamily,
                    mode = prefs.mode
                )
            }
        }
    }

    fun setMarmaladeModelFamily(family: MarmaladeModelFamily) {
        viewModelScope.launch {
            repository.setMarmaladeModelFamily(family)
            val prefs = repository.preferences.first()
            if (prefs.autoSpeakEnabled) {
                voiceEngine.speak(
                    text = "Marmalade model preference set to ${family.displayName}.",
                    presetId = prefs.preferredVoicePresetId,
                    preferredVoiceName = null,
                    modelFamily = family,
                    mode = prefs.mode
                )
            }
        }
    }

    fun setPreferredVoiceName(voiceName: String?) {
        viewModelScope.launch {
            repository.setPreferredVoiceName(voiceName)
            val prefs = repository.preferences.first()
            if (!voiceName.isNullOrBlank() && prefs.autoSpeakEnabled) {
                voiceEngine.speak(
                    text = "Marmalade voice override selected.",
                    presetId = prefs.preferredVoicePresetId,
                    preferredVoiceName = voiceName,
                    modelFamily = prefs.marmaladeModelFamily,
                    mode = prefs.mode
                )
            }
        }
    }

    fun refreshVoiceEngine() {
        voiceEngine.refreshTtsEngine()
    }

    fun openSystemTtsSettings(context: Context) {
        NarcistosVoiceEngine.openSystemTtsSettings(context)
    }

    fun verifyBirthYearAndEnableUnfiltered(yearStr: String): Boolean {
        return verifyBirthYear(yearStr)
    }

    fun verifyBirthYear(yearStr: String): Boolean {
        val trimmed = yearStr.trim()
        if (trimmed.length != 4 || !trimmed.all { it.isDigit() }) {
            return false
        }
        val year = trimmed.toIntOrNull() ?: return false
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        if (year !in MIN_VALID_BIRTH_YEAR..currentYear) {
            return false
        }
        val is18Plus = (currentYear - year) >= 18
        viewModelScope.launch {
            repository.setAgeVerifiedAndEnableUnfiltered(
                verified = is18Plus,
                enableUnfiltered = is18Plus
            )
        }
        return is18Plus
    }

    fun setUnfilteredLanguage(enabled: Boolean) {
        setUnfilteredLanguageEnabled(enabled)
    }

    fun setUnfilteredLanguageEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setUnfilteredLanguageEnabled(enabled)
        }
    }

    fun testVoiceSample() {
        testVoice()
    }

    fun testVoice() {
        viewModelScope.launch {
            val prefs = repository.preferences.first()
            val preset = VoicePresets.byId(prefs.preferredVoicePresetId)
            voiceEngine.speak(
                text = "This is Cynical Sage speaking through Marmalade voice synthesis. Sharp, stoic, and unimpressed by dogma.",
                presetId = preset.id,
                preferredVoiceName = prefs.preferredVoiceName,
                modelFamily = prefs.marmaladeModelFamily,
                mode = prefs.mode,
                isExplicitTest = true
            )
        }
    }

    fun stopSpeaking() {
        voiceEngine.bargeIn()
    }

    fun toggleVoiceListening() {
        consecutiveLiveSilenceTimeouts = 0
        if (voiceEngine.state.value.isListening) {
            voiceEngine.stopListening()
        } else {
            startListeningInternal()
        }
    }

    fun startVoiceRecording(context: Context) {
        toggleVoiceListening()
    }

    fun stopVoiceRecording() {
        voiceEngine.stopListening()
    }

    fun clearVoiceError() {
        voiceEngine.clearVoiceError()
    }

    fun resetSparringThread() {
        stopLiveConversation()
        activeTurnJob?.cancel()
        activeTurnJob = null
        viewModelScope.launch {
            repository.resetSparringThread()
            aiTurnState.value = AiTurnState.Idle
        }
    }

    fun selectMainTab(tab: MainNavigationTab) {
        if (tab != MainNavigationTab.MENTOR_CHAT && isLiveConversationActive.value) {
            stopLiveConversation()
        }
        currentMainTab.value = tab
    }

    fun unlockCrucibleAccess(activity: Activity) {
        billingManager?.launchCruciblePurchase(activity)
    }

    fun restorePlayPurchases() {
        billingManager?.refreshPurchases(showUserFeedback = true)
    }

    fun refreshPlayPurchases() {
        billingManager?.refreshPurchases(showUserFeedback = false)
    }

    fun setColosseumUsername(username: String) {
        viewModelScope.launch {
            repository.setColosseumUsername(username)
        }
    }

    fun submitAxiomChallenge(axiomText: String): Boolean {
        val trimmed = axiomText.trim()
        if (trimmed.isEmpty()) return false
        val profile = uiState.value.colosseumProfile
        if (!profile.hasCrucibleAccess) {
            axiomNotice.value = "Unlock The Crucible via Google Play to publish custom axioms on the board."
            return false
        }
        viewModelScope.launch {
            val freshProfile = repository.colosseumProfile.first()
            val success = repository.addCustomAxiomChallenge(
                axiom = trimmed,
                authorName = freshProfile.username,
                authorLevel = freshProfile.level
            )
            axiomNotice.value = if (success) {
                "Axiom posted to your Crucible Axiom Board!"
            } else {
                "Failed to post axiom."
            }
        }
        return true
    }

    /**
     * Starts a Free-to-Play Battle against a randomly drawn model persona.
     * If [axiomSource] is [AxiomSource.USER_CHOSEN], the user sets the axiom and the opponent
     * waits silently without starting the conversation until the user delivers Round 1.
     * If [userChosenAxiom] is blank while [AxiomSource.USER_CHOSEN] is active, returns false and does not start.
     */
    fun startRandomPersonaBattle(
        persona: BattlePersona,
        axiomSource: AxiomSource,
        userChosenAxiom: String?
    ): Boolean {
        val chosenTopic: String
        val initialTurns: List<DuelTurn>
        if (axiomSource == AxiomSource.USER_CHOSEN) {
            val trimmed = userChosenAxiom?.trim().orEmpty()
            if (trimmed.isEmpty()) {
                return false
            }
            chosenTopic = trimmed
            initialTurns = emptyList()
        } else {
            chosenTopic = persona.signatureAxiom
            initialTurns = listOf(
                DuelTurn(
                    turnNumber = 0,
                    speakerName = persona.name,
                    isUser = false,
                    argumentText = persona.openingLine,
                    judoFeedback = "${persona.archetype} Opening"
                )
            )
        }

        val battleRoom = ColosseumRoom(
            id = "battle_${persona.id}",
            title = persona.chamberTitle,
            subtitle = persona.chamberSubtitle,
            topic = chosenTopic,
            defaultOpponentName = persona.name,
            defaultOpponentRank = persona.rankLabel,
            requiresCrucibleUnlock = false
        )

        stopLiveConversation()
        activeDuel.value = ColosseumDuelState(
            room = battleRoom,
            challengeAxiom = chosenTopic,
            opponentName = persona.name,
            opponentRank = persona.rankLabel,
            isRandomBattle = true,
            axiomSource = axiomSource,
            persona = persona,
            turns = initialTurns,
            currentRound = 1,
            maxRounds = 3,
            userScore = 0,
            opponentScore = 0,
            isFinished = false,
            userWon = false,
            creditsEarned = 0,
            xpEarned = 0,
            isEvaluatingTurn = false,
            errorMessage = null
        )
        return true
    }

    fun startDuel(room: ColosseumRoom, challengeAxiom: String? = null) {
        val topic = challengeAxiom ?: room.topic
        stopLiveConversation()
        activeDuel.value = ColosseumDuelState(
            room = room,
            challengeAxiom = topic,
            opponentName = room.defaultOpponentName,
            opponentRank = room.defaultOpponentRank,
            isRandomBattle = false,
            axiomSource = AxiomSource.OPPONENT_CHOSEN,
            persona = null,
            turns = listOf(
                DuelTurn(
                    turnNumber = 0,
                    speakerName = room.defaultOpponentName,
                    isUser = false,
                    argumentText = "I hold this premise: \"$topic\". Challenge it if your logic is not bankrupt.",
                    judoFeedback = "Opening Stance"
                )
            ),
            currentRound = 1,
            maxRounds = 3,
            userScore = 0,
            opponentScore = 0,
            isFinished = false,
            userWon = false,
            creditsEarned = 0,
            xpEarned = 0,
            isEvaluatingTurn = false,
            errorMessage = null
        )
    }

    fun sendDuelArgument(userArgument: String) {
        val trimmed = userArgument.trim()
        if (trimmed.isEmpty()) return
        val duel = activeDuel.value ?: return
        if (duel.isFinished || duel.isEvaluatingTurn) return

        val round = duel.currentRound
        val priorSummary = duel.turns.takeLast(6).joinToString(separator = "\n") { turn ->
            "${turn.speakerName}: ${turn.argumentText}"
        }

        activeDuel.value = duel.copy(
            isEvaluatingTurn = true,
            errorMessage = null
        )

        viewModelScope.launch {
            try {
                val profile = repository.colosseumProfile.first()
                val personaSubtitle = duel.persona?.let {
                    "${duel.room.subtitle} • Archetype: ${it.archetype} (${it.styleSummary})"
                } ?: duel.room.subtitle

                val evaluation = aiClient.evaluateDuelTurn(
                    roomTitle = duel.room.title,
                    roomSubtitle = personaSubtitle,
                    opponentName = duel.opponentName,
                    opponentRank = duel.opponentRank,
                    challengeAxiom = duel.challengeAxiom,
                    round = round,
                    maxRounds = duel.maxRounds,
                    priorTurnsSummary = priorSummary,
                    userArgument = trimmed
                )

                val userTurn = DuelTurn(
                    turnNumber = round,
                    speakerName = profile.username,
                    isUser = true,
                    argumentText = trimmed,
                    scoreDelta = evaluation.userScoreDelta
                )

                val oppTurn = DuelTurn(
                    turnNumber = round,
                    speakerName = duel.opponentName,
                    isUser = false,
                    argumentText = evaluation.rebuttal,
                    judoFeedback = evaluation.judoFeedback,
                    scoreDelta = evaluation.opponentScoreDelta
                )

                val newTurns = duel.turns + userTurn + oppTurn
                val totalUser = duel.userScore + evaluation.userScoreDelta
                val totalOpp = duel.opponentScore + evaluation.opponentScoreDelta
                val isFinal = round >= duel.maxRounds
                val userWon = totalUser >= totalOpp

                var earnedXp = 0
                var earnedCredits = 0
                if (isFinal) {
                    earnedXp = if (userWon) {
                        if (profile.hasCrucibleAccess && !duel.isRandomBattle) 220 else 160
                    } else {
                        60
                    }
                    val baseCredits = if (userWon) BATTLE_WIN_CREDITS else BATTLE_LOSS_CREDITS
                    val hasDoubleToken = userWon && profile.doubleCreditsTokens > 0
                    earnedCredits = if (hasDoubleToken) baseCredits * 2 else baseCredits
                    repository.recordDuelOutcome(
                        userWon = userWon,
                        earnedXp = earnedXp,
                        earnedCredits = earnedCredits,
                        consumeDoubleCreditsToken = hasDoubleToken
                    )
                }

                activeDuel.value = duel.copy(
                    turns = newTurns,
                    currentRound = if (isFinal) round else round + 1,
                    userScore = totalUser,
                    opponentScore = totalOpp,
                    isFinished = isFinal,
                    userWon = userWon,
                    creditsEarned = earnedCredits,
                    xpEarned = earnedXp,
                    isEvaluatingTurn = false,
                    errorMessage = null
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Duel turn timed out", e)
                activeDuel.value = activeDuel.value?.copy(
                    isEvaluatingTurn = false,
                    errorMessage = "Battle evaluation timed out. Submit your strike again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Duel turn failed", e)
                activeDuel.value = activeDuel.value?.copy(
                    isEvaluatingTurn = false,
                    errorMessage = e.localizedMessage ?: "Unable to evaluate battle strike."
                )
            }
        }
    }

    fun exitDuel() {
        activeDuel.value = null
    }

    fun purchaseMarketItem(item: MarketItem) {
        viewModelScope.launch {
            when (repository.purchaseMarketItem(item)) {
                MarketPurchaseStatus.SUCCESS -> {
                    marketNotice.value = if (item.isConsumable) {
                        "Purchased ${item.title}! Ready for battle or sparring."
                    } else {
                        "Purchased & equipped '${item.badgeText}'!"
                    }
                }
                MarketPurchaseStatus.INSUFFICIENT_CREDITS -> {
                    marketNotice.value = "Need ${item.priceCredits} Credits for ${item.title}. Win Battles to earn more!"
                }
                MarketPurchaseStatus.ALREADY_OWNED -> {
                    repository.equipTitle(item.badgeText)
                    marketNotice.value = "Equipped '${item.badgeText}'."
                }
            }
        }
    }

    fun equipMarketTitle(titleBadge: String?) {
        viewModelScope.launch {
            repository.equipTitle(titleBadge)
            marketNotice.value = if (titleBadge.isNullOrBlank()) {
                "Title unequipped."
            } else {
                "Equipped title: $titleBadge"
            }
        }
    }

    fun useComposureTonic() {
        viewModelScope.launch {
            val applied = repository.useComposureTonic()
            marketNotice.value = if (applied) {
                "Composure Tonic used! Sage's Rules elevation stepped down by 2 levels."
            } else {
                "Composure Tonic unavailable (none left or currently in Sage Exile)."
            }
        }
    }

    fun foundPhilosophicalOrder(name: String, motto: String, emblem: OrderEmblem) {
        viewModelScope.launch {
            val founder = repository.colosseumProfile.first().username
            when (repository.foundPhilosophicalOrder(name, motto, emblem, founder)) {
                OrderActionStatus.SUCCESS -> {
                    marketNotice.value = "Founded Order '$name'!"
                }
                OrderActionStatus.INSUFFICIENT_CREDITS -> {
                    marketNotice.value =
                        "Founding an Order requires ${DefaultPhilosophicalOrders.FOUND_ORDER_COST_CREDITS} Credits. Win Battles to build your treasury!"
                }
                OrderActionStatus.INVALID_INPUT -> {
                    marketNotice.value = "Enter an Order name (3+ chars) and creed motto (4+ chars)."
                }
            }
        }
    }

    fun joinPhilosophicalOrder(order: PhilosophicalOrder) {
        viewModelScope.launch {
            when (repository.joinPhilosophicalOrder(order)) {
                OrderActionStatus.SUCCESS -> {
                    marketNotice.value = "Joined ${order.name}!"
                }
                OrderActionStatus.INSUFFICIENT_CREDITS -> {
                    marketNotice.value =
                        "Joining ${order.name} costs ${DefaultPhilosophicalOrders.JOIN_ORDER_COST_CREDITS} Credits."
                }
                OrderActionStatus.INVALID_INPUT -> Unit
            }
        }
    }

    fun leavePhilosophicalOrder() {
        viewModelScope.launch {
            repository.leavePhilosophicalOrder()
            marketNotice.value = "Departed your current Order."
        }
    }

    fun dismissAxiomNotice() {
        axiomNotice.value = null
    }

    fun dismissMarketNotice() {
        marketNotice.value = null
    }

    override fun onCleared() {
        super.onCleared()
        liveAutoListenJob?.cancel()
        activeTurnJob?.cancel()
        voiceEngine.release()
        billingManager?.release()
    }

    companion object {
        private const val TAG = "SparringViewModel"
        private const val MIN_VALID_BIRTH_YEAR = 1900
        private const val LIVE_ECHO_SETTLE_DELAY_MS = 260L
        private const val LIVE_RETRY_DELAY_MS = 350L
        private const val MAX_LIVE_SILENCE_RETRIES = 1
        const val BATTLE_WIN_CREDITS = 100
        const val BATTLE_LOSS_CREDITS = 25

        fun factory(context: Context): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val appContext = context.applicationContext
                    val db = NarcistosDatabase.getInstance(appContext)
                    val prefs = UserPreferencesDataStore(appContext)
                    val repo = SparringRepository(db.sparringDao(), prefs)
                    val aiClient = NarcistosAiClient()
                    val voiceEngine = NarcistosVoiceEngine(appContext)
                    val billingManager = ColosseumBillingManager(appContext)
                    return SparringViewModel(repo, aiClient, voiceEngine, billingManager) as T
                }
            }
    }
}
