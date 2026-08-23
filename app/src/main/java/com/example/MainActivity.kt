package com.example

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.navigation.NavDrawerItem
import com.example.ui.screens.about.AboutScreen
import com.example.ui.screens.checklists.ChecklistDetailScreen
import com.example.ui.screens.checklists.ChecklistsScreen
import com.example.ui.screens.checklists.ChecklistsViewModel
import com.example.ui.screens.jobtracker.JobDetailScreen
import com.example.ui.screens.jobtracker.JobTrackerScreen
import com.example.ui.screens.jobtracker.JobTrackerViewModel
import com.example.ui.screens.tasks.TasksScreen
import com.example.ui.screens.tasks.TasksViewModel
import com.example.ui.theme.MyApplicationTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val checklistsViewModel: ChecklistsViewModel by viewModels()
    private val tasksViewModel: TasksViewModel by viewModels()
    private val jobTrackerViewModel: JobTrackerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                OneTrackerApp(
                    checklistsViewModel = checklistsViewModel,
                    tasksViewModel = tasksViewModel,
                    jobTrackerViewModel = jobTrackerViewModel
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OneTrackerApp(
    checklistsViewModel: ChecklistsViewModel,
    tasksViewModel: TasksViewModel,
    jobTrackerViewModel: JobTrackerViewModel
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

    val activeJobsCount = allJobs.count { it.status == "IN_PROGRESS" || it.status == "BLOCKED" }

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

                // Navigation Items (Ordered 1 to 5)
                NavDrawerItem.values().forEach { item ->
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
                onBack = { jobTrackerViewModel.selectJob(null) },
                onUpdateJob = { updated -> jobTrackerViewModel.updateJob(updated) },
                onUpdateJobStatus = { status -> jobTrackerViewModel.updateJobStatus(currentJob!!.id, status) },
                onDeleteJob = { jobTrackerViewModel.deleteJob(currentJob!!.id) },
                onAddLog = { dateMillis, summary, blockers, nextSteps, statusUpdate ->
                    jobTrackerViewModel.addLog(currentJob!!.id, dateMillis, summary, blockers, nextSteps, statusUpdate)
                },
                onUpdateLog = { updatedLog -> jobTrackerViewModel.updateLog(updatedLog) },
                onDeleteLog = { logId -> jobTrackerViewModel.deleteLog(logId) }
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
                                onCreateJob = { title, desc, status, priority, start, target, colorTag ->
                                    jobTrackerViewModel.createJob(title, desc, status, priority, start, target, colorTag)
                                },
                                onUpdateJob = { jobTrackerViewModel.updateJob(it) },
                                onUpdateJobStatus = { id, status -> jobTrackerViewModel.updateJobStatus(id, status) },
                                onDeleteJob = { jobTrackerViewModel.deleteJob(it) }
                            )
                        }
                        NavDrawerItem.TASKS -> {
                            TasksScreen(
                                activeTasks = activeTasks,
                                completedTasks = completedTasks,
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
                        NavDrawerItem.ABOUT_ME -> {
                            AboutScreen()
                        }
                    }
                }
            }
        }
    }
}
