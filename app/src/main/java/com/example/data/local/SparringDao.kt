package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SparringDao {
    @Query("SELECT * FROM messages ORDER BY timestampMs ASC, id ASC")
    fun observeMessages(): Flow<List<MessageEntity>>

    @Query("SELECT COUNT(*) FROM messages")
    suspend fun getMessageCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("DELETE FROM messages")
    suspend fun clearMessages()

    @Query("SELECT * FROM boundary_state WHERE id = 1")
    fun observeBoundaryState(): Flow<BoundaryStateEntity?>

    @Query("SELECT * FROM boundary_state WHERE id = 1")
    suspend fun getBoundaryState(): BoundaryStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBoundaryState(state: BoundaryStateEntity)
}
