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
import com.example.data.ai.NarcistosAiClient
import com.example.data.ai.NarcistosMode
import com.example.data.ai.VoicePresets
import com.example.data.ai.computeArenaBehavioralHealth
import com.example.data.ai.evaluateArenaTransition
import com.example.data.local.BoundaryStateEntity
import com.example.data.local.MessageEntity
import com.example.data.local.NarcistosDatabase
import com.example.data.local.NarcistosPreferences
import com.example.data.local.SparringRepository
import com.example.data.local.UserPreferencesDataStore
import com.example.voice.NarcistosVoiceEngine
import com.example.voice.VoiceUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

import com.example.data.colosseum.ColosseumDuelState
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.ColosseumRoom
import com.example.data.colosseum.DuelTurn
import com.example.data.colosseum.MainNavigationTab
import com.example.data.colosseum.SubscriptionTier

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
    val preferredVoiceName: String? = null,
    val unfilteredLanguageEnabled: Boolean = false,
    val ageVerified18Plus: Boolean = false,
    val aiTurnState: AiTurnState = AiTurnState.Idle,
    val voiceState: VoiceUiState = VoiceUiState(),
    val currentMainTab: MainNavigationTab = MainNavigationTab.MENTOR_CHAT,
    val colosseumProfile: ColosseumProfile = ColosseumProfile(),
    val activeDuel: ColosseumDuelState? = null,
    val axiomNotice: String? = null,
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
    private val currentMainTab = MutableStateFlow(MainNavigationTab.MENTOR_CHAT)
    private val activeDuel = MutableStateFlow<ColosseumDuelState?>(null)
    private val axiomNotice = MutableStateFlow<String?>(null)

    private val billingFlow = billingManager?.state ?: flowOf(BillingUiState())

    val uiState: StateFlow<SparringUiState> = combine(
        listOf(
            repository.messages,
            repository.boundaryState,
            repository.preferences,
            aiTurnState,
            voiceEngine.state,
            lockoutRemainingSeconds,
            currentMainTab,
            activeDuel,
            repository.colosseumProfile,
            axiomNotice,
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
        val mainTab = values[6] as MainNavigationTab
        val duel = values[7] as? ColosseumDuelState
        val profile = values[8] as ColosseumProfile
        val notice = values[9] as? String
        val billing = values[10] as BillingUiState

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
            preferredVoiceName = prefs.preferredVoiceName,
            unfilteredLanguageEnabled = prefs.unfilteredLanguageEnabled,
            ageVerified18Plus = prefs.ageVerified18Plus,
            aiTurnState = turnState,
            voiceState = voice,
            currentMainTab = mainTab,
            colosseumProfile = profile,
            activeDuel = duel,
            axiomNotice = notice,
            billingState = billing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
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
                        val targetTier = if (billing.hasActiveSubscription) {
                            SubscriptionTier.MENTAL_GLADIATORS
                        } else {
                            SubscriptionTier.FAILED_AUXILIARY
                        }
                        val currentTier = repository.colosseumProfile.first().tier
                        if (currentTier != targetTier) {
                            repository.setColosseumTier(targetTier)
                            axiomNotice.value = if (targetTier.isPaid) {
                                "Honor unlocked: Mental Gladiators badge active via Google Play!"
                            } else {
                                "Mental Gladiators subscription inactive. Reverted to Failed Auxiliary."
                            }
                        }
                    }
                }
            }
        }
        startLockoutTicker()
    }

    private fun startLockoutTicker() {
        viewModelScope.launch {
            while (true) {
                delay(1000L)
                val boundary = repository.getCurrentBoundaryState()
                val rem = repository.computeRemainingLockoutSeconds(boundary)
                lockoutRemainingSeconds.value = rem
                if (rem <= 0 && boundary.lockedUntilWallMs != null) {
                    repository.clearExpiredLockout()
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

        viewModelScope.launch {
            repository.appendUserMessage(trimmed)
            aiTurnState.value = AiTurnState.Evaluating

            try {
                val currentBoundary = repository.getCurrentBoundaryState()
                val result = aiClient.evaluateTurn(
                    userMessage = trimmed,
                    recentHistory = uiState.value.messages,
                    currentArenaLevel = currentBoundary.arenaLevel,
                    turnsAtLevel = currentBoundary.turnsAtLevel,
                    personalityDial = uiState.value.personalityDial,
                    mode = uiState.value.mode,
                    unfilteredLanguage = uiState.value.unfilteredLanguageEnabled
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
                        val multiplier = if (uiState.value.colosseumProfile.tier.isPaid) 2 else 1
                        repository.awardSparringXp(baseXp * multiplier)
                    }
                }

                if (uiState.value.autoSpeakEnabled) {
                    voiceEngine.speak(result.reply, uiState.value.preferredVoicePresetId, uiState.value.preferredVoiceName)
                }

                aiTurnState.value = AiTurnState.Idle
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "AI turn failed", e)
                aiTurnState.value = AiTurnState.Error(
                    message = e.localizedMessage ?: "Unknown cognitive turbulence",
                    failedInput = trimmed
                )
            }
        }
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
            val preset = VoicePresets.byId(presetId)
            voiceEngine.speak("Voice preset adjusted to ${preset.label}. Clarity of thought is paramount.", presetId, null)
        }
    }

    fun setPreferredVoiceName(voiceName: String?) {
        viewModelScope.launch {
            repository.setPreferredVoiceName(voiceName)
            if (!voiceName.isNullOrBlank()) {
                voiceEngine.speak("Device voice override selected.", uiState.value.preferredVoicePresetId, voiceName)
            }
        }
    }

    fun verifyBirthYearAndEnableUnfiltered(yearStr: String): Boolean {
        return verifyBirthYear(yearStr)
    }

    fun verifyBirthYear(yearStr: String): Boolean {
        val year = yearStr.toIntOrNull() ?: return false
        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val age = currentYear - year
        val is18Plus = age >= 18
        viewModelScope.launch {
            repository.setAgeVerifiedAndEnableUnfiltered(verified = is18Plus, enableUnfiltered = is18Plus)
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
        val preset = VoicePresets.byId(uiState.value.preferredVoicePresetId)
        voiceEngine.speak(
            "This is the voice of your philosophical sidekick. Sharp, stoic, and unimpressed by dogma.",
            preset.id,
            uiState.value.preferredVoiceName
        )
    }

    fun stopSpeaking() {
        voiceEngine.bargeIn()
    }

    fun toggleVoiceListening() {
        if (voiceEngine.state.value.isListening) {
            voiceEngine.stopListening()
        } else {
            voiceEngine.startListening { text ->
                if (text.isNotBlank()) {
                    submitUserMessage(text)
                }
            }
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
        viewModelScope.launch {
            repository.resetSparringThread()
            aiTurnState.value = AiTurnState.Idle
        }
    }

    fun selectMainTab(tab: MainNavigationTab) {
        currentMainTab.value = tab
    }

    fun subscribeMentalGladiators(activity: Activity) {
        billingManager?.launchSubscriptionPurchase(activity)
    }

    fun restorePlayPurchases() {
        billingManager?.refreshPurchases(showUserFeedback = true)
    }

    fun refreshPlayPurchases() {
        billingManager?.refreshPurchases(showUserFeedback = false)
    }

    fun openManageSubscription(context: Context) {
        billingManager?.openManageSubscription(context)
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
        if (!profile.tier.isPaid) {
            axiomNotice.value = "Failed Auxiliary cannot post axioms to the global Colosseum. Upgrade to Mental Gladiators to challenge the entire arena."
            return false
        }
        viewModelScope.launch {
            val success = repository.addCustomAxiomChallenge(
                axiom = trimmed,
                authorName = profile.username,
                authorLevel = profile.level
            )
            axiomNotice.value = if (success) {
                "Axiom posted to The Colosseum for all gladiators to challenge!"
            } else {
                "Failed to post axiom."
            }
        }
        return true
    }

    fun startDuel(room: ColosseumRoom, challengeAxiom: String? = null) {
        val topic = challengeAxiom ?: room.topic
        activeDuel.value = ColosseumDuelState(
            room = room,
            challengeAxiom = topic,
            opponentName = room.defaultOpponentName,
            opponentRank = room.defaultOpponentRank,
            turns = listOf(
                DuelTurn(
                    turnNumber = 0,
                    speakerName = room.defaultOpponentName,
                    isUser = false,
                    argumentText = "I hold this premise: \"$topic\". Challenge it if your logic is not bankrupt, gladiator.",
                    judoFeedback = "Opening Stance"
                )
            ),
            currentRound = 1,
            maxRounds = 3,
            userScore = 0,
            opponentScore = 0,
            isFinished = false,
            userWon = false,
            isEvaluatingTurn = false
        )
    }

    fun sendDuelArgument(userArgument: String) {
        val trimmed = userArgument.trim()
        if (trimmed.isEmpty()) return
        val duel = activeDuel.value ?: return
        if (duel.isFinished || duel.isEvaluatingTurn) return

        val profile = uiState.value.colosseumProfile
        val round = duel.currentRound

        activeDuel.value = duel.copy(isEvaluatingTurn = true)

        viewModelScope.launch {
            delay(350L)

            val userScoreDelta = (7..10).random()
            val oppScoreDelta = (6..9).random()

            val userTurn = DuelTurn(
                turnNumber = round,
                speakerName = profile.username,
                isUser = true,
                argumentText = trimmed,
                scoreDelta = userScoreDelta
            )

            val oppCounterText = generateOpponentRebuttal(duel.room, trimmed, round)
            val oppTurn = DuelTurn(
                turnNumber = round,
                speakerName = duel.opponentName,
                isUser = false,
                argumentText = oppCounterText.first,
                judoFeedback = oppCounterText.second,
                scoreDelta = oppScoreDelta
            )

            val newTurns = duel.turns + userTurn + oppTurn
            val totalUser = duel.userScore + userScoreDelta
            val totalOpp = duel.opponentScore + oppScoreDelta
            val isFinal = round >= duel.maxRounds
            val userWon = totalUser >= totalOpp

            if (isFinal) {
                val earnedXp = if (userWon) {
                    if (profile.tier.isPaid) 300 else 160
                } else {
                    60
                }
                repository.recordDuelOutcome(userWon = userWon, earnedXp = earnedXp)
            }

            activeDuel.value = duel.copy(
                turns = newTurns,
                currentRound = if (isFinal) round else round + 1,
                userScore = totalUser,
                opponentScore = totalOpp,
                isFinished = isFinal,
                userWon = userWon,
                isEvaluatingTurn = false
            )
        }
    }

    private fun generateOpponentRebuttal(room: ColosseumRoom, userText: String, round: Int): Pair<String, String> {
        return when (round) {
            1 -> Pair(
                "You assume that premise without defining your foundational terms. If your definition shifts under scrutiny, the syllogism collapses like wet sand.",
                "Premise Inversion"
            )
            2 -> Pair(
                "Sharp counter, but you committed a subtle false dichotomy. The choice isn't between pure dogma and nihilism—there is an unexamined third path.",
                "False Dilemma Callout"
            )
            else -> Pair(
                "A formidable closing argument. You steelmanned the weakness cleanly, though my citadel still stands with Stoic composure.",
                "Steelman Counter"
            )
        }
    }

    fun exitDuel() {
        activeDuel.value = null
    }

    fun dismissAxiomNotice() {
        axiomNotice.value = null
    }

    override fun onCleared() {
        super.onCleared()
        voiceEngine.release()
        billingManager?.release()
    }

    companion object {
        private const val TAG = "SparringViewModel"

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
