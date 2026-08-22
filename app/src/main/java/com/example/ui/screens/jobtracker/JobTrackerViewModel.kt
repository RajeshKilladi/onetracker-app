package com.example.ui.screens.jobtracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.model.JobEntity
import com.example.data.local.model.JobLogEntity
import com.example.data.local.model.JobPriority
import com.example.data.local.model.JobStatus
import com.example.data.local.repository.JobRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

enum class JobViewTab {
    TIMELINE,
    CALENDAR,
    BLOCKERS
}

data class JobWithStats(
    val job: JobEntity,
    val logCount: Int,
    val blockerCount: Int,
    val latestLog: JobLogEntity?
)

class JobTrackerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: JobRepository

    init {
        val db = AppDatabase.getInstance(application)
        repository = JobRepository(db.jobDao())
    }

    val allJobs: StateFlow<List<JobEntity>> =
        repository.allJobs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allLogs: StateFlow<List<JobLogEntity>> =
        repository.allLogs.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val selectedJobId = MutableStateFlow<Long?>(null)
    val filterStatus = MutableStateFlow("ALL")
    val searchQuery = MutableStateFlow("")

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentJob: StateFlow<JobEntity?> =
        selectedJobId.flatMapLatest { id ->
            if (id == null) flowOf(null)
            else repository.getJobById(id)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    @OptIn(ExperimentalCoroutinesApi::class)
    val currentJobLogs: StateFlow<List<JobLogEntity>> =
        selectedJobId.flatMapLatest { id ->
            if (id == null) flowOf(emptyList())
            else repository.getLogsForJob(id)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val jobsWithStats: StateFlow<List<JobWithStats>> =
        combine(allJobs, allLogs, filterStatus, searchQuery) { jobs, logs, statusFilter, query ->
            val logsByJobId = logs.groupBy { it.jobId }

            jobs.filter { job ->
                val matchesStatus = when (statusFilter) {
                    "ALL" -> true
                    "IN_PROGRESS" -> job.status == JobStatus.IN_PROGRESS.name
                    "BLOCKED" -> job.status == JobStatus.BLOCKED.name
                    "ON_HOLD" -> job.status == JobStatus.ON_HOLD.name
                    "COMPLETED" -> job.status == JobStatus.COMPLETED.name
                    else -> true
                }
                val matchesQuery = if (query.isBlank()) true else {
                    job.title.contains(query, ignoreCase = true) ||
                    job.description.contains(query, ignoreCase = true)
                }
                matchesStatus && matchesQuery
            }.map { job ->
                val jobLogs = logsByJobId[job.id] ?: emptyList()
                val blockerCount = jobLogs.count { it.blockers.isNotBlank() || it.statusUpdate == "BLOCKED" }
                val latestLog = jobLogs.maxByOrNull { it.dateMillis }
                JobWithStats(
                    job = job,
                    logCount = jobLogs.size,
                    blockerCount = blockerCount,
                    latestLog = latestLog
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun selectJob(jobId: Long?) {
        selectedJobId.value = jobId
    }

    fun setFilterStatus(status: String) {
        filterStatus.value = status
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun createJob(
        title: String,
        description: String,
        status: JobStatus,
        priority: JobPriority,
        startDateMillis: Long,
        targetEndDateMillis: Long?,
        colorTag: Int,
        companyOrTeam: String = ""
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.createJob(
                title = title.trim(),
                companyOrTeam = companyOrTeam.trim(),
                description = description.trim(),
                status = status,
                priority = priority,
                startDateMillis = startDateMillis,
                targetEndDateMillis = targetEndDateMillis,
                colorTag = colorTag
            )
        }
    }

    fun updateJob(job: JobEntity) {
        viewModelScope.launch {
            repository.updateJob(job)
        }
    }

    fun updateJobStatus(jobId: Long, status: JobStatus) {
        viewModelScope.launch {
            repository.updateJobStatus(jobId, status)
        }
    }

    fun deleteJob(jobId: Long) {
        viewModelScope.launch {
            if (selectedJobId.value == jobId) {
                selectedJobId.value = null
            }
            repository.deleteJob(jobId)
        }
    }

    fun addLog(
        jobId: Long,
        dateMillis: Long,
        summary: String,
        blockers: String,
        nextSteps: String,
        statusUpdate: String = "ON_TRACK"
    ) {
        if (summary.isBlank()) return
        val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
        val dateString = dateFormat.format(Date(dateMillis))

        viewModelScope.launch {
            repository.addLog(
                jobId = jobId,
                dateMillis = dateMillis,
                dateString = dateString,
                summary = summary.trim(),
                blockers = blockers.trim(),
                nextSteps = nextSteps.trim(),
                statusUpdate = statusUpdate
            )

            // If log marked as BLOCKED, optionally update job status to BLOCKED if it's currently IN_PROGRESS
            if (statusUpdate == "BLOCKED") {
                val job = currentJob.value
                if (job != null && job.status == JobStatus.IN_PROGRESS.name) {
                    repository.updateJobStatus(jobId, JobStatus.BLOCKED)
                }
            } else if (statusUpdate == "RESOLVED") {
                val job = currentJob.value
                if (job != null && job.status == JobStatus.BLOCKED.name) {
                    repository.updateJobStatus(jobId, JobStatus.IN_PROGRESS)
                }
            }
        }
    }

    fun updateLog(log: JobLogEntity) {
        viewModelScope.launch {
            repository.updateLog(log)
        }
    }

    fun deleteLog(logId: Long) {
        viewModelScope.launch {
            repository.deleteLog(logId)
        }
    }
}
