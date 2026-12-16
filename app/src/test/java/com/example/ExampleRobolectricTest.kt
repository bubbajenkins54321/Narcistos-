package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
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
    fun `voice presets configure 4 male and 4 female Kokoro models across distinct styles`() {
        val males = com.example.data.ai.VoicePresets.maleVoices
        val females = com.example.data.ai.VoicePresets.femaleVoices
        val all = com.example.data.ai.VoicePresets.all

        assertEquals(4, males.size)
        assertEquals(4, females.size)
        assertEquals(8, all.size)

        // Distinct accent labels & GB/US accents across 4 male and 4 female voices
        assertEquals(4, males.map { it.accentLabel }.distinct().size)
        assertEquals(4, females.map { it.accentLabel }.distinct().size)
        assertEquals(setOf("GB", "US"), males.map { it.accentCode }.toSet())
        assertEquals(setOf("GB", "US"), females.map { it.accentCode }.toSet())

        // 8 distinct Kokoro speaker IDs and speaker hints matching kokoro-int8-en-v0_19
        assertEquals(setOf(9, 10, 5, 6), males.map { it.kokoroSpeakerId }.toSet())
        assertEquals(setOf(7, 8, 1, 3), females.map { it.kokoroSpeakerId }.toSet())
        assertEquals(8, all.map { it.speakerHint }.distinct().size)

        // Distinct pitch & rate calibration for System TTS fallback differentiation
        assertTrue(males.all { it.basePitch < 1.0f && it.styleDirection.isNotBlank() })
        assertTrue(females.all { it.basePitch > 1.0f && it.styleDirection.isNotBlank() })
        assertEquals(8, all.map { it.basePitch }.distinct().size)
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
    fun `ai client routes Groq first, OpenRouter second, and Gemini third on failures`() = runTest {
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

        // 1. Groq primary succeeds -> skips OpenRouter & Gemini
        val callsPrimary = mutableListOf<String>()
        val primaryClient = NarcistosAiClient(
            groqCaller = { callsPrimary += "groq"; validJson("From Groq") },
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
        assertEquals("From Groq", primaryResult.reply)
        assertEquals("Groq", primaryResult.gatewayProvider)
        assertEquals(listOf("groq"), callsPrimary)

        // 2. Groq fails -> OpenRouter 2nd fallback succeeds -> skips Gemini
        val callsSecond = mutableListOf<String>()
        val secondClient = NarcistosAiClient(
            groqCaller = { callsSecond += "groq"; error("Groq rate limit") },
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
        assertEquals("OpenRouter", secondResult.gatewayProvider)
        assertEquals(listOf("groq", "openrouter"), callsSecond)

        // 3. Groq fails, OpenRouter fails -> Vercel AI succeeds (skips OpenAI & Gemini)
        val callsVercel = mutableListOf<String>()
        val vercelClient = NarcistosAiClient(
            groqCaller = { callsVercel += "groq"; null },
            openRouterCaller = { callsVercel += "openrouter"; error("OpenRouter 429") },
            vercelAiCaller = { callsVercel += "vercel"; validJson("From Vercel AI") },
            openAiCaller = { callsVercel += "openai"; validJson("From OpenAI") },
            geminiCaller = { callsVercel += "gemini"; validJson("From Gemini") }
        )
        val vercelResult = vercelClient.evaluateTurn(
            userMessage = "Test premise",
            recentHistory = emptyList(),
            currentArenaLevel = 1,
            turnsAtLevel = 0,
            personalityDial = 3,
            mode = NarcistosMode.ARENA_SPARRING,
            unfilteredLanguage = false
        )
        assertEquals("From Vercel AI", vercelResult.reply)
        assertEquals("Vercel AI", vercelResult.gatewayProvider)
        assertEquals(listOf("groq", "openrouter", "vercel"), callsVercel)

        // 4. Groq, OpenRouter, Vercel AI fail -> OpenAI succeeds (skips Gemini)
        val callsOpenAi = mutableListOf<String>()
        val openAiClient = NarcistosAiClient(
            groqCaller = { callsOpenAi += "groq"; null },
            openRouterCaller = { callsOpenAi += "openrouter"; null },
            vercelAiCaller = { callsOpenAi += "vercel"; error("Vercel timeout") },
            openAiCaller = { callsOpenAi += "openai"; validJson("From OpenAI") },
            geminiCaller = { callsOpenAi += "gemini"; validJson("From Gemini") }
        )
        val openAiResult = openAiClient.evaluateTurn(
            userMessage = "Test premise",
            recentHistory = emptyList(),
            currentArenaLevel = 1,
            turnsAtLevel = 0,
            personalityDial = 3,
            mode = NarcistosMode.ARENA_SPARRING,
            unfilteredLanguage = false
        )
        assertEquals("From OpenAI", openAiResult.reply)
        assertEquals("OpenAI", openAiResult.gatewayProvider)
        assertEquals(listOf("groq", "openrouter", "vercel", "openai"), callsOpenAi)

        // 5. All four gateways fail or return invalid JSON -> Gemini fallback succeeds
        val callsThird = mutableListOf<String>()
        val thirdClient = NarcistosAiClient(
            groqCaller = { callsThird += "groq"; null },
            openRouterCaller = { callsThird += "openrouter"; "not valid json" },
            vercelAiCaller = { callsThird += "vercel"; null },
            openAiCaller = { callsThird += "openai"; null },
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
        assertEquals("Gemini", thirdResult.gatewayProvider)
        assertEquals(listOf("groq", "openrouter", "vercel", "openai", "gemini"), callsThird)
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
            groqCaller = { calls += "groq"; error("Groq temporary failure") },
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
        assertEquals(listOf("groq", "openrouter"), calls)
    }

    @Test
    fun `view model sendDuelArgument uses AI evaluation and surfaces errors without faking rebuttals`() = runTest {
        val voiceEngine = com.example.voice.NarcistosVoiceEngine(context)
        val failingClient = NarcistosAiClient(
            groqCaller = { error("Groq offline") },
            openRouterCaller = { error("OpenRouter offline") },
            vercelAiCaller = { error("Vercel AI offline") },
            openAiCaller = { error("OpenAI offline") },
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
    fun `sherpa voice engine scoring, pitch calibration, and lazy startup verify safely`() {
        val engine = com.example.voice.NarcistosVoiceEngine(
            context = context,
            kokoroAssetPresenceProvider = { true },
            sttAssetPresenceProvider = { true }
        )
        val readyDeadline = System.currentTimeMillis() + 1_500L
        while (System.currentTimeMillis() < readyDeadline) {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            if (engine.state.value.isKokoroBundled && engine.state.value.isSttBundled) break
            Thread.sleep(15)
        }
        assertTrue(engine.state.value.isKokoroBundled)
        assertTrue(engine.state.value.isSttBundled)
        assertEquals(com.example.data.ai.EmbeddedTtsStatus.UNINITIALIZED, engine.state.value.embeddedStatus)
        assertEquals(com.example.data.ai.EmbeddedTtsStatus.UNINITIALIZED, engine.state.value.sttStatus)
        engine.release()

        assertEquals(
            com.example.data.ai.VoiceGender.MALE,
            com.example.voice.NarcistosVoiceEngine.inferGender("bm_george")
        )
        assertEquals(
            com.example.data.ai.VoiceGender.FEMALE,
            com.example.voice.NarcistosVoiceEngine.inferGender("af_bella")
        )

        val femalePreset = com.example.data.ai.VoicePresets.byId("us_female")
        val maleGbPreset = com.example.data.ai.VoicePresets.byId("gb_male")
        assertTrue(
            com.example.voice.NarcistosVoiceEngine.computeEffectivePitch(maleGbPreset) <
                com.example.voice.NarcistosVoiceEngine.computeEffectivePitch(femalePreset)
        )
        assertTrue(
            com.example.voice.NarcistosVoiceEngine.computeEffectiveSpeechRate(
                preset = maleGbPreset,
                mode = NarcistosMode.STUDY_GUIDE
            ) < com.example.voice.NarcistosVoiceEngine.computeEffectiveSpeechRate(
                preset = maleGbPreset,
                mode = NarcistosMode.ARENA_SPARRING
            )
        )

        val kokoroMatchScore = com.example.voice.NarcistosVoiceEngine.scoreVoiceCandidate(
            voiceName = "af_bella",
            countryCode = "US",
            quality = android.speech.tts.Voice.QUALITY_HIGH,
            preset = femalePreset
        )
        val mismatchScore = com.example.voice.NarcistosVoiceEngine.scoreVoiceCandidate(
            voiceName = "bm_george",
            countryCode = "GB",
            quality = android.speech.tts.Voice.QUALITY_NORMAL,
            preset = femalePreset
        )
        assertTrue(kokoroMatchScore > mismatchScore)
    }

    @Test
    fun `interruptAndListen cancels in-flight reply and immediately starts listening`() = runTest {
        val voiceEngine = com.example.voice.NarcistosVoiceEngine(
            context = context,
            speechRecognitionAvailabilityProvider = { true },
            sttAssetPresenceProvider = { false }
        )
        val slowClient = NarcistosAiClient(
            openAiCaller = {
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
                    activeEngineLabel = "Sherpa-ONNX (Kokoro + Zipformer)",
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

    @Test
    fun `neural voices dialog displays 4 male and 4 female voices and handles selection`() {
        var selectedId: String? = null
        var testedVoice = false

        composeTestRule.setContent {
            NarcistosTheme {
                com.example.ui.NeuralVoicesDialog(
                    uiState = SparringUiState(preferredVoicePresetId = "gb_male"),
                    onVoicePresetSelected = { selectedId = it },
                    onTestVoice = { testedVoice = true },
                    onOpenTtsSettings = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("neural_voices_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialog_male_voices_section").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("dialog_female_voices_section").performScrollTo().assertIsDisplayed()

        com.example.data.ai.VoicePresets.all.forEach { preset ->
            composeTestRule.onNodeWithTag("voice_preset_${preset.id}").performScrollTo().assertIsDisplayed()
        }

        composeTestRule.onNodeWithTag("voice_preset_us_female_sarah").performScrollTo().performClick()
        assertEquals("us_female_sarah", selectedId)

        composeTestRule.onNodeWithTag("dialog_test_voice_button").performScrollTo().performClick()
        assertTrue(testedVoice)
    }

    @Test
    fun `embedded sherpa tts and stt keep startup lazy and degrade safely when assets absent`() {
        // Verify both sherpa-onnx OfflineTts and OnlineRecognizer resolve on classpath
        assertEquals("OfflineTts", com.k2fsa.sherpa.onnx.OfflineTts::class.java.simpleName)
        assertEquals("OnlineRecognizer", com.k2fsa.sherpa.onnx.OnlineRecognizer::class.java.simpleName)

        // Chunk splitting and PCM16 synthesis output conversion
        val chunks = com.example.voice.EmbeddedKokoroSynthesizer.splitIntoSpeechChunks(
            "Reason is a scalpel. Cowardice avoids the cut. Test your premise now."
        )
        assertEquals(1, chunks.size)

        val longChunks = com.example.voice.EmbeddedKokoroSynthesizer.splitIntoSpeechChunks(
            text = "First philosophical proposition stands firm. Second dialectical counterexample exposes contradiction. Third empirical synthesis resolves the antinomy cleanly.",
            maxChunkChars = 70
        )
        assertTrue(longChunks.size >= 2)

        val pcm = com.example.voice.EmbeddedKokoroSynthesizer.floatToPcm16(floatArrayOf(-1.5f, 0f, 1.5f))
        assertEquals((-32767).toShort(), pcm[0])
        assertEquals(0.toShort(), pcm[1])
        assertEquals(32767.toShort(), pcm[2])

        // STT PCM16 -> float conversion and Zipformer ALL-CAPS sentence-case normalization
        val micFloats = com.example.voice.EmbeddedSherpaSttRecognizer.pcm16ToFloat(
            shortArrayOf(-32768, 0, 16384),
            count = 3
        )
        assertEquals(-1.0f, micFloats[0], 0.001f)
        assertEquals(0.0f, micFloats[1], 0.001f)
        assertEquals(0.5f, micFloats[2], 0.001f)

        assertEquals(
            "What do I mean about stoicism",
            com.example.voice.EmbeddedSherpaSttRecognizer.formatTranscript("  WHAT DO I MEAN ABOUT STOICISM  ")
        )
        assertEquals(
            "I think I'm ready",
            com.example.voice.EmbeddedSherpaSttRecognizer.formatTranscript("I THINK I'M READY")
        )

        // Missing assets degrade safely to FAILED_FALLBACK without throwing for both TTS and STT
        val missingTts = com.example.voice.EmbeddedKokoroSynthesizer(
            context = context,
            assetPresenceCheck = { false }
        )
        assertFalse(missingTts.ensureInitialized())
        assertEquals(com.example.data.ai.EmbeddedTtsStatus.FAILED_FALLBACK, missingTts.status.value)
        missingTts.release()

        val missingStt = com.example.voice.EmbeddedSherpaSttRecognizer(
            context = context,
            assetPresenceCheck = { false }
        )
        assertFalse(missingStt.ensureInitialized())
        assertEquals(com.example.data.ai.EmbeddedTtsStatus.FAILED_FALLBACK, missingStt.status.value)
        missingStt.release()
    }

    @Test
    fun `voice engine mode persists and migrates legacy routing names cleanly`() = runTest {
        var prefs = repository.preferences.first()
        assertEquals(com.example.data.ai.VoiceEngineMode.SHERPA_PRIMARY, prefs.voiceEngineMode)

        repository.setVoiceEngineMode(com.example.data.ai.VoiceEngineMode.SYSTEM_TTS)
        prefs = repository.preferences.first()
        assertEquals(com.example.data.ai.VoiceEngineMode.SYSTEM_TTS, prefs.voiceEngineMode)

        repository.setVoiceEngineMode(com.example.data.ai.VoiceEngineMode.SHERPA_PRIMARY)
        prefs = repository.preferences.first()
        assertEquals(com.example.data.ai.VoiceEngineMode.SHERPA_PRIMARY, prefs.voiceEngineMode)

        assertEquals(
            com.example.data.ai.VoiceEngineMode.SHERPA_PRIMARY,
            com.example.data.ai.VoiceEngineMode.fromName("AUTO_EMBEDDED_FIRST")
        )
        assertEquals(
            com.example.data.ai.VoiceEngineMode.SYSTEM_TTS,
            com.example.data.ai.VoiceEngineMode.fromName("MARMALADE_OR_SYSTEM")
        )
    }

    @Test
    fun `philosophical archetype persists and injects archetype directive into ai prompt`() = runTest {
        assertEquals(
            com.example.data.ai.PhilosophicalArchetype.DIOGENES,
            repository.preferences.first().philosophicalArchetype
        )

        repository.setPhilosophicalArchetype(com.example.data.ai.PhilosophicalArchetype.MARCUS_AURELIUS)
        assertEquals(
            com.example.data.ai.PhilosophicalArchetype.MARCUS_AURELIUS,
            repository.preferences.first().philosophicalArchetype
        )

        repository.setPhilosophicalArchetype(com.example.data.ai.PhilosophicalArchetype.NIETZSCHE)
        assertEquals(
            com.example.data.ai.PhilosophicalArchetype.NIETZSCHE,
            repository.preferences.first().philosophicalArchetype
        )

        var capturedPrompt = ""
        val client = NarcistosAiClient(
            groqCaller = { prompt ->
                capturedPrompt = prompt
                """
                {
                  "arena_delta": 0,
                  "definite_redirect": false,
                  "detected_fallacies": [],
                  "is_repetition": false,
                  "judo_technique": "Hammer Check",
                  "steelman": null,
                  "reply": "Test"
                }
                """.trimIndent()
            }
        )

        client.evaluateTurn(
            userMessage = "Comfort is the purpose of life.",
            recentHistory = emptyList(),
            currentArenaLevel = 1,
            turnsAtLevel = 0,
            personalityDial = 5,
            mode = NarcistosMode.ARENA_SPARRING,
            unfilteredLanguage = false,
            archetype = com.example.data.ai.PhilosophicalArchetype.NIETZSCHE
        )

        assertTrue(capturedPrompt.contains("PHILOSOPHICAL_ARCHETYPE: Friedrich Nietzsche"))
        assertTrue(capturedPrompt.contains("Uncompromising & Intense"))
    }

    @Test
    fun `debate sessions archive past transcripts track fallacies and allow switching or deleting`() = runTest {
        repository.ensureInitialized()
        val firstSessionId = repository.getActiveSessionId()
        repository.appendUserMessage("Everyone agrees with me so I am right.")
        repository.appendNarcistosMessage(
            content = "Consensus is not truth.",
            judoTechnique = "Fallacy Expose",
            steelman = null,
            fallacies = listOf("Bandwagon Fallacy", "Appeal to Popularity"),
            isRepetition = false,
            isDefiniteRedirect = false,
            heldSticky = false
        )

        var sessions = repository.sessions.first()
        assertEquals(1, sessions.size)
        val archivedFirst = sessions.first()
        assertEquals(2, archivedFirst.fallacyCount)
        assertEquals(listOf("Bandwagon Fallacy", "Appeal to Popularity"), archivedFirst.parsedFallaciesSummary)

        // Reset creates a fresh active session while preserving the past bout in history
        val resetOk = repository.resetSparringThread(com.example.data.ai.PhilosophicalArchetype.MARCUS_AURELIUS)
        assertTrue(resetOk)
        sessions = repository.sessions.first()
        assertEquals(2, sessions.size)

        val secondSessionId = repository.getActiveSessionId()
        assertTrue(secondSessionId != firstSessionId)

        // Switching back loads the first bout's transcript
        repository.switchSession(firstSessionId)
        assertEquals(firstSessionId, repository.getActiveSessionId())
        val loadedMessages = repository.messages.first()
        assertTrue(loadedMessages.any { it.content.contains("Everyone agrees with me") })

        // Deleting archived second session removes it
        repository.deleteSession(secondSessionId)
        sessions = repository.sessions.first()
        assertEquals(1, sessions.size)
        assertEquals(firstSessionId, sessions.first().id)
    }

    @Test
    fun `google play subscription pass and credit packs update profile and entitlement`() = runTest {
        val passEval = com.example.billing.evaluatePurchaseEntitlement(
            purchases = listOf(
                com.example.billing.PurchaseRecord(
                    products = listOf(com.example.billing.ColosseumBillingManager.PRODUCT_PASS_MONTHLY),
                    purchaseState = com.android.billingclient.api.Purchase.PurchaseState.PURCHASED,
                    isAcknowledged = false,
                    purchaseToken = "sub_tok_1"
                )
            ),
            targetProductId = com.example.billing.ColosseumBillingManager.PRODUCT_PASS_MONTHLY
        )
        assertTrue(passEval.hasActiveEntitlement)
        assertEquals(listOf("sub_tok_1"), passEval.tokensToAcknowledge)

        repository.addCredits(500)
        repository.setPassSubscribed(true)
        val profile = repository.colosseumProfile.first()
        assertEquals(550, profile.credits)
        assertTrue(profile.isSubscribed)
    }

    @Test
    fun `debate history drawer displays archived sessions fallacies and handles actions`() {
        var newSessionClicked = false
        var selectedSessionId: String? = null
        var deletedSessionId: String? = null

        val pastSession = com.example.data.local.DebateSessionEntity(
            id = "session_1",
            title = "Free Will vs Determinism",
            archetype = com.example.data.ai.PhilosophicalArchetype.NIETZSCHE.name,
            messageCount = 6,
            fallacyCount = 2,
            fallaciesSummaryJson = "[\"Strawman\",\"Equivocation\"]",
            lastMessagePreview = "You confuse fatalism with causal necessity.",
            isActive = false
        )

        composeTestRule.setContent {
            NarcistosTheme {
                com.example.ui.DebateHistoryDrawerContent(
                    sessions = listOf(pastSession),
                    activeSessionId = null,
                    onNewSession = { newSessionClicked = true },
                    onSelectSession = { selectedSessionId = it },
                    onDeleteSession = { deletedSessionId = it },
                    onCloseDrawer = {}
                )
            }
        }

        composeTestRule.onNodeWithText("DEBATE ARCHIVES").assertIsDisplayed()
        composeTestRule.onNodeWithText("Free Will vs Determinism").assertIsDisplayed()
        composeTestRule.onNodeWithText("2 Fallacies").assertIsDisplayed()

        composeTestRule.onNodeWithTag("session_card_session_1").performClick()
        composeTestRule.onNodeWithText("Strawman").assertIsDisplayed()
        composeTestRule.onNodeWithText("Equivocation").assertIsDisplayed()

        composeTestRule.onNodeWithTag("resume_session_session_1").performClick()
        assertEquals("session_1", selectedSessionId)

        composeTestRule.onNodeWithTag("delete_session_session_1").performClick()
        assertEquals("session_1", deletedSessionId)

        composeTestRule.onNodeWithTag("new_debate_session_button").performClick()
        assertTrue(newSessionClicked)
    }

    @Test
    fun `expanded market relics titles and monthly pass perks behave accurately`() = runTest {
        val shield = com.example.data.colosseum.MarketCatalog.byId("relic_dialectical_shield")!!
        val elixir = com.example.data.colosseum.MarketCatalog.byId("relic_overman_elixir")!!
        val lens = com.example.data.colosseum.MarketCatalog.byId("relic_socratic_insight")!!
        val sovereignTitle = com.example.data.colosseum.MarketCatalog.byId("title_cynic_sovereign")!!

        // Verify new Prestige Titles exist
        assertTrue(com.example.data.colosseum.MarketCatalog.byId("title_stoic_tribune") != null)
        assertTrue(com.example.data.colosseum.MarketCatalog.byId("title_apex_dialectician") != null)
        assertEquals(220, sovereignTitle.priceCredits)

        // Add 1,500 credits (Sovereign Vault SKU) & verify helper mapping
        assertEquals(1500, com.example.billing.ColosseumBillingManager.creditsForProductId(com.example.billing.ColosseumBillingManager.PRODUCT_CREDITS_1500))
        repository.addCredits(1500)

        assertEquals(com.example.data.local.MarketPurchaseStatus.SUCCESS, repository.purchaseMarketItem(shield))
        assertEquals(com.example.data.local.MarketPurchaseStatus.SUCCESS, repository.purchaseMarketItem(elixir))
        assertEquals(com.example.data.local.MarketPurchaseStatus.SUCCESS, repository.purchaseMarketItem(lens))
        assertEquals(com.example.data.local.MarketPurchaseStatus.SUCCESS, repository.purchaseMarketItem(sovereignTitle))

        var profile = repository.colosseumProfile.first()
        assertEquals(1, profile.dialecticalShields)
        assertEquals(3, profile.xpBoostTurns)
        assertEquals(1, profile.insightTokens)
        assertEquals("CYNIC SOVEREIGN", profile.equippedTitle)

        // Consume one shield, one XP boost turn, and one insight token
        assertTrue(repository.consumeDialecticalShield())
        assertTrue(repository.consumeXpBoostTurn())
        assertTrue(repository.consumeInsightToken())

        profile = repository.colosseumProfile.first()
        assertEquals(0, profile.dialecticalShields)
        assertEquals(2, profile.xpBoostTurns)
        assertEquals(0, profile.insightTokens)

        // Monthly Pass grants 50% discount on founding Philosophical Orders (50 CR instead of 100 CR)
        repository.setPassSubscribed(true)
        profile = repository.colosseumProfile.first()
        assertEquals(50, profile.effectiveFoundOrderCost)
        assertEquals(1.25f, profile.passCreditBonusMultiplier, 0.001f)

        val creditsBeforeOrder = profile.credits
        val foundStatus = repository.foundPhilosophicalOrder(
            name = "Cynic Vanguard",
            motto = "Reason over comfort.",
            emblem = com.example.data.colosseum.OrderEmblem.NIETZSCHEAN_HAMMER,
            founderName = "Challenger_Alpha"
        )
        assertEquals(com.example.data.local.OrderActionStatus.SUCCESS, foundStatus)
        assertEquals(creditsBeforeOrder - 50, repository.colosseumProfile.first().credits)
    }

    @Test
    fun `agora market modal filters items and triggers vault purchase`() {
        var vault1500Clicked = false

        composeTestRule.setContent {
            NarcistosTheme {
                com.example.ui.market.MarketAndOrdersModal(
                    profile = com.example.data.colosseum.ColosseumProfile(
                        credits = 500,
                        dialecticalShields = 1,
                        insightTokens = 1
                    ),
                    arenaRulesLevel = 3,
                    marketNotice = null,
                    onPurchaseItem = {},
                    onEquipTitle = {},
                    onUseComposureTonic = {},
                    onFoundOrder = { _, _, _ -> },
                    onJoinOrder = {},
                    onLeaveOrder = {},
                    onDismissNotice = {},
                    onDismiss = {},
                    onPurchaseCredits1500 = { vault1500Clicked = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("agora_market_list").performScrollToKey("market_filter_row")
        composeTestRule.onNodeWithTag("market_filter_vault").performClick()
        composeTestRule.onNodeWithTag("agora_market_list").performScrollToKey("play_vault_bundles")
        composeTestRule.onNodeWithTag("vault_buy_1500").assertIsDisplayed().performClick()
        assertTrue(vault1500Clicked)
    }

    @Test
    fun `privacy play info dialog displays disclosures and closes`() {
        var privacyClosed = false

        composeTestRule.setContent {
            NarcistosTheme {
                com.example.ui.PrivacyAndPlayInfoDialog(
                    onDismiss = { privacyClosed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("privacy_play_info_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("Privacy, Billing & AI Transparency").assertIsDisplayed()
        composeTestRule.onNodeWithTag("close_privacy_info_button").performClick()
        assertTrue(privacyClosed)
    }

    @Test
    fun `main activity launches and displays initial cynical sage screen without crashing`() {
        val controller = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        try {
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
            Thread.sleep(250)
            org.robolectric.shadows.ShadowLooper.idleMainLooper()

            val activity = controller.get()
            assertFalse(activity.isFinishing)
            assertFalse(activity.isDestroyed)
        } finally {
            controller.pause().stop().destroy()
            org.robolectric.shadows.ShadowLooper.idleMainLooper()
        }
    }

    @Test
    fun `daily turn quota enforces 8 free turns, UTC rollover, credit spending, refunds, and pass bypass`() = runTest {
        val day2Ms = System.currentTimeMillis()
        val day1Ms = day2Ms - 86_400_000L

        // Consume all 8 free turns on Day 1
        repeat(com.example.data.colosseum.ColosseumProfile.DAILY_FREE_SPARRING_TURNS) { idx ->
            val res = repository.consumeTurnQuota(spendCreditsIfNeeded = false, nowMs = day1Ms)
            assertTrue("Expected turn ${idx + 1} allowed", res is com.example.data.local.TurnConsumptionResult.Allowed)
            val allowed = res as com.example.data.local.TurnConsumptionResult.Allowed
            assertTrue(allowed.usedFreeTurn)
            assertEquals(0, allowed.spentCredits)
            assertFalse(allowed.isUnlimitedPass)
        }

        // 9th turn without credit spend is Exhausted
        val exhausted = repository.consumeTurnQuota(spendCreditsIfNeeded = false, nowMs = day1Ms)
        assertTrue(exhausted is com.example.data.local.TurnConsumptionResult.Exhausted)

        // With spendCreditsIfNeeded = true, spends 10 CR (50 -> 40)
        val paidTurn = repository.consumeTurnQuota(spendCreditsIfNeeded = true, nowMs = day1Ms)
        assertTrue(paidTurn is com.example.data.local.TurnConsumptionResult.Allowed)
        val paidAllowed = paidTurn as com.example.data.local.TurnConsumptionResult.Allowed
        assertFalse(paidAllowed.usedFreeTurn)
        assertEquals(10, paidAllowed.spentCredits)
        assertEquals(40, repository.colosseumProfile.first().credits)

        // Refunding restores the 10 CR back to 50 CR
        repository.refundTurnQuota(paidAllowed, nowMs = day1Ms)
        assertEquals(50, repository.colosseumProfile.first().credits)

        // Rolling into next UTC day resets free turns back to 8/8
        val day2Turn = repository.consumeTurnQuota(spendCreditsIfNeeded = false, nowMs = day2Ms)
        assertTrue(day2Turn is com.example.data.local.TurnConsumptionResult.Allowed)
        assertEquals(1, repository.colosseumProfile.first().dailyFreeTurnsUsed)
        assertEquals(7, repository.colosseumProfile.first().remainingFreeTurnsToday)

        // Monthly Pass bypasses daily limit completely without deducting free turns or credits
        repository.setPassSubscribed(true)
        val passTurn = repository.consumeTurnQuota(spendCreditsIfNeeded = false, nowMs = day2Ms)
        assertTrue(passTurn is com.example.data.local.TurnConsumptionResult.Allowed)
        assertTrue((passTurn as com.example.data.local.TurnConsumptionResult.Allowed).isUnlimitedPass)
        assertEquals(50, repository.colosseumProfile.first().credits)
    }

    @Test
    fun `turn quota paywall dialog renders upgrade and credit spend CTAs and dispatches clicks`() {
        var spendClicked = false
        var passClicked = false
        var buy100Clicked = false
        var buy500Clicked = false
        var dismissed = false

        composeTestRule.setContent {
            NarcistosTheme {
                com.example.ui.TurnQuotaPaywallDialog(
                    profile = com.example.data.colosseum.ColosseumProfile(
                        credits = 40,
                        dailyFreeTurnsUsed = 8
                    ),
                    billingState = com.example.billing.BillingUiState(),
                    hasPendingInput = true,
                    onSpendCreditsForTurn = { spendClicked = true },
                    onPurchaseMonthlyPass = { passClicked = true },
                    onPurchaseCredits100 = { buy100Clicked = true },
                    onPurchaseCredits500 = { buy500Clicked = true },
                    onDismiss = { dismissed = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("turn_quota_paywall_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("DAILY FREE LIMIT REACHED").assertIsDisplayed()

        composeTestRule.onNodeWithTag("quota_buy_pass_button").performScrollTo().performClick()
        assertTrue(passClicked)

        composeTestRule.onNodeWithTag("quota_spend_credits_button").performScrollTo().performClick()
        assertTrue(spendClicked)

        composeTestRule.onNodeWithTag("quota_buy_100_button").performScrollTo().performClick()
        assertTrue(buy100Clicked)

        composeTestRule.onNodeWithTag("quota_buy_500_button").performScrollTo().performClick()
        assertTrue(buy500Clicked)

        composeTestRule.onNodeWithTag("quota_dismiss_button").performClick()
        assertTrue(dismissed)
    }

    @Test
    fun `direct BuildConfig API keys route across Groq, OpenRouter, Vercel AI, OpenAI endpoints before Gemini`() = runTest {
        val validJson = { reply: String ->
            """
            {
              "arena_delta": 0,
              "definite_redirect": false,
              "detected_fallacies": [],
              "is_repetition": false,
              "judo_technique": "Direct Gateway",
              "steelman": null,
              "reply": "$reply"
            }
            """.trimIndent()
        }

        val hitUrls = mutableListOf<String>()
        val client = NarcistosAiClient(
            proxyEndpointUrlProvider = { null },
            groqApiKeyProvider = { "gsk_test_key" },
            openRouterApiKeyProvider = { "or_test_key" },
            vercelApiKeyProvider = { "vck_test_key" },
            openAiApiKeyProvider = { "sk_test_openai_key" },
            directGatewayTransport = { endpointUrl, apiKey, _, _, _, _ ->
                hitUrls += "$endpointUrl|$apiKey"
                when (endpointUrl) {
                    NarcistosAiClient.GROQ_CHAT_URL -> null
                    NarcistosAiClient.OPENROUTER_CHAT_URL -> null
                    NarcistosAiClient.VERCEL_AI_CHAT_URL -> null
                    else -> validJson("Direct OpenAI OK")
                }
            },
            geminiCaller = { validJson("Gemini Standby") }
        )

        val result = client.evaluateTurn(
            userMessage = "Test direct secrets routing",
            recentHistory = emptyList(),
            currentArenaLevel = 1,
            turnsAtLevel = 0,
            personalityDial = 3,
            mode = NarcistosMode.ARENA_SPARRING,
            unfilteredLanguage = false
        )

        assertEquals("Direct OpenAI OK", result.reply)
        assertEquals("OpenAI", result.gatewayProvider)
        assertEquals(
            listOf(
                "${NarcistosAiClient.GROQ_CHAT_URL}|gsk_test_key",
                "${NarcistosAiClient.OPENROUTER_CHAT_URL}|or_test_key",
                "${NarcistosAiClient.VERCEL_AI_CHAT_URL}|vck_test_key",
                "${NarcistosAiClient.OPENAI_CHAT_URL}|sk_test_openai_key"
            ),
            hitUrls
        )
    }
}
