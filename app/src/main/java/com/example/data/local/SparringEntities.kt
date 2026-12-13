package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray

enum class MessageRole {
    USER,
    NARCISTOS
}

@Entity(tableName = "messages")
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val sessionId: String = "active_session",
    val role: String,
    val content: String,
    val judoTechnique: String? = null,
    val steelman: String? = null,
    val fallaciesJson: String = "[]",
    val isRepetition: Boolean = false,
    val isDefiniteRedirect: Boolean = false,
    val heldSticky: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val parsedRole: MessageRole
        get() = if (role == MessageRole.USER.name) MessageRole.USER else MessageRole.NARCISTOS

    val parsedFallacies: List<String>
        get() = runCatching {
            val array = JSONArray(fallaciesJson)
            List(array.length()) { index -> array.getString(index) }
        }.getOrDefault(emptyList())
}

@Entity(tableName = "debate_sessions")
data class DebateSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val archetype: String = "DIOGENES",
    val mode: String = "ARENA_SPARRING",
    val messageCount: Int = 0,
    val fallacyCount: Int = 0,
    val fallaciesSummaryJson: String = "[]",
    val lastMessagePreview: String = "",
    val createdAtMs: Long = System.currentTimeMillis(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val isActive: Boolean = true
) {
    val parsedFallaciesSummary: List<String>
        get() = runCatching {
            val array = JSONArray(fallaciesSummaryJson)
            List(array.length()) { index -> array.getString(index) }
        }.getOrDefault(emptyList())
}

@Entity(tableName = "boundary_state")
data class BoundaryStateEntity(
    @PrimaryKey val id: Int = 1,
    @ColumnInfo(name = "fafoLevel") val arenaLevel: Int = 1,
    val turnsAtLevel: Int = 0,
    val lockedUntilWallMs: Long? = null,
    val lockedUntilElapsedMs: Long? = null,
    val lockStartElapsedMs: Long? = null
)
