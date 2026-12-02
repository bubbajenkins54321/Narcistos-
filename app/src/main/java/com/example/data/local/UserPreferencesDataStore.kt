package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.ai.NarcistosMode
import com.example.data.ai.VoicePresets
import com.example.data.colosseum.AxiomChallenge
import com.example.data.colosseum.ColosseumProfile
import com.example.data.colosseum.ColosseumRanks
import com.example.data.colosseum.SubscriptionTier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.narcistosPrefs by preferencesDataStore(name = "narcistos_preferences")

data class NarcistosPreferences(
    val personalityDial: Int = 3,
    val mode: NarcistosMode = NarcistosMode.ARENA_SPARRING,
    val autoSpeakEnabled: Boolean = true,
    val preferredVoicePresetId: String = VoicePresets.all.first().id,
    val preferredVoiceName: String? = null,
    val unfilteredLanguageEnabled: Boolean = false,
    val ageVerified18Plus: Boolean = false
)

class UserPreferencesDataStore(private val context: Context) {
    private object Keys {
        val PERSONALITY_DIAL = intPreferencesKey("personality_dial")
        val NARCISTOS_MODE = stringPreferencesKey("narcistos_mode")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_enabled")
        val VOICE_PRESET_ID = stringPreferencesKey("preferred_voice_preset_id")
        val PREFERRED_VOICE = stringPreferencesKey("preferred_voice_name")
        val UNFILTERED_LANGUAGE = booleanPreferencesKey("unfiltered_language_enabled")
        val AGE_VERIFIED_18_PLUS = booleanPreferencesKey("age_verified_18_plus")

        val COLOSSEUM_USERNAME = stringPreferencesKey("colosseum_username")
        val COLOSSEUM_TIER = stringPreferencesKey("colosseum_tier")
        val COLOSSEUM_LEVEL = intPreferencesKey("colosseum_level")
        val COLOSSEUM_XP = intPreferencesKey("colosseum_xp")
        val COLOSSEUM_WINS = intPreferencesKey("colosseum_wins")
        val COLOSSEUM_LOSSES = intPreferencesKey("colosseum_losses")
        val COLOSSEUM_CUSTOM_AXIOMS = stringPreferencesKey("colosseum_custom_axioms_json")

        // Legacy keys for seamless migration
        val LEGACY_COLISEUM_USERNAME = stringPreferencesKey("coliseum_username")
        val LEGACY_COLISEUM_TIER = stringPreferencesKey("coliseum_tier")
        val LEGACY_COLISEUM_LEVEL = intPreferencesKey("coliseum_level")
        val LEGACY_COLISEUM_XP = intPreferencesKey("coliseum_xp")
        val LEGACY_COLISEUM_WINS = intPreferencesKey("coliseum_wins")
        val LEGACY_COLISEUM_LOSSES = intPreferencesKey("coliseum_losses")
        val LEGACY_COLISEUM_CUSTOM_AXIOMS = stringPreferencesKey("coliseum_custom_axioms_json")
    }

    val preferences: Flow<NarcistosPreferences> = context.narcistosPrefs.data.map { prefs ->
        val ageVerified = prefs[Keys.AGE_VERIFIED_18_PLUS] ?: false
        val unfiltered = if (ageVerified) (prefs[Keys.UNFILTERED_LANGUAGE] ?: false) else false
        NarcistosPreferences(
            personalityDial = (prefs[Keys.PERSONALITY_DIAL] ?: 3).coerceIn(1, 10),
            mode = NarcistosMode.fromName(prefs[Keys.NARCISTOS_MODE]),
            autoSpeakEnabled = prefs[Keys.AUTO_SPEAK] ?: true,
            preferredVoicePresetId = prefs[Keys.VOICE_PRESET_ID] ?: VoicePresets.all.first().id,
            preferredVoiceName = prefs[Keys.PREFERRED_VOICE],
            unfilteredLanguageEnabled = unfiltered,
            ageVerified18Plus = ageVerified
        )
    }

    val colosseumProfile: Flow<ColosseumProfile> = context.narcistosPrefs.data.map { prefs ->
        val username = prefs[Keys.COLOSSEUM_USERNAME]
            ?: prefs[Keys.LEGACY_COLISEUM_USERNAME]
            ?: "Gladiator_Alpha"
        val tier = SubscriptionTier.fromName(
            prefs[Keys.COLOSSEUM_TIER] ?: prefs[Keys.LEGACY_COLISEUM_TIER]
        )
        val level = (prefs[Keys.COLOSSEUM_LEVEL] ?: prefs[Keys.LEGACY_COLISEUM_LEVEL] ?: 1)
            .coerceIn(ColosseumRanks.MIN_LEVEL, ColosseumRanks.MAX_LEVEL)
        val xp = (prefs[Keys.COLOSSEUM_XP] ?: prefs[Keys.LEGACY_COLISEUM_XP] ?: 40)
            .coerceAtLeast(0)
        val wins = (prefs[Keys.COLOSSEUM_WINS] ?: prefs[Keys.LEGACY_COLISEUM_WINS] ?: 0)
            .coerceAtLeast(0)
        val losses = (prefs[Keys.COLOSSEUM_LOSSES] ?: prefs[Keys.LEGACY_COLISEUM_LOSSES] ?: 0)
            .coerceAtLeast(0)
        val customJson = prefs[Keys.COLOSSEUM_CUSTOM_AXIOMS]
            ?: prefs[Keys.LEGACY_COLISEUM_CUSTOM_AXIOMS]
            ?: "[]"
        val customAxioms = parseCustomAxiomsJson(customJson)

        ColosseumProfile(
            username = username,
            tier = tier,
            level = level,
            xp = xp,
            wins = wins,
            losses = losses,
            customAxioms = customAxioms
        )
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

    fun setAutoSpeakEnabled(enabled: Boolean) {
        // synchronously start edit
    }

    suspend fun setAutoSpeakEnabled(enabled: Boolean, dummy: Unit = Unit) {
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

    suspend fun setColosseumTier(tier: SubscriptionTier) {
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.COLOSSEUM_TIER] = tier.name
        }
    }

    suspend fun setColiseumTier(tier: SubscriptionTier) = setColosseumTier(tier)

    suspend fun setColosseumUsername(username: String) {
        val clean = username.trim().take(20).ifBlank { "Gladiator_Alpha" }
        context.narcistosPrefs.edit { prefs ->
            prefs[Keys.COLOSSEUM_USERNAME] = clean
        }
    }

    suspend fun setColiseumUsername(username: String) = setColosseumUsername(username)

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

    suspend fun recordDuelOutcome(userWon: Boolean, earnedXp: Int) {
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

            prefs[Keys.COLOSSEUM_LEVEL] = newLvl
            prefs[Keys.COLOSSEUM_XP] = newXp
            prefs[Keys.COLOSSEUM_WINS] = wins
            prefs[Keys.COLOSSEUM_LOSSES] = losses
        }
    }

    suspend fun addCustomAxiomChallenge(axiomText: String, authorName: String, authorLevel: Int): Boolean {
        var success = false
        context.narcistosPrefs.edit { prefs ->
            val tier = SubscriptionTier.fromName(
                prefs[Keys.COLOSSEUM_TIER] ?: prefs[Keys.LEGACY_COLISEUM_TIER]
            )
            if (!tier.isPaid) {
                success = false
                return@edit
            }
            val existingJson = prefs[Keys.COLOSSEUM_CUSTOM_AXIOMS]
                ?: prefs[Keys.LEGACY_COLISEUM_CUSTOM_AXIOMS]
                ?: "[]"
            val array = runCatching { org.json.JSONArray(existingJson) }.getOrDefault(org.json.JSONArray())
            val obj = org.json.JSONObject().apply {
                put("id", "custom_${System.currentTimeMillis()}")
                put("axiom", axiomText.trim())
                put("authorUsername", authorName)
                put("authorTier", tier.name)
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

    private fun parseCustomAxiomsJson(json: String): List<AxiomChallenge> {
        return runCatching {
            val array = org.json.JSONArray(json)
            List(array.length()) { i ->
                val obj = array.getJSONObject(i)
                AxiomChallenge(
                    id = obj.optString("id", "custom_$i"),
                    axiom = obj.optString("axiom", ""),
                    authorUsername = obj.optString("authorUsername", "Gladiator"),
                    authorTier = SubscriptionTier.fromName(obj.optString("authorTier")),
                    authorLevel = obj.optInt("authorLevel", 1),
                    challengesCount = obj.optInt("challengesCount", 0),
                    timestampMs = obj.optLong("timestampMs", System.currentTimeMillis())
                )
            }.filter { it.axiom.isNotBlank() }
        }.getOrDefault(emptyList())
    }
}
