package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
            .build()
        repository = SparringRepository(
            dao = database.sparringDao(),
            preferencesDataStore = UserPreferencesDataStore(context)
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `app name matches Narcistos`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Narcistos", appName)
    }

    @Test
    fun `arena rules lockout at level 10 persists 20 minutes and blocks reset`() = runTest {
        repository.ensureInitialized()
        val initialMessages = repository.messages.first()
        assertEquals(1, initialMessages.size)
        assertTrue(initialMessages.first().content.contains("philosophical gladiator"))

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
    fun `voice presets configure distinct natural studio neural voices across genders and accents`() {
        val presets = com.example.data.ai.VoicePresets.all
        assertTrue(presets.any { it.gender == com.example.data.ai.VoiceGender.MALE })
        assertTrue(presets.any { it.gender == com.example.data.ai.VoiceGender.FEMALE })
        assertTrue(presets.map { it.accentCode }.distinct().size >= 5)
        assertEquals(presets.size, presets.map { it.geminiVoiceName }.distinct().size)
        assertTrue(presets.all { it.geminiVoiceName.isNotBlank() && it.styleDirection.isNotBlank() })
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
    fun `colosseum subscription tiers differentiate Failed Auxiliary and Mental Gladiators`() = runTest {
        val freeTier = com.example.data.colosseum.SubscriptionTier.FAILED_AUXILIARY
        val paidTier = com.example.data.colosseum.SubscriptionTier.MENTAL_GLADIATORS

        assertFalse(freeTier.isPaid)
        assertTrue(paidTier.isPaid)
        assertEquals("Failed Auxiliary", freeTier.title)
        assertEquals("Mental Gladiators", paidTier.title)
        assertTrue(paidTier.badgeLabel.contains("MENTAL GLADIATOR"))

        // Persistence test
        repository.setColosseumTier(paidTier)
        var profile = repository.colosseumProfile.first()
        assertEquals(paidTier, profile.tier)
        assertTrue(profile.badgeOfHonorText.contains("MENTAL GLADIATOR"))

        repository.setColosseumTier(freeTier)
        profile = repository.colosseumProfile.first()
        assertEquals(freeTier, profile.tier)
    }

    @Test
    fun `colosseum ranks span levels 1 through 20 culminating at Invictus with badge evolution`() {
        assertEquals("Auxiliary Recruit", com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(1))
        assertEquals("Socratic Initiate", com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(2))
        assertEquals("Übermensch", com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(19))
        assertEquals("Invictus", com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(20))

        // Verify badge evolution across Level 1..20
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
        assertEquals(1f, invictusProfile.overallRankProgress, 0.001f)

        val recruitProfile = com.example.data.colosseum.ColosseumProfile(level = 1)
        assertFalse(recruitProfile.isInvictus)
        assertEquals("Auxiliary Recruit", recruitProfile.rankTitle)
    }

    @Test
    fun `colosseum rooms include open chambers and paid VIP High Council`() {
        val rooms = com.example.data.colosseum.ColosseumRooms.all
        assertEquals(6, rooms.size)

        val publicRooms = rooms.filter { !it.requiresPaidTier }
        val vipRooms = rooms.filter { it.requiresPaidTier }

        assertEquals(5, publicRooms.size)
        assertEquals(1, vipRooms.size)
        assertEquals("high_council_vip", vipRooms.first().id)
        assertTrue(vipRooms.first().title.contains("High Council"))
    }

    @Test
    fun `colosseum duel victory and sparring XP advance gladiator level toward Invictus`() = runTest {
        val initialProfile = repository.colosseumProfile.first()
        assertEquals(1, initialProfile.level)

        // Record a duel win with 200 XP
        repository.recordDuelOutcome(userWon = true, earnedXp = 200)
        var updatedProfile = repository.colosseumProfile.first()

        assertEquals(1, updatedProfile.wins)
        assertEquals(0, updatedProfile.losses)
        // 40 initial XP + 200 = 240 XP >= 150 required for Level 1, so level increases to 2
        assertTrue(updatedProfile.level >= 2)
        assertEquals(com.example.data.colosseum.ColosseumRanks.rankTitleForLevel(updatedProfile.level), updatedProfile.rankTitle)

        // Award massive XP to verify Level 20 Invictus cap
        repository.awardSparringXp(50_000)
        updatedProfile = repository.colosseumProfile.first()
        assertEquals(20, updatedProfile.level)
        assertTrue(updatedProfile.isInvictus)
        assertEquals("Invictus", updatedProfile.rankTitle)
    }

    @Test
    fun `submitting axiom challenge requires paid tier and adds to board`() = runTest {
        // Free tier (Failed Auxiliary) is rejected from submitting axioms
        repository.setColosseumTier(com.example.data.colosseum.SubscriptionTier.FAILED_AUXILIARY)
        val freeAxiomAdded = repository.addCustomAxiomChallenge(
            axiom = "Consciousness is an epiphenomenon.",
            authorName = "Gladiator_One",
            authorLevel = 1
        )
        assertFalse(freeAxiomAdded)
        assertEquals(0, repository.colosseumProfile.first().customAxioms.size)

        // Paid tier (Mental Gladiators) can submit axioms for anyone to challenge
        repository.setColosseumTier(com.example.data.colosseum.SubscriptionTier.MENTAL_GLADIATORS)
        val paidAxiomAdded = repository.addCustomAxiomChallenge(
            axiom = "Determinism obliterates moral guilt.",
            authorName = "Marcus_Gladiator",
            authorLevel = 5
        )
        assertTrue(paidAxiomAdded)

        val profile = repository.colosseumProfile.first()
        assertEquals(1, profile.customAxioms.size)
        assertEquals("Determinism obliterates moral guilt.", profile.customAxioms.first().axiom)
        assertEquals(com.example.data.colosseum.SubscriptionTier.MENTAL_GLADIATORS, profile.customAxioms.first().authorTier)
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
    fun `billing entitlement grants Mental Gladiators only on PURCHASED product and respects PENDING`() {
        val productId = com.example.billing.ColosseumBillingManager.PRODUCT_MENTAL_GLADIATORS_MONTHLY

        // Empty list -> free tier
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
        composeTestRule.onNodeWithText("RULES OF THE ARENA").assertIsDisplayed()
        composeTestRule.onNodeWithText("FAFO BOUNDARY GUIDELINES (1–10)").assertIsDisplayed()
        composeTestRule.onNodeWithText("PHILOSOPHICAL CONSTRAINTS").assertIsDisplayed()
        composeTestRule.onNodeWithText("Defensive Friction • 5/10").assertIsDisplayed()

        composeTestRule.onNodeWithTag("acknowledge_arena_rules_button").performClick()
        assertTrue(dismissed)
    }
}
