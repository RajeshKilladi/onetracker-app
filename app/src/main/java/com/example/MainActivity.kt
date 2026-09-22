package com.example

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.alarm.JobAlarmPlayer
import com.example.alarm.JobAlarmReceiver
import com.example.data.local.model.JobStatus
import com.example.ui.navigation.NavDrawerItem
import com.example.ui.screens.about.AboutScreen
import com.example.ui.screens.checklists.ChecklistDetailScreen
import com.example.ui.screens.checklists.ChecklistsScreen
import com.example.ui.screens.checklists.ChecklistsViewModel
import com.example.ui.screens.jobtracker.JobDetailScreen
import com.example.ui.screens.jobtracker.JobTrackerScreen
import com.example.ui.screens.jobtracker.JobTrackerViewModel
import com.example.ui.screens.jobtracker.RingingAlarmDialog
import com.example.ui.screens.notes.NotesScreen
import com.example.ui.screens.notes.NotesViewModel
import com.example.ui.screens.splash.SplashScreen
import com.example.ui.screens.tasks.TasksScreen
import com.example.ui.screens.tasks.TasksViewModel
import com.example.ui.screens.workblocks.ActiveWorkBlockScreen
import com.example.ui.screens.workblocks.ActiveWorkBlockViewModel
import com.example.ui.screens.workblocks.CustomTemplateEditorScreen
import com.example.ui.screens.workblocks.StartWorkBlockSheet
import com.example.ui.screens.workblocks.WorkBlockHistoryScreen
import com.example.ui.screens.workblocks.WorkBlockHistoryViewModel
import com.example.ui.screens.workblocks.WorkBlockTemplateViewModel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val checklistsViewModel: ChecklistsViewModel by viewModels()
    private val tasksViewModel: TasksViewModel by viewModels()
    private val jobTrackerViewModel: JobTrackerViewModel by viewModels()
    private val notesViewModel: NotesViewModel by viewModels()
    private val workBlockHistoryViewModel: WorkBlockHistoryViewModel by viewModels()
    private val activeWorkBlockViewModel: ActiveWorkBlockViewModel by viewModels()
    private val workBlockTemplateViewModel: WorkBlockTemplateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleAlarmIntent(intent)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val hasAlarmLaunch = remember {
                    intent.getLongExtra(JobAlarmReceiver.EXTRA_JOB_ID, -1L) != -1L
                }
                var showSplashScreen by rememberSaveable { mutableStateOf(!hasAlarmLaunch) }

                Crossfade(
                    targetState = showSplashScreen,
                    animationSpec = tween(durationMillis = 350),
                    label = "splash_crossfade"
                ) { isSplash ->
                    if (isSplash) {
                        SplashScreen(
                            onFinish = { showSplashScreen = false }
                        )
                    } else {
                        OneTrackerApp(
                            checklistsViewModel = checklistsViewModel,
                            tasksViewModel = tasksViewModel,
                            jobTrackerViewModel = jobTrackerViewModel,
                            notesViewModel = notesViewModel,
                            workBlockHistoryViewModel = workBlockHistoryViewModel,
                            activeWorkBlockViewModel = activeWorkBlockViewModel,
                            workBlockTemplateViewModel = workBlockTemplateViewModel
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleAlarmIntent(intent)
    }

    private fun handleAlarmIntent(intent: Intent) {
        val jobId = intent.getLongExtra(JobAlarmReceiver.EXTRA_JOB_ID, -1L)
        if (jobId != -1L) {
            jobTrackerViewModel.selectJob(jobId)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneTrackerApp(
    checklistsViewModel: ChecklistsViewModel,
    tasksViewModel: TasksViewModel,
    jobTrackerViewModel: JobTrackerViewModel,
    notesViewModel: NotesViewModel,
    workBlockHistoryViewModel: WorkBlockHistoryViewModel,
    activeWorkBlockViewModel: ActiveWorkBlockViewModel,
    workBlockTemplateViewModel: WorkBlockTemplateViewModel
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    // Default screen is Job Tracker
    var currentNavScreen by remember { mutableStateOf(NavDrawerItem.JOB_TRACKER) }

    val selectedChecklistId by checklistsViewModel.selectedChecklistId.collectAsStateWithLifecycle()
    val currentChecklist by checklistsViewModel.currentChecklist.collectAsStateWithLifecycle()
    val currentChecklistItems by checklistsViewModel.currentItems.collectAsStateWithLifecycle()
    val checklistsWithStats by checklistsViewModel.checklistsWithStats.collectAsStateWithLifecycle()

    val activeTasks by tasksViewModel.activeTasks.collectAsStateWithLifecycle()
    val completedTasks by tasksViewModel.completedTasks.collectAsStateWithLifecycle()

    val selectedJobId by jobTrackerViewModel.selectedJobId.collectAsStateWithLifecycle()
    val currentJob by jobTrackerViewModel.currentJob.collectAsStateWithLifecycle()
    val currentJobLogs by jobTrackerViewModel.currentJobLogs.collectAsStateWithLifecycle()
    val jobsWithStats by jobTrackerViewModel.jobsWithStats.collectAsStateWithLifecycle()
    val allJobs by jobTrackerViewModel.allJobs.collectAsStateWithLifecycle()
    val jobFilterStatus by jobTrackerViewModel.filterStatus.collectAsStateWithLifecycle()
    val jobSearchQuery by jobTrackerViewModel.searchQuery.collectAsStateWithLifecycle()
    val jobSortOption by jobTrackerViewModel.sortOption.collectAsStateWithLifecycle()
    val jobGroupingOption by jobTrackerViewModel.groupingOption.collectAsStateWithLifecycle()
    val isJobCompactView by jobTrackerViewModel.isCompactView.collectAsStateWithLifecycle()

    val allNotes by notesViewModel.allNotes.collectAsStateWithLifecycle()
    val notesWithLinks by notesViewModel.notesWithLinks.collectAsStateWithLifecycle()
    val noteSearchQuery by notesViewModel.searchQuery.collectAsStateWithLifecycle()
    val noteFilterOption by notesViewModel.filterOption.collectAsStateWithLifecycle()
    val noteSortOption by notesViewModel.sortOption.collectAsStateWithLifecycle()
    val currentJobNotes by notesViewModel.getNotesForJob(selectedJobId ?: -1).collectAsStateWithLifecycle(initialValue = emptyList())

    val workBlockHistoryUiState by workBlockHistoryViewModel.uiState.collectAsStateWithLifecycle()
    val activeWorkBlockUiState by activeWorkBlockViewModel.uiState.collectAsStateWithLifecycle()
    val workBlockTemplates by workBlockTemplateViewModel.allTemplates.collectAsStateWithLifecycle()
    val ringingAlarm by JobAlarmPlayer.activeAlarm.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var isViewingCustomTemplateEditor by remember { mutableStateOf(false) }
    var showStartWorkBlockSheet by remember { mutableStateOf(false) }
    var isViewingActiveFocusScreen by remember { mutableStateOf(false) }

    val activeJobsCount = allJobs.count { it.status == "IN_PROGRESS" || it.status == "BLOCKED" }
    val allTasksList = remember(activeTasks, completedTasks) { activeTasks + completedTasks }

    // If an active session is in progress and user opened the app into active focus screen
    if (isViewingActiveFocusScreen && activeWorkBlockUiState.sessionWithRelations != null) {
        ActiveWorkBlockScreen(
            uiState = activeWorkBlockUiState,
            onTogglePlayPause = { activeWorkBlockViewModel.togglePlayPause() },
            onAcknowledgeAndContinue = { activeWorkBlockViewModel.acknowledgeAndContinue() },
            onAbandonSession = {
                activeWorkBlockViewModel.abandonSession {
                    isViewingActiveFocusScreen = false
                }
            },
            onSessionFinished = {
                isViewingActiveFocusScreen = false
            }
        )
        return
    }

    if (isViewingCustomTemplateEditor) {
        CustomTemplateEditorScreen(
            onNavigateBack = { isViewingCustomTemplateEditor = false },
            onSaveTemplate = { name, cycles ->
                workBlockTemplateViewModel.saveCustomTemplate(
                    name = name,
                    cycles = cycles,
                    onSuccess = {
                        isViewingCustomTemplateEditor = false
                    },
                    onError = { /* Error handled in VM / dialog */ }
                )
            }
        )
        return
    }

    // Handle Android system back press
    val isViewingDetail = (currentNavScreen == NavDrawerItem.CHECKLISTS && selectedChecklistId != null) ||
                          (currentNavScreen == NavDrawerItem.JOB_TRACKER && selectedJobId != null)

    BackHandler(enabled = drawerState.isOpen || isViewingDetail) {
        if (drawerState.isOpen) {
            coroutineScope.launch { drawerState.close() }
        } else if (currentNavScreen == NavDrawerItem.CHECKLISTS && selectedChecklistId != null) {
            checklistsViewModel.selectChecklist(null)
        } else if (currentNavScreen == NavDrawerItem.JOB_TRACKER && selectedJobId != null) {
            jobTrackerViewModel.selectJob(null)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = !isViewingDetail,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(300.dp)
                    .testTag("navigation_drawer")
            ) {
                // Drawer Header Branding
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrackChanges,
                                contentDescription = "One Tracker Logo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = "One Tracker",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Personal Work Tracker",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Navigation Items (Tasks option is dormant and hidden from menu)
                NavDrawerItem.values().filter { it.isVisible }.forEach { item ->
                    val isSelected = currentNavScreen == item && !isViewingDetail
                    NavigationDrawerItem(
                        icon = {
                            Icon(
                                imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.title
                            )
                        },
                        label = {
                            Column {
                                Text(
                                    text = item.title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    fontSize = 15.sp
                                )
                            }
                        },
                        badge = {
                            if (item == NavDrawerItem.JOB_TRACKER && activeJobsCount > 0) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "$activeJobsCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (item == NavDrawerItem.TASKS && activeTasks.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${activeTasks.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (item == NavDrawerItem.NOTES && allNotes.isNotEmpty()) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = "${allNotes.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            } else if (item == NavDrawerItem.WORK_BLOCKS && workBlockHistoryUiState.activeSession != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFFF2E88)
                                ) {
                                    Text(
                                        text = "ACTIVE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        },
                        selected = isSelected,
                        onClick = {
                            currentNavScreen = item
                            if (item == NavDrawerItem.CHECKLISTS) {
                                checklistsViewModel.selectChecklist(null)
                            } else if (item == NavDrawerItem.JOB_TRACKER) {
                                jobTrackerViewModel.selectJob(null)
                            }
                            coroutineScope.launch { drawerState.close() }
                        },
                        modifier = Modifier
                            .padding(NavigationDrawerItemDefaults.ItemPadding)
                            .testTag("drawer_item_${item.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // Footer in drawer
                Text(
                    text = "One Tracker v0.1 • Rajesh Killadi",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    modifier = Modifier
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                )
            }
        }
    ) {
        // If viewing Job Detail
        if (currentNavScreen == NavDrawerItem.JOB_TRACKER && currentJob != null) {
            JobDetailScreen(
                job = currentJob!!,
                logs = currentJobLogs,
                notes = currentJobNotes,
                onBack = { jobTrackerViewModel.selectJob(null) },
                onUpdateJob = { updated -> jobTrackerViewModel.updateJob(updated) },
                onUpdateJobStatus = { status -> jobTrackerViewModel.updateJobStatus(currentJob!!.id, status) },
                onChangeJobStatus = { fromStatus, toStatus, reason, holdDueDate ->
                    jobTrackerViewModel.changeJobStatus(currentJob!!.id, fromStatus, toStatus, reason, holdDueDate)
                },
                onDeleteJob = { jobTrackerViewModel.deleteJob(currentJob!!.id) },
                onAddLog = { dateMillis, summary, blockers, nextSteps, statusUpdate ->
                    jobTrackerViewModel.addLog(currentJob!!.id, dateMillis, summary, blockers, nextSteps, statusUpdate)
                },
                onUpdateLog = { updatedLog -> jobTrackerViewModel.updateLog(updatedLog) },
                onDeleteLog = { logId -> jobTrackerViewModel.deleteLog(logId) },
                onCreateNote = { title, content, colorTag, isPinned, jobId, taskId ->
                    notesViewModel.createNote(title, content, colorTag, isPinned, jobId, taskId)
                },
                onUpdateNote = { notesViewModel.updateNote(it) },
                onDeleteNote = { notesViewModel.deleteNote(it) },
                onTogglePinNote = { id, pin -> notesViewModel.togglePin(id, pin) },
                onSetReminder = { reminderTimeMillis, reason ->
                    jobTrackerViewModel.setJobReminder(currentJob!!.id, reminderTimeMillis, reason)
                },
                onClearReminder = {
                    jobTrackerViewModel.clearJobReminder(currentJob!!.id)
                }
            )
        }
        // If viewing Checklist Detail, render detail screen with its dedicated top bar
        else if (currentNavScreen == NavDrawerItem.CHECKLISTS && currentChecklist != null) {
            ChecklistDetailScreen(
                checklist = currentChecklist!!,
                items = currentChecklistItems,
                onBack = { checklistsViewModel.selectChecklist(null) },
                onAddItem = { text -> checklistsViewModel.addItem(currentChecklist!!.id, text) },
                onToggleItem = { itemId, isChecked -> checklistsViewModel.toggleItemChecked(itemId, isChecked) },
                onUpdateItem = { item -> checklistsViewModel.updateItem(item) },
                onDeleteItem = { itemId -> checklistsViewModel.deleteItem(itemId) },
                onResetAll = { checklistsViewModel.resetAllItems(currentChecklist!!.id) },
                onCheckAll = { checklistsViewModel.checkAllItems(currentChecklist!!.id) },
                onDeleteCompleted = { checklistsViewModel.deleteCompletedItems(currentChecklist!!.id) },
                onUpdateChecklist = { updated -> checklistsViewModel.updateChecklist(updated) },
                onDeleteChecklist = { id -> checklistsViewModel.deleteChecklist(id) }
            )
        } else if (currentNavScreen == NavDrawerItem.WORK_BLOCKS) {
            // Work Blocks Feature Screen
            WorkBlockHistoryScreen(
                uiState = workBlockHistoryUiState,
                onMenuClick = { coroutineScope.launch { drawerState.open() } },
                onStartNewClick = { showStartWorkBlockSheet = true },
                onResumeActiveSession = { isViewingActiveFocusScreen = true },
                onDeleteSession = { sessionId -> workBlockHistoryViewModel.deleteSession(sessionId) },
                onNavigateToJob = { jobId ->
                    jobTrackerViewModel.selectJob(jobId)
                    currentNavScreen = NavDrawerItem.JOB_TRACKER
                },
                onNavigateToTask = {
                    // Tasks option is dormant; preserved for future revival
                    // currentNavScreen = NavDrawerItem.TASKS
                }
            )
        } else {
            // Main Top Scaffold with Hamburger Menu
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    Column {
                        TopAppBar(
                            title = {
                                Text(
                                    text = currentNavScreen.title,
                                    fontWeight = FontWeight.SemiBold,
                                    style = MaterialTheme.typography.titleLarge
                                )
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        coroutineScope.launch {
                                            if (drawerState.isClosed) drawerState.open() else drawerState.close()
                                        }
                                    },
                                    modifier = Modifier.testTag("hamburger_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Menu,
                                        contentDescription = "Open Navigation Menu",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            },
                            actions = {
                                Box(
                                    modifier = Modifier
                                        .padding(end = 12.dp)
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.tertiary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.TrackChanges,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onTertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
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
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    when (currentNavScreen) {
                        NavDrawerItem.JOB_TRACKER -> {
                            JobTrackerScreen(
                                jobsWithStats = jobsWithStats,
                                allJobs = allJobs,
                                filterStatus = jobFilterStatus,
                                searchQuery = jobSearchQuery,
                                sortOption = jobSortOption,
                                groupingOption = jobGroupingOption,
                                isCompactView = isJobCompactView,
                                onFilterChange = { jobTrackerViewModel.setFilterStatus(it) },
                                onSearchChange = { jobTrackerViewModel.setSearchQuery(it) },
                                onSortChange = { jobTrackerViewModel.setSortOption(it) },
                                onGroupingChange = { jobTrackerViewModel.setGroupingOption(it) },
                                onToggleCompactView = { jobTrackerViewModel.toggleCompactView() },
                                onSelectJob = { jobTrackerViewModel.selectJob(it) },
                                onCreateJob = { title, desc, status, priority, start, target, colorTag, holdDueDate, holdReason ->
                                    jobTrackerViewModel.createJob(title, desc, status, priority, start, target, colorTag, holdDueDate, holdReason)
                                },
                                onUpdateJob = { jobTrackerViewModel.updateJob(it) },
                                onUpdateJobStatus = { id, status, holdDueDate -> jobTrackerViewModel.updateJobStatus(id, status, holdDueDate) },
                                onChangeJobStatus = { id, fromStatus, toStatus, reason, holdDueDate ->
                                    jobTrackerViewModel.changeJobStatus(id, fromStatus, toStatus, reason, holdDueDate)
                                },
                                onDeleteJob = { jobTrackerViewModel.deleteJob(it) },
                                onMoveJob = { jobId, direction, groupJobs ->
                                    jobTrackerViewModel.moveJobInGroup(jobId, direction, groupJobs)
                                },
                                onReorderJobs = { jobIds ->
                                    jobTrackerViewModel.reorderJobs(jobIds)
                                },
                                onSetReminder = { jobId, timeMillis, reason ->
                                    jobTrackerViewModel.setJobReminder(jobId, timeMillis, reason)
                                },
                                onClearReminder = { jobId ->
                                    jobTrackerViewModel.clearJobReminder(jobId)
                                }
                            )
                        }
                        NavDrawerItem.TASKS -> {
                            TasksScreen(
                                activeTasks = activeTasks,
                                completedTasks = completedTasks,
                                allNotes = allNotes,
                                onCreateTask = { title, notes, dueDateMillis, dueTimeString ->
                                    tasksViewModel.createTask(title, notes, dueDateMillis, dueTimeString)
                                },
                                onCompleteTask = { taskId ->
                                    tasksViewModel.completeTask(taskId)
                                },
                                onReviveTask = { taskId ->
                                    tasksViewModel.reviveTask(taskId)
                                },
                                onUpdateTask = { task ->
                                    tasksViewModel.updateTask(task)
                                },
                                onDeleteTask = { taskId ->
                                    tasksViewModel.deleteTask(taskId)
                                },
                                onClearCompleted = {
                                    tasksViewModel.clearCompletedTasks()
                                },
                                onCreateNote = { title, content, colorTag, isPinned, jobId, taskId ->
                                    notesViewModel.createNote(title, content, colorTag, isPinned, jobId, taskId)
                                },
                                onUpdateNote = { notesViewModel.updateNote(it) },
                                onDeleteNote = { notesViewModel.deleteNote(it) },
                                onTogglePinNote = { id, pin -> notesViewModel.togglePin(id, pin) }
                            )
                        }
                        NavDrawerItem.NOTES -> {
                            NotesScreen(
                                notesWithLinks = notesWithLinks,
                                availableJobs = allJobs,
                                availableTasks = allTasksList,
                                searchQuery = noteSearchQuery,
                                filterOption = noteFilterOption,
                                sortOption = noteSortOption,
                                onSearchChange = { notesViewModel.setSearchQuery(it) },
                                onFilterChange = { notesViewModel.setFilter(it) },
                                onSortChange = { notesViewModel.setSortOption(it) },
                                onCreateNote = { title, content, colorTag, isPinned, linkedJobId, linkedTaskId ->
                                    notesViewModel.createNote(title, content, colorTag, isPinned, linkedJobId, linkedTaskId)
                                },
                                onUpdateNote = { notesViewModel.updateNote(it) },
                                onDeleteNote = { notesViewModel.deleteNote(it) },
                                onTogglePin = { id, pin -> notesViewModel.togglePin(id, pin) },
                                onNavigateToJob = { jobId ->
                                    jobTrackerViewModel.selectJob(jobId)
                                    currentNavScreen = NavDrawerItem.JOB_TRACKER
                                },
                                onNavigateToTasks = {
                                    // Tasks option is dormant; preserved for future revival
                                    // currentNavScreen = NavDrawerItem.TASKS
                                }
                            )
                        }
                        NavDrawerItem.CHECKLISTS -> {
                            ChecklistsScreen(
                                checklistsWithStats = checklistsWithStats,
                                onSelectChecklist = { id ->
                                    checklistsViewModel.selectChecklist(id)
                                },
                                onCreateChecklist = { title, description, colorTag ->
                                    checklistsViewModel.createChecklist(title, description, colorTag)
                                },
                                onResetChecklist = { id ->
                                    checklistsViewModel.resetAllItems(id)
                                },
                                onDeleteChecklist = { id ->
                                    checklistsViewModel.deleteChecklist(id)
                                }
                            )
                        }
                        NavDrawerItem.WORK_BLOCKS -> {
                            // Handled above in dedicated screen layout
                        }
                        NavDrawerItem.ABOUT_ME -> {
                            AboutScreen()
                        }
                    }
                }
            }
        }
    }

    // Modal Bottom Sheet for Starting a New Work Block
    if (showStartWorkBlockSheet) {
        val inProgressJobs = remember(allJobs) {
            allJobs.filter {
                it.status.equals(JobStatus.IN_PROGRESS.name, ignoreCase = true) ||
                it.status.equals(JobStatus.IN_PROGRESS.displayName, ignoreCase = true)
            }
        }
        StartWorkBlockSheet(
            templates = workBlockTemplates,
            availableJobs = inProgressJobs,
            availableTasks = allTasksList,
            onDismiss = { showStartWorkBlockSheet = false },
            onStartSession = { templateId, linkedJobId, linkedTaskId ->
                activeWorkBlockViewModel.startNewSession(templateId, linkedJobId, linkedTaskId) {
                    showStartWorkBlockSheet = false
                    isViewingActiveFocusScreen = true
                }
            },
            onOpenCustomTemplateEditor = {
                showStartWorkBlockSheet = false
                isViewingCustomTemplateEditor = true
            }
        )
    }

    // Active Audible Alarm Dialog (Phone-style alarm prompt)
    ringingAlarm?.let { alarm ->
        RingingAlarmDialog(
            alarmData = alarm,
            onDismissAlarm = {
                JobAlarmPlayer.stopRinging(context)
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(alarm.jobId.toInt())
            },
            onViewJob = { targetJobId ->
                JobAlarmPlayer.stopRinging(context)
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(alarm.jobId.toInt())
                currentNavScreen = NavDrawerItem.JOB_TRACKER
                jobTrackerViewModel.selectJob(targetJobId)
            }
        )
    }
}

