package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SparringDao {
    @Query("SELECT * FROM messages WHERE sessionId = (SELECT id FROM debate_sessions WHERE isActive = 1 LIMIT 1) ORDER BY timestampMs ASC, id ASC")
    fun observeMessages(): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun getMessageCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM debate_sessions ORDER BY updatedAtMs DESC")
    fun observeSessions(): Flow<List<DebateSessionEntity>>

    @Query("SELECT * FROM debate_sessions WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveSession(): DebateSessionEntity?

    @Query("SELECT * FROM debate_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): DebateSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: DebateSessionEntity)

    @Query("UPDATE debate_sessions SET isActive = 0")
    suspend fun deactivateAllSessions()

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY timestampMs ASC, id ASC")
    fun observeSessionMessages(sessionId: String): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY timestampMs ASC, id ASC")
    suspend fun getSessionMessages(sessionId: String): List<MessageEntity>

    @Query("DELETE FROM messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: String)

    @Query("DELETE FROM debate_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("SELECT * FROM boundary_state WHERE id = 1")
    fun observeBoundaryState(): Flow<BoundaryStateEntity?>

    @Query("SELECT * FROM boundary_state WHERE id = 1")
    suspend fun getBoundaryState(): BoundaryStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBoundaryState(state: BoundaryStateEntity)
}
