package com.example.data.local

import android.os.SystemClock
import com.example.data.ai.MarmaladeModelFamily
import com.example.data.ai.NarcistosMode
import com.example.data.colosseum.MarketItem
import com.example.data.colosseum.OrderEmblem
import com.example.data.colosseum.PhilosophicalOrder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray

class SparringRepository(
    private val dao: SparringDao,
    private val preferencesDataStore: UserPreferencesDataStore
) {
    companion object {
        const val LOCKOUT_DURATION_MS = 20L * 60L * 1000L

        const val OPENING_CHALLENGE =
            "Pull up a chair at 2 AM, challenger. Drop the polished excuses, leave the fragile ego at the door, and state your premise, study topic, or mission. Let's see if it survives Cynical Sage."

        const val REENTRY_MESSAGE =
            "Your twenty-minute Sage exile has elapsed, challenger. Marcus Aurelius took less time ordering a frontier than you did regaining composure. Step back in—and bring reason this time."
    }

    val messages: Flow<List<MessageEntity>> = dao.observeMessages()

    val boundaryState: Flow<BoundaryStateEntity> = dao.observeBoundaryState().map {
        it ?: BoundaryStateEntity()
    }

    val preferences: Flow<NarcistosPreferences> = preferencesDataStore.preferences

    val colosseumProfile = preferencesDataStore.colosseumProfile

    suspend fun ensureInitialized() {
        if (dao.getBoundaryState() == null) {
            dao.upsertBoundaryState(BoundaryStateEntity())
        }
        if (dao.getMessageCount() == 0) {
            dao.insertMessage(
                MessageEntity(
                    role = MessageRole.NARCISTOS.name,
                    content = OPENING_CHALLENGE,
                    judoTechnique = "Sage Opening"
                )
            )
        }
    }

    suspend fun appendUserMessage(text: String) {
        dao.insertMessage(
            MessageEntity(
                role = MessageRole.USER.name,
                content = text
            )
        )
    }

    suspend fun appendNarcistosMessage(
        content: String,
        judoTechnique: String?,
        steelman: String?,
        fallacies: List<String>,
        isRepetition: Boolean,
        isDefiniteRedirect: Boolean,
        heldSticky: Boolean
    ) {
        val jsonArray = JSONArray().apply {
            fallacies.forEach { put(it) }
        }
        dao.insertMessage(
            MessageEntity(
                role = MessageRole.NARCISTOS.name,
                content = content,
                judoTechnique = judoTechnique,
                steelman = steelman,
                fallaciesJson = jsonArray.toString(),
                isRepetition = isRepetition,
                isDefiniteRedirect = isDefiniteRedirect,
                heldSticky = heldSticky
            )
        )
    }

    suspend fun getCurrentBoundaryState(): BoundaryStateEntity {
        return dao.getBoundaryState() ?: BoundaryStateEntity()
    }

    suspend fun updateBoundaryState(
        arenaLevel: Int,
        turnsAtLevel: Int,
        triggerLockout: Boolean
    ) {
        val existing = getCurrentBoundaryState()
        val nowWall = System.currentTimeMillis()
        val nowElapsed = SystemClock.elapsedRealtime()
        val updated = if (triggerLockout) {
            existing.copy(
                arenaLevel = 10,
                turnsAtLevel = 0,
                lockedUntilWallMs = nowWall + LOCKOUT_DURATION_MS,
                lockedUntilElapsedMs = nowElapsed + LOCKOUT_DURATION_MS,
                lockStartElapsedMs = nowElapsed
            )
        } else {
            existing.copy(
                arenaLevel = arenaLevel.coerceIn(1, 10),
                turnsAtLevel = turnsAtLevel.coerceAtLeast(0),
                lockedUntilWallMs = null,
                lockedUntilElapsedMs = null,
                lockStartElapsedMs = null
            )
        }
        dao.upsertBoundaryState(updated)
    }

    suspend fun clearExpiredLockout() {
        val existing = getCurrentBoundaryState()
        if (existing.lockedUntilWallMs != null) {
            dao.upsertBoundaryState(
                existing.copy(
                    arenaLevel = 3,
                    turnsAtLevel = 0,
                    lockedUntilWallMs = null,
                    lockedUntilElapsedMs = null,
                    lockStartElapsedMs = null
                )
            )
            dao.insertMessage(
                MessageEntity(
                    role = MessageRole.NARCISTOS.name,
                    content = REENTRY_MESSAGE,
                    judoTechnique = "Stoic Reset"
                )
            )
        }
    }

    suspend fun resetSparringThread(): Boolean {
        val current = getCurrentBoundaryState()
        if (computeRemainingLockoutSeconds(current) > 0) {
            return false
        }
        dao.clearMessages()
        dao.upsertBoundaryState(BoundaryStateEntity())
        dao.insertMessage(
            MessageEntity(
                role = MessageRole.NARCISTOS.name,
                content = OPENING_CHALLENGE,
                judoTechnique = "Sage Opening"
            )
        )
        return true
    }

    fun computeRemainingLockoutSeconds(state: BoundaryStateEntity): Int {
        val wallTarget = state.lockedUntilWallMs ?: return 0
        val elapsedTarget = state.lockedUntilElapsedMs
        val elapsedStart = state.lockStartElapsedMs
        val elapsedNow = SystemClock.elapsedRealtime()
        val wallNow = System.currentTimeMillis()

        val remainingMs = if (
            elapsedTarget != null &&
            elapsedStart != null &&
            elapsedNow >= elapsedStart
        ) {
            (elapsedTarget - elapsedNow).coerceAtLeast(0L)
        } else {
            (wallTarget - wallNow).coerceIn(0L, LOCKOUT_DURATION_MS)
        }
        return ((remainingMs + 999L) / 1000L).toInt()
    }

    suspend fun setPersonalityDial(level: Int) = preferencesDataStore.setPersonalityDial(level)

    suspend fun setMode(mode: NarcistosMode) = preferencesDataStore.setMode(mode)

    suspend fun setAutoSpeakEnabled(enabled: Boolean) = preferencesDataStore.setAutoSpeakEnabled(enabled)

    suspend fun setVoicePresetId(presetId: String) = preferencesDataStore.setVoicePresetId(presetId)

    suspend fun setMarmaladeModelFamily(family: MarmaladeModelFamily) =
        preferencesDataStore.setMarmaladeModelFamily(family)

    suspend fun setPreferredVoiceName(voiceName: String?) = preferencesDataStore.setPreferredVoiceName(voiceName)

    suspend fun setAgeVerifiedAndEnableUnfiltered(verified: Boolean, enableUnfiltered: Boolean) =
        preferencesDataStore.setAgeVerifiedAndEnableUnfiltered(verified, enableUnfiltered)

    suspend fun setUnfilteredLanguageEnabled(enabled: Boolean) =
        preferencesDataStore.setUnfilteredLanguageEnabled(enabled)

    suspend fun setCrucibleAccess(unlocked: Boolean) =
        preferencesDataStore.setCrucibleAccess(unlocked)

    suspend fun setColosseumUsername(username: String) =
        preferencesDataStore.setColosseumUsername(username)

    suspend fun awardSparringXp(earnedXp: Int) =
        preferencesDataStore.awardSparringXp(earnedXp)

    suspend fun recordDuelOutcome(
        userWon: Boolean,
        earnedXp: Int,
        earnedCredits: Int,
        consumeDoubleCreditsToken: Boolean = false
    ) = preferencesDataStore.recordDuelOutcome(
        userWon = userWon,
        earnedXp = earnedXp,
        earnedCredits = earnedCredits,
        consumeDoubleCreditsToken = consumeDoubleCreditsToken
    )

    suspend fun purchaseMarketItem(item: MarketItem): MarketPurchaseStatus =
        preferencesDataStore.purchaseMarketItem(item)

    suspend fun equipTitle(titleBadge: String?) =
        preferencesDataStore.equipTitle(titleBadge)

    suspend fun useComposureTonic(): Boolean {
        val current = getCurrentBoundaryState()
        if (computeRemainingLockoutSeconds(current) > 0) return false
        val consumed = preferencesDataStore.consumeComposureTonic()
        if (!consumed) return false
        val loweredLevel = (current.arenaLevel - 2).coerceAtLeast(1)
        updateBoundaryState(arenaLevel = loweredLevel, turnsAtLevel = 0, triggerLockout = false)
        return true
    }

    suspend fun foundPhilosophicalOrder(
        name: String,
        motto: String,
        emblem: OrderEmblem,
        founderName: String
    ): OrderActionStatus = preferencesDataStore.foundPhilosophicalOrder(
        name = name,
        motto = motto,
        emblem = emblem,
        founderName = founderName
    )

    suspend fun joinPhilosophicalOrder(order: PhilosophicalOrder): OrderActionStatus =
        preferencesDataStore.joinPhilosophicalOrder(order)

    suspend fun leavePhilosophicalOrder() =
        preferencesDataStore.leavePhilosophicalOrder()

    suspend fun addCustomAxiomChallenge(axiom: String, authorName: String, authorLevel: Int): Boolean =
        preferencesDataStore.addCustomAxiomChallenge(axiom, authorName, authorLevel)
}
