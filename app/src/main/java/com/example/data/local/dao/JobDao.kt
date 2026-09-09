package com.example.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.model.JobEntity
import com.example.data.local.model.JobLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface JobDao {

    @Query("SELECT * FROM jobs ORDER BY CASE WHEN rank = 0 THEN 999999 ELSE rank END ASC, createdAtMillis DESC, id ASC")
    fun getAllJobs(): Flow<List<JobEntity>>

    @Query("SELECT * FROM jobs ORDER BY CASE WHEN rank = 0 THEN 999999 ELSE rank END ASC, createdAtMillis DESC, id ASC")
    suspend fun getAllJobsList(): List<JobEntity>

    @Query("SELECT * FROM jobs WHERE id = :id")
    fun getJobById(id: Long): Flow<JobEntity?>

    @Query("SELECT * FROM jobs WHERE id = :id")
    suspend fun getJobByIdOnce(id: Long): JobEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertJob(job: JobEntity): Long

    @Update
    suspend fun updateJob(job: JobEntity)

    @Query("UPDATE jobs SET rank = :rank WHERE id = :id")
    suspend fun updateJobRank(id: Long, rank: Int)

    @Query("SELECT MAX(rank) FROM jobs WHERE status = :status")
    suspend fun getMaxRankForStatus(status: String): Int?

    @Query("UPDATE jobs SET status = :status, completedDateMillis = :completedDateMillis WHERE id = :id")
    suspend fun updateJobStatus(id: Long, status: String, completedDateMillis: Long?)

    @Query("UPDATE jobs SET status = :status, completedDateMillis = :completedDateMillis, holdDueDate = :holdDueDate WHERE id = :id")
    suspend fun updateJobStatusWithHold(id: Long, status: String, completedDateMillis: Long?, holdDueDate: Long?)

    @Query("SELECT * FROM jobs WHERE status = :status")
    suspend fun getJobsByStatus(status: String): List<JobEntity>

    @Query("UPDATE jobs SET reminderTimeMillis = :reminderTimeMillis, reminderReason = :reminderReason, isReminderFired = 0 WHERE id = :id")
    suspend fun updateJobReminder(id: Long, reminderTimeMillis: Long?, reminderReason: String?)

    @Query("UPDATE jobs SET isReminderFired = 1 WHERE id = :id")
    suspend fun markReminderFired(id: Long)

    @Query("UPDATE jobs SET reminderTimeMillis = NULL, reminderReason = NULL, isReminderFired = 0 WHERE id = :id")
    suspend fun clearJobReminder(id: Long)

    @Query("SELECT * FROM jobs WHERE reminderTimeMillis IS NOT NULL AND reminderTimeMillis > :nowMillis")
    suspend fun getUpcomingAlarmJobs(nowMillis: Long): List<JobEntity>

    @Query("DELETE FROM jobs WHERE id = :id")
    suspend fun deleteJobById(id: Long)

    // Logs
    @Query("SELECT * FROM job_logs WHERE jobId = :jobId ORDER BY dateMillis DESC, createdAtMillis DESC")
    fun getLogsForJob(jobId: Long): Flow<List<JobLogEntity>>

    @Query("SELECT * FROM job_logs ORDER BY dateMillis DESC, createdAtMillis DESC")
    fun getAllLogs(): Flow<List<JobLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: JobLogEntity): Long

    @Update
    suspend fun updateLog(log: JobLogEntity)

    @Query("DELETE FROM job_logs WHERE id = :id")
    suspend fun deleteLogById(id: Long)

    @Query("DELETE FROM job_logs WHERE jobId = :jobId")
    suspend fun deleteLogsForJob(jobId: Long)
}
