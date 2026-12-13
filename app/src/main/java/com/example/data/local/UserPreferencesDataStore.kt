package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ai.NarcistosMode
import com.example.data.ai.VoiceEngineMode
import com.example.data.ai.VoicePresets
import com.example.data.colosseum.AxiomChallenge
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.ColosseumRanks
import com.example.data.colosseum.DefaultPhilosophicalOrders
import com.example.data.colosseum.MarketItem
import com.example.data.colosseum.MarketItemCategory
import com.example.data.colosseum.OrderEmblem
import com.example.data.colosseum.PhilosophicalOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

import com.example.data.ai.PhilosophicalArchetype

private val Context.narcistosPrefs by preferencesDataStore(name = "narcistos_preferences")

data class NarcistosPreferences(
    val personalityDial: Int = 3,
    val mode: NarcistosMode = NarcistosMode.ARENA_SPARRING,
    val autoSpeakEnabled: Boolean = true,
    val preferredVoicePresetId: String = VoicePresets.all.first().id,
    val voiceEngineMode: VoiceEngineMode = VoiceEngineMode.SHERPA_PRIMARY,
    val preferredVoiceName: String? = null,
    val unfilteredLanguageEnabled: Boolean = false,
    val ageVerified18Plus: Boolean = false,
    val philosophicalArchetype: PhilosophicalArchetype = PhilosophicalArchetype.DIOGENES,
    val isPassSubscribed: Boolean = false
)

enum class MarketPurchaseStatus {
    SUCCESS,
    INSUFFICIENT_CREDITS,
    ALREADY_OWNED
}

enum class OrderActionStatus {
    SUCCESS,
    INSUFFICIENT_CREDITS,
    INVALID_INPUT
}

sealed interface TurnConsumptionResult {
    data class Allowed(
        val usedFreeTurn: Boolean,
        val spentCredits: Int,
        val isUnlimitedPass: Boolean = false
    ) : TurnConsumptionResult

    data object Exhausted : TurnConsumptionResult
}

class UserPreferencesDataStore(private val context: Context) {
    private object Keys {
        val PERSONALITY_DIAL = intPreferencesKey("personality_dial")
        val NARCISTOS_MODE = stringPreferencesKey("narcistos_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_enabled")
        val VOICE_PRESET_ID = stringPreferencesKey("preferred_voice_preset_id")
        val VOICE_ENGINE_MODE = stringPreferencesKey("voice_engine_mode")
        val PREFERRED_VOICE = stringPreferencesKey("preferred_voice_name")
        val UNFILTERED_LANGUAGE = booleanPreferencesKey("unfiltered_language_enabled")
        val AGE_VERIFIED_18_PLUS = booleanPreferencesKey("age_verified_18_plus")
        val PHILOSOPHICAL_ARCHETYPE = stringPreferencesKey("philosophical_archetype")
        val IS_PASS_SUBSCRIBED = booleanPreferencesKey("is_pass_subscribed")

        val COLOSSEUM_USERNAME = stringPreferencesKey("colosseum_username")
        val CRUCIBLE_UNLOCKED = booleanPreferencesKey("crucible_unlocked")
        val COLOSSEUM_LEVEL = intPreferencesKey("colosseum_level")
        val COLOSSEUM_XP = intPreferencesKey("colosseum_xp")
        val COLOSSEUM_WINS = intPreferencesKey("colosseum_wins")
        val COLOSSEUM_LOSSES = intPreferencesKey("colosseum_losses")
        val COLOSSEUM_CUSTOM_AXIOMS = stringPreferencesKey("colosseum_custom_axioms_json")

        val CREDITS_BALANCE = intPreferencesKey("sage_credits_balance")
        val OWNED_MARKET_ITEMS = stringPreferencesKey("owned_market_items_json")
        val EQUIPPED_TITLE = stringPreferencesKey("equipped_market_title")
        val DOUBLE_CREDITS_TOKENS = intPreferencesKey("double_credits_tokens")
        val COMPOSURE_TONICS = intPreferencesKey("composure_tonics")
        val DIALECTICAL_SHIELDS = intPreferencesKey("dialectical_shields")
        val XP_BOOST_TURNS = intPreferencesKey("xp_boost_turns")
        val INSIGHT_TOKENS = intPreferencesKey("insight_tokens")
        val CURRENT_ORDER_JSON = stringPreferencesKey("current_philosophical_order_json")
        val DAILY_FREE_TURNS_USED = intPreferencesKey("daily_free_turns_used")
        val DAILY_QUOTA_DAY_EPOCH = longPreferencesKey("daily_quota_day_epoch")

        // Legacy keys for seamless migration
        val LEGACY_COLISEUM_USERNAME = stringPreferencesKey("coliseum_username")
        val LEGACY_COLISEUM_LEVEL = intPreferencesKey("coliseum_level")
        val LEGACY_COLISEUM_XP = intPreferencesKey("coliseum_xp")
        val LEGACY_COLISEUM_WINS = intPreferencesKey("coliseum_wins")
        val LEGACY_COLISEUM_LOSSES = intPreferencesKey("coliseum_losses")
        val LEGACY_COLISEUM_CUSTOM_AXIOMS = stringPreferencesKey("coliseum_custom_axioms_json")
    }

    val preferences: Flow<NarcistosPreferences> = context.narcistosPrefs.data.map { prefs ->
        val ageVerified = prefs[Keys.AGE_VERIFIED_18_PLUS] ?: false
        val unfiltered = if (ageVerified) (prefs[Keys.UNFILTERED_LANGUAGE] ?: false) else false
        val archetype = PhilosophicalArchetype.fromName(prefs[Keys.PHILOSOPHICAL_ARCHETYPE])
        val isPassSub = prefs[Keys.IS_PASS_SUBSCRIBED] ?: false
        NarcistosPreferences(
            personalityDial = (prefs[Keys.PERSONALITY_DIAL] ?: 3).coerceIn(1, 10),
            mode = NarcistosMode.fromName(prefs[Keys.NARCISTOS_MODE]),
            autoSpeakEnabled = prefs[Keys.AUTO_SPEAK] ?: true,
            preferredVoicePresetId = prefs[Keys.VOICE_PRESET_ID] ?: VoicePresets.all.first().id,
            voiceEngineMode = VoiceEngineMode.fromName(prefs[Keys.VOICE_ENGINE_MODE]),
            preferredVoiceName = prefs[Keys.PREFERRED_VOICE],
            unfilteredLanguageEnabled = unfiltered,
            ageVerified18Plus = ageVerified,
            philosophicalArchetype = archetype,
            isPassSubscribed = isPassSub
        )
    }

    val colosseumProfile: Flow<ColosseumProfile> = context.narcistosPrefs.data.map { prefs ->
        val username = prefs[Keys.COLOSSEUM_USERNAME]
            ?: prefs[Keys.LEGACY_COLISEUM_USERNAME]
            ?: "Challenger_Alpha"
        val hasCrucibleAccess = prefs[Keys.CRUCIBLE_UNLOCKED] ?: false
        val level = (prefs[Keys.COLOSSEUM_LEVEL] ?: prefs[Keys.LEGACY_COLISEUM_LEVEL] ?: 1)
            .coerceIn(ColosseumRanks.MIN_LEVEL, ColosseumRanks.MAX_LEVEL)
        val xp = (prefs[Keys.COLOSSEUM_XP] ?: prefs[Keys.LEGACY_COLISEUM_XP] ?: 40)
            .coerceAtLeast(0)
        val wins = (prefs[Keys.COLOSSEUM_WINS] ?: prefs[Keys.LEGACY_COLISEUM_WINS] ?: 0)
            .coerceAtLeast(0)
        val losses = (prefs[Keys.COLOSSEUM_LOSSES] ?: prefs[Keys.LEGACY_COLISEUM_LOSSES] ?: 0)
            .coerceAtLeast(0)
        val credits = (prefs[Keys.CREDITS_BALANCE] ?: DEFAULT_STARTING_CREDITS).coerceAtLeast(0)
        val ownedItems = parseStringSetJson(prefs[Keys.OWNED_MARKET_ITEMS] ?: "[]")
        val equippedTitle = prefs[Keys.EQUIPPED_TITLE]
        val doubleTokens = (prefs[Keys.DOUBLE_CREDITS_TOKENS] ?: 0).coerceAtLeast(0)
        val tonics = (prefs[Keys.COMPOSURE_TONICS] ?: 0).coerceAtLeast(0)
        val shields = (prefs[Keys.DIALECTICAL_SHIELDS] ?: 0).coerceAtLeast(0)
        val xpBoostTurns = (prefs[Keys.XP_BOOST_TURNS] ?: 0).coerceAtLeast(0)
        val insightTokens = (prefs[Keys.INSIGHT_TOKENS] ?: 0).coerceAtLeast(0)
        val isPassSub = prefs[Keys.IS_PASS_SUBSCRIBED] ?: false
        val currentOrder = prefs[Keys.CURRENT_ORDER_JSON]?.let(::parseOrderJson)
        val customJson = prefs[Keys.COLOSSEUM_CUSTOM_AXIOMS]
            ?: prefs[Keys.LEGACY_COLISEUM_CUSTOM_AXIOMS]
            ?: "[]"
        val customAxioms = parseCustomAxiomsJson(customJson)
        val todayEpoch = System.currentTimeMillis() / MILLIS_PER_DAY
        val storedDayEpoch = prefs[Keys.DAILY_QUOTA_DAY_EPOCH] ?: todayEpoch
        val dailyTurnsUsed = if (storedDayEpoch == todayEpoch) {
            (prefs[Keys.DAILY_FREE_TURNS_USED] ?: 0).coerceAtLeast(0)
        } else {
            0
        }

        ColosseumProfile(
            username = username,
            hasCrucibleAccess = hasCrucibleAccess,
            level = level,
            xp = xp,
            wins = wins,
            losses = losses,
            credits = credits,
            ownedMarketItemIds = ownedItems,
            equippedTitle = equippedTitle,
            doubleCreditsTokens = doubleTokens,
            composureTonics = tonics,
            dialecticalShields = shields,
            xpBoostTurns = xpBoostTurns,
            insightTokens = insightTokens,
            isSubscribed = isPassSub,
            currentOrder = currentOrder,
            customAxioms = customAxioms,
            dailyFreeTurnsUsed = dailyTurnsUsed,
            dailyFreeTurnsLimit = ColosseumProfile.DAILY_FREE_SPARRING_TURNS
        )
    }

    suspend fun setPhilosophicalArchetype(archetype: PhilosophicalArchetype) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.PHILOSOPHICAL_ARCHETYPE] = archetype.name
        }
    }

    suspend fun setPassSubscribed(subscribed: Boolean) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.IS_PASS_SUBSCRIBED] = subscribed
        }
    }

    suspend fun addCredits(amount: Int) {
        if (amount <= 0) return
        context.narcistosPrefs.edit { prefs ->
            val current = (prefs[Keys.CREDITS_BALANCE] ?: DEFAULT_STARTING_CREDITS).coerceAtLeast(0)
            prefs[Keys.CREDITS_BALANCE] = current + amount
        }
    }

    suspend fun consumeTurnQuota(
        spendCreditsIfNeeded: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): TurnConsumptionResult {
        var result: TurnConsumptionResult = TurnConsumptionResult.Exhausted
        context.narcistosPrefs.edit { prefs ->
            val isPassSub = prefs[Keys.IS_PASS_SUBSCRIBED] ?: false
            if (isPassSub) {
                result = TurnConsumptionResult.Allowed(
                    usedFreeTurn = false,
                    spentCredits = 0,
                    isUnlimitedPass = true
                )
                return@edit
            }

            val todayEpoch = nowMs / MILLIS_PER_DAY
            val storedDayEpoch = prefs[Keys.DAILY_QUOTA_DAY_EPOCH] ?: todayEpoch
            val usedToday = if (storedDayEpoch == todayEpoch) {
                (prefs[Keys.DAILY_FREE_TURNS_USED] ?: 0).coerceAtLeast(0)
            } else {
                0
            }
            prefs[Keys.DAILY_QUOTA_DAY_EPOCH] = todayEpoch

            if (usedToday < ColosseumProfile.DAILY_FREE_SPARRING_TURNS) {
                prefs[Keys.DAILY_FREE_TURNS_USED] = usedToday + 1
                result = TurnConsumptionResult.Allowed(
                    usedFreeTurn = true,
                    spentCredits = 0,
                    isUnlimitedPass = false
                )
                return@edit
            }

            prefs[Keys.DAILY_FREE_TURNS_USED] = usedToday
            if (spendCreditsIfNeeded) {
                val currentCredits = (prefs[Keys.CREDITS_BALANCE] ?: DEFAULT_STARTING_CREDITS).coerceAtLeast(0)
                if (currentCredits >= ColosseumProfile.CREDIT_COST_PER_EXTRA_TURN) {
                    prefs[Keys.CREDITS_BALANCE] = currentCredits - ColosseumProfile.CREDIT_COST_PER_EXTRA_TURN
                    result = TurnConsumptionResult.Allowed(
                        usedFreeTurn = false,
                        spentCredits = ColosseumProfile.CREDIT_COST_PER_EXTRA_TURN,
                        isUnlimitedPass = false
                    )
                    return@edit
                }
            }

            result = TurnConsumptionResult.Exhausted
        }
        return result
    }

    suspend fun refundTurnQuota(
        consumed: TurnConsumptionResult.Allowed,
        nowMs: Long = System.currentTimeMillis()
    ) {
        if (consumed.isUnlimitedPass) return
        context.narcistosPrefs.edit { prefs ->
            if (consumed.usedFreeTurn) {
                val todayEpoch = nowMs / MILLIS_PER_DAY
                val storedDayEpoch = prefs[Keys.DAILY_QUOTA_DAY_EPOCH] ?: todayEpoch
                if (storedDayEpoch == todayEpoch) {
                    val used = (prefs[Keys.DAILY_FREE_TURNS_USED] ?: 0).coerceAtLeast(0)
                    prefs[Keys.DAILY_FREE_TURNS_USED] = (used - 1).coerceAtLeast(0)
                }
            }
            if (consumed.spentCredits > 0) {
                val currentCredits = (prefs[Keys.CREDITS_BALANCE] ?: DEFAULT_STARTING_CREDITS).coerceAtLeast(0)
                prefs[Keys.CREDITS_BALANCE] = currentCredits + consumed.spentCredits
            }
        }
    }

    suspend fun setPersonalityDial(level: Int) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.PERSONALITY_DIAL] = level.coerceIn(1, 10)
        }
    }

    suspend fun setMode(mode: NarcistosMode) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.NARCISTOS_MODE] = mode.name
        }
    }

    suspend fun setAutoSpeakEnabled(enabled: Boolean) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.AUTO_SPEAK] = enabled
        }
    }

    suspend fun setVoicePresetId(presetId: String) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.VOICE_PRESET_ID] = presetId
            prefs.remove(Keys.PREFERRED_VOICE)
        }
    }

    suspend fun setVoiceEngineMode(mode: VoiceEngineMode) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.VOICE_ENGINE_MODE] = mode.name
        }
    }

    suspend fun setPreferredVoiceName(voiceName: String?) {
        context.narcistosPrefs.edit { prefs ->
            if (voiceName.isNullOrBlank()) {
                prefs.remove(Keys.PREFERRED_VOICE)
            } else {
                prefs[Keys.PREFERRED_VOICE] = voiceName
            }
        }
    }

    suspend fun setAgeVerifiedAndEnableUnfiltered(verified: Boolean, enableUnfiltered: Boolean) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.AGE_VERIFIED_18_PLUS] = verified
            prefs[Keys.UNFILTERED_LANGUAGE] = verified && enableUnfiltered
        }
    }

    suspend fun setUnfilteredLanguageEnabled(enabled: Boolean) {
        context.narcistosPrefs.edit { prefs ->
            val isVerified = prefs[Keys.AGE_VERIFIED_18_PLUS] ?: false
            prefs[Keys.UNFILTERED_LANGUAGE] = isVerified && enabled
        }
    }

    suspend fun setCrucibleAccess(unlocked: Boolean) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.CRUCIBLE_UNLOCKED] = unlocked
        }
    }

    suspend fun setColosseumUsername(username: String) {
        val clean = username.trim().take(20).ifBlank { "Challenger_Alpha" }
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.COLOSSEUM_USERNAME] = clean
        }
    }

    suspend fun awardSparringXp(earnedXp: Int) {
        if (earnedXp <= 0) return
        context.narcistosPrefs.edit { prefs ->
            val currentLvl = (prefs[Keys.COLOSSEUM_LEVEL] ?: prefs[Keys.LEGACY_COLISEUM_LEVEL] ?: 1)
                .coerceIn(ColosseumRanks.MIN_LEVEL, ColosseumRanks.MAX_LEVEL)
            val currentXp = (prefs[Keys.COLOSSEUM_XP] ?: prefs[Keys.LEGACY_COLISEUM_XP] ?: 40)
                .coerceAtLeast(0)

            var newLvl = currentLvl
            var newXp = currentXp + earnedXp

            while (newLvl < ColosseumRanks.MAX_LEVEL && newXp >= ColosseumRanks.xpRequiredForLevel(newLvl)) {
                newXp -= ColosseumRanks.xpRequiredForLevel(newLvl)
                newLvl = (newLvl + 1).coerceAtMost(ColosseumRanks.MAX_LEVEL)
            }

            if (newLvl >= ColosseumRanks.MAX_LEVEL) {
                newLvl = ColosseumRanks.MAX_LEVEL
                newXp = ColosseumRanks.xpRequiredForLevel(ColosseumRanks.MAX_LEVEL)
            }

            prefs[Keys.COLOSSEUM_LEVEL] = newLvl
            prefs[Keys.COLOSSEUM_XP] = newXp
        }
    }

    suspend fun recordDuelOutcome(
        userWon: Boolean,
        earnedXp: Int,
        earnedCredits: Int,
        consumeDoubleCreditsToken: Boolean = false
    ) {
        context.narcistosPrefs.edit { prefs ->
            val currentLvl = (prefs[Keys.COLOSSEUM_LEVEL] ?: prefs[Keys.LEGACY_COLISEUM_LEVEL] ?: 1)
                .coerceIn(ColosseumRanks.MIN_LEVEL, ColosseumRanks.MAX_LEVEL)
            val currentXp = (prefs[Keys.COLOSSEUM_XP] ?: prefs[Keys.LEGACY_COLISEUM_XP] ?: 40)
                .coerceAtLeast(0)
            val wins = (prefs[Keys.COLOSSEUM_WINS] ?: prefs[Keys.LEGACY_COLISEUM_WINS] ?: 0) +
                (if (userWon) 1 else 0)
            val losses = (prefs[Keys.COLOSSEUM_LOSSES] ?: prefs[Keys.LEGACY_COLISEUM_LOSSES] ?: 0) +
                (if (userWon) 0 else 1)

            var newLvl = currentLvl
            var newXp = currentXp + earnedXp

            while (newLvl < ColosseumRanks.MAX_LEVEL && newXp >= ColosseumRanks.xpRequiredForLevel(newLvl)) {
                newXp -= ColosseumRanks.xpRequiredForLevel(newLvl)
                newLvl = (newLvl + 1).coerceAtMost(ColosseumRanks.MAX_LEVEL)
            }

            if (newLvl >= ColosseumRanks.MAX_LEVEL) {
                newLvl = ColosseumRanks.MAX_LEVEL
                newXp = ColosseumRanks.xpRequiredForLevel(ColosseumRanks.MAX_LEVEL)
            }

            val currentCredits = (prefs[Keys.CREDITS_BALANCE] ?: DEFAULT_STARTING_CREDITS).coerceAtLeast(0)
            prefs[Keys.COLOSSEUM_LEVEL] = newLvl
            prefs[Keys.COLOSSEUM_XP] = newXp
            prefs[Keys.COLOSSEUM_WINS] = wins
            prefs[Keys.COLOSSEUM_LOSSES] = losses
            prefs[Keys.CREDITS_BALANCE] = currentCredits + earnedCredits.coerceAtLeast(0)

            if (consumeDoubleCreditsToken) {
                val existingTokens = (prefs[Keys.DOUBLE_CREDITS_TOKENS] ?: 0).coerceAtLeast(0)
                prefs[Keys.DOUBLE_CREDITS_TOKENS] = (existingTokens - 1).coerceAtLeast(0)
            }

            if (userWon) {
                val existingOrder = prefs[Keys.CURRENT_ORDER_JSON]?.let(::parseOrderJson)
                if (existingOrder != null) {
                    val updatedOrder = existingOrder.copy(treasuryWins = existingOrder.treasuryWins + 1)
                    prefs[Keys.CURRENT_ORDER_JSON] = serializeOrderJson(updatedOrder)
                }
            }
        }
    }

    suspend fun purchaseMarketItem(item: MarketItem): MarketPurchaseStatus {
        var result = MarketPurchaseStatus.INSUFFICIENT_CREDITS
        context.narcistosPrefs.edit { prefs ->
            val currentCredits = (prefs[Keys.CREDITS_BALANCE] ?: DEFAULT_STARTING_CREDITS).coerceAtLeast(0)
            val owned = parseStringSetJson(prefs[Keys.OWNED_MARKET_ITEMS] ?: "[]").toMutableSet()

            if (!item.isConsumable && item.id in owned) {
                result = MarketPurchaseStatus.ALREADY_OWNED
                return@edit
            }
            if (currentCredits < item.priceCredits) {
                result = MarketPurchaseStatus.INSUFFICIENT_CREDITS
                return@edit
            }

            prefs[Keys.CREDITS_BALANCE] = currentCredits - item.priceCredits
            if (item.category == MarketItemCategory.TITLE) {
                owned += item.id
                prefs[Keys.OWNED_MARKET_ITEMS] = serializeStringSetJson(owned)
                prefs[Keys.EQUIPPED_TITLE] = item.badgeText
            } else {
                when (item.id) {
                    "relic_double_credits" -> {
                        val existing = (prefs[Keys.DOUBLE_CREDITS_TOKENS] ?: 0).coerceAtLeast(0)
                        prefs[Keys.DOUBLE_CREDITS_TOKENS] = existing + 1
                    }
                    "relic_composure_tonic" -> {
                        val existing = (prefs[Keys.COMPOSURE_TONICS] ?: 0).coerceAtLeast(0)
                        prefs[Keys.COMPOSURE_TONICS] = existing + 1
                    }
                    "relic_dialectical_shield" -> {
                        val existing = (prefs[Keys.DIALECTICAL_SHIELDS] ?: 0).coerceAtLeast(0)
                        prefs[Keys.DIALECTICAL_SHIELDS] = existing + 1
                    }
                    "relic_overman_elixir" -> {
                        val existing = (prefs[Keys.XP_BOOST_TURNS] ?: 0).coerceAtLeast(0)
                        prefs[Keys.XP_BOOST_TURNS] = existing + 3
                    }
                    "relic_socratic_insight" -> {
                        val existing = (prefs[Keys.INSIGHT_TOKENS] ?: 0).coerceAtLeast(0)
                        prefs[Keys.INSIGHT_TOKENS] = existing + 1
                    }
                    else -> {
                        owned += item.id
                        prefs[Keys.OWNED_MARKET_ITEMS] = serializeStringSetJson(owned)
                    }
                }
            }
            result = MarketPurchaseStatus.SUCCESS
        }
        return result
    }

    suspend fun equipTitle(titleBadge: String?) {
        context.narcistosPrefs.edit { prefs ->
            if (titleBadge.isNullOrBlank()) {
                prefs.remove(Keys.EQUIPPED_TITLE)
            } else {
                prefs[Keys.EQUIPPED_TITLE] = titleBadge
            }
        }
    }

    suspend fun consumeComposureTonic(): Boolean {
        var consumed = false
        context.narcistosPrefs.edit { prefs ->
            val count = (prefs[Keys.COMPOSURE_TONICS] ?: 0).coerceAtLeast(0)
            if (count > 0) {
                prefs[Keys.COMPOSURE_TONICS] = count - 1
                consumed = true
            }
        }
        return consumed
    }

    suspend fun consumeDialecticalShield(): Boolean {
        var consumed = false
        context.narcistosPrefs.edit { prefs ->
            val count = (prefs[Keys.DIALECTICAL_SHIELDS] ?: 0).coerceAtLeast(0)
            if (count > 0) {
                prefs[Keys.DIALECTICAL_SHIELDS] = count - 1
                consumed = true
            }
        }
        return consumed
    }

    suspend fun consumeXpBoostTurn(): Boolean {
        var consumed = false
        context.narcistosPrefs.edit { prefs ->
            val count = (prefs[Keys.XP_BOOST_TURNS] ?: 0).coerceAtLeast(0)
            if (count > 0) {
                prefs[Keys.XP_BOOST_TURNS] = count - 1
                consumed = true
            }
        }
        return consumed
    }

    suspend fun consumeInsightToken(): Boolean {
        var consumed = false
        context.narcistosPrefs.edit { prefs ->
            val count = (prefs[Keys.INSIGHT_TOKENS] ?: 0).coerceAtLeast(0)
            if (count > 0) {
                prefs[Keys.INSIGHT_TOKENS] = count - 1
                consumed = true
            }
        }
        return consumed
    }

    suspend fun foundPhilosophicalOrder(
        name: String,
        motto: String,
        emblem: OrderEmblem,
        founderName: String
    ): OrderActionStatus {
        val cleanName = name.trim().take(28)
        val cleanMotto = motto.trim().take(90)
        if (cleanName.length < 3 || cleanMotto.length < 4) {
            return OrderActionStatus.INVALID_INPUT
        }

        var status = OrderActionStatus.INSUFFICIENT_CREDITS
        context.narcistosPrefs.edit { prefs ->
            val currentCredits = (prefs[Keys.CREDITS_BALANCE] ?: DEFAULT_STARTING_CREDITS).coerceAtLeast(0)
            val isPassSub = prefs[Keys.IS_PASS_SUBSCRIBED] ?: false
            val effectiveCost = if (isPassSub) {
                DefaultPhilosophicalOrders.FOUND_ORDER_COST_CREDITS / 2
            } else {
                DefaultPhilosophicalOrders.FOUND_ORDER_COST_CREDITS
            }
            if (currentCredits < effectiveCost) {
                status = OrderActionStatus.INSUFFICIENT_CREDITS
                return@edit
            }
            val newOrder = PhilosophicalOrder(
                id = "custom_order_${System.currentTimeMillis()}",
                name = cleanName,
                motto = cleanMotto,
                emblem = emblem,
                founderName = founderName.ifBlank { "Challenger_Alpha" },
                isCustomFounded = true,
                memberCount = 1,
                treasuryWins = prefs[Keys.COLOSSEUM_WINS] ?: 0
            )
            prefs[Keys.CREDITS_BALANCE] = currentCredits - effectiveCost
            prefs[Keys.CURRENT_ORDER_JSON] = serializeOrderJson(newOrder)
            status = OrderActionStatus.SUCCESS
        }
        return status
    }

    suspend fun joinPhilosophicalOrder(order: PhilosophicalOrder): OrderActionStatus {
        var status = OrderActionStatus.INSUFFICIENT_CREDITS
        context.narcistosPrefs.edit { prefs ->
            val currentCredits = (prefs[Keys.CREDITS_BALANCE] ?: DEFAULT_STARTING_CREDITS).coerceAtLeast(0)
            if (currentCredits < DefaultPhilosophicalOrders.JOIN_ORDER_COST_CREDITS) {
                status = OrderActionStatus.INSUFFICIENT_CREDITS
                return@edit
            }
            val joined = order.copy(memberCount = order.memberCount + 1)
            prefs[Keys.CREDITS_BALANCE] = currentCredits - DefaultPhilosophicalOrders.JOIN_ORDER_COST_CREDITS
            prefs[Keys.CURRENT_ORDER_JSON] = serializeOrderJson(joined)
            status = OrderActionStatus.SUCCESS
        }
        return status
    }

    suspend fun leavePhilosophicalOrder() {
        context.narcistosPrefs.edit { prefs ->
            prefs.remove(Keys.CURRENT_ORDER_JSON)
        }
    }

    suspend fun addCustomAxiomChallenge(axiomText: String, authorName: String, authorLevel: Int): Boolean {
        var success = false
        context.narcistosPrefs.edit { prefs ->
            val hasCrucible = prefs[Keys.CRUCIBLE_UNLOCKED] ?: false
            if (!hasCrucible) {
                success = false
                return@edit
            }
            val existingJson = prefs[Keys.COLOSSEUM_CUSTOM_AXIOMS]
                ?: prefs[Keys.LEGACY_COLISEUM_CUSTOM_AXIOMS]
                ?: "[]"
            val array = runCatching { JSONArray(existingJson) }.getOrDefault(JSONArray())
            val obj = JSONObject().apply {
                put("id", "custom_${System.currentTimeMillis()}")
                put("axiom", axiomText.trim())
                put("authorUsername", authorName)
                put("authorHasCrucible", true)
                put("authorLevel", authorLevel)
                put("challengesCount", 0)
                put("timestampMs", System.currentTimeMillis())
            }
            array.put(obj)
            prefs[Keys.COLOSSEUM_CUSTOM_AXIOMS] = array.toString()
            success = true
        }
        return success
    }

    internal suspend fun clearAll() {
        context.narcistosPrefs.edit { it.clear() }
    }

    private fun parseCustomAxiomsJson(json: String): List<AxiomChallenge> {
        return runCatching {
            val array = JSONArray(json)
            List(array.length()) { i ->
                val obj = array.getJSONObject(i)
                AxiomChallenge(
                    id = obj.optString("id", "custom_$i"),
                    axiom = obj.optString("axiom", ""),
                    authorUsername = obj.optString("authorUsername", "Challenger"),
                    authorHasCrucible = obj.optBoolean("authorHasCrucible", true),
                    authorLevel = obj.optInt("authorLevel", 1),
                    challengesCount = obj.optInt("challengesCount", 0),
                    timestampMs = obj.optLong("timestampMs", System.currentTimeMillis())
                )
            }.filter { it.axiom.isNotBlank() }
        }.getOrDefault(emptyList())
    }

    private fun parseStringSetJson(json: String): Set<String> {
        return runCatching {
            val array = JSONArray(json)
            buildSet {
                for (i in 0 until array.length()) {
                    val value = array.optString(i)
                    if (value.isNotBlank()) add(value)
                }
            }
        }.getOrDefault(emptySet())
    }

    private fun serializeStringSetJson(items: Set<String>): String {
        return JSONArray().apply {
            items.forEach { put(it) }
        }.toString()
    }

    private fun parseOrderJson(json: String): PhilosophicalOrder? {
        return runCatching {
            val obj = JSONObject(json)
            val name = obj.optString("name", "")
            if (name.isBlank()) return@runCatching null
            PhilosophicalOrder(
                id = obj.optString("id", "order_custom"),
                name = name,
                motto = obj.optString("motto", ""),
                emblem = OrderEmblem.fromName(obj.optString("emblem")),
                founderName = obj.optString("founderName", "Challenger_Alpha"),
                isCustomFounded = obj.optBoolean("isCustomFounded", false),
                memberCount = obj.optInt("memberCount", 1),
                treasuryWins = obj.optInt("treasuryWins", 0)
            )
        }.getOrNull()
    }

    private fun serializeOrderJson(order: PhilosophicalOrder): String {
        return JSONObject().apply {
            put("id", order.id)
            put("name", order.name)
            put("motto", order.motto)
            put("emblem", order.emblem.name)
            put("founderName", order.founderName)
            put("isCustomFounded", order.isCustomFounded)
            put("memberCount", order.memberCount)
            put("treasuryWins", order.treasuryWins)
        }.toString()
    }

    companion object {
        const val DEFAULT_STARTING_CREDITS = 50
        const val MILLIS_PER_DAY = 86_400_000L
    }
}
