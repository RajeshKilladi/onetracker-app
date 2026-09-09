package com.example.ui.screens.jobtracker

import android.app.DatePickerDialog
import android.widget.DatePicker
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AlarmAdd
import androidx.compose.material.icons.filled.AlarmOff
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.model.JobEntity
import com.example.data.local.model.JobLogEntity
import com.example.data.local.model.JobPriority
import com.example.data.local.model.JobStatus
import com.example.data.local.model.NoteEntity
import com.example.ui.screens.notes.NoteEditorDialog
import com.example.ui.screens.notes.stripMarkdown
import com.example.ui.theme.ChecklistTagColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobDetailScreen(
    job: JobEntity,
    logs: List<JobLogEntity>,
    onBack: () -> Unit,
    onUpdateJob: (JobEntity) -> Unit,
    onUpdateJobStatus: (JobStatus) -> Unit = {},
    onChangeJobStatus: (fromStatus: JobStatus, toStatus: JobStatus, reason: String, holdDueDate: Long?) -> Unit = { _, _, _, _ -> },
    onDeleteJob: () -> Unit,
    onAddLog: (
        dateMillis: Long,
        summary: String,
        blockers: String,
        nextSteps: String,
        statusUpdate: String
    ) -> Unit,
    onUpdateLog: (JobLogEntity) -> Unit,
    onDeleteLog: (Long) -> Unit,
    notes: List<NoteEntity> = emptyList(),
    onCreateNote: (title: String, content: String, colorTag: Int?, isPinned: Boolean, linkedJobId: Long?, linkedTaskId: Long?) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateNote: (NoteEntity) -> Unit = {},
    onDeleteNote: (Long) -> Unit = {},
    onTogglePinNote: (Long, Boolean) -> Unit = { _, _ -> },
    onSetReminder: (reminderTimeMillis: Long, reason: String) -> Unit = { _, _ -> },
    onClearReminder: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf(JobViewTab.TIMELINE) }
    var showAddLogDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<JobLogEntity?>(null) }
    var deletingLogId by remember { mutableStateOf<Long?>(null) }
    var showEditJobDialog by remember { mutableStateOf(false) }
    var showDeleteJobConfirm by remember { mutableStateOf(false) }
    var showSetAlarmDialog by remember { mutableStateOf(false) }
    var statusTransitionRequest by remember { mutableStateOf<StatusTransitionRequest?>(null) }
    var showMenu by remember { mutableStateOf(false) }

    val handleStatusChange: (JobStatus) -> Unit = { targetStatus ->
        val fromStatus = JobStatus.fromString(job.status)
        if (fromStatus != targetStatus) {
            if (fromStatus == JobStatus.BACKLOG && targetStatus == JobStatus.IN_PROGRESS) {
                // Backlog to In Progress: 1 log entry directly
                onChangeJobStatus(fromStatus, targetStatus, "", null)
            } else {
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

    var showAddNoteDialog by remember { mutableStateOf(false) }
    var noteToEdit by remember { mutableStateOf<NoteEntity?>(null) }
    var noteToDelete by remember { mutableStateOf<NoteEntity?>(null) }

    // Calendar selected date filter
    var calendarSelectedDayMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val status = JobStatus.fromString(job.status)
    val priority = JobPriority.fromString(job.priority)
    val statusColor = when (status) {
        JobStatus.BACKLOG -> StatusColorBacklog
        JobStatus.IN_PROGRESS -> StatusColorInProgress
        JobStatus.ON_HOLD -> StatusColorOnHold
        JobStatus.COMPLETED -> StatusColorCompleted
    }

    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }
    val startDateStr = dateFormat.format(Date(job.startDateMillis))
    val targetEndDateStr = job.targetEndDateMillis?.let { dateFormat.format(Date(it)) }
    val holdDueDateStr = job.holdDueDate?.let { dateFormat.format(Date(it)) }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("job_detail_screen"),
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Text(
                            text = job.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("job_detail_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Jobs",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { showSetAlarmDialog = true },
                            modifier = Modifier.testTag("job_detail_alarm_button")
                        ) {
                            Icon(
                                imageVector = if (job.reminderTimeMillis != null) Icons.Default.Alarm else Icons.Default.AlarmAdd,
                                contentDescription = "Job Alarm / Reminder",
                                tint = if (job.reminderTimeMillis != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }

                        IconButton(
                            onClick = { showEditJobDialog = true },
                            modifier = Modifier.testTag("edit_job_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "Edit Job Details",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(
                                    imageVector = Icons.Default.MoreVert,
                                    contentDescription = "Options"
                                )
                            }

                            DropdownMenu(
                                expanded = showMenu,
                                onDismissRequest = { showMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(if (job.reminderTimeMillis != null) "Edit Alarm / Reminder" else "Set Alarm / Reminder") },
                                    leadingIcon = { Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                                    onClick = {
                                        showMenu = false
                                        showSetAlarmDialog = true
                                    }
                                )
                                if (job.reminderTimeMillis != null) {
                                    DropdownMenuItem(
                                        text = { Text("Clear Alarm", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = { Icon(Icons.Default.AlarmOff, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                        onClick = {
                                            showMenu = false
                                            onClearReminder()
                                        }
                                    )
                                }
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Set Backlog") },
                                    leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        handleStatusChange(JobStatus.BACKLOG)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Set In Progress") },
                                    leadingIcon = { Icon(Icons.Default.HourglassTop, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        handleStatusChange(JobStatus.IN_PROGRESS)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Set On Hold") },
                                    leadingIcon = { Icon(Icons.Default.PauseCircle, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        handleStatusChange(JobStatus.ON_HOLD)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Set Completed") },
                                    leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                                    onClick = {
                                        showMenu = false
                                        handleStatusChange(JobStatus.COMPLETED)
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Delete Job", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                    onClick = {
                                        showMenu = false
                                        showDeleteJobConfirm = true
                                    }
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    thickness = 1.dp
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (selectedTab == JobViewTab.NOTES) {
                        showAddNoteDialog = true
                    } else {
                        showAddLogDialog = true
                    }
                },
                modifier = Modifier.testTag("add_log_entry_fab"),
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
                        contentDescription = if (selectedTab == JobViewTab.NOTES) "Add Note" else "Add Log Entry"
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (selectedTab == JobViewTab.NOTES) "Add Note" else "Add Daily Log",
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Overview Header Card (Geometric Balance)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    // Badges row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusBadge(status = status)
                        if (status == JobStatus.ON_HOLD && holdDueDateStr != null) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = StatusColorOnHold.copy(alpha = 0.15f),
                                border = BorderStroke(0.5.dp, StatusColorOnHold.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = StatusColorOnHold,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Hold due: $holdDueDateStr",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Medium,
                                        color = StatusColorOnHold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusColor.copy(alpha = 0.15f)
                        ) {
                            Text(
                                text = "${logs.size} total logs",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = statusColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (job.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = job.description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            lineHeight = 20.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Timeline info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (targetEndDateStr != null) "Active: $startDateStr to $targetEndDateStr" else "Started on $startDateStr",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Alarm status banner (Requirement 4)
                    if (job.reminderTimeMillis != null) {
                        Spacer(modifier = Modifier.height(12.dp))
                        val isPast = System.currentTimeMillis() > job.reminderTimeMillis
                        val alarmTimeFormat = remember { SimpleDateFormat("EEEE, MMM d, yyyy 'at' h:mm a", Locale.getDefault()) }
                        val formattedAlarm = alarmTimeFormat.format(Date(job.reminderTimeMillis))

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isPast) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.primaryContainer,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isPast) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSetAlarmDialog = true }
                                .testTag("job_detail_alarm_banner")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Alarm,
                                    contentDescription = "Alarm / Reminder",
                                    tint = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isPast) "Alarm: $formattedAlarm (Rung)" else "Alarm: $formattedAlarm",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    if (!job.reminderReason.isNullOrBlank()) {
                                        Text(
                                            text = "Reason: ${job.reminderReason}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { showSetAlarmDialog = true },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Alarm",
                                        tint = if (isPast) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // View Tabs: Timeline, Calendar, Blockers
            PrimaryTabRow(
                selectedTabIndex = selectedTab.ordinal,
                containerColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
                divider = {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
            ) {
                Tab(
                    selected = selectedTab == JobViewTab.TIMELINE,
                    onClick = { selectedTab = JobViewTab.TIMELINE },
                    text = { Text("Progress Logs (${logs.size})", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.FormatListBulleted, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == JobViewTab.CALENDAR,
                    onClick = { selectedTab = JobViewTab.CALENDAR },
                    text = { Text("Calendar View", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                val blockerLogsCount = logs.count { it.blockers.isNotBlank() || it.statusUpdate == "BLOCKED" }
                Tab(
                    selected = selectedTab == JobViewTab.BLOCKERS,
                    onClick = { selectedTab = JobViewTab.BLOCKERS },
                    text = { Text("Blockers ($blockerLogsCount)", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Block, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
                Tab(
                    selected = selectedTab == JobViewTab.NOTES,
                    onClick = { selectedTab = JobViewTab.NOTES },
                    text = { Text("Notes (${notes.size})", fontWeight = FontWeight.SemiBold) },
                    icon = { Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }

            // Tab Content
            when (selectedTab) {
                JobViewTab.TIMELINE -> {
                    if (logs.isEmpty()) {
                        EmptyLogsView(onAddLogClick = { showAddLogDialog = true })
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(logs, key = { it.id }) { log ->
                                LogEntryCard(
                                    log = log,
                                    onEdit = { editingLog = log },
                                    onDelete = { deletingLogId = log.id }
                                )
                            }
                            item {
                                Spacer(modifier = Modifier.height(80.dp))
                            }
                        }
                    }
                }
                JobViewTab.CALENDAR -> {
                    CalendarLogsView(
                        logs = logs,
                        selectedDayMillis = calendarSelectedDayMillis,
                        onSelectDay = { calendarSelectedDayMillis = it },
                        onAddLogForDay = { dayMillis ->
                            calendarSelectedDayMillis = dayMillis
                            showAddLogDialog = true
                        },
                        onEditLog = { editingLog = it },
                        onDeleteLog = { deletingLogId = it }
                    )
                }
                JobViewTab.BLOCKERS -> {
                    val blockerLogs = logs.filter { it.blockers.isNotBlank() || it.statusUpdate == "BLOCKED" }
                    if (blockerLogs.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "No Active Blockers",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "All recorded progress logs for this job are running smoothly.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(blockerLogs, key = { it.id }) { log ->
                                LogEntryCard(
                                    log = log,
                                    onEdit = { editingLog = log },
                                    onDelete = { deletingLogId = log.id }
                                )
                            }
                            item {
                                Spacer(modifier = Modifier.height(80.dp))
                            }
                        }
                    }
                }
                JobViewTab.NOTES -> {
                    if (notes.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Description,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "No Linked Notes",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Capture snippets, design decisions, or meeting context specifically for this job.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Button(
                                    onClick = { showAddNoteDialog = true },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add First Note")
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(notes, key = { it.id }) { noteItem ->
                                val accentColor = noteItem.colorTag?.let {
                                    if (it in ChecklistTagColors.indices) ChecklistTagColors[it] else null
                                }
                                val plainPreview = remember(noteItem.content) { stripMarkdown(noteItem.content) }
                                Card(
                                    onClick = { noteToEdit = noteItem },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                                    ),
                                    border = BorderStroke(
                                        width = if (accentColor != null) 1.5.dp else 1.dp,
                                        color = accentColor ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(
                                                modifier = Modifier.weight(1f),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                if (accentColor != null) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(10.dp)
                                                            .clip(CircleShape)
                                                            .background(accentColor)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                }
                                                Text(
                                                    text = noteItem.title.ifBlank { "Untitled Note" },
                                                    style = MaterialTheme.typography.titleMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(
                                                    onClick = { onTogglePinNote(noteItem.id, !noteItem.isPinned) },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (noteItem.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                        contentDescription = if (noteItem.isPinned) "Unpin" else "Pin",
                                                        tint = if (noteItem.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { noteToEdit = noteItem },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Edit,
                                                        contentDescription = "Edit note",
                                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(
                                                    onClick = { noteToDelete = noteItem },
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "Delete note",
                                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }

                                        if (plainPreview.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = plainPreview,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis,
                                                lineHeight = 19.sp
                                            )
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
            }
        }
    }

    // Add Log Dialog
    if (showAddLogDialog) {
        LogFormDialog(
            initialDateMillis = calendarSelectedDayMillis,
            log = null,
            onDismiss = { showAddLogDialog = false },
            onConfirm = { dateMillis, summary, blockers, nextSteps, statusUpdate ->
                onAddLog(dateMillis, summary, blockers, nextSteps, statusUpdate)
                showAddLogDialog = false
            }
        )
    }

    // Edit Log Dialog
    if (editingLog != null) {
        LogFormDialog(
            initialDateMillis = editingLog!!.dateMillis,
            log = editingLog,
            onDismiss = { editingLog = null },
            onConfirm = { dateMillis, summary, blockers, nextSteps, statusUpdate ->
                val dateFmt = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
                onUpdateLog(
                    editingLog!!.copy(
                        dateMillis = dateMillis,
                        dateString = dateFmt.format(Date(dateMillis)),
                        summary = summary,
                        blockers = blockers,
                        nextSteps = nextSteps,
                        statusUpdate = statusUpdate
                    )
                )
                editingLog = null
            }
        )
    }

    // Delete Log Confirmation Dialog
    if (deletingLogId != null) {
        AlertDialog(
            onDismissRequest = { deletingLogId = null },
            title = { Text("Delete Log Entry?") },
            text = { Text("Are you sure you want to remove this progress log entry?") },
            confirmButton = {
                Button(
                    onClick = {
                        deletingLogId?.let { onDeleteLog(it) }
                        deletingLogId = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deletingLogId = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Edit Job Dialog
    if (showEditJobDialog) {
        JobFormDialog(
            job = job,
            onDismiss = { showEditJobDialog = false },
            onConfirm = { title, description, jobStatus, jobPriority, startDate, targetEndDate, colorTagIdx, holdDueDate, reason ->
                val prevStatus = JobStatus.fromString(job.status)
                onUpdateJob(
                    job.copy(
                        title = title,
                        description = description,
                        status = jobStatus.name,
                        priority = jobPriority.name,
                        startDateMillis = startDate,
                        targetEndDateMillis = targetEndDate,
                        colorTag = colorTagIdx,
                        holdDueDate = holdDueDate
                    )
                )
                if (prevStatus != jobStatus) {
                    onChangeJobStatus(prevStatus, jobStatus, reason, holdDueDate)
                }
                showEditJobDialog = false
            }
        )
    }

    // Status Transition Dialog (Prompt for reason / hold date)
    statusTransitionRequest?.let { req ->
        StatusTransitionDialog(
            request = req,
            onDismiss = { statusTransitionRequest = null },
            onConfirm = { reason, holdDueDate ->
                onChangeJobStatus(req.fromStatus, req.toStatus, reason, holdDueDate)
                statusTransitionRequest = null
            }
        )
    }

    // Delete Job Confirmation Dialog
    if (showDeleteJobConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteJobConfirm = false },
            title = { Text("Delete Job?") },
            text = { Text("This will permanently remove this job and all its daily logs.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteJobConfirm = false
                        onDeleteJob()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { showDeleteJobConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Note for Job Dialog
    if (showAddNoteDialog) {
        NoteEditorDialog(
            prefillJobId = job.id,
            onDismiss = { showAddNoteDialog = false },
            onSave = { title, content, colorTag, isPinned, linkedJobId, linkedTaskId ->
                onCreateNote(title, content, colorTag, isPinned, linkedJobId, linkedTaskId)
                showAddNoteDialog = false
            }
        )
    }

    // Edit Linked Note Dialog
    noteToEdit?.let { note ->
        NoteEditorDialog(
            noteToEdit = note,
            prefillJobId = job.id,
            onDismiss = { noteToEdit = null },
            onSave = { title, content, colorTag, isPinned, linkedJobId, linkedTaskId ->
                onUpdateNote(
                    note.copy(
                        title = title,
                        content = content,
                        colorTag = colorTag,
                        isPinned = isPinned,
                        linkedJobId = linkedJobId,
                        linkedTaskId = linkedTaskId
                    )
                )
                noteToEdit = null
            }
        )
    }

    // Delete Linked Note Confirmation Dialog
    noteToDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = { Text("Delete Note?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete \"${note.title.ifBlank { "Untitled Note" }}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteNote(note.id)
                        noteToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { noteToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Set Job Alarm / Reminder Dialog
    if (showSetAlarmDialog) {
        SetJobAlarmDialog(
            job = job,
            onDismiss = { showSetAlarmDialog = false },
            onSetAlarm = { reminderTimeMillis, reason ->
                onSetReminder(reminderTimeMillis, reason)
                showSetAlarmDialog = false
            },
            onClearAlarm = {
                onClearReminder()
                showSetAlarmDialog = false
            }
        )
    }
}

@Composable
private fun LogEntryCard(
    log: JobLogEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("log_card_${log.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header: Date & Status Tag & Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Date pill
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = log.dateString.ifBlank { "Recent Entry" },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }

                    // Status update tag
                    LogStatusBadge(statusUpdate = log.statusUpdate)
                }

                // Edit/Delete Menu
                Box {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Log options",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Edit Entry") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                showMenu = false
                                onEdit()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Entry", color = MaterialTheme.colorScheme.error) },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showMenu = false
                                onDelete()
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // What was done / Accomplishments
            Text(
                text = "What was done:",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = log.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 20.sp
            )

            // Blockers & Obstacles (if present)
            if (log.blockers.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Blockers & Obstacles",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = log.blockers,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            // Next Steps / Target Resolution (if present)
            if (log.nextSteps.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Next Steps / Plan",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = log.nextSteps,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LogStatusBadge(statusUpdate: String) {
    val (label, containerColor, contentColor) = when (statusUpdate) {
        "BLOCKED" -> Triple("Blocked", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
        "RESOLVED" -> Triple("Resolved", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
        "MILESTONE_MET" -> Triple("Milestone", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
        else -> Triple("On Track", MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.onSurfaceVariant)
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = containerColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun EmptyLogsView(onAddLogClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.FormatListBulleted,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp)
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No Progress Logs Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Track your daily work, accomplishments, blockers, and next steps for this job.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAddLogClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Add First Progress Log")
            }
        }
    }
}

@Composable
private fun CalendarLogsView(
    logs: List<JobLogEntity>,
    selectedDayMillis: Long,
    onSelectDay: (Long) -> Unit,
    onAddLogForDay: (Long) -> Unit,
    onEditLog: (JobLogEntity) -> Unit,
    onDeleteLog: (Long) -> Unit
) {
    val dayFormat = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    val displayFormat = remember { SimpleDateFormat("EEE, MMM d", Locale.getDefault()) }

    // Generate last 14 days for horizontal date picker
    val daysList = remember {
        val list = mutableListOf<Long>()
        val cal = Calendar.getInstance()
        // Start 10 days ago to 3 days in future
        cal.add(Calendar.DAY_OF_YEAR, -10)
        for (i in 0..13) {
            list.add(cal.timeInMillis)
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        list
    }

    val selectedDayKey = dayFormat.format(Date(selectedDayMillis))
    val logsForSelectedDay = logs.filter {
        dayFormat.format(Date(it.dateMillis)) == selectedDayKey
    }

    // Set of dates that have logs
    val datesWithLogs = remember(logs) {
        logs.map { dayFormat.format(Date(it.dateMillis)) }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 12.dp)
    ) {
        // Date Strip
        Text(
            text = "Select Date",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp)
        ) {
            items(daysList) { dayMillis ->
                val dayKey = dayFormat.format(Date(dayMillis))
                val isSelected = dayKey == selectedDayKey
                val hasLogs = datesWithLogs.contains(dayKey)

                val cal = Calendar.getInstance().apply { timeInMillis = dayMillis }
                val dayOfWeek = SimpleDateFormat("EEE", Locale.getDefault()).format(cal.time)
                val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH).toString()

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .width(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onSelectDay(dayMillis) }
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = dayOfWeek.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = dayOfMonth,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        // Indicator dot if day has logs
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (hasLogs) {
                                        if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary
                                    } else Color.Transparent
                                )
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Selected Day Header & Logs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = displayFormat.format(Date(selectedDayMillis)),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            TextButton(onClick = { onAddLogForDay(selectedDayMillis) }) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Log for this day")
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (logsForSelectedDay.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "No progress logs on this day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = { onAddLogForDay(selectedDayMillis) }) {
                        Text("Add Entry for ${SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(selectedDayMillis))}")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(logsForSelectedDay, key = { it.id }) { log ->
                    LogEntryCard(
                        log = log,
                        onEdit = { onEditLog(log) },
                        onDelete = { onDeleteLog(log.id) }
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(80.dp))
                }
            }
        }
    }
}

@Composable
fun LogFormDialog(
    initialDateMillis: Long,
    log: JobLogEntity?,
    onDismiss: () -> Unit,
    onConfirm: (
        dateMillis: Long,
        summary: String,
        blockers: String,
        nextSteps: String,
        statusUpdate: String
    ) -> Unit
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var dateMillis by remember { mutableLongStateOf(log?.dateMillis ?: initialDateMillis) }
    var summary by remember { mutableStateOf(log?.summary ?: "") }
    val blockers = remember { log?.blockers ?: "" }
    var nextSteps by remember { mutableStateOf(log?.nextSteps ?: "") }
    var statusUpdate by remember { mutableStateOf(log?.statusUpdate ?: "ON_TRACK") }

    var showDiscardConfirm by remember { mutableStateOf(false) }

    val dateFormat = remember { SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()) }

    val hasUnsavedChanges = if (log == null) {
        summary.isNotBlank() || nextSteps.isNotBlank() || statusUpdate != "ON_TRACK"
    } else {
        summary != log.summary ||
        nextSteps != log.nextSteps ||
        statusUpdate != log.statusUpdate ||
        dateMillis != log.dateMillis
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
                    modifier = Modifier.testTag("confirm_discard_log_button")
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showDiscardConfirm = false },
                    modifier = Modifier.testTag("cancel_discard_log_button")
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
                text = if (log == null) "New Daily Progress Log" else "Edit Progress Log",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Date picker row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Log Date",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = dateFormat.format(Date(dateMillis)),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    TextButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = dateMillis }
                            DatePickerDialog(
                                context,
                                { _: DatePicker, year: Int, month: Int, day: Int ->
                                    val newCal = Calendar.getInstance().apply { set(year, month, day) }
                                    dateMillis = newCal.timeInMillis
                                },
                                cal.get(Calendar.YEAR),
                                cal.get(Calendar.MONTH),
                                cal.get(Calendar.DAY_OF_MONTH)
                            ).show()
                        }
                    ) {
                        Text("Change Date")
                    }
                }

                // Status Update Chips
                Column {
                    Text(
                        text = "Status Update",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ON_TRACK" to "On Track",
                            "BLOCKED" to "Blocked",
                            "RESOLVED" to "Resolved",
                            "MILESTONE_MET" to "Milestone"
                        ).forEach { (key, name) ->
                            FilterChip(
                                selected = statusUpdate == key,
                                onClick = { statusUpdate = key },
                                label = { Text(name, fontSize = 11.sp) },
                                shape = RoundedCornerShape(8.dp)
                            )
                        }
                    }
                }

                // What was done (Mandatory)
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("What was done *") },
                    placeholder = { Text("Summarize accomplishments, commits, or decisions...") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_summary_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Next Steps / Target Resolution (Optional)
                OutlinedTextField(
                    value = nextSteps,
                    onValueChange = { nextSteps = it },
                    label = { Text("Next Steps / Target Resolution (Optional)") },
                    placeholder = { Text("Action plan for tomorrow or clearing obstacles...") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("log_next_steps_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (summary.isNotBlank()) {
                        focusManager.clearFocus()
                        onConfirm(dateMillis, summary, blockers, nextSteps, statusUpdate)
                    }
                },
                enabled = summary.isNotBlank(),
                modifier = Modifier.testTag("save_log_button")
            ) {
                Text("Save Log Entry")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = handleAttemptDismiss) {
                Text("Cancel")
            }
        }
    )
}
