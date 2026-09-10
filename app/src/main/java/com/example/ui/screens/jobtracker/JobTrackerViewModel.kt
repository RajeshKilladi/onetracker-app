package com.example.ui.screens.jobtracker

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.JobAlarmScheduler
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
import kotlinx.coroutines.flow.firstOrNull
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
    BLOCKERS,
    NOTES
}

enum class JobMoveDirection {
    UP,
    DOWN,
    TOP,
    BOTTOM
}

// NOTE: JobSortOption is intentionally dormant in the UI per requirements.
// The sorting logic and state pipeline are preserved intact so they can be re-enabled later without rebuilding.
enum class JobSortOption(val displayName: String, val shortLabel: String) {
    NONE("None", "Sort"),
    DEADLINE("Deadline date", "Deadline"),
    LAST_UPDATED("Last updated date", "Updated"),
    CREATION_DATE("Creation date", "Created")
}

enum class JobGrouping(val displayName: String, val shortLabel: String) {
    NONE("None", "Group"),
    STATUS("Status", "Status");

    companion object {
        fun fromStringOrDefault(value: String?): JobGrouping {
            if (value == null || value.equals("PRIORITY", ignoreCase = true)) {
                return STATUS
            }
            return try {
                JobGrouping.valueOf(value)
            } catch (e: Exception) {
                STATUS
            }
        }
    }
}

data class JobWithStats(
    val job: JobEntity,
    val logCount: Int,
    val blockerCount: Int,
    val latestLog: JobLogEntity?
)

class JobTrackerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: JobRepository
    private val prefs = application.getSharedPreferences("job_tracker_prefs", Application.MODE_PRIVATE)

    init {
        val db = AppDatabase.getInstance(application)
        repository = JobRepository(db.jobDao())
        checkAndRevertOverdueOnHoldJobs()
        viewModelScope.launch {
            repository.ensureRanksInitialized()
        }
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

    // Dormant sort option: Intentionally preserved in ViewModel for future re-enablement.
    val sortOption = MutableStateFlow(JobSortOption.NONE)

    val groupingOption = MutableStateFlow(
        JobGrouping.fromStringOrDefault(prefs.getString("job_grouping_option", JobGrouping.STATUS.name))
    )
    val isCompactView = MutableStateFlow(prefs.getBoolean("is_compact_view", false))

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
        combine(allJobs, allLogs, filterStatus, searchQuery, sortOption) { jobs, logs, statusFilter, query, sort ->
            val logsByJobId = logs.groupBy { it.jobId }

            val filteredList = jobs.filter { job ->
                val matchesStatus = when (statusFilter) {
                    "ALL" -> true
                    "BACKLOG" -> job.status == JobStatus.BACKLOG.name
                    "IN_PROGRESS" -> job.status == JobStatus.IN_PROGRESS.name
                    "ON_HOLD" -> job.status == JobStatus.ON_HOLD.name
                    "COMPLETED" -> job.status == JobStatus.COMPLETED.name
                    "BLOCKED" -> job.status == JobStatus.ON_HOLD.name // Legacy fallback
                    else -> true
                }
                val matchesQuery = if (query.isBlank()) true else {
                    job.title.contains(query, ignoreCase = true) ||
                    job.description.contains(query, ignoreCase = true) ||
                    job.companyOrTeam.contains(query, ignoreCase = true)
                }
                matchesStatus && matchesQuery
            }.map { job ->
                val jobLogs = logsByJobId[job.id] ?: emptyList()
                val blockerCount = jobLogs.count { it.blockers.isNotBlank() || it.statusUpdate == "BLOCKED" }
                val latestLog = jobLogs.maxByOrNull { maxOf(it.dateMillis, it.createdAtMillis) }
                JobWithStats(
                    job = job,
                    logCount = jobLogs.size,
                    blockerCount = blockerCount,
                    latestLog = latestLog
                )
            }

            val rankComparator = Comparator<JobWithStats> { a, b ->
                val rankA = if (a.job.rank > 0) a.job.rank else Int.MAX_VALUE
                val rankB = if (b.job.rank > 0) b.job.rank else Int.MAX_VALUE
                if (rankA != rankB) {
                    rankA.compareTo(rankB)
                } else if (a.job.createdAtMillis != b.job.createdAtMillis) {
                    b.job.createdAtMillis.compareTo(a.job.createdAtMillis)
                } else {
                    a.job.id.compareTo(b.job.id)
                }
            }

            when (sort) {
                JobSortOption.NONE -> filteredList.sortedWith(rankComparator)
                JobSortOption.DEADLINE -> filteredList.sortedWith(
                    compareBy<JobWithStats> { it.job.targetEndDateMillis == null }
                        .thenBy { it.job.targetEndDateMillis ?: Long.MAX_VALUE }
                )
                JobSortOption.LAST_UPDATED -> filteredList.sortedByDescending { item ->
                    val latestTime = item.latestLog?.let { maxOf(it.dateMillis, it.createdAtMillis) } ?: 0L
                    maxOf(latestTime, item.job.createdAtMillis)
                }
                JobSortOption.CREATION_DATE -> filteredList.sortedByDescending { it.job.createdAtMillis }
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun checkAndRevertOverdueOnHoldJobs() {
        viewModelScope.launch {
            repository.checkAndRevertOverdueOnHoldJobs()
        }
    }

    fun selectJob(jobId: Long?) {
        selectedJobId.value = jobId
    }

    fun setFilterStatus(status: String) {
        filterStatus.value = status
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setSortOption(option: JobSortOption) {
        sortOption.value = option
    }

    fun setGroupingOption(option: JobGrouping) {
        groupingOption.value = option
        prefs.edit().putString("job_grouping_option", option.name).apply()
    }

    fun toggleCompactView() {
        val newValue = !isCompactView.value
        isCompactView.value = newValue
        prefs.edit().putBoolean("is_compact_view", newValue).apply()
    }

    fun createJob(
        title: String,
        description: String,
        status: JobStatus = JobStatus.BACKLOG,
        @Suppress("DEPRECATION") priority: JobPriority = JobPriority.MEDIUM,
        startDateMillis: Long = System.currentTimeMillis(),
        targetEndDateMillis: Long? = null,
        colorTag: Int = 0,
        holdDueDate: Long? = null,
        companyOrTeam: String = "",
        holdReason: String = ""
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
                colorTag = colorTag,
                holdDueDate = holdDueDate,
                holdReason = holdReason
            )
        }
    }

    fun updateJob(job: JobEntity) {
        viewModelScope.launch {
            repository.updateJob(job)
        }
    }

    fun updateJobStatus(jobId: Long, status: JobStatus, holdDueDate: Long? = null, reason: String = "") {
        viewModelScope.launch {
            repository.updateJobStatus(jobId, status, holdDueDate, reason)
        }
    }

    fun changeJobStatus(
        jobId: Long,
        fromStatus: JobStatus,
        toStatus: JobStatus,
        reason: String = "",
        holdDueDate: Long? = null
    ) {
        viewModelScope.launch {
            repository.changeJobStatus(jobId, fromStatus, toStatus, reason, holdDueDate)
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

            // If log marked as BLOCKED, update job status to ON_HOLD if it's currently IN_PROGRESS
            if (statusUpdate == "BLOCKED") {
                val job = currentJob.value
                if (job != null && job.status == JobStatus.IN_PROGRESS.name) {
                    repository.updateJobStatus(jobId, JobStatus.ON_HOLD)
                }
            } else if (statusUpdate == "RESOLVED") {
                val job = currentJob.value
                if (job != null && job.status == JobStatus.ON_HOLD.name) {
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

    fun moveJobInGroup(
        jobId: Long,
        direction: JobMoveDirection,
        groupJobs: List<JobWithStats>
    ) {
        viewModelScope.launch {
            val ids = groupJobs.map { it.job.id }.toMutableList()
            val currentIndex = ids.indexOf(jobId)
            if (currentIndex == -1) return@launch

            when (direction) {
                JobMoveDirection.UP -> {
                    if (currentIndex > 0) {
                        val temp = ids[currentIndex]
                        ids[currentIndex] = ids[currentIndex - 1]
                        ids[currentIndex - 1] = temp
                    }
                }
                JobMoveDirection.DOWN -> {
                    if (currentIndex < ids.size - 1) {
                        val temp = ids[currentIndex]
                        ids[currentIndex] = ids[currentIndex + 1]
                        ids[currentIndex + 1] = temp
                    }
                }
                JobMoveDirection.TOP -> {
                    if (currentIndex > 0) {
                        val item = ids.removeAt(currentIndex)
                        ids.add(0, item)
                    }
                }
                JobMoveDirection.BOTTOM -> {
                    if (currentIndex < ids.size - 1) {
                        val item = ids.removeAt(currentIndex)
                        ids.add(item)
                    }
                }
            }

            repository.reorderJobs(ids)
        }
    }

    fun reorderJobs(jobIds: List<Long>) {
        viewModelScope.launch {
            if (sortOption.value != JobSortOption.NONE) {
                sortOption.value = JobSortOption.NONE
            }
            repository.reorderJobs(jobIds)
        }
    }

    fun setJobReminder(jobId: Long, reminderTimeMillis: Long, reason: String) {
        viewModelScope.launch {
            val job = repository.getJobById(jobId).firstOrNull() ?: return@launch
            JobAlarmScheduler.scheduleAlarm(
                context = getApplication(),
                jobId = jobId,
                jobTitle = job.title,
                reminderTimeMillis = reminderTimeMillis,
                reason = reason
            )
            repository.setJobReminder(jobId, reminderTimeMillis, reason)
        }
    }

    fun clearJobReminder(jobId: Long) {
        viewModelScope.launch {
            JobAlarmScheduler.cancelAlarm(getApplication(), jobId)
            repository.clearJobReminder(jobId)
        }
    }
}
