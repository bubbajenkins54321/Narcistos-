package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ai.ArenaBehavioralHealth
import com.example.data.ai.ArenaStandingTier
import com.example.data.ai.NarcistosAiClient
import com.example.data.ai.NarcistosMode
import com.example.data.ai.computeArenaBehavioralHealth
import com.example.data.ai.evaluateArenaTransition
import com.example.data.local.MessageEntity
import com.example.data.local.MessageRole
import com.example.data.local.NarcistosDatabase
import com.example.data.local.SparringRepository
import com.example.data.local.UserPreferencesDataStore
import com.example.ui.RulesOfTheArenaModal
import com.example.ui.SparringUiState
import com.example.ui.theme.NarcistosTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var database: NarcistosDatabase
    private lateinit var repository: SparringRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, NarcistosDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor { it.run() }
            .setTransactionExecutor { it.run() }
            .build()
        val prefsStore = UserPreferencesDataStore(context)
        kotlinx.coroutines.runBlocking { prefsStore.clearAll() }
        repository = SparringRepository(
            dao = database.sparringDao(),
            preferencesDataStore = prefsStore
        )
    }

    @After
    fun tearDown() {
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        Thread.sleep(50)
        org.robolectric.shadows.ShadowLooper.idleMainLooper()
        database.close()
    }

    @Test
    fun `app name matches Cynical Sage`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Cynical Sage", appName)
    }

    @Test
    fun `arena rules lockout at level 10 persists 20 minutes and blocks reset`() = runTest {
        repository.ensureInitialized()
        val initialMessages = repository.messages.first()
        assertEquals(1, initialMessages.size)
        assertTrue(initialMessages.first().content.contains("Cynical Sage"))

        repository.updateBoundaryState(
            arenaLevel = 10,
            turnsAtLevel = 0,
            triggerLockout = true
        )

        val lockedState = repository.getCurrentBoundaryState()
        assertEquals(10, lockedState.arenaLevel)
        val remainingSeconds = repository.computeRemainingLockoutSeconds(lockedState)
        assertTrue(remainingSeconds in 1190..1200)

        val resetAllowed = repository.resetSparringThread()
        assertFalse(resetAllowed)

        repository.clearExpiredLockout()
        val afterExpiry = repository.getCurrentBoundaryState()
        assertEquals(3, afterExpiry.arenaLevel)
        assertEquals(0, repository.computeRemainingLockoutSeconds(afterExpiry))
        assertEquals(2, repository.messages.first().size)
    }

    @Test
    fun `unfiltered language switch requires age verification and supports mode switching`() = runTest {
        // Cannot enable unfiltered edge before verifying age
        repository.setUnfilteredLanguageEnabled(true)
        var prefs = repository.preferences.first()
        assertFalse(prefs.ageVerified18Plus)
        assertFalse(prefs.unfilteredLanguageEnabled)

        // After 18+ verification, user can toggle back and forth freely
        repository.setAgeVerifiedAndEnableUnfiltered(verified = true, enableUnfiltered = true)
        prefs = repository.preferences.first()
        assertTrue(prefs.ageVerified18Plus)
        assertTrue(prefs.unfilteredLanguageEnabled)

        repository.setUnfilteredLanguageEnabled(false)
        prefs = repository.preferences.first()
        assertTrue(prefs.ageVerified18Plus)
        assertFalse(prefs.unfilteredLanguageEnabled)

        // Switching operating mode persists
        repository.setMode(NarcistosMode.STUDY_GUIDE)
        prefs = repository.preferences.first()
        assertEquals(NarcistosMode.STUDY_GUIDE, prefs.mode)
    }

    @Test
    fun `arena behavioral health reflects dialogue fallacies loops pivots and standing`() {
        val openingHealth = computeArenaBehavioralHealth(
            messages = listOf(
                MessageEntity(role = MessageRole.NARCISTOS.name, content = "Opening", judoTechnique = "Arena Opening")
            ),
            arenaLevel = 1,
            turnsAtLevel = 0
        )
        assertEquals(ArenaStandingTier.HONOR, openingHealth.standingTier)
        assertEquals(100, openingHealth.logicalClarityPercent)
        assertEquals(100, openingHealth.composurePercent)
        assertFalse(openingHealth.stickyHoldActive)

        val dialogue = listOf(
            MessageEntity(role = MessageRole.NARCISTOS.name, content = "Opening", judoTechnique = "Arena Opening"),
            MessageEntity(role = MessageRole.USER.name, content = "Everyone disagrees because you're biased."),
            MessageEntity(
                role = MessageRole.NARCISTOS.name,
                content = "Ad hominem spotted.",
                judoTechnique = "Premise Inversion",
                fallaciesJson = "[\"Ad Hominem\",\"Strawman\"]",
                isRepetition = true
            ),
            MessageEntity(role = MessageRole.USER.name, content = "Fair point, my premise assumed intent."),
            MessageEntity(
                role = MessageRole.NARCISTOS.name,
                content = "Now we are sparring.",
                judoTechnique = "Stoic Reset",
                isDefiniteRedirect = true
            )
        )

        val elevatedHealth = computeArenaBehavioralHealth(
            messages = dialogue,
            arenaLevel = 5,
            turnsAtLevel = 1
        )
        assertEquals(ArenaStandingTier.FRICTION, elevatedHealth.standingTier)
        assertEquals(2, elevatedHealth.userTurns)
        assertEquals(2, elevatedHealth.fallaciesCaught)
        assertEquals(1, elevatedHealth.circularLoops)
        assertEquals(1, elevatedHealth.genuinePivots)
        assertEquals(listOf("Strawman", "Ad Hominem"), elevatedHealth.recentFallacies)
        assertTrue(elevatedHealth.stickyHoldActive)
        assertTrue(elevatedHealth.logicalClarityPercent < 80)
    }

    @Test
    fun `voice presets configure distinct Marmalade neural models across genders and accents`() {
        val presets = com.example.data.ai.VoicePresets.all
        assertTrue(presets.any { it.gender == com.example.data.ai.VoiceGender.MALE })
        assertTrue(presets.any { it.gender == com.example.data.ai.VoiceGender.FEMALE })
        assertTrue(presets.map { it.accentCode }.distinct().size >= 5)
        assertEquals(presets.size, presets.map { it.marmaladeVoiceHint }.distinct().size)
        assertTrue(presets.any { it.marmaladeModel == com.example.data.ai.MarmaladeModelFamily.KITTEN_NANO })
        assertTrue(presets.any { it.marmaladeModel == com.example.data.ai.MarmaladeModelFamily.KOKORO_TTS })
        assertTrue(presets.any { it.marmaladeModel == com.example.data.ai.MarmaladeModelFamily.POCKET_TTS })
        assertTrue(presets.all { it.marmaladeVoiceHint.isNotBlank() && it.styleDirection.isNotBlank() })
    }

    @Test
    fun `axiom banner has rich collection of stoic and nietzschean axioms`() {
        val axioms = com.example.ui.Axioms.all
        assertTrue(axioms.size >= 10)
        assertTrue(axioms.any { it.authorOrTradition.contains("Nietzsche") })
        assertTrue(axioms.any { it.authorOrTradition.contains("Marcus Aurelius") || it.authorOrTradition.contains("Stoic") })
        assertTrue(axioms.all { it.quote.isNotBlank() && it.conceptTag.isNotBlank() })
    }

    @Test
    fun `crucible access toggles free-to-play vs unlocked without subscriptions`() = runTest {
        var profile = repository.colosseumProfile.first()
        assertFalse(profile.hasCrucibleAccess)
        assertEquals(50, profile.credits)
        assertEquals("FREE CHALLENGER", profile.badgeOfHonorText)

        repository.setCrucibleAccess(true)
        profile = repository.colosseumProfile.first()
        assertTrue(profile.hasCrucibleAccess)
        assertEquals("CRUCIBLE SEEKER", profile.badgeOfHonorText)

        repository.setCrucibleAccess(false)
        profile = repository.colosseumProfile.first()
        assertFalse(profile.hasCrucibleAccess)
    }

    @Test
    fun `colosseum ranks span levels 1 through 20 culminating at Invictus with badge evolution`() {
        assertEquals("Auxiliary Recruit", com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(1))
        assertEquals("Socratic Initiate", com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(2))
        assertEquals("Übermensch", com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(19))
        assertEquals("Invictus", com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(20))

        assertEquals(
            com.example.data.colosseum.BadgeEvolutionTier.AUXILIARY_BRONZE,
            com.example.data.colosseum.BadgeEvolutionTier.forLevel(1)
        )
        assertEquals(
            com.example.data.colosseum.BadgeEvolutionTier.VANGUARD_IRON,
            com.example.data.colosseum.BadgeEvolutionTier.forLevel(5)
        )
        assertEquals(
            com.example.data.colosseum.BadgeEvolutionTier.CENTURION_GOLD,
            com.example.data.colosseum.BadgeEvolutionTier.forLevel(10)
        )
        assertEquals(
            com.example.data.colosseum.BadgeEvolutionTier.LEGATE_CRIMSON,
            com.example.data.colosseum.BadgeEvolutionTier.forLevel(15)
        )
        assertEquals(
            com.example.data.colosseum.BadgeEvolutionTier.INVICTUS_CROWN,
            com.example.data.colosseum.BadgeEvolutionTier.forLevel(20)
        )

        val invictusProfile = com.example.data.colosseum.ColosseumProfile(level = 20)
        assertTrue(invictusProfile.isInvictus)
        assertEquals("Invictus", invictusProfile.rankTitle)

        val recruitProfile = com.example.data.colosseum.ColosseumProfile(level = 1)
        assertFalse(recruitProfile.isInvictus)
        assertEquals("Auxiliary Recruit", recruitProfile.rankTitle)
    }

    @Test
    fun `colosseum rooms belong to paid Crucible Chambers including High Council`() {
        val rooms = com.example.data.colosseum.ColosseumRooms.all
        assertEquals(6, rooms.size)
        assertTrue(rooms.all { it.requiresCrucibleUnlock })
        assertTrue(rooms.any { it.id == "high_council_vip" && it.title.contains("High Council") })
    }

    @Test
    fun `duel victory awards Credits and XP advancing level toward Invictus`() = runTest {
        val initialProfile = repository.colosseumProfile.first()
        assertEquals(1, initialProfile.level)
        assertEquals(50, initialProfile.credits)

        repository.recordDuelOutcome(userWon = true, earnedXp = 200, earnedCredits = 100)
        var updatedProfile = repository.colosseumProfile.first()

        assertEquals(1, updatedProfile.wins)
        assertEquals(0, updatedProfile.losses)
        assertEquals(150, updatedProfile.credits)
        assertTrue(updatedProfile.level >= 2)
        assertEquals(com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(updatedProfile.level), updatedProfile.rankTitle)

        repository.awardSparringXp(50_000)
        updatedProfile = repository.colosseumProfile.first()
        assertEquals(20, updatedProfile.level)
        assertTrue(updatedProfile.isInvictus)
        assertEquals("Invictus", updatedProfile.rankTitle)
    }

    @Test
    fun `submitting axiom challenge requires Crucible access and adds to board`() = runTest {
        repository.setCrucibleAccess(false)
        val lockedAdded = repository.addCustomAxiomChallenge(
            axiom = "Consciousness is an epiphenomenon.",
            authorName = "Challenger_One",
            authorLevel = 1
        )
        assertFalse(lockedAdded)
        assertEquals(0, repository.colosseumProfile.first().customAxioms.size)

        repository.setCrucibleAccess(true)
        val unlockedAdded = repository.addCustomAxiomChallenge(
            axiom = "Determinism obliterates moral guilt.",
            authorName = "Marcus_Challenger",
            authorLevel = 5
        )
        assertTrue(unlockedAdded)

        val profile = repository.colosseumProfile.first()
        assertEquals(1, profile.customAxioms.size)
        assertEquals("Determinism obliterates moral guilt.", profile.customAxioms.first().axiom)
        assertTrue(profile.customAxioms.first().authorHasCrucible)
    }

    @Test
    fun `arena transition enforces 2-turn sticky hold unless definite redirect and triggers lockout at 10`() {
        // First clean turn at elevated level 5 holds sticky (turnsAtLevel 0 -> 1)
        val firstCleanTurn = evaluateArenaTransition(
            currentLevel = 5,
            turnsAtLevel = 0,
            arenaDelta = -1,
            definiteRedirect = false
        )
        assertEquals(5, firstCleanTurn.newLevel)
        assertEquals(1, firstCleanTurn.newTurnsAtLevel)
        assertTrue(firstCleanTurn.heldSticky)
        assertFalse(firstCleanTurn.triggerLockout)

        // Second consecutive clean turn steps down and resets turn counter
        val secondCleanTurn = evaluateArenaTransition(
            currentLevel = 5,
            turnsAtLevel = 1,
            arenaDelta = -1,
            definiteRedirect = false
        )
        assertEquals(4, secondCleanTurn.newLevel)
        assertEquals(0, secondCleanTurn.newTurnsAtLevel)
        assertFalse(secondCleanTurn.heldSticky)
        assertFalse(secondCleanTurn.triggerLockout)

        // Genuine concession (definiteRedirect = true) bypasses sticky hold immediately
        val redirectTurn = evaluateArenaTransition(
            currentLevel = 6,
            turnsAtLevel = 0,
            arenaDelta = -2,
            definiteRedirect = true
        )
        assertEquals(4, redirectTurn.newLevel)
        assertEquals(0, redirectTurn.newTurnsAtLevel)
        assertFalse(redirectTurn.heldSticky)
        assertFalse(redirectTurn.triggerLockout)

        // Reaching Level 10 from Level 8 triggers Arena Exile lockout
        val lockoutTurn = evaluateArenaTransition(
            currentLevel = 8,
            turnsAtLevel = 0,
            arenaDelta = 2,
            definiteRedirect = false
        )
        assertEquals(10, lockoutTurn.newLevel)
        assertTrue(lockoutTurn.triggerLockout)
    }

    @Test
    fun `ai client routes EdenAI first, OpenRouter second, and Gemini third on failures`() = runTest {
        val validJson = { reply: String ->
            """
            {
              "arena_delta": 0,
              "definite_redirect": false,
              "detected_fallacies": [],
              "is_repetition": false,
              "judo_technique": "Premise Check",
              "steelman": null,
              "reply": "$reply"
            }
            """.trimIndent()
        }

        // 1. EdenAI primary succeeds -> skips OpenRouter & Gemini
        val callsPrimary = mutableListOf<String>()
        val primaryClient = NarcistosAiClient(
            edenAiCaller = { callsPrimary += "edenai"; validJson("From EdenAI") },
            openRouterCaller = { callsPrimary += "openrouter"; validJson("From OpenRouter") },
            geminiCaller = { callsPrimary += "gemini"; validJson("From Gemini") }
        )
        val primaryResult = primaryClient.evaluateTurn(
            userMessage = "Test premise",
            recentHistory = emptyList(),
            currentArenaLevel = 1,
            turnsAtLevel = 0,
            personalityDial = 3,
            mode = NarcistosMode.ARENA_SPARRING,
            unfilteredLanguage = false
        )
        assertEquals("From EdenAI", primaryResult.reply)
        assertEquals(listOf("edenai"), callsPrimary)

        // 2. EdenAI fails -> OpenRouter 2nd fallback succeeds -> skips Gemini
        val callsSecond = mutableListOf<String>()
        val secondClient = NarcistosAiClient(
            edenAiCaller = { callsSecond += "edenai"; error("EdenAI unavailable") },
            openRouterCaller = { callsSecond += "openrouter"; validJson("From OpenRouter") },
            geminiCaller = { callsSecond += "gemini"; validJson("From Gemini") }
        )
        val secondResult = secondClient.evaluateTurn(
            userMessage = "Test premise",
            recentHistory = emptyList(),
            currentArenaLevel = 1,
            turnsAtLevel = 0,
            personalityDial = 3,
            mode = NarcistosMode.ARENA_SPARRING,
            unfilteredLanguage = false
        )
        assertEquals("From OpenRouter", secondResult.reply)
        assertEquals(listOf("edenai", "openrouter"), callsSecond)

        // 3. EdenAI returns null and OpenRouter returns malformed JSON -> Gemini 3rd fallback succeeds
        val callsThird = mutableListOf<String>()
        val thirdClient = NarcistosAiClient(
            edenAiCaller = { callsThird += "edenai"; null },
            openRouterCaller = { callsThird += "openrouter"; "not valid json" },
            geminiCaller = { callsThird += "gemini"; validJson("From Gemini") }
        )
        val thirdResult = thirdClient.evaluateTurn(
            userMessage = "Test premise",
            recentHistory = emptyList(),
            currentArenaLevel = 1,
            turnsAtLevel = 0,
            personalityDial = 3,
            mode = NarcistosMode.ARENA_SPARRING,
            unfilteredLanguage = false
        )
        assertEquals("From Gemini", thirdResult.reply)
        assertEquals(listOf("edenai", "openrouter", "gemini"), callsThird)
    }

    @Test
    fun `billing entitlement grants Crucible access only on PURCHASED INAPP product and respects PENDING`() {
        val productId = com.example.billing.ColosseumBillingManager.PRODUCT_CRUCIBLE_UNLOCK

        // Empty list -> free-to-play only
        val emptyEval = com.example.billing.evaluatePurchaseEntitlement(emptyList())
        assertFalse(emptyEval.hasActiveEntitlement)
        assertFalse(emptyEval.isPending)
        assertTrue(emptyEval.tokensToAcknowledge.isEmpty())

        // Pending purchase -> does NOT grant paid entitlement yet
        val pendingEval = com.example.billing.evaluatePurchaseEntitlement(
            listOf(
                com.example.billing.PurchaseRecord(
                    products = listOf(productId),
                    purchaseState = com.android.billingclient.api.Purchase.PurchaseState.PENDING,
                    isAcknowledged = false,
                    purchaseToken = "tok_pending"
                )
            )
        )
        assertFalse(pendingEval.hasActiveEntitlement)
        assertTrue(pendingEval.isPending)
        assertTrue(pendingEval.tokensToAcknowledge.isEmpty())

        // Unrelated product -> does NOT grant Mental Gladiators
        val otherProductEval = com.example.billing.evaluatePurchaseEntitlement(
            listOf(
                com.example.billing.PurchaseRecord(
                    products = listOf("other_sku"),
                    purchaseState = com.android.billingclient.api.Purchase.PurchaseState.PURCHASED,
                    isAcknowledged = true,
                    purchaseToken = "tok_other"
                )
            )
        )
        assertFalse(otherProductEval.hasActiveEntitlement)

        // Valid PURCHASED unacknowledged -> grants entitlement AND queues token for acknowledgment
        val purchasedEval = com.example.billing.evaluatePurchaseEntitlement(
            listOf(
                com.example.billing.PurchaseRecord(
                    products = listOf(productId),
                    purchaseState = com.android.billingclient.api.Purchase.PurchaseState.PURCHASED,
                    isAcknowledged = false,
                    purchaseToken = "tok_valid_123"
                )
            )
        )
        assertTrue(purchasedEval.hasActiveEntitlement)
        assertFalse(purchasedEval.isPending)
        assertEquals(listOf("tok_valid_123"), purchasedEval.tokensToAcknowledge)
    }

    @Test
    fun `ai client falls back to keyless Gemini when App Check token or proxy is unavailable`() = runTest {
        val validJson = """
            {
              "arena_delta": 0,
              "definite_redirect": false,
              "detected_fallacies": [],
              "is_repetition": false,
              "judo_technique": "Stoic Check",
              "steelman": null,
              "reply": "Keyless Gemini fallback active."
            }
        """.trimIndent()

        var geminiCalled = false
        val client = NarcistosAiClient(
            proxyEndpointUrlProvider = { "https://us-west2-example.cloudfunctions.net/narcistosAiProxy" },
            appCheckTokenProvider = { null },
            geminiCaller = {
                geminiCalled = true
                validJson
            }
        )

        val result = client.evaluateTurn(
            userMessage = "Check fallback",
            recentHistory = emptyList(),
            currentArenaLevel = 1,
            turnsAtLevel = 0,
            personalityDial = 3,
            mode = NarcistosMode.ARENA_SPARRING,
            unfilteredLanguage = false
        )

        assertTrue(geminiCalled)
        assertEquals("Keyless Gemini fallback active.", result.reply)
    }

    @Test
    fun `rules of the arena modal displays FAFO boundary guidelines and philosophical constraints`() {
        var dismissed = false
        val uiState = SparringUiState(
            arenaRulesLevel = 5,
            turnsAtLevel = 1,
            personalityDial = 7,
            mode = NarcistosMode.ARENA_SPARRING,
            unfilteredLanguageEnabled = false,
            behavioralHealth = ArenaBehavioralHealth(
                arenaLevel = 5,
                turnsAtLevel = 1,
                standingTier = ArenaStandingTier.FRICTION,
                logicalClarityPercent = 72,
                composurePercent = 58,
                stickyHoldActive = true
            )
        )

        composeTestRule.setContent {
            NarcistosTheme {
                RulesOfTheArenaModal(
                    uiState = uiState,
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("rules_of_arena_modal").assertIsDisplayed()
        composeTestRule.onNodeWithText("RULES OF THE SAGE").assertIsDisplayed()
        composeTestRule.onNodeWithText("FAFO BOUNDARY GUIDELINES (1–10)").assertIsDisplayed()
        composeTestRule.onNodeWithText("PHILOSOPHICAL CONSTRAINTS").assertIsDisplayed()
        composeTestRule.onNodeWithText("Defensive Friction • 5/10").assertIsDisplayed()

        composeTestRule.onNodeWithTag("acknowledge_arena_rules_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `birth year validation rejects absurd or underage inputs and accepts valid 18 plus years`() = runTest {
        val voiceEngine = com.example.voice.NarcistosVoiceEngine(context)
        val viewModel = com.example.ui.SparringViewModel(
            repository = repository,
            aiClient = NarcistosAiClient(),
            voiceEngine = voiceEngine
        )
        val store = androidx.lifecycle.ViewModelStore()
        @Suppress("UNCHECKED_CAST")
        val managedVm = androidx.lifecycle.ViewModelProvider(
            store,
            object : androidx.lifecycle.ViewModelProvider.Factory {
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    viewModel as T
            }
        )[com.example.ui.SparringViewModel::class.java]
        try {
            assertFalse(managedVm.verifyBirthYear("0000"))
            assertFalse(managedVm.verifyBirthYear("1800"))
            assertFalse(managedVm.verifyBirthYear("2099"))
            assertFalse(managedVm.verifyBirthYear("99"))
            val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
            assertFalse(managedVm.verifyBirthYear((currentYear - 16).toString()))
            assertTrue(managedVm.verifyBirthYear("1995"))
            Thread.sleep(100)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        } finally {
            store.clear()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
    }

    @Test
    fun `ai client evaluateDuelTurn parses structured duel response and falls back across providers`() = runTest {
        val validDuelJson = """
            {
              "user_score_delta": 9,
              "opponent_score_delta": 7,
              "judo_feedback": "Premise Inversion",
              "rebuttal": "You carved through the weak premise cleanly, gladiator, yet my Stoic defense remains intact."
            }
        """.trimIndent()

        val calls = mutableListOf<String>()
        val client = NarcistosAiClient(
            edenAiCaller = { calls += "edenai"; error("EdenAI temporary failure") },
            openRouterCaller = { calls += "openrouter"; validDuelJson },
            geminiCaller = { calls += "gemini"; validDuelJson }
        )

        val result = client.evaluateDuelTurn(
            roomTitle = "The Stoic Citadel",
            roomSubtitle = "Apatheia, Discipline & Amor Fati",
            opponentName = "Tiberius Vance",
            opponentRank = "Level 9 • Stoic Vanguard",
            challengeAxiom = "Is detachment strength or cowardice?",
            round = 1,
            maxRounds = 3,
            priorTurnsSummary = "",
            userArgument = "Detachment clarifies judgment without erasing empathy."
        )

        assertEquals(9, result.userScoreDelta)
        assertEquals(7, result.opponentScoreDelta)
        assertEquals("Premise Inversion", result.judoFeedback)
        assertTrue(result.rebuttal.contains("Stoic defense"))
        assertEquals(listOf("edenai", "openrouter"), calls)
    }

    @Test
    fun `view model sendDuelArgument uses AI evaluation and surfaces errors without faking rebuttals`() = runTest {
        val voiceEngine = com.example.voice.NarcistosVoiceEngine(context)
        val failingClient = NarcistosAiClient(
            edenAiCaller = { error("EdenAI offline") },
            openRouterCaller = { error("OpenRouter offline") },
            geminiCaller = { error("Gemini offline") }
        )
        val viewModel = com.example.ui.SparringViewModel(
            repository = repository,
            aiClient = failingClient,
            voiceEngine = voiceEngine
        )
        val store = androidx.lifecycle.ViewModelStore()
        @Suppress("UNCHECKED_CAST")
        val managedVm = androidx.lifecycle.ViewModelProvider(
            store,
            object : androidx.lifecycle.ViewModelProvider.Factory {
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    viewModel as T
            }
        )[com.example.ui.SparringViewModel::class.java]

        try {
            val room = com.example.data.colosseum.ColosseumRooms.all.first()
            managedVm.startDuel(room)
            managedVm.sendDuelArgument("Foundational axioms rest on direct empirical consistency.")

            val deadline = System.currentTimeMillis() + 2_000L
            while (System.currentTimeMillis() < deadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                val current = managedVm.uiState.value.activeDuel
                if (current != null && !current.isEvaluatingTurn) break
                Thread.sleep(25)
            }
            org.robolectric.shadows.ShadowLooper.idleMainLooper()

            val duel = managedVm.uiState.value.activeDuel
            assertTrue(duel != null)
            assertFalse(duel!!.isEvaluatingTurn)
            assertEquals(1, duel.turns.size)
            assertTrue(!duel.errorMessage.isNullOrBlank())
        } finally {
            store.clear()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
    }

    @Test
    fun `marmalade tts model scoring and engine detection distinguish Kitten, Kokoro, and Pocket`() {
        val installedEngine = com.example.voice.NarcistosVoiceEngine(
            context = context,
            installedTtsPackagesProvider = { setOf(com.example.voice.NarcistosVoiceEngine.MARMALADE_TTS_PACKAGE) }
        )
        assertTrue(installedEngine.state.value.isMarmaladeInstalled)
        installedEngine.release()

        val fallbackEngine = com.example.voice.NarcistosVoiceEngine(
            context = context,
            installedTtsPackagesProvider = { setOf("com.google.android.tts") }
        )
        assertFalse(fallbackEngine.state.value.isMarmaladeInstalled)
        assertFalse(fallbackEngine.state.value.isUsingMarmalade)
        fallbackEngine.release()

        assertEquals(
            com.example.data.ai.MarmaladeModelFamily.KITTEN_NANO,
            com.example.voice.NarcistosVoiceEngine.inferMarmaladeModelFamily("en-us-kitten-nano-v1")
        )
        assertEquals(
            com.example.data.ai.MarmaladeModelFamily.KOKORO_TTS,
            com.example.voice.NarcistosVoiceEngine.inferMarmaladeModelFamily("af_heart_kokoro")
        )
        assertEquals(
            com.example.data.ai.MarmaladeModelFamily.POCKET_TTS,
            com.example.voice.NarcistosVoiceEngine.inferMarmaladeModelFamily("kyutai_pocket_alba")
        )

        val pocketPreset = com.example.data.ai.VoicePresets.byId("us_female")
        val pocketScore = com.example.voice.NarcistosVoiceEngine.scoreVoiceCandidate(
            voiceName = "kyutai_pocket_alba",
            countryCode = "US",
            quality = android.speech.tts.Voice.QUALITY_HIGH,
            preset = pocketPreset,
            targetModelFamily = com.example.data.ai.MarmaladeModelFamily.POCKET_TTS,
            isUsingMarmalade = true
        )
        val mismatchScore = com.example.voice.NarcistosVoiceEngine.scoreVoiceCandidate(
            voiceName = "kitten_nano_m",
            countryCode = "GB",
            quality = android.speech.tts.Voice.QUALITY_NORMAL,
            preset = pocketPreset,
            targetModelFamily = com.example.data.ai.MarmaladeModelFamily.POCKET_TTS,
            isUsingMarmalade = true
        )
        assertTrue(pocketScore > mismatchScore)
    }

    @Test
    fun `interruptAndListen cancels in-flight reply and immediately starts listening`() = runTest {
        val voiceEngine = com.example.voice.NarcistosVoiceEngine(
            context = context,
            installedTtsPackagesProvider = { emptySet() },
            speechRecognitionAvailabilityProvider = { true }
        )
        val slowClient = NarcistosAiClient(
            edenAiCaller = {
                kotlinx.coroutines.delay(5_000L)
                """
                {
                  "arena_delta": 0,
                  "definite_redirect": false,
                  "detected_fallacies": [],
                  "is_repetition": false,
                  "judo_technique": "Late Reply",
                  "steelman": null,
                  "reply": "Should never arrive after interrupt."
                }
                """.trimIndent()
            }
        )
        val viewModel = com.example.ui.SparringViewModel(
            repository = repository,
            aiClient = slowClient,
            voiceEngine = voiceEngine
        )
        val store = androidx.lifecycle.ViewModelStore()
        @Suppress("UNCHECKED_CAST")
        val managedVm = androidx.lifecycle.ViewModelProvider(
            store,
            object : androidx.lifecycle.ViewModelProvider.Factory {
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    viewModel as T
            }
        )[com.example.ui.SparringViewModel::class.java]

        try {
            managedVm.startLiveConversation()
            val liveDeadline = System.currentTimeMillis() + 2_000L
            while (System.currentTimeMillis() < liveDeadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (managedVm.uiState.value.isLiveConversationActive &&
                    managedVm.uiState.value.voiceState.isListening
                ) break
                Thread.sleep(15)
            }
            assertTrue(managedVm.uiState.value.isLiveConversationActive)

            managedVm.submitUserMessage("Test interruption premise")
            val waitEvalDeadline = System.currentTimeMillis() + 2_000L
            while (System.currentTimeMillis() < waitEvalDeadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (managedVm.uiState.value.aiTurnState is com.example.ui.AiTurnState.Evaluating) break
                Thread.sleep(15)
            }
            assertTrue(managedVm.uiState.value.aiTurnState is com.example.ui.AiTurnState.Evaluating)

            managedVm.interruptAndListen()
            val interruptDeadline = System.currentTimeMillis() + 2_000L
            while (System.currentTimeMillis() < interruptDeadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (managedVm.uiState.value.aiTurnState is com.example.ui.AiTurnState.Idle &&
                    managedVm.uiState.value.voiceState.isListening
                ) break
                Thread.sleep(15)
            }
            assertTrue(managedVm.uiState.value.aiTurnState is com.example.ui.AiTurnState.Idle)
            assertTrue(managedVm.uiState.value.voiceState.isListening)

            // Verify lockout automatically disables live mode
            repository.updateBoundaryState(arenaLevel = 10, turnsAtLevel = 0, triggerLockout = true)
            val lockoutDeadline = System.currentTimeMillis() + 2_000L
            while (System.currentTimeMillis() < lockoutDeadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (!managedVm.uiState.value.isLiveConversationActive) break
                Thread.sleep(15)
            }
            assertFalse(managedVm.uiState.value.isLiveConversationActive)
        } finally {
            store.clear()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
    }

    @Test
    fun `chat input dock renders Live toggle and Interrupt button when speaking or evaluating`() {
        var interrupted = false
        var liveToggled = false

        composeTestRule.setContent {
            NarcistosTheme {
                com.example.ui.ChatInputDock(
                    inputText = "",
                    onInputChange = {},
                    isEvaluating = false,
                    isListening = false,
                    isSynthesizingVoice = false,
                    isSpeaking = true,
                    isLiveConversationActive = true,
                    isUsingMarmalade = true,
                    activeEngineLabel = "Marmalade (Kokoro TTS)",
                    partialTranscript = "",
                    onSend = {},
                    onMicTap = {},
                    onToggleLiveConversation = { liveToggled = true },
                    onInterrupt = { interrupted = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("live_conversation_toggle_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("interrupt_conversation_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("interrupt_conversation_button").performClick()
        composeTestRule.onNodeWithTag("live_conversation_toggle_button").performClick()

        assertTrue(interrupted)
        assertTrue(liveToggled)
    }

    @Test
    fun `random persona battle with user-chosen axiom keeps conversation silent until user opens`() = runTest {
        val voiceEngine = com.example.voice.NarcistosVoiceEngine(context)
        val viewModel = com.example.ui.SparringViewModel(
            repository = repository,
            aiClient = NarcistosAiClient(),
            voiceEngine = voiceEngine
        )
        val store = androidx.lifecycle.ViewModelStore()
        @Suppress("UNCHECKED_CAST")
        val managedVm = androidx.lifecycle.ViewModelProvider(
            store,
            object : androidx.lifecycle.ViewModelProvider.Factory {
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T =
                    viewModel as T
            }
        )[com.example.ui.SparringViewModel::class.java]

        try {
            val persona = com.example.data.colosseum.BattlePersonas.all.first()

            // Blank user-chosen axiom refuses to start the battle conversation
            val blankStarted = managedVm.startRandomPersonaBattle(
                persona = persona,
                axiomSource = com.example.data.colosseum.AxiomSource.USER_CHOSEN,
                userChosenAxiom = "   "
            )
            assertFalse(blankStarted)
            assertTrue(managedVm.uiState.value.activeDuel == null)

            // Valid user-chosen axiom starts battle with zero opponent messages (user speaks first)
            val userStarted = managedVm.startRandomPersonaBattle(
                persona = persona,
                axiomSource = com.example.data.colosseum.AxiomSource.USER_CHOSEN,
                userChosenAxiom = "Morality is aesthetic preference backed by force."
            )
            assertTrue(userStarted)
            val deadline = System.currentTimeMillis() + 1_500L
            while (System.currentTimeMillis() < deadline) {
                org.robolectric.shadows.ShadowLooper.idleMainLooper()
                if (managedVm.uiState.value.activeDuel != null) break
                Thread.sleep(15)
            }
            val userAxiomDuel = managedVm.uiState.value.activeDuel!!
            assertTrue(userAxiomDuel.isRandomBattle)
            assertEquals(com.example.data.colosseum.AxiomSource.USER_CHOSEN, userAxiomDuel.axiomSource)
            assertTrue(userAxiomDuel.turns.isEmpty())

            // Opponent-chosen axiom starts the conversation immediately with persona's opening line
            val oppStarted = managedVm.startRandomPersonaBattle(
                persona = persona,
                axiomSource = com.example.data.colosseum.AxiomSource.OPPONENT_CHOSEN,
                userChosenAxiom = null
            )
            assertTrue(oppStarted)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            val oppAxiomDuel = managedVm.uiState.value.activeDuel!!
            assertEquals(1, oppAxiomDuel.turns.size)
            assertEquals(persona.signatureAxiom, oppAxiomDuel.challengeAxiom)
        } finally {
            store.clear()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
    }

    @Test
    fun `market purchases and founding philosophical orders spend earned battle credits`() = runTest {
        // Starts with 50 credits -> cannot afford 100 CR Order yet
        val tooEarly = repository.foundPhilosophicalOrder(
            name = "Midnight Cynics",
            motto = "Spare no illusion.",
            emblem = com.example.data.colosseum.OrderEmblem.CYNIC_LANTERN,
            founderName = "Challenger_Alpha"
        )
        assertEquals(com.example.data.local.OrderActionStatus.INSUFFICIENT_CREDITS, tooEarly)

        // Purchase Iron Sophist title right away at lowered cost (35 CR -> 15 CR left)
        val ironSophist = com.example.data.colosseum.MarketCatalog.byId("title_iron_sophist")!!
        assertEquals(35, ironSophist.priceCredits)
        val buyStatus = repository.purchaseMarketItem(ironSophist)
        assertEquals(com.example.data.local.MarketPurchaseStatus.SUCCESS, buyStatus)

        var profile = repository.colosseumProfile.first()
        assertEquals(15, profile.credits)
        assertEquals("IRON SOPHIST", profile.equippedTitle)
        assertEquals("IRON SOPHIST", profile.badgeOfHonorText)

        // Win one battle (+100 Credits -> 115 CR) -> found Philosophical Order (100 CR -> 15 CR left)
        repository.recordDuelOutcome(userWon = true, earnedXp = 160, earnedCredits = 100)
        assertEquals(115, repository.colosseumProfile.first().credits)

        val foundStatus = repository.foundPhilosophicalOrder(
            name = "Midnight Cynics",
            motto = "Spare no illusion.",
            emblem = com.example.data.colosseum.OrderEmblem.CYNIC_LANTERN,
            founderName = "Challenger_Alpha"
        )
        assertEquals(com.example.data.local.OrderActionStatus.SUCCESS, foundStatus)

        profile = repository.colosseumProfile.first()
        assertEquals(15, profile.credits)
        assertEquals("Midnight Cynics", profile.currentOrder?.name)
        assertTrue(profile.currentOrder?.isCustomFounded == true)
    }

    @Test
    fun `crucible gate renders Google Play one-time unlock when unowned`() {
        composeTestRule.setContent {
            NarcistosTheme {
                com.example.ui.colosseum.ColosseumScreen(
                    profile = com.example.data.colosseum.ColosseumProfile(
                        hasCrucibleAccess = false,
                        credits = 150
                    ),
                    billingState = com.example.billing.BillingUiState(),
                    onStartDuel = { _, _ -> },
                    onSubmitAxiom = { false },
                    onUpdateUsername = {},
                    onBackToChat = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("crucible_paywall_gate").assertIsDisplayed()
        composeTestRule.onNodeWithText("UNLOCK THE CRUCIBLE • $2.99").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("unlock_crucible_play_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("gate_free_battle_button").performScrollTo().assertIsDisplayed()
    }
}
