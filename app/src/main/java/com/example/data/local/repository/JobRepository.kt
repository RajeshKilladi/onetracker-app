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
        status: JobStatus = JobStatus.BACKLOG,
        @Suppress("DEPRECATION") priority: JobPriority = JobPriority.MEDIUM,
        startDateMillis: Long = System.currentTimeMillis(),
        targetEndDateMillis: Long? = null,
        colorTag: Int = 0,
        holdDueDate: Long? = null,
        holdReason: String = ""
    ): Long {
        val maxRank = jobDao.getMaxRankForStatus(status.name) ?: 0
        val job = JobEntity(
            title = title,
            companyOrTeam = companyOrTeam,
            description = description,
            status = status.name,
            priority = priority.name,
            startDateMillis = startDateMillis,
            targetEndDateMillis = targetEndDateMillis,
            colorTag = colorTag,
            holdDueDate = if (status == JobStatus.ON_HOLD) holdDueDate else null,
            rank = maxRank + 1
        )
        val jobId = jobDao.insertJob(job)
        val now = System.currentTimeMillis()
        val dateFormat = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
        val dateString = dateFormat.format(java.util.Date(now))

        // Inception: It will create one log entry saying the issue has been created
        addLog(
            jobId = jobId,
            dateMillis = now,
            dateString = dateString,
            summary = "Issue has been created",
            blockers = "",
            nextSteps = "",
            statusUpdate = "ON_TRACK"
        )

        // If created directly in ON_HOLD with a hold reason, log the hold reason
        if (status == JobStatus.ON_HOLD && holdReason.isNotBlank()) {
            val holdDateFormatted = holdDueDate?.let { dateFormat.format(java.util.Date(it)) }
            val holdSummary = if (holdDateFormatted != null) {
                "Hold reason: ${holdReason.trim()} (Hold until $holdDateFormatted)"
            } else {
                "Hold reason: ${holdReason.trim()}"
            }
            addLog(
                jobId = jobId,
                dateMillis = now + 1,
                dateString = dateString,
                summary = holdSummary,
                blockers = holdReason.trim(),
                nextSteps = "",
                statusUpdate = "BLOCKED"
            )
        }

        return jobId
    }

    suspend fun updateJob(job: JobEntity) {
        jobDao.updateJob(job)
    }

    suspend fun updateJobStatus(
        jobId: Long,
        status: JobStatus,
        holdDueDate: Long? = null,
        reason: String = ""
    ) {
        val currentJob = jobDao.getJobByIdOnce(jobId)
        val fromStatus = currentJob?.let { JobStatus.fromString(it.status) } ?: JobStatus.BACKLOG
        changeJobStatus(jobId, fromStatus, status, reason, holdDueDate)
    }

    suspend fun changeJobStatus(
        jobId: Long,
        fromStatus: JobStatus,
        toStatus: JobStatus,
        reason: String = "",
        holdDueDate: Long? = null
    ) {
        if (fromStatus == toStatus) return
        val now = System.currentTimeMillis()
        val dateFormat = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
        val dateString = dateFormat.format(java.util.Date(now))
        val completedDate = if (toStatus == JobStatus.COMPLETED) now else null
        val targetHoldDate = if (toStatus == JobStatus.ON_HOLD) holdDueDate else null

        val maxRank = jobDao.getMaxRankForStatus(toStatus.name) ?: 0
        jobDao.updateJobStatusWithHold(jobId, toStatus.name, completedDate, targetHoldDate)
        jobDao.updateJobRank(jobId, maxRank + 1)

        val statusUpdateTag = when (toStatus) {
            JobStatus.ON_HOLD -> "BLOCKED"
            JobStatus.COMPLETED -> "RESOLVED"
            else -> "ON_TRACK"
        }

        if (fromStatus == JobStatus.BACKLOG && toStatus == JobStatus.IN_PROGRESS) {
            // b. Backlog to In progress: 1 log entry for status transition with from to to details
            addLog(
                jobId = jobId,
                dateMillis = now,
                dateString = dateString,
                summary = "Status changed from ${fromStatus.displayName} to ${toStatus.displayName}",
                blockers = "",
                nextSteps = "",
                statusUpdate = statusUpdateTag
            )
        } else {
            // c-m: All other transitions create TWO logs:
            // Log entry one: reason why it is moving to that status
            val reasonSummary = if (toStatus == JobStatus.ON_HOLD) {
                if (holdDueDate != null) {
                    val holdDateFormatted = dateFormat.format(java.util.Date(holdDueDate))
                    "Hold reason: ${reason.trim()} (Hold until $holdDateFormatted)"
                } else {
                    "Hold reason: ${reason.trim()}"
                }
            } else {
                "Reason: ${reason.trim()}"
            }

            addLog(
                jobId = jobId,
                dateMillis = now,
                dateString = dateString,
                summary = reasonSummary,
                blockers = if (toStatus == JobStatus.ON_HOLD) reason.trim() else "",
                nextSteps = "",
                statusUpdate = statusUpdateTag
            )

            // Log entry two: status transition with from status to to status details
            addLog(
                jobId = jobId,
                dateMillis = now + 1,
                dateString = dateString,
                summary = "Status changed from ${fromStatus.displayName} to ${toStatus.displayName}",
                blockers = "",
                nextSteps = "",
                statusUpdate = statusUpdateTag
            )
        }
    }

    /**
     * AUTO-REVERT RULE:
     * If a job is ON_HOLD and its holdDueDate has passed with no status change,
     * automatically moves it back to BACKLOG.
     * Creates a system log entry:
     * "[System] Auto-reverted from On Hold to Backlog — hold due date passed."
     */
    suspend fun checkAndRevertOverdueOnHoldJobs() {
        val currentTime = System.currentTimeMillis()
        val onHoldJobs = jobDao.getJobsByStatus(JobStatus.ON_HOLD.name)
        val dateFormat = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault())
        val dateString = dateFormat.format(java.util.Date(currentTime))

        for (job in onHoldJobs) {
            val dueDate = job.holdDueDate
            if (dueDate != null && dueDate < currentTime) {
                // Revert to BACKLOG
                updateJob(job.copy(status = JobStatus.BACKLOG.name, holdDueDate = null))
                // Create system log entry
                addLog(
                    jobId = job.id,
                    dateMillis = currentTime,
                    dateString = dateString,
                    summary = "[System] Auto-reverted from On Hold to Backlog — hold due date passed.",
                    blockers = "",
                    nextSteps = "",
                    statusUpdate = "ON_TRACK"
                )
            }
        }
    }

    suspend fun deleteJob(jobId: Long) {
        jobDao.deleteJobById(jobId)
    }

    suspend fun reorderJobs(jobIds: List<Long>) {
        jobIds.forEachIndexed { index, id ->
            jobDao.updateJobRank(id, index + 1)
        }
    }

    suspend fun ensureRanksInitialized() {
        val allJobs = jobDao.getAllJobsList()
        val groupedByStatus = allJobs.groupBy { it.status }
        groupedByStatus.forEach { (_, statusJobs) ->
            val hasUnranked = statusJobs.any { it.rank <= 0 }
            val ranks = statusJobs.map { it.rank }
            val hasDuplicates = ranks.distinct().size < ranks.size
            if (hasUnranked || hasDuplicates) {
                val sorted = statusJobs.sortedWith(
                    compareBy<com.example.data.local.model.JobEntity> { if (it.rank > 0) it.rank else Int.MAX_VALUE }
                        .thenByDescending { it.createdAtMillis }
                        .thenBy { it.id }
                )
                sorted.forEachIndexed { index, job ->
                    val expectedRank = index + 1
                    if (job.rank != expectedRank) {
                        jobDao.updateJobRank(job.id, expectedRank)
                    }
                }
            }
        }
    }

    suspend fun setJobReminder(
        jobId: Long,
        reminderTimeMillis: Long,
        reason: String
    ) {
        jobDao.updateJobReminder(jobId, reminderTimeMillis, reason.trim())
        val dateFormat = java.text.SimpleDateFormat("MMM d, yyyy 'at' h:mm a", java.util.Locale.getDefault())
        val formattedDate = dateFormat.format(java.util.Date(reminderTimeMillis))
        val now = System.currentTimeMillis()
        val todayDateString = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault()).format(java.util.Date(now))

        val reasonText = reason.trim()
        val summaryText = "⏰ Reminder & alarm scheduled for $formattedDate"
        val nextStepsText = if (reasonText.isNotBlank()) "Alarm Reason: $reasonText" else "Scheduled alarm reminder"

        addLog(
            jobId = jobId,
            dateMillis = now,
            dateString = todayDateString,
            summary = summaryText,
            blockers = "",
            nextSteps = nextStepsText,
            statusUpdate = "ON_TRACK"
        )
    }

    suspend fun clearJobReminder(jobId: Long, recordLog: Boolean = true) {
        jobDao.clearJobReminder(jobId)
        if (recordLog) {
            val now = System.currentTimeMillis()
            val todayDateString = java.text.SimpleDateFormat("MMM d, yyyy", java.util.Locale.getDefault()).format(java.util.Date(now))
            addLog(
                jobId = jobId,
                dateMillis = now,
                dateString = todayDateString,
                summary = "⏰ Reminder & alarm cleared/removed",
                blockers = "",
                nextSteps = "",
                statusUpdate = "ON_TRACK"
            )
        }
    }

    suspend fun markReminderFired(jobId: Long) {
        jobDao.markReminderFired(jobId)
    }

    suspend fun getUpcomingAlarmJobs(): List<JobEntity> {
        return jobDao.getUpcomingAlarmJobs(System.currentTimeMillis())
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
