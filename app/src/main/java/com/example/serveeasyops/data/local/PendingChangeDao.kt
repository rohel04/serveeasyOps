package com.example.serveeasyops.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.serveeasyops.data.model.PendingChange
import kotlinx.coroutines.flow.Flow

@Dao
interface PendingChangeDao {
    @Insert
    suspend fun insert(change: PendingChange)

    @Query("SELECT * FROM pending_changes WHERE failed = 0 ORDER BY id")
    suspend fun waiting(): List<PendingChange>

    @Query("SELECT * FROM pending_changes WHERE failed = 1 ORDER BY id")
    fun observeFailed(): Flow<List<PendingChange>>

    @Query("DELETE FROM pending_changes WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("UPDATE pending_changes SET failed = 1, reason = :reason WHERE id = :id")
    suspend fun markFailed(id: Long, reason: String)
}
