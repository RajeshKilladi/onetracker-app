package com.example.ui.screens.jobtracker

import android.app.DatePickerDialog
import android.widget.DatePicker
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.filled.ViewHeadline
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Work
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.model.JobEntity
import com.example.data.local.model.JobPriority
import com.example.data.local.model.JobStatus
import com.example.ui.theme.ChecklistTagColors
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Fixed Colors for the 4 status counts
val StatusColorTotal = Color(0xFFE65100)       // Orange
val StatusColorInProgress = Color(0xFF1976D2)  // Blue
val StatusColorBlocked = Color(0xFFD32F2F)     // Red
val StatusColorCompleted = Color(0xFF388E3C)   // Green

/**
 * Progress Log Recency Classification for Job Cards:
 * 1. TODAY: Log entry today -> Very light green
 * 2. LAST_7_DAYS: Log entry within last 7 days (not today) -> Very light orange
 * 3. NO_LOG_OVER_7_DAYS: No log entry in the last 7 days (or 0 logs) -> Very light red
 * 4. COMPLETED: Job is completed -> Standard card surface (no recency color)
 */
enum class JobLogRecency {
    TODAY,
    LAST_7_DAYS,
    NO_LOG_OVER_7_DAYS,
    COMPLETED
}

fun calculateJobLogRecency(status: String, latestLogMillis: Long?): JobLogRecency {
    if (status.equals(JobStatus.COMPLETED.name, ignoreCase = true)) {
        return JobLogRecency.COMPLETED
    }
    if (latestLogMillis == null) {
        return JobLogRecency.NO_LOG_OVER_7_DAYS
    }

    val now = Calendar.getInstance()
    val logCal = Calendar.getInstance().apply { timeInMillis = latestLogMillis }

    // If logged today or future date
    val isSameDay = now.get(Calendar.YEAR) == logCal.get(Calendar.YEAR) &&
                    now.get(Calendar.DAY_OF_YEAR) == logCal.get(Calendar.DAY_OF_YEAR)
    if (isSameDay || latestLogMillis >= now.timeInMillis) {
        return JobLogRecency.TODAY
    }

    // Normalize both to midnight to count calendar days accurately
    val nowMidnight = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val logMidnight = Calendar.getInstance().apply {
        timeInMillis = latestLogMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }

    val diffDays = ((nowMidnight.timeInMillis - logMidnight.timeInMillis) / (1000L * 60 * 60 * 24)).toInt()

    return if (diffDays in 1..7) {
        JobLogRecency.LAST_7_DAYS
    } else {
        JobLogRecency.NO_LOG_OVER_7_DAYS
    }
}

@Composable
fun getJobCardColors(
    recency: JobLogRecency,
    isDarkTheme: Boolean = isSystemInDarkTheme()
): Pair<Color, BorderStroke> {
    return when (recency) {
        JobLogRecency.TODAY -> {
            val bg = if (isDarkTheme) Color(0xFF16291C) else Color(0xFFE8F5E9)
            val border = if (isDarkTheme) Color(0xFF4CAF50).copy(alpha = 0.45f) else Color(0xFF81C784).copy(alpha = 0.6f)
            Pair(bg, BorderStroke(1.dp, border))
        }
        JobLogRecency.LAST_7_DAYS -> {
            val bg = if (isDarkTheme) Color(0xFF2E2014) else Color(0xFFFFF3E0)
            val border = if (isDarkTheme) Color(0xFFFF9800).copy(alpha = 0.45f) else Color(0xFFFFB74D).copy(alpha = 0.6f)
            Pair(bg, BorderStroke(1.dp, border))
        }
        JobLogRecency.NO_LOG_OVER_7_DAYS -> {
            val bg = if (isDarkTheme) Color(0xFF2E1719) else Color(0xFFFFEBEE)
            val border = if (isDarkTheme) Color(0xFFEF5350).copy(alpha = 0.45f) else Color(0xFFE57373).copy(alpha = 0.6f)
            Pair(bg, BorderStroke(1.dp, border))
        }
        JobLogRecency.COMPLETED -> {
            val bg = MaterialTheme.colorScheme.surface
            val border = MaterialTheme.colorScheme.outlineVariant
            Pair(bg, BorderStroke(1.dp, border))
        }
    }
}

@Composable
fun JobTrackerScreen(
    jobsWithStats: List<JobWithStats>,
    allJobs: List<JobEntity>,
    filterStatus: String,
    searchQuery: String,
    sortOption: JobSortOption,
    groupingOption: JobGrouping = JobGrouping.PRIORITY,
    isCompactView: Boolean = false,
    onFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (JobSortOption) -> Unit,
    onGroupingChange: (JobGrouping) -> Unit = {},
    onToggleCompactView: () -> Unit = {},
    onSelectJob: (Long) -> Unit,
    onCreateJob: (
        title: String,
        description: String,
        status: JobStatus,
        priority: JobPriority,
        startDateMillis: Long,
        targetEndDateMillis: Long?,
        colorTag: Int
    ) -> Unit,
    onUpdateJob: (JobEntity) -> Unit,
    onUpdateJobStatus: (Long, JobStatus) -> Unit,
    onDeleteJob: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingJob by remember { mutableStateOf<JobEntity?>(null) }
    var deletingJobId by remember { mutableStateOf<Long?>(null) }
    var isStatusExpanded by remember { mutableStateOf(false) }

    // Counts for stats header
    val totalCount = allJobs.size
    val inProgressCount = allJobs.count { it.status == JobStatus.IN_PROGRESS.name }
    val blockedCount = allJobs.count { it.status == JobStatus.BLOCKED.name }
    val completedCount = allJobs.count { it.status == JobStatus.COMPLETED.name }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("job_tracker_screen")
    ) {
        // Dismiss scrim when status bar is expanded (tapping anywhere outside collapses it)
        if (isStatusExpanded) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        isStatusExpanded = false
                    }
            )
        }

        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // New Single Unified Top Row (Search, Sort, Group, View Toggle, Status Bar)
            JobTrackerTopBar(
                totalCount = totalCount,
                inProgressCount = inProgressCount,
                blockedCount = blockedCount,
                completedCount = completedCount,
                filterStatus = filterStatus,
                searchQuery = searchQuery,
                sortOption = sortOption,
                groupingOption = groupingOption,
                isCompactView = isCompactView,
                onFilterChange = onFilterChange,
                onSearchChange = onSearchChange,
                onSortChange = onSortChange,
                onGroupingChange = onGroupingChange,
                onToggleCompactView = onToggleCompactView,
                isStatusExpanded = isStatusExpanded,
                onSetStatusExpanded = { isStatusExpanded = it }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Active Filter / Sort / Group Indicator Sub-Bar if non-default
            if (filterStatus != "ALL" || sortOption != JobSortOption.NONE || groupingOption != JobGrouping.NONE || searchQuery.isNotBlank()) {
                ActiveFilterIndicatorRow(
                    filterStatus = filterStatus,
                    sortOption = sortOption,
                    groupingOption = groupingOption,
                    searchQuery = searchQuery,
                    onClearFilter = { onFilterChange("ALL") },
                    onClearSort = { onSortChange(JobSortOption.NONE) },
                    onClearGrouping = { onGroupingChange(JobGrouping.NONE) },
                    onClearSearch = { onSearchChange("") }
                )
            }

            // Jobs List or Empty State
            if (jobsWithStats.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Work,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (searchQuery.isNotBlank() || filterStatus != "ALL") "No matching jobs found" else "No jobs tracked yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (searchQuery.isNotBlank() || filterStatus != "ALL")
                                "Try clearing your search or status filter."
                            else
                                "Tap '+ New Job' below to start tracking your deliverables and daily progress logs.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isCompactView) 6.dp else 14.dp)
                ) {
                    when (groupingOption) {
                        JobGrouping.NONE -> {
                            items(jobsWithStats, key = { it.job.id }) { item ->
                                if (isCompactView) {
                                    CompactJobItemRow(
                                        jobWithStats = item,
                                        onClick = { onSelectJob(item.job.id) },
                                        onEdit = { editingJob = item.job },
                                        onDelete = { deletingJobId = item.job.id },
                                        onStatusChange = { newStatus ->
                                            onUpdateJobStatus(item.job.id, newStatus)
                                        }
                                    )
                                } else {
                                    JobItemCard(
                                        jobWithStats = item,
                                        onClick = { onSelectJob(item.job.id) },
                                        onEdit = { editingJob = item.job },
                                        onDelete = { deletingJobId = item.job.id },
                                        onStatusChange = { newStatus ->
                                            onUpdateJobStatus(item.job.id, newStatus)
                                        }
                                    )
                                }
                            }
                        }

                        JobGrouping.PRIORITY -> {
                            val highPriorityJobs = jobsWithStats.filter { it.job.priority == JobPriority.HIGH.name }
                            val mediumPriorityJobs = jobsWithStats.filter { it.job.priority == JobPriority.MEDIUM.name }
                            val lowPriorityJobs = jobsWithStats.filter { it.job.priority == JobPriority.LOW.name }

                            if (highPriorityJobs.isNotEmpty()) {
                                item(key = "header_priority_high") {
                                    JobGroupSectionHeader(
                                        title = "High Priority",
                                        count = highPriorityJobs.size,
                                        color = Color(0xFFD32F2F),
                                        icon = Icons.Default.PriorityHigh
                                    )
                                }
                                items(highPriorityJobs, key = { it.job.id }) { item ->
                                    if (isCompactView) {
                                        CompactJobItemRow(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    } else {
                                        JobItemCard(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    }
                                }
                            }

                            if (mediumPriorityJobs.isNotEmpty()) {
                                item(key = "header_priority_medium") {
                                    JobGroupSectionHeader(
                                        title = "Medium Priority",
                                        count = mediumPriorityJobs.size,
                                        color = Color(0xFFF57C00),
                                        icon = Icons.Default.Remove
                                    )
                                }
                                items(mediumPriorityJobs, key = { it.job.id }) { item ->
                                    if (isCompactView) {
                                        CompactJobItemRow(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    } else {
                                        JobItemCard(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    }
                                }
                            }

                            if (lowPriorityJobs.isNotEmpty()) {
                                item(key = "header_priority_low") {
                                    JobGroupSectionHeader(
                                        title = "Low Priority",
                                        count = lowPriorityJobs.size,
                                        color = Color(0xFF388E3C),
                                        icon = Icons.Default.ArrowDownward
                                    )
                                }
                                items(lowPriorityJobs, key = { it.job.id }) { item ->
                                    if (isCompactView) {
                                        CompactJobItemRow(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    } else {
                                        JobItemCard(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        JobGrouping.STATUS -> {
                            val inProgressJobs = jobsWithStats.filter { it.job.status == JobStatus.IN_PROGRESS.name }
                            val blockedJobs = jobsWithStats.filter { it.job.status == JobStatus.BLOCKED.name }
                            val completedJobs = jobsWithStats.filter { it.job.status == JobStatus.COMPLETED.name }
                            val onHoldJobs = jobsWithStats.filter { it.job.status == JobStatus.ON_HOLD.name }

                            if (inProgressJobs.isNotEmpty()) {
                                item(key = "header_status_in_progress") {
                                    JobGroupSectionHeader(
                                        title = "In Progress",
                                        count = inProgressJobs.size,
                                        color = StatusColorInProgress,
                                        icon = Icons.Default.HourglassTop
                                    )
                                }
                                items(inProgressJobs, key = { it.job.id }) { item ->
                                    if (isCompactView) {
                                        CompactJobItemRow(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    } else {
                                        JobItemCard(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    }
                                }
                            }

                            if (blockedJobs.isNotEmpty()) {
                                item(key = "header_status_blocked") {
                                    JobGroupSectionHeader(
                                        title = "Blocked",
                                        count = blockedJobs.size,
                                        color = StatusColorBlocked,
                                        icon = Icons.Default.Block
                                    )
                                }
                                items(blockedJobs, key = { it.job.id }) { item ->
                                    if (isCompactView) {
                                        CompactJobItemRow(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    } else {
                                        JobItemCard(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    }
                                }
                            }

                            if (completedJobs.isNotEmpty()) {
                                item(key = "header_status_completed") {
                                    JobGroupSectionHeader(
                                        title = "Completed",
                                        count = completedJobs.size,
                                        color = StatusColorCompleted,
                                        icon = Icons.Default.CheckCircle
                                    )
                                }
                                items(completedJobs, key = { it.job.id }) { item ->
                                    if (isCompactView) {
                                        CompactJobItemRow(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    } else {
                                        JobItemCard(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    }
                                }
                            }

                            if (onHoldJobs.isNotEmpty()) {
                                item(key = "header_status_on_hold") {
                                    JobGroupSectionHeader(
                                        title = "On Hold",
                                        count = onHoldJobs.size,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        icon = Icons.Default.PauseCircle
                                    )
                                }
                                items(onHoldJobs, key = { it.job.id }) { item ->
                                    if (isCompactView) {
                                        CompactJobItemRow(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    } else {
                                        JobItemCard(
                                            jobWithStats = item,
                                            onClick = { onSelectJob(item.job.id) },
                                            onEdit = { editingJob = item.job },
                                            onDelete = { deletingJobId = item.job.id },
                                            onStatusChange = { newStatus ->
                                                onUpdateJobStatus(item.job.id, newStatus)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }

        // Floating Action Button to Create New Job
        FloatingActionButton(
            onClick = { showCreateDialog = true },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_job_fab"),
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "New Job"
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "New Job",
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }

    // Create Job Dialog
    if (showCreateDialog) {
        JobFormDialog(
            job = null,
            onDismiss = { showCreateDialog = false },
            onConfirm = { title, description, status, priority, startDate, targetEndDate, colorTag ->
                onCreateJob(title, description, status, priority, startDate, targetEndDate, colorTag)
                showCreateDialog = false
            }
        )
    }

    // Edit Job Dialog
    if (editingJob != null) {
        JobFormDialog(
            job = editingJob,
            onDismiss = { editingJob = null },
            onConfirm = { title, description, status, priority, startDate, targetEndDate, colorTag ->
                onUpdateJob(
                    editingJob!!.copy(
                        title = title,
                        description = description,
                        status = status.name,
                        priority = priority.name,
                        startDateMillis = startDate,
                        targetEndDateMillis = targetEndDate,
                        colorTag = colorTag
                    )
                )
                editingJob = null
            }
        )
    }

    // Delete Confirmation Dialog
    if (deletingJobId != null) {
        AlertDialog(
            onDismissRequest = { deletingJobId = null },
            icon = {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = {
                Text(
                    text = "Delete Job?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("This will permanently remove this job and all associated daily progress logs.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        deletingJobId?.let { onDeleteJob(it) }
                        deletingJobId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_delete_job_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deletingJobId = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Unified Top Bar Component:
 * - Default: Search (1/4), Sort (1/4), Status Bar (1/2)
 * - Search Expanded: 100% text field with clear/X button
 * - Status Expanded (on 2s long press): 100% labeled status counts
 */
@Composable
private fun JobTrackerTopBar(
    totalCount: Int,
    inProgressCount: Int,
    blockedCount: Int,
    completedCount: Int,
    filterStatus: String,
    searchQuery: String,
    sortOption: JobSortOption,
    groupingOption: JobGrouping,
    isCompactView: Boolean,
    onFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSortChange: (JobSortOption) -> Unit,
    onGroupingChange: (JobGrouping) -> Unit,
    onToggleCompactView: () -> Unit,
    isStatusExpanded: Boolean,
    onSetStatusExpanded: (Boolean) -> Unit
) {
    var isSearchExpanded by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            focusRequester.requestFocus()
        }
    }

    // If search text changed externally while collapsed, keep track
    val hasActiveSearch = searchQuery.isNotBlank()

    // Overflow checks
    val inProgressOverflow = inProgressCount > 99
    val blockedOverflow = blockedCount > 99
    val totalOverflow = totalCount > 999
    val completedOverflow = completedCount > 999
    val hasAnyOverflow = inProgressOverflow || blockedOverflow || totalOverflow || completedOverflow

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        when {
            // STATE 1: Search Box Expanded (Takes full width)
            isSearchExpanded -> {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("job_search_expanded_input"),
                    placeholder = { Text("Search jobs, teams, or descriptions...", fontSize = 14.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search Jobs",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                onSearchChange("")
                                isSearchExpanded = false
                            },
                            modifier = Modifier.testTag("job_search_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }

            // STATE 2: Status Bar Expanded (Takes full width on 2s long press)
            isStatusExpanded -> {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("job_status_bar_expanded"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f)
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Job Status Overview",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(
                                onClick = { onSetStatusExpanded(false) },
                                modifier = Modifier.size(24.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Collapse Status Overview",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Total Jobs (Orange) - Clickable to show all jobs
                            ExpandedStatusItem(
                                count = totalCount,
                                maxLimit = 999,
                                label = "Total Jobs",
                                color = StatusColorTotal,
                                isSelected = filterStatus == "ALL",
                                isTappable = true,
                                onClick = {
                                    onSearchChange("")
                                    onFilterChange("ALL")
                                }
                            )

                            // In Progress (Blue)
                            ExpandedStatusItem(
                                count = inProgressCount,
                                maxLimit = 99,
                                label = "In Progress",
                                color = StatusColorInProgress,
                                isSelected = filterStatus == "IN_PROGRESS",
                                isTappable = true,
                                onClick = {
                                    if (filterStatus == "IN_PROGRESS") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("IN_PROGRESS")
                                    }
                                }
                            )

                            // Blocked (Red)
                            ExpandedStatusItem(
                                count = blockedCount,
                                maxLimit = 99,
                                label = "Blocked",
                                color = StatusColorBlocked,
                                isSelected = filterStatus == "BLOCKED",
                                isTappable = true,
                                onClick = {
                                    if (filterStatus == "BLOCKED") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("BLOCKED")
                                    }
                                }
                            )

                            // Completed (Green)
                            ExpandedStatusItem(
                                count = completedCount,
                                maxLimit = 999,
                                label = "Completed",
                                color = StatusColorCompleted,
                                isSelected = filterStatus == "COMPLETED",
                                isTappable = true,
                                onClick = {
                                    if (filterStatus == "COMPLETED") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("COMPLETED")
                                    }
                                }
                            )
                        }

                        // Overflow Warning if any count exceeds its digit limit
                        if (hasAnyOverflow) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = buildString {
                                        append("Count limit exceeded: ")
                                        val items = mutableListOf<String>()
                                        if (inProgressOverflow) items.add("In Progress (max 99)")
                                        if (blockedOverflow) items.add("Blocked (max 99)")
                                        if (totalOverflow) items.add("Total (max 999)")
                                        if (completedOverflow) items.add("Completed (max 999)")
                                        append(items.joinToString(", "))
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    fontSize = 11.sp
                                )
                            }
                        }
                    }
                }
            }

            // STATE 3: Default Compact 3-Element Single Row (Search 1/4, Sort 1/4, Status Bar 1/2)
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. SEARCH BOX (~1/4 of row)
                    Surface(
                        onClick = { isSearchExpanded = true },
                        shape = RoundedCornerShape(14.dp),
                        color = if (hasActiveSearch) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (hasActiveSearch) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("job_topbar_search_box")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search Jobs",
                                tint = if (hasActiveSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (hasActiveSearch) searchQuery else "Search",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (hasActiveSearch) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (hasActiveSearch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp
                            )
                        }
                    }

                    // 2. SORT BOX (~1/4 of row)
                    Box(modifier = Modifier.weight(1f)) {
                        val isSorted = sortOption != JobSortOption.NONE
                        Surface(
                            onClick = { showSortMenu = true },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSorted) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (isSorted) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .testTag("job_topbar_sort_box")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Sort,
                                    contentDescription = "Sort Jobs",
                                    tint = if (isSorted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = sortOption.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSorted) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSorted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    fontSize = 12.sp
                                )
                            }
                        }

                        // Dropdown with exactly 4 options
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Deadline date",
                                        fontWeight = if (sortOption == JobSortOption.DEADLINE) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (sortOption == JobSortOption.DEADLINE) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    onSortChange(JobSortOption.DEADLINE)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Last updated date",
                                        fontWeight = if (sortOption == JobSortOption.LAST_UPDATED) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (sortOption == JobSortOption.LAST_UPDATED) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    onSortChange(JobSortOption.LAST_UPDATED)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Creation date",
                                        fontWeight = if (sortOption == JobSortOption.CREATION_DATE) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (sortOption == JobSortOption.CREATION_DATE) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    onSortChange(JobSortOption.CREATION_DATE)
                                    showSortMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "None",
                                        fontWeight = if (sortOption == JobSortOption.NONE) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (sortOption == JobSortOption.NONE) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    onSortChange(JobSortOption.NONE)
                                    showSortMenu = false
                                }
                            )
                        }
                    }

                    // GROUP BUTTON (None, Priority, Status)
                    Box {
                        var showGroupMenu by remember { mutableStateOf(false) }
                        val isGrouped = groupingOption != JobGrouping.NONE
                        Surface(
                            onClick = { showGroupMenu = true },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isGrouped) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(
                                1.dp,
                                if (isGrouped) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("job_topbar_group_box")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Layers,
                                    contentDescription = "Group Jobs",
                                    tint = if (isGrouped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showGroupMenu,
                            onDismissRequest = { showGroupMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Priority (High, Medium, Low)",
                                        fontWeight = if (groupingOption == JobGrouping.PRIORITY) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (groupingOption == JobGrouping.PRIORITY) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    onGroupingChange(JobGrouping.PRIORITY)
                                    showGroupMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Status (In Progress, Blocked, Completed)",
                                        fontWeight = if (groupingOption == JobGrouping.STATUS) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (groupingOption == JobGrouping.STATUS) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    onGroupingChange(JobGrouping.STATUS)
                                    showGroupMenu = false
                                }
                            )
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "None",
                                        fontWeight = if (groupingOption == JobGrouping.NONE) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                trailingIcon = {
                                    if (groupingOption == JobGrouping.NONE) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    }
                                },
                                onClick = {
                                    onGroupingChange(JobGrouping.NONE)
                                    showGroupMenu = false
                                }
                            )
                        }
                    }

                    // VIEW TOGGLE BUTTON (Compact Title-Only vs Detailed Cards)
                    Surface(
                        onClick = onToggleCompactView,
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCompactView) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (isCompactView) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("job_topbar_view_toggle_button")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isCompactView) Icons.Default.ViewAgenda else Icons.AutoMirrored.Filled.ViewList,
                                contentDescription = if (isCompactView) "Switch to Detailed View" else "Switch to Compact Title Only View",
                                tint = if (isCompactView) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // 3. STATUS / FILTER BAR (largest share)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(2f)
                            .height(44.dp)
                            .testTag("job_topbar_status_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Total Jobs (Orange) - Clickable to filter all jobs, 1s+ long-press expands
                            CompactStatusNumber(
                                count = totalCount,
                                maxLimit = 999,
                                color = StatusColorTotal,
                                isSelected = filterStatus == "ALL",
                                isTappable = true,
                                onTap = {
                                    onSearchChange("")
                                    onFilterChange("ALL")
                                },
                                onTapOrHoldLongPress = { onSetStatusExpanded(true) },
                                testTag = "status_total_count"
                            )

                            // In Progress (Blue)
                            CompactStatusNumber(
                                count = inProgressCount,
                                maxLimit = 99,
                                color = StatusColorInProgress,
                                isSelected = filterStatus == "IN_PROGRESS",
                                isTappable = true,
                                onTap = {
                                    if (filterStatus == "IN_PROGRESS") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("IN_PROGRESS")
                                    }
                                },
                                onTapOrHoldLongPress = { onSetStatusExpanded(true) },
                                testTag = "status_in_progress_count"
                            )

                            // Blocked (Red)
                            CompactStatusNumber(
                                count = blockedCount,
                                maxLimit = 99,
                                color = StatusColorBlocked,
                                isSelected = filterStatus == "BLOCKED",
                                isTappable = true,
                                onTap = {
                                    if (filterStatus == "BLOCKED") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("BLOCKED")
                                    }
                                },
                                onTapOrHoldLongPress = { onSetStatusExpanded(true) },
                                testTag = "status_blocked_count"
                            )

                            // Completed (Green)
                            CompactStatusNumber(
                                count = completedCount,
                                maxLimit = 999,
                                color = StatusColorCompleted,
                                isSelected = filterStatus == "COMPLETED",
                                isTappable = true,
                                onTap = {
                                    if (filterStatus == "COMPLETED") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("COMPLETED")
                                    }
                                },
                                onTapOrHoldLongPress = { onSetStatusExpanded(true) },
                                testTag = "status_completed_count"
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact numeric pill for the default top status bar:
 * - Renders colored count with digit limit check (99+ or 999+)
 * - Handles 1-second long press to expand
 * - Handles short tap for filtering
 */
@Composable
private fun CompactStatusNumber(
    count: Int,
    maxLimit: Int,
    color: Color,
    isSelected: Boolean,
    isTappable: Boolean,
    onTap: () -> Unit,
    onLongPress: (() -> Unit)? = null,
    onTapOrHoldLongPress: (() -> Unit)? = null,
    testTag: String
) {
    val isOverflow = count > maxLimit
    val displayString = if (isOverflow) "$maxLimit+" else count.toString()
    val longPressAction = onLongPress ?: onTapOrHoldLongPress ?: {}

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (isSelected) color.copy(alpha = 0.2f) else Color.Transparent
            )
            .statusOneSecondGesture(
                onTap = if (isTappable) onTap else { {} },
                onLongPress = longPressAction
            )
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = displayString,
                color = color,
                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                fontSize = if (displayString.length > 2) 13.sp else 15.sp,
                textAlign = TextAlign.Center
            )
            if (isOverflow) {
                Spacer(modifier = Modifier.width(2.dp))
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(color)
                )
            }
        }
    }
}

/**
 * Expanded status item displaying both count and full label
 */
@Composable
private fun ExpandedStatusItem(
    count: Int,
    maxLimit: Int,
    label: String,
    color: Color,
    isSelected: Boolean,
    isTappable: Boolean,
    onClick: () -> Unit
) {
    val isOverflow = count > maxLimit
    val displayString = if (isOverflow) "$maxLimit+" else count.toString()

    Surface(
        onClick = onClick,
        enabled = isTappable,
        shape = RoundedCornerShape(10.dp),
        color = if (isSelected) color.copy(alpha = 0.15f) else Color.Transparent,
        border = if (isSelected) BorderStroke(1.dp, color.copy(alpha = 0.5f)) else null
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayString,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = color
                )
                if (isOverflow) {
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "!",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (isSelected) color else MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

/**
 * Active filter / sort / group pill sub-row shown when non-default filter, sort, or group is applied
 */
@Composable
private fun ActiveFilterIndicatorRow(
    filterStatus: String,
    sortOption: JobSortOption,
    groupingOption: JobGrouping,
    searchQuery: String,
    onClearFilter: () -> Unit,
    onClearSort: () -> Unit,
    onClearGrouping: () -> Unit,
    onClearSearch: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (filterStatus != "ALL") {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Filter: ${JobStatus.fromString(filterStatus).displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear Filter",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .size(12.dp)
                            .clickable { onClearFilter() }
                    )
                }
            }
        }

        if (sortOption != JobSortOption.NONE) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Sort: ${sortOption.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear Sort",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier
                            .size(12.dp)
                            .clickable { onClearSort() }
                    )
                }
            }
        }

        if (groupingOption != JobGrouping.NONE) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.9f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Group: ${groupingOption.displayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear Grouping",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .size(12.dp)
                            .clickable { onClearGrouping() }
                    )
                }
            }
        }

        if (searchQuery.isNotBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "\"$searchQuery\"",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear Search",
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .size(12.dp)
                            .clickable { onClearSearch() }
                    )
                }
            }
        }
    }
}

/**
 * Group section header for Priority or Status groupings
 */
@Composable
private fun JobGroupSectionHeader(
    title: String,
    count: Int,
    color: Color,
    icon: ImageVector
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("group_header_${title.lowercase().replace(' ', '_')}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(color.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(13.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = color.copy(alpha = 0.15f)
            ) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = color,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    fontSize = 11.sp
                )
            }
        }
    }
}

/**
 * Gesture modifier that distinguishes a tap from a 1+ second long press
 */
private fun Modifier.statusOneSecondGesture(
    onTap: () -> Unit,
    onLongPress: () -> Unit
): Modifier = this.pointerInput(Unit) {
    coroutineScope {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val startTime = System.currentTimeMillis()
            var isLongPressTriggered = false
            val longPressJob = launch {
                delay(1000L) // 1+ seconds threshold
                isLongPressTriggered = true
                onLongPress()
            }
            val up = waitForUpOrCancellation()
            longPressJob.cancel()
            if (up != null && !isLongPressTriggered) {
                val duration = System.currentTimeMillis() - startTime
                if (duration < 1000L) {
                    onTap()
                }
            }
        }
    }
}

@Composable
private fun JobItemCard(
    jobWithStats: JobWithStats,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (JobStatus) -> Unit
) {
    val job = jobWithStats.job
    var showMenu by remember { mutableStateOf(false) }

    val status = JobStatus.fromString(job.status)
    val priority = JobPriority.fromString(job.priority)
    val statusColor = when (status) {
        JobStatus.IN_PROGRESS -> StatusColorInProgress
        JobStatus.BLOCKED -> StatusColorBlocked
        JobStatus.COMPLETED -> StatusColorCompleted
        JobStatus.ON_HOLD -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val startDateStr = dateFormat.format(Date(job.startDateMillis))
    val targetEndDateStr = job.targetEndDateMillis?.let { dateFormat.format(Date(it)) }

    val recency = calculateJobLogRecency(job.status, jobWithStats.latestLog?.dateMillis)
    val (cardBg, cardBorder) = getJobCardColors(recency)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("job_card_${job.id}"),
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBg
        ),
        border = cardBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row: Status color bar, Title, Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp, 32.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(statusColor)
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = job.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Options Menu
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Job options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Job Details") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Mark In Progress") },
                            leadingIcon = { Icon(Icons.Default.HourglassTop, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onStatusChange(JobStatus.IN_PROGRESS)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Mark Blocked") },
                            leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onStatusChange(JobStatus.BLOCKED)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Mark Completed") },
                            leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onStatusChange(JobStatus.COMPLETED)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Job", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            // Description
            if (job.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = job.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Status and Priority Chips Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Badge
                StatusBadge(status = status)

                // Priority Badge
                PriorityBadge(priority = priority)

                Spacer(modifier = Modifier.weight(1f))

                // Date Range Chip
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (targetEndDateStr != null) "$startDateStr → $targetEndDateStr" else "Started $startDateStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            // Latest Log Snippet (if available)
            if (jobWithStats.latestLog != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (jobWithStats.latestLog.blockers.isNotBlank())
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
                    else
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(
                        0.5.dp,
                        if (jobWithStats.latestLog.blockers.isNotBlank())
                            MaterialTheme.colorScheme.error.copy(alpha = 0.3f)
                        else
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (jobWithStats.latestLog.blockers.isNotBlank()) Icons.Default.Warning else Icons.AutoMirrored.Filled.Notes,
                                contentDescription = null,
                                tint = if (jobWithStats.latestLog.blockers.isNotBlank()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Latest: ${jobWithStats.latestLog.dateString}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 11.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = jobWithStats.latestLog.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (jobWithStats.latestLog.blockers.isNotBlank()) {
                            Text(
                                text = "Blocker: ${jobWithStats.latestLog.blockers}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Footer Row: Logs Count & View Details action
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "${jobWithStats.logCount} logs",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }

                    if (jobWithStats.blockerCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Text(
                                text = "${jobWithStats.blockerCount} blocked",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "View Logs",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact Single-Line Job Item Row showing primarily Job Name for high density (8-10+ visible at once).
 * The job title text is styled in its status color, giving maximum horizontal room to longer titles without status badges.
 */
@Composable
private fun CompactJobItemRow(
    jobWithStats: JobWithStats,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (JobStatus) -> Unit
) {
    val job = jobWithStats.job
    val status = try {
        JobStatus.valueOf(job.status)
    } catch (e: Exception) {
        JobStatus.IN_PROGRESS
    }
    val statusColor = when (status) {
        JobStatus.IN_PROGRESS -> StatusColorInProgress
        JobStatus.BLOCKED -> StatusColorBlocked
        JobStatus.COMPLETED -> StatusColorCompleted
        JobStatus.ON_HOLD -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    var showMenu by remember { mutableStateOf(false) }

    val recency = calculateJobLogRecency(job.status, jobWithStats.latestLog?.dateMillis)
    val (cardBg, cardBorder) = getJobCardColors(recency)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("compact_job_item_${job.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = cardBg
        ),
        border = cardBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Status indicator pill
            Box(
                modifier = Modifier
                    .size(5.dp, 22.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(statusColor)
            )

            Spacer(modifier = Modifier.width(10.dp))

            // Job Title colored according to status category (In Progress, Blocked, Completed, On Hold)
            Text(
                text = job.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(4.dp))

            // Options Menu
            Box {
                IconButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MoreVert,
                        contentDescription = "Job options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Edit Job Details") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Mark In Progress") },
                        leadingIcon = { Icon(Icons.Default.HourglassTop, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onStatusChange(JobStatus.IN_PROGRESS)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Mark Blocked") },
                        leadingIcon = { Icon(Icons.Default.Block, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onStatusChange(JobStatus.BLOCKED)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Mark Completed") },
                        leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onStatusChange(JobStatus.COMPLETED)
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete Job", color = MaterialTheme.colorScheme.error) },
                        leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                        onClick = {
                            showMenu = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun StatusBadge(status: JobStatus) {
    val (containerColor, contentColor, icon) = when (status) {
        JobStatus.IN_PROGRESS -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Default.HourglassTop
        )
        JobStatus.BLOCKED -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Default.Block
        )
        JobStatus.ON_HOLD -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Default.PauseCircle
        )
        JobStatus.COMPLETED -> Triple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Default.CheckCircle
        )
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = containerColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(12.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = status.displayName,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
fun PriorityBadge(priority: JobPriority) {
    val (color, label) = when (priority) {
        JobPriority.HIGH -> Pair(MaterialTheme.colorScheme.error, "High Priority")
        JobPriority.MEDIUM -> Pair(MaterialTheme.colorScheme.primary, "Med Priority")
        JobPriority.LOW -> Pair(MaterialTheme.colorScheme.outline, "Low Priority")
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        border = BorderStroke(0.5.dp, color.copy(alpha = 0.3f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = color,
            fontSize = 11.sp,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun JobFormDialog(
    job: JobEntity?,
    onDismiss: () -> Unit,
    onConfirm: (
        title: String,
        description: String,
        status: JobStatus,
        priority: JobPriority,
        startDate: Long,
        targetEndDate: Long?,
        colorTag: Int
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(job?.title ?: "") }
    var description by remember { mutableStateOf(job?.description ?: "") }
    val status = remember { job?.let { JobStatus.fromString(it.status) } ?: JobStatus.IN_PROGRESS }
    var priority by remember { mutableStateOf(job?.let { JobPriority.fromString(it.priority) } ?: JobPriority.MEDIUM) }
    val selectedColorIndex = remember { job?.colorTag ?: 0 }
    var startDateMillis by remember { mutableLongStateOf(job?.startDateMillis ?: System.currentTimeMillis()) }
    var targetEndDateMillis by remember { mutableStateOf(job?.targetEndDateMillis) }

    var showDiscardConfirm by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(150)
        try {
            focusRequester.requestFocus()
        } catch (e: Exception) {
            // Ignore if view is not attached yet
        }
    }

    // Check if user has entered or changed any data
    val hasUnsavedChanges = if (job == null) {
        title.isNotBlank() || description.isNotBlank() || targetEndDateMillis != null
    } else {
        title != job.title ||
        description != job.description ||
        priority.name != job.priority ||
        startDateMillis != job.startDateMillis ||
        targetEndDateMillis != job.targetEndDateMillis
    }

    val handleAttemptDismiss = {
        if (hasUnsavedChanges) {
            showDiscardConfirm = true
        } else {
            onDismiss()
        }
    }

    if (showDiscardConfirm) {
        AlertDialog(
            onDismissRequest = { showDiscardConfirm = false },
            title = {
                Text(
                    text = "Discard Changes?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("You have unsaved changes. Do you want to discard them or keep editing?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_discard_button")
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDiscardConfirm = false },
                    modifier = Modifier.testTag("cancel_discard_button")
                ) {
                    Text("Keep Editing")
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = handleAttemptDismiss,
        title = {
            Text(
                text = if (job == null) "Create New Job" else "Edit Job Details",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Job / Project Title *") },
                    placeholder = { Text("e.g. Q3 Mobile Redesign") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("job_title_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Description
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description & Goals") },
                    placeholder = { Text("Outline scope, deliverables, or objectives...") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("job_description_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Priority Selection - Inline Beside Label to save vertical space
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Priority:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        JobPriority.values().forEach { p ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(p.displayName, fontSize = 12.sp) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }

                // Target Date Picker
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Target End Date",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = targetEndDateMillis?.let { dateFormat.format(Date(it)) } ?: "No target date set",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row {
                        if (targetEndDateMillis != null) {
                            TextButton(onClick = { targetEndDateMillis = null }) {
                                Text("Clear")
                            }
                        }
                        TextButton(
                            onClick = {
                                val cal = Calendar.getInstance()
                                targetEndDateMillis?.let { cal.timeInMillis = it }
                                DatePickerDialog(
                                    context,
                                    { _: DatePicker, year: Int, month: Int, day: Int ->
                                        val selectedCal = Calendar.getInstance()
                                        selectedCal.set(year, month, day)
                                        targetEndDateMillis = selectedCal.timeInMillis
                                    },
                                    cal.get(Calendar.YEAR),
                                    cal.get(Calendar.MONTH),
                                    cal.get(Calendar.DAY_OF_MONTH)
                                ).show()
                            }
                        ) {
                            Text(if (targetEndDateMillis == null) "Set Date" else "Change")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        onConfirm(
                            title,
                            description,
                            status,
                            priority,
                            startDateMillis,
                            targetEndDateMillis,
                            selectedColorIndex
                        )
                    }
                },
                modifier = Modifier.testTag("save_job_button")
            ) {
                Text(if (job == null) "Create Job" else "Save Changes")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = handleAttemptDismiss) {
                Text("Cancel")
            }
        }
    )
}
