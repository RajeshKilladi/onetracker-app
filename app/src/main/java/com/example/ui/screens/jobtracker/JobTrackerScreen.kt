package com.example.ui.screens.jobtracker

import android.app.DatePickerDialog
import android.widget.DatePicker
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.filled.ViewList
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragIndicator
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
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

// Status Colors for the new 4-status set (Backlog, In Progress, On Hold, Completed)
val StatusColorTotal = Color(0xFF4F46E5)       // Indigo for Total
val StatusColorBacklog = Color(0xFF64748B)     // Neutral Slate Grey for Backlog
val StatusColorInProgress = Color(0xFF1976D2)  // Blue for In Progress
val StatusColorOnHold = Color(0xFFF57C00)      // Amber / Orange for On Hold
val StatusColorCompleted = Color(0xFF388E3C)   // Green for Completed
@Deprecated("Replaced by StatusColorOnHold")
val StatusColorBlocked = Color(0xFFD32F2F)     // Legacy Red fallback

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

    val nowMillis = System.currentTimeMillis()
    val diffMillis = nowMillis - latestLogMillis

    val twentyFourHoursMillis = 24L * 60 * 60 * 1000L // 24 hours
    val sevenDaysMillis = 7L * 24 * 60 * 60 * 1000L   // 7 days

    return when {
        // Updated within the last 24 hours (or slightly future due to clock skew) -> Green
        diffMillis <= twentyFourHoursMillis -> JobLogRecency.TODAY
        // Updated between 24 hours and 7 days ago -> Yellow
        diffMillis <= sevenDaysMillis -> JobLogRecency.LAST_7_DAYS
        // No update in the last 7 days -> Red
        else -> JobLogRecency.NO_LOG_OVER_7_DAYS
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
    groupingOption: JobGrouping = JobGrouping.STATUS,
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
        colorTag: Int,
        holdDueDate: Long?,
        holdReason: String
    ) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onUpdateJob: (JobEntity) -> Unit,
    onUpdateJobStatus: (Long, JobStatus, Long?) -> Unit = { _, _, _ -> },
    onChangeJobStatus: (Long, JobStatus, JobStatus, String, Long?) -> Unit = { _, _, _, _, _ -> },
    onDeleteJob: (Long) -> Unit,
    onMoveJob: (Long, JobMoveDirection, List<JobWithStats>) -> Unit = { _, _, _ -> },
    onReorderJobs: (List<Long>) -> Unit = {},
    onSetReminder: (jobId: Long, reminderTimeMillis: Long, reason: String) -> Unit = { _, _, _ -> },
    onClearReminder: (jobId: Long) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingJob by remember { mutableStateOf<JobEntity?>(null) }
    var deletingJobId by remember { mutableStateOf<Long?>(null) }
    var alarmJob by remember { mutableStateOf<JobEntity?>(null) }
    var statusTransitionRequest by remember { mutableStateOf<StatusTransitionRequest?>(null) }
    var isStatusExpanded by remember { mutableStateOf(false) }

    // Drag-to-reorder state management
    var draggingJobId by remember { mutableStateOf<Long?>(null) }
    var draggingGroupId by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val density = LocalDensity.current
    val itemHeightPx = remember(density, isCompactView) {
        with(density) { (if (isCompactView) 68.dp else 160.dp).toPx() }
    }

    // Map of group identifiers to ordered jobs for smooth real-time swaps
    var groupJobsMap by remember { mutableStateOf<Map<String, List<JobWithStats>>>(emptyMap()) }

    LaunchedEffect(jobsWithStats, groupingOption) {
        if (draggingJobId == null) {
            val inProgress = jobsWithStats.filter { it.job.status == JobStatus.IN_PROGRESS.name }
            val onHold = jobsWithStats.filter { it.job.status == JobStatus.ON_HOLD.name || it.job.status == "BLOCKED" }
            val backlog = jobsWithStats.filter { it.job.status == JobStatus.BACKLOG.name }
            val completed = jobsWithStats.filter { it.job.status == JobStatus.COMPLETED.name }

            groupJobsMap = mapOf(
                "ALL" to jobsWithStats,
                JobStatus.IN_PROGRESS.name to inProgress,
                JobStatus.ON_HOLD.name to onHold,
                JobStatus.BACKLOG.name to backlog,
                JobStatus.COMPLETED.name to completed
            )
        }
    }

    val handleDragStart: (Long, String) -> Unit = { jobId, groupId ->
        draggingJobId = jobId
        draggingGroupId = groupId
        dragOffsetY = 0f
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    val handleDrag: (Float) -> Unit = { deltaY ->
        val groupId = draggingGroupId
        val jobId = draggingJobId
        if (groupId != null && jobId != null) {
            dragOffsetY += deltaY
            val currentGroup = groupJobsMap[groupId] ?: emptyList()
            val currentIndex = currentGroup.indexOfFirst { it.job.id == jobId }
            if (currentIndex != -1 && currentGroup.size > 1) {
                val threshold = if (itemHeightPx > 0f) itemHeightPx * 0.55f else 140f
                if (dragOffsetY > threshold && currentIndex < currentGroup.size - 1) {
                    val targetIndex = currentIndex + 1
                    val mutable = currentGroup.toMutableList()
                    java.util.Collections.swap(mutable, currentIndex, targetIndex)
                    groupJobsMap = groupJobsMap + (groupId to mutable)
                    dragOffsetY -= if (itemHeightPx > 0f) itemHeightPx else 140f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (dragOffsetY < -threshold && currentIndex > 0) {
                    val targetIndex = currentIndex - 1
                    val mutable = currentGroup.toMutableList()
                    java.util.Collections.swap(mutable, currentIndex, targetIndex)
                    groupJobsMap = groupJobsMap + (groupId to mutable)
                    dragOffsetY += if (itemHeightPx > 0f) itemHeightPx else 140f
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                }
            }
        }
    }

    val handleDragEnd: () -> Unit = {
        val groupId = draggingGroupId
        if (groupId != null) {
            val finalJobs = groupJobsMap[groupId] ?: emptyList()
            if (finalJobs.isNotEmpty()) {
                onReorderJobs(finalJobs.map { it.job.id })
            }
        }
        draggingJobId = null
        draggingGroupId = null
        dragOffsetY = 0f
    }

    val handleDragCancel: () -> Unit = {
        val inProgress = jobsWithStats.filter { it.job.status == JobStatus.IN_PROGRESS.name }
        val onHold = jobsWithStats.filter { it.job.status == JobStatus.ON_HOLD.name || it.job.status == "BLOCKED" }
        val backlog = jobsWithStats.filter { it.job.status == JobStatus.BACKLOG.name }
        val completed = jobsWithStats.filter { it.job.status == JobStatus.COMPLETED.name }

        groupJobsMap = mapOf(
            "ALL" to jobsWithStats,
            JobStatus.IN_PROGRESS.name to inProgress,
            JobStatus.ON_HOLD.name to onHold,
            JobStatus.BACKLOG.name to backlog,
            JobStatus.COMPLETED.name to completed
        )
        draggingJobId = null
        draggingGroupId = null
        dragOffsetY = 0f
    }

    // Status groups expanded state: In Progress and On Hold expanded by default; Backlog and Completed collapsed by default
    var expandedStatuses by remember {
        mutableStateOf(
            setOf(
                JobStatus.IN_PROGRESS.name,
                JobStatus.ON_HOLD.name
            )
        )
    }

    LaunchedEffect(groupingOption) {
        if (groupingOption == JobGrouping.STATUS) {
            expandedStatuses = setOf(
                JobStatus.IN_PROGRESS.name,
                JobStatus.ON_HOLD.name
            )
        }
    }

    // Counts for stats header (Backlog, In Progress, On Hold, Completed, Total)
    val totalCount = allJobs.size
    val backlogCount = allJobs.count { it.status == JobStatus.BACKLOG.name }
    val inProgressCount = allJobs.count { it.status == JobStatus.IN_PROGRESS.name }
    val onHoldCount = allJobs.count { it.status == JobStatus.ON_HOLD.name || it.status == "BLOCKED" }
    val completedCount = allJobs.count { it.status == JobStatus.COMPLETED.name }

    val handleStatusChange: (JobEntity, JobStatus) -> Unit = { job, targetStatus ->
        val fromStatus = JobStatus.fromString(job.status)
        if (fromStatus != targetStatus) {
            if (fromStatus == JobStatus.BACKLOG && targetStatus == JobStatus.IN_PROGRESS) {
                // b. Backlog to In progress: 1 log entry directly, no reason input required
                onChangeJobStatus(job.id, fromStatus, targetStatus, "", null)
            } else {
                // All other transitions require asking the user for reason (+ hold date if ON_HOLD)
                statusTransitionRequest = StatusTransitionRequest(
                    jobId = job.id,
                    jobTitle = job.title,
                    fromStatus = fromStatus,
                    toStatus = targetStatus,
                    currentHoldDate = job.holdDueDate
                )
            }
        }
    }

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
            // New Single Unified Top Row (Search, Group, View Toggle, Status Bar)
            JobTrackerTopBar(
                totalCount = totalCount,
                backlogCount = backlogCount,
                inProgressCount = inProgressCount,
                onHoldCount = onHoldCount,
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
                            val displayedAllJobs = if (draggingJobId != null && draggingGroupId == "ALL") {
                                groupJobsMap["ALL"] ?: jobsWithStats
                            } else {
                                jobsWithStats
                            }
                            itemsIndexed(displayedAllJobs, key = { _, it -> it.job.id }) { index, item ->
                                val isItemDragging = draggingJobId == item.job.id
                                if (isCompactView) {
                                    CompactJobItemRow(
                                        jobWithStats = item,
                                        rankInGroup = index + 1,
                                        isDragging = isItemDragging,
                                        dragOffsetY = if (isItemDragging) dragOffsetY else 0f,
                                        onDragStart = { handleDragStart(item.job.id, "ALL") },
                                        onDrag = handleDrag,
                                        onDragEnd = handleDragEnd,
                                        onDragCancel = handleDragCancel,
                                        onSetAlarm = { alarmJob = item.job },
                                        onClearAlarm = { onClearReminder(item.job.id) },
                                        onClick = { onSelectJob(item.job.id) },
                                        onEdit = { editingJob = item.job },
                                        onDelete = { deletingJobId = item.job.id },
                                        onStatusChange = { newStatus -> handleStatusChange(item.job, newStatus) }
                                    )
                                } else {
                                    JobItemCard(
                                        jobWithStats = item,
                                        rankInGroup = index + 1,
                                        isDragging = isItemDragging,
                                        dragOffsetY = if (isItemDragging) dragOffsetY else 0f,
                                        onDragStart = { handleDragStart(item.job.id, "ALL") },
                                        onDrag = handleDrag,
                                        onDragEnd = handleDragEnd,
                                        onDragCancel = handleDragCancel,
                                        onSetAlarm = { alarmJob = item.job },
                                        onClearAlarm = { onClearReminder(item.job.id) },
                                        onClick = { onSelectJob(item.job.id) },
                                        onEdit = { editingJob = item.job },
                                        onDelete = { deletingJobId = item.job.id },
                                        onStatusChange = { newStatus -> handleStatusChange(item.job, newStatus) }
                                    )
                                }
                            }
                        }

                        JobGrouping.STATUS -> {
                            val inProgressJobs = jobsWithStats.filter { it.job.status == JobStatus.IN_PROGRESS.name }
                            val onHoldJobs = jobsWithStats.filter { it.job.status == JobStatus.ON_HOLD.name || it.job.status == "BLOCKED" }
                            val backlogJobs = jobsWithStats.filter { it.job.status == JobStatus.BACKLOG.name }
                            val completedJobs = jobsWithStats.filter { it.job.status == JobStatus.COMPLETED.name }

                            val statusGroupConfigs = listOf(
                                StatusGroupConfig(
                                    statusKey = JobStatus.IN_PROGRESS.name,
                                    title = "In Progress",
                                    jobs = inProgressJobs,
                                    color = StatusColorInProgress,
                                    icon = Icons.Default.HourglassTop,
                                    headerItemKey = "header_status_in_progress"
                                ),
                                StatusGroupConfig(
                                    statusKey = JobStatus.ON_HOLD.name,
                                    title = "On Hold",
                                    jobs = onHoldJobs,
                                    color = StatusColorOnHold,
                                    icon = Icons.Default.PauseCircle,
                                    headerItemKey = "header_status_on_hold"
                                ),
                                StatusGroupConfig(
                                    statusKey = JobStatus.BACKLOG.name,
                                    title = "Backlog",
                                    jobs = backlogJobs,
                                    color = StatusColorBacklog,
                                    icon = Icons.Default.Inbox,
                                    headerItemKey = "header_status_backlog"
                                ),
                                StatusGroupConfig(
                                    statusKey = JobStatus.COMPLETED.name,
                                    title = "Completed",
                                    jobs = completedJobs,
                                    color = StatusColorCompleted,
                                    icon = Icons.Default.CheckCircle,
                                    headerItemKey = "header_status_completed"
                                )
                            )

                            statusGroupConfigs.forEach { group ->
                                val displayedGroupJobs = if (draggingJobId != null && draggingGroupId == group.statusKey) {
                                    groupJobsMap[group.statusKey] ?: group.jobs
                                } else {
                                    group.jobs
                                }
                                if (displayedGroupJobs.isNotEmpty()) {
                                    val isGroupExpanded = expandedStatuses.contains(group.statusKey)
                                    item(key = group.headerItemKey) {
                                        JobGroupSectionHeader(
                                            title = group.title,
                                            count = displayedGroupJobs.size,
                                            color = group.color,
                                            icon = group.icon,
                                            isCollapsible = true,
                                            isExpanded = isGroupExpanded,
                                            onToggleExpand = {
                                                expandedStatuses = if (expandedStatuses.contains(group.statusKey)) {
                                                    expandedStatuses - group.statusKey
                                                } else {
                                                    expandedStatuses + group.statusKey
                                                }
                                            }
                                        )
                                    }
                                    if (isGroupExpanded) {
                                        itemsIndexed(displayedGroupJobs, key = { _, it -> it.job.id }) { index, item ->
                                            val isItemDragging = draggingJobId == item.job.id
                                            if (isCompactView) {
                                                CompactJobItemRow(
                                                    jobWithStats = item,
                                                    rankInGroup = index + 1,
                                                    isDragging = isItemDragging,
                                                    dragOffsetY = if (isItemDragging) dragOffsetY else 0f,
                                                    onDragStart = { handleDragStart(item.job.id, group.statusKey) },
                                                    onDrag = handleDrag,
                                                    onDragEnd = handleDragEnd,
                                                    onDragCancel = handleDragCancel,
                                                    onSetAlarm = { alarmJob = item.job },
                                                    onClearAlarm = { onClearReminder(item.job.id) },
                                                    onClick = { onSelectJob(item.job.id) },
                                                    onEdit = { editingJob = item.job },
                                                    onDelete = { deletingJobId = item.job.id },
                                                    onStatusChange = { newStatus -> handleStatusChange(item.job, newStatus) }
                                                )
                                            } else {
                                                JobItemCard(
                                                    jobWithStats = item,
                                                    rankInGroup = index + 1,
                                                    isDragging = isItemDragging,
                                                    dragOffsetY = if (isItemDragging) dragOffsetY else 0f,
                                                    onDragStart = { handleDragStart(item.job.id, group.statusKey) },
                                                    onDrag = handleDrag,
                                                    onDragEnd = handleDragEnd,
                                                    onDragCancel = handleDragCancel,
                                                    onSetAlarm = { alarmJob = item.job },
                                                    onClearAlarm = { onClearReminder(item.job.id) },
                                                    onClick = { onSelectJob(item.job.id) },
                                                    onEdit = { editingJob = item.job },
                                                    onDelete = { deletingJobId = item.job.id },
                                                    onStatusChange = { newStatus -> handleStatusChange(item.job, newStatus) }
                                                )
                                            }
                                        }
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
            onConfirm = { title, description, status, priority, startDate, targetEndDate, colorTag, holdDueDate, reason ->
                onCreateJob(title, description, status, priority, startDate, targetEndDate, colorTag, holdDueDate, reason)
                showCreateDialog = false
            }
        )
    }

    // Edit Job Dialog
    if (editingJob != null) {
        JobFormDialog(
            job = editingJob,
            onDismiss = { editingJob = null },
            onConfirm = { title, description, status, priority, startDate, targetEndDate, colorTag, holdDueDate, reason ->
                val prevJob = editingJob!!
                val prevStatus = JobStatus.fromString(prevJob.status)
                onUpdateJob(
                    prevJob.copy(
                        title = title,
                        description = description,
                        status = status.name,
                        priority = priority.name,
                        startDateMillis = startDate,
                        targetEndDateMillis = targetEndDate,
                        colorTag = colorTag,
                        holdDueDate = holdDueDate
                    )
                )
                if (prevStatus != status) {
                    onChangeJobStatus(prevJob.id, prevStatus, status, reason, holdDueDate)
                }
                editingJob = null
            }
        )
    }

    // Status Transition Dialog (Prompt for reason / hold date)
    statusTransitionRequest?.let { req ->
        StatusTransitionDialog(
            request = req,
            onDismiss = { statusTransitionRequest = null },
            onConfirm = { reason, holdDueDate ->
                onChangeJobStatus(req.jobId, req.fromStatus, req.toStatus, reason, holdDueDate)
                statusTransitionRequest = null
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

    // Set Job Alarm / Reminder Dialog
    if (alarmJob != null) {
        SetJobAlarmDialog(
            job = alarmJob!!,
            onDismiss = { alarmJob = null },
            onSetAlarm = { reminderTimeMillis, reason ->
                onSetReminder(alarmJob!!.id, reminderTimeMillis, reason)
                alarmJob = null
            },
            onClearAlarm = {
                onClearReminder(alarmJob!!.id)
                alarmJob = null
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
    backlogCount: Int,
    inProgressCount: Int,
    onHoldCount: Int,
    completedCount: Int,
    filterStatus: String,
    searchQuery: String,
    @Suppress("UNUSED_PARAMETER") sortOption: JobSortOption, // Kept dormant per Change 3
    groupingOption: JobGrouping,
    isCompactView: Boolean,
    onFilterChange: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    @Suppress("UNUSED_PARAMETER") onSortChange: (JobSortOption) -> Unit, // Kept dormant per Change 3
    onGroupingChange: (JobGrouping) -> Unit,
    onToggleCompactView: () -> Unit,
    isStatusExpanded: Boolean,
    onSetStatusExpanded: (Boolean) -> Unit
) {
    var isSearchExpanded by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchExpanded) {
        if (isSearchExpanded) {
            focusRequester.requestFocus()
        }
    }

    // If search text changed externally while collapsed, keep track
    val hasActiveSearch = searchQuery.isNotBlank()

    // Overflow checks
    val backlogOverflow = backlogCount > 99
    val inProgressOverflow = inProgressCount > 99
    val onHoldOverflow = onHoldCount > 99
    val totalOverflow = totalCount > 999
    val completedOverflow = completedCount > 999
    val hasAnyOverflow = backlogOverflow || inProgressOverflow || onHoldOverflow || totalOverflow || completedOverflow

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
                                label = "Total",
                                color = StatusColorTotal,
                                isSelected = filterStatus == "ALL",
                                isTappable = true,
                                onClick = {
                                    onSearchChange("")
                                    onFilterChange("ALL")
                                }
                            )

                            // Backlog (Indigo)
                            ExpandedStatusItem(
                                count = backlogCount,
                                maxLimit = 99,
                                label = "Backlog",
                                color = StatusColorBacklog,
                                isSelected = filterStatus == "BACKLOG",
                                isTappable = true,
                                onClick = {
                                    if (filterStatus == "BACKLOG") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("BACKLOG")
                                    }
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

                            // On Hold (Amber)
                            ExpandedStatusItem(
                                count = onHoldCount,
                                maxLimit = 99,
                                label = "On Hold",
                                color = StatusColorOnHold,
                                isSelected = filterStatus == "ON_HOLD",
                                isTappable = true,
                                onClick = {
                                    if (filterStatus == "ON_HOLD") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("ON_HOLD")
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
                                        if (backlogOverflow) items.add("Backlog (max 99)")
                                        if (inProgressOverflow) items.add("In Progress (max 99)")
                                        if (onHoldOverflow) items.add("On Hold (max 99)")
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

            // STATE 3: Default Compact Single Row (Search Box, Group, View Toggle, Status Bar)
            // Sort UI is removed per Change 3 instructions (dormant)
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // 1. SEARCH BOX
                    Surface(
                        onClick = { isSearchExpanded = true },
                        shape = RoundedCornerShape(14.dp),
                        color = if (hasActiveSearch) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            1.dp,
                            if (hasActiveSearch) MaterialTheme.colorScheme.primary.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .weight(1.2f)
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

                    // 2. GROUP BUTTON (Status or None; Priority removed per Change 2)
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
                                        text = "Status (Backlog, In Progress, On Hold, Completed)",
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

                    // 3. VIEW TOGGLE BUTTON (Compact Title-Only vs Detailed Cards)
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

                    // 4. STATUS / FILTER BAR (largest share)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(2.4f)
                            .height(44.dp)
                            .testTag("job_topbar_status_bar")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 2.dp),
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

                            // Backlog (Indigo)
                            CompactStatusNumber(
                                count = backlogCount,
                                maxLimit = 99,
                                color = StatusColorBacklog,
                                isSelected = filterStatus == "BACKLOG",
                                isTappable = true,
                                onTap = {
                                    if (filterStatus == "BACKLOG") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("BACKLOG")
                                    }
                                },
                                onTapOrHoldLongPress = { onSetStatusExpanded(true) },
                                testTag = "status_backlog_count"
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

                            // On Hold (Amber)
                            CompactStatusNumber(
                                count = onHoldCount,
                                maxLimit = 99,
                                color = StatusColorOnHold,
                                isSelected = filterStatus == "ON_HOLD",
                                isTappable = true,
                                onTap = {
                                    if (filterStatus == "ON_HOLD") {
                                        onFilterChange("ALL")
                                    } else {
                                        onSearchChange("")
                                        onFilterChange("ON_HOLD")
                                    }
                                },
                                onTapOrHoldLongPress = { onSetStatusExpanded(true) },
                                testTag = "status_on_hold_count"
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

private data class StatusGroupConfig(
    val statusKey: String,
    val title: String,
    val jobs: List<JobWithStats>,
    val color: Color,
    val icon: ImageVector,
    val headerItemKey: String
)

/**
 * Group section header for Status groupings with collapsible support
 */
@Composable
private fun JobGroupSectionHeader(
    title: String,
    count: Int,
    color: Color,
    icon: ImageVector,
    isCollapsible: Boolean = false,
    isExpanded: Boolean = true,
    onToggleExpand: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("group_header_${title.lowercase().replace(' ', '_')}")
            .then(
                if (onToggleExpand != null) {
                    Modifier.clickable(onClick = onToggleExpand)
                } else Modifier
            )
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
            if (isCollapsible && onToggleExpand != null) {
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(
                    onClick = onToggleExpand,
                    modifier = Modifier
                        .size(28.dp)
                        .testTag("group_header_toggle_${title.lowercase().replace(' ', '_')}")
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) "Collapse $title" else "Expand $title",
                        tint = color,
                        modifier = Modifier.size(20.dp)
                    )
                }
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
    modifier: Modifier = Modifier,
    jobWithStats: JobWithStats,
    rankInGroup: Int = 1,
    isDragging: Boolean = false,
    dragOffsetY: Float = 0f,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onSetAlarm: () -> Unit = {},
    onClearAlarm: () -> Unit = {},
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (JobStatus) -> Unit
) {
    val job = jobWithStats.job
    var showMenu by remember { mutableStateOf(false) }

    val status = JobStatus.fromString(job.status)
    val statusColor = when (status) {
        JobStatus.BACKLOG -> StatusColorBacklog
        JobStatus.IN_PROGRESS -> StatusColorInProgress
        JobStatus.ON_HOLD -> StatusColorOnHold
        JobStatus.COMPLETED -> StatusColorCompleted
    }

    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val startDateStr = dateFormat.format(Date(job.startDateMillis))
    val targetEndDateStr = job.targetEndDateMillis?.let { dateFormat.format(Date(it)) }

    val latestLogMillis = jobWithStats.latestLog?.let { maxOf(it.dateMillis, it.createdAtMillis) }
    val recency = calculateJobLogRecency(job.status, latestLogMillis)
    val (cardBg, cardBorder) = getJobCardColors(recency)

    val elevation by animateDpAsState(
        targetValue = if (isDragging) 10.dp else 2.dp,
        label = "dragElevation"
    )
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.03f else 1.0f,
        label = "dragScale"
    )
    val draggingBorder = if (isDragging) {
        BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
    } else {
        cardBorder
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 10f else 1f)
            .graphicsLayer {
                translationY = if (isDragging) dragOffsetY else 0f
                scaleX = scale
                scaleY = scale
                shadowElevation = elevation.toPx()
            }
            .pointerInput(job.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.y)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() }
                )
            }
            .testTag("job_card_${job.id}"),
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f) else cardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = draggingBorder
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row: Status color bar, Title, Drag handle, Menu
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

                Spacer(modifier = Modifier.width(10.dp))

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

                // Hold and drag indicator handle
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .pointerInput(job.id) {
                            detectDragGestures(
                                onDragStart = { onDragStart() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    onDrag(dragAmount.y)
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragCancel() }
                            )
                        }
                        .testTag("drag_handle_job_${job.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.DragIndicator,
                        contentDescription = "Hold and drag to reorder",
                        tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.size(20.dp)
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
                            text = { Text(if (job.reminderTimeMillis != null) "Edit Alarm / Reminder" else "Set Alarm / Reminder") },
                            leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                            onClick = {
                                showMenu = false
                                onSetAlarm()
                            }
                        )
                        if (job.reminderTimeMillis != null) {
                            DropdownMenuItem(
                                text = { Text("Clear Alarm", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = { Icon(Icons.Default.AlarmOff, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    onClearAlarm()
                                }
                            )
                        }
                        HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text("Mark Backlog") },
                            leadingIcon = { Icon(Icons.Default.Inbox, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onStatusChange(JobStatus.BACKLOG)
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
                            text = { Text("Mark On Hold") },
                            leadingIcon = { Icon(Icons.Default.PauseCircle, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onStatusChange(JobStatus.ON_HOLD)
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
                        HorizontalDivider()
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

            // Status and Date Chips Row (Priority removed per Change 2)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Status Badge
                StatusBadge(status = status, holdDueDate = job.holdDueDate)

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

            // Alarm Label (Requirement 4: small label stating there is an alarm put on it)
            if (job.reminderTimeMillis != null) {
                Spacer(modifier = Modifier.height(10.dp))
                val isPast = System.currentTimeMillis() > job.reminderTimeMillis
                val alarmTimeFormat = remember { SimpleDateFormat("EEE, MMM d 'at' h:mm a", Locale.getDefault()) }
                val formattedAlarm = alarmTimeFormat.format(Date(job.reminderTimeMillis))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isPast) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(
                        1.dp,
                        if (isPast) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSetAlarm() }
                        .testTag("job_alarm_label_${job.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = "Alarm / Reminder",
                            tint = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isPast) "Alarm: $formattedAlarm (Rung)" else "Alarm: $formattedAlarm",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            if (!job.reminderReason.isNullOrBlank()) {
                                Text(
                                    text = "Reason: ${job.reminderReason}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = onSetAlarm,
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Alarm",
                                tint = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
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
    modifier: Modifier = Modifier,
    jobWithStats: JobWithStats,
    rankInGroup: Int = 1,
    isDragging: Boolean = false,
    dragOffsetY: Float = 0f,
    onDragStart: () -> Unit = {},
    onDrag: (Float) -> Unit = {},
    onDragEnd: () -> Unit = {},
    onDragCancel: () -> Unit = {},
    onSetAlarm: () -> Unit = {},
    onClearAlarm: () -> Unit = {},
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onStatusChange: (JobStatus) -> Unit
) {
    val job = jobWithStats.job
    val status = JobStatus.fromString(job.status)
    val statusColor = when (status) {
        JobStatus.BACKLOG -> StatusColorBacklog
        JobStatus.IN_PROGRESS -> StatusColorInProgress
        JobStatus.ON_HOLD -> StatusColorOnHold
        JobStatus.COMPLETED -> StatusColorCompleted
    }
    var showMenu by remember { mutableStateOf(false) }

    val latestLogMillis = jobWithStats.latestLog?.let { maxOf(it.dateMillis, it.createdAtMillis) }
    val recency = calculateJobLogRecency(job.status, latestLogMillis)
    val (cardBg, cardBorder) = getJobCardColors(recency)

    val elevation by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 1.dp,
        label = "compactDragElevation"
    )
    val scale by animateFloatAsState(
        targetValue = if (isDragging) 1.02f else 1.0f,
        label = "compactDragScale"
    )
    val draggingBorder = if (isDragging) {
        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.75f))
    } else {
        cardBorder
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 10f else 1f)
            .graphicsLayer {
                translationY = if (isDragging) dragOffsetY else 0f
                scaleX = scale
                scaleY = scale
                shadowElevation = elevation.toPx()
            }
            .pointerInput(job.id) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        onDrag(dragAmount.y)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() }
                )
            }
            .clickable(onClick = onClick)
            .testTag("compact_job_item_${job.id}"),
        shape = RoundedCornerShape(10.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isDragging) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.95f) else cardBg
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = elevation),
        border = draggingBorder
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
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

            // Job Title colored according to status category (Backlog, In Progress, On Hold, Completed)
            Text(
                text = job.title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = statusColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // Alarm small label (Requirement 4: small label stating there is an alarm put on it)
            if (job.reminderTimeMillis != null) {
                val isPast = System.currentTimeMillis() > job.reminderTimeMillis
                val alarmTimeStr = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(job.reminderTimeMillis))
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (isPast) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .clickable { onSetAlarm() }
                        .testTag("compact_alarm_badge_${job.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Alarm,
                            contentDescription = "Alarm / Reminder",
                            tint = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(11.dp)
                        )
                        Spacer(modifier = Modifier.width(3.dp))
                        Text(
                            text = if (isPast) "Rung: $alarmTimeStr" else "Alarm: $alarmTimeStr",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // Hold and drag indicator handle
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .pointerInput(job.id) {
                        detectDragGestures(
                            onDragStart = { onDragStart() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onDrag(dragAmount.y)
                            },
                            onDragEnd = { onDragEnd() },
                            onDragCancel = { onDragCancel() }
                        )
                    }
                    .testTag("compact_drag_handle_${job.id}"),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.DragIndicator,
                    contentDescription = "Hold and drag to reorder",
                    tint = if (isDragging) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.size(18.dp)
                )
            }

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
                        text = { Text(if (job.reminderTimeMillis != null) "Edit Alarm / Reminder" else "Set Alarm / Reminder") },
                        leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        onClick = {
                            showMenu = false
                            onSetAlarm()
                        }
                    )
                    if (job.reminderTimeMillis != null) {
                        DropdownMenuItem(
                            text = { Text("Clear Alarm", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.AlarmOff, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onClearAlarm()
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Mark Backlog") },
                        leadingIcon = { Icon(Icons.Default.Inbox, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onStatusChange(JobStatus.BACKLOG)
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
                        text = { Text("Mark On Hold") },
                        leadingIcon = { Icon(Icons.Default.PauseCircle, contentDescription = null) },
                        onClick = {
                            showMenu = false
                            onStatusChange(JobStatus.ON_HOLD)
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
                    HorizontalDivider()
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
fun StatusBadge(status: JobStatus, holdDueDate: Long? = null) {
    val (containerColor, contentColor, icon) = when (status) {
        JobStatus.BACKLOG -> Triple(
            StatusColorBacklog.copy(alpha = 0.15f),
            StatusColorBacklog,
            Icons.Default.Inbox
        )
        JobStatus.IN_PROGRESS -> Triple(
            StatusColorInProgress.copy(alpha = 0.15f),
            StatusColorInProgress,
            Icons.Default.HourglassTop
        )
        JobStatus.ON_HOLD -> Triple(
            StatusColorOnHold.copy(alpha = 0.15f),
            StatusColorOnHold,
            Icons.Default.PauseCircle
        )
        JobStatus.COMPLETED -> Triple(
            StatusColorCompleted.copy(alpha = 0.15f),
            StatusColorCompleted,
            Icons.Default.CheckCircle
        )
    }

    val dateFormat = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }
    val label = if (status == JobStatus.ON_HOLD && holdDueDate != null) {
        "On Hold (until ${dateFormat.format(Date(holdDueDate))})"
    } else {
        status.displayName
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
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = contentColor,
                fontSize = 11.sp
            )
        }
    }
}

@Deprecated("Priority removed from UI per Change 2")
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
        colorTag: Int,
        holdDueDate: Long?,
        reason: String
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(job?.title ?: "") }
    var description by remember { mutableStateOf(job?.description ?: "") }
    var status by remember {
        mutableStateOf(job?.let { JobStatus.fromString(it.status) } ?: JobStatus.BACKLOG)
    }
    val originalStatus = remember { job?.let { JobStatus.fromString(it.status) } ?: JobStatus.BACKLOG }
    var holdReason by remember { mutableStateOf("") }
    // Priority deprecated per Change 2, kept internally for model compatibility
    val priority = remember { job?.let { JobPriority.fromString(it.priority) } ?: JobPriority.MEDIUM }
    val selectedColorIndex = remember { job?.colorTag ?: 0 }
    var startDateMillis by remember { mutableLongStateOf(job?.startDateMillis ?: System.currentTimeMillis()) }
    var targetEndDateMillis by remember { mutableStateOf(job?.targetEndDateMillis) }
    var holdDueDateMillis by remember { mutableStateOf(job?.holdDueDate) }

    var showDiscardConfirm by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val focusRequester = remember { FocusRequester() }

    val isReasonRequired = when {
        job == null -> status == JobStatus.ON_HOLD
        status != originalStatus -> !(originalStatus == JobStatus.BACKLOG && status == JobStatus.IN_PROGRESS)
        else -> false
    }
    val canSave = title.isNotBlank() && (!isReasonRequired || holdReason.isNotBlank())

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
        title.isNotBlank() || description.isNotBlank() || targetEndDateMillis != null || status != JobStatus.BACKLOG || holdDueDateMillis != null
    } else {
        title != job.title ||
        description != job.description ||
        status.name != job.status ||
        holdDueDateMillis != job.holdDueDate ||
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

                // Status Selection
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Status:",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            JobStatus.BACKLOG,
                            JobStatus.IN_PROGRESS,
                            JobStatus.ON_HOLD,
                            JobStatus.COMPLETED
                        ).forEach { s ->
                            FilterChip(
                                selected = status == s,
                                onClick = { status = s },
                                label = { Text(s.displayName, fontSize = 11.sp) },
                                shape = RoundedCornerShape(10.dp)
                            )
                        }
                    }
                }

                // Hold Due Date Picker (shown only when ON_HOLD)
                if (status == JobStatus.ON_HOLD) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "Pending Until (Hold Due Date)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = StatusColorOnHold
                            )
                            Text(
                                text = holdDueDateMillis?.let { dateFormat.format(Date(it)) } ?: "No due date set",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Row {
                            if (holdDueDateMillis != null) {
                                TextButton(onClick = { holdDueDateMillis = null }) {
                                    Text("Clear")
                                }
                            }
                            TextButton(
                                onClick = {
                                    val cal = Calendar.getInstance()
                                    holdDueDateMillis?.let { cal.timeInMillis = it }
                                    DatePickerDialog(
                                        context,
                                        { _: DatePicker, year: Int, month: Int, day: Int ->
                                            val selectedCal = Calendar.getInstance().apply {
                                                set(year, month, day, 23, 59, 59)
                                            }
                                            holdDueDateMillis = selectedCal.timeInMillis
                                        },
                                        cal.get(Calendar.YEAR),
                                        cal.get(Calendar.MONTH),
                                        cal.get(Calendar.DAY_OF_MONTH)
                                    ).show()
                                }
                            ) {
                                Text(if (holdDueDateMillis == null) "Set Date" else "Change")
                            }
                        }
                    }

                    // Hold Reason textfield
                    OutlinedTextField(
                        value = holdReason,
                        onValueChange = { holdReason = it },
                        label = { Text("Hold Reason *") },
                        placeholder = { Text("e.g. Blocked on dependency, client approval pending") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("job_hold_reason_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
                } else if (job != null && status != originalStatus && !(originalStatus == JobStatus.BACKLOG && status == JobStatus.IN_PROGRESS)) {
                    // Reason for moving to new status
                    OutlinedTextField(
                        value = holdReason,
                        onValueChange = { holdReason = it },
                        label = { Text("Reason for moving to ${status.displayName} *") },
                        placeholder = { Text("Enter reason...") },
                        minLines = 2,
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("job_status_change_reason_input"),
                        shape = RoundedCornerShape(12.dp)
                    )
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
                    if (canSave) {
                        onConfirm(
                            title,
                            description,
                            status,
                            priority,
                            startDateMillis,
                            targetEndDateMillis,
                            selectedColorIndex,
                            if (status == JobStatus.ON_HOLD) holdDueDateMillis else null,
                            holdReason.trim()
                        )
                    }
                },
                enabled = canSave,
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
