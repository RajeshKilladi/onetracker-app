package com.example.data.local.repository

import com.example.data.local.dao.JobDao
import com.example.data.local.model.JobEntity
import com.example.data.local.model.JobLogEntity
import com.example.data.local.model.JobPriority
import com.example.data.local.model.JobStatus
import kotlinx.coroutines.flow.Flow

class JobRepository(private val jobDao: JobDao) {

    val allJobs: Flow<List<JobEntity>> = jobDao.getAllJobs()
    val allLogs: Flow<List<JobLogEntity>> = jobDao.getAllLogs()

    fun getJobById(id: Long): Flow<JobEntity?> = jobDao.getJobById(id)

    fun getLogsForJob(jobId: Long): Flow<List<JobLogEntity>> = jobDao.getLogsForJob(jobId)

    suspend fun createJob(
        title: String,
        companyOrTeam: String,
        description: String,
        status: JobStatus = JobStatus.IN_PROGRESS,
        priority: JobPriority = JobPriority.MEDIUM,
        startDateMillis: Long = System.currentTimeMillis(),
        targetEndDateMillis: Long? = null,
        colorTag: Int = 0
    ): Long {
        val job = JobEntity(
            title = title,
            companyOrTeam = companyOrTeam,
            description = description,
            status = status.name,
            priority = priority.name,
            startDateMillis = startDateMillis,
            targetEndDateMillis = targetEndDateMillis,
            colorTag = colorTag
        )
        return jobDao.insertJob(job)
    }

    suspend fun updateJob(job: JobEntity) {
        jobDao.updateJob(job)
    }

    suspend fun updateJobStatus(jobId: Long, status: JobStatus) {
        val completedDate = if (status == JobStatus.COMPLETED) System.currentTimeMillis() else null
        jobDao.updateJobStatus(jobId, status.name, completedDate)
    }

    suspend fun deleteJob(jobId: Long) {
        jobDao.deleteJobById(jobId)
    }

    suspend fun addLog(
        jobId: Long,
        dateMillis: Long,
        dateString: String,
        summary: String,
        blockers: String,
        nextSteps: String,
        statusUpdate: String = "ON_TRACK"
    ): Long {
        val log = JobLogEntity(
            jobId = jobId,
            dateMillis = dateMillis,
            dateString = dateString,
            summary = summary,
            blockers = blockers,
            nextSteps = nextSteps,
            statusUpdate = statusUpdate
        )
        return jobDao.insertLog(log)
    }

    suspend fun updateLog(log: JobLogEntity) {
        jobDao.updateLog(log)
    }

    suspend fun deleteLog(logId: Long) {
        jobDao.deleteLogById(logId)
    }
}
