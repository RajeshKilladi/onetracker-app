package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.data.local.model.WorkBlockSession
import com.example.data.local.model.WorkBlockSessionWithRelations
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object for active and historic Work Block Sessions.
 */
@Dao
interface WorkBlockSessionDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: WorkBlockSession): Long

    @Update
    suspend fun updateSession(session: WorkBlockSession)

    @Query("SELECT * FROM work_block_sessions WHERE id = :id")
    fun getSessionById(id: Long): Flow<WorkBlockSession?>

    @Query("SELECT * FROM work_block_sessions WHERE id = :id")
    suspend fun getSessionByIdOnce(id: Long): WorkBlockSession?

    @Transaction
    @Query("SELECT * FROM work_block_sessions WHERE id = :id")
    fun getSessionWithRelationsById(id: Long): Flow<WorkBlockSessionWithRelations?>

    @Transaction
    @Query("SELECT * FROM work_block_sessions WHERE id = :id")
    suspend fun getSessionWithRelationsByIdOnce(id: Long): WorkBlockSessionWithRelations?

    @Transaction
    @Query("SELECT * FROM work_block_sessions WHERE status IN ('IN_PROGRESS', 'PAUSED') ORDER BY startedAt DESC LIMIT 1")
    fun getActiveSessionWithRelations(): Flow<WorkBlockSessionWithRelations?>

    @Transaction
    @Query("SELECT * FROM work_block_sessions WHERE status IN ('IN_PROGRESS', 'PAUSED') ORDER BY startedAt DESC LIMIT 1")
    suspend fun getActiveSessionWithRelationsOnce(): WorkBlockSessionWithRelations?

    @Transaction
    @Query("SELECT * FROM work_block_sessions ORDER BY COALESCE(completedAt, startedAt) DESC")
    fun getAllSessionsWithRelations(): Flow<List<WorkBlockSessionWithRelations>>

    @Transaction
    @Query("SELECT * FROM work_block_sessions WHERE status IN ('COMPLETED', 'ABANDONED') ORDER BY COALESCE(completedAt, startedAt) DESC")
    fun getSessionHistory(): Flow<List<WorkBlockSessionWithRelations>>

    @Transaction
    @Query("SELECT * FROM work_block_sessions WHERE linkedJobId = :jobId ORDER BY COALESCE(completedAt, startedAt) DESC")
    fun getSessionsForJob(jobId: Long): Flow<List<WorkBlockSessionWithRelations>>

    @Transaction
    @Query("SELECT * FROM work_block_sessions WHERE linkedTaskId = :taskId ORDER BY COALESCE(completedAt, startedAt) DESC")
    fun getSessionsForTask(taskId: Long): Flow<List<WorkBlockSessionWithRelations>>

    @Query("DELETE FROM work_block_sessions WHERE id = :id")
    suspend fun deleteSessionById(id: Long)
}
