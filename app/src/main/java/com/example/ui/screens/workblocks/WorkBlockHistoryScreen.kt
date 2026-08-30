package com.example.ui.screens.workblocks

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.model.WorkBlockIntervalType
import com.example.data.local.model.WorkBlockSessionStatus
import com.example.data.local.model.WorkBlockSessionWithRelations
import com.example.data.local.repository.WorkBlockStats
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Screen 1: Work Blocks History and Statistics Screen (Entry Point).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkBlockHistoryScreen(
    uiState: WorkBlockHistoryUiState,
    onMenuClick: () -> Unit,
    onStartNewClick: () -> Unit,
    onResumeActiveSession: () -> Unit,
    onDeleteSession: (Long) -> Unit,
    onNavigateToJob: (Long) -> Unit = {},
    onNavigateToTask: () -> Unit = {}
) {
    var sessionToDelete by remember { mutableStateOf<WorkBlockSessionWithRelations?>(null) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Work Blocks",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "150-Min 5-Cycle Focus Sessions",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onMenuClick,
                        modifier = Modifier.testTag("drawer_menu_button")
                    ) {
                        Icon(
                            Icons.Default.Menu,
                            contentDescription = "Open navigation drawer"
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onStartNewClick,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Start Work Block") },
                modifier = Modifier.testTag("start_work_block_fab"),
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Stats Overview Card
            item {
                StatsOverviewCard(stats = uiState.stats)
            }

            // Active Session Banner (if in progress or paused)
            if (uiState.activeSession != null) {
                item {
                    ActiveSessionBanner(
                        activeSession = uiState.activeSession,
                        onResume = onResumeActiveSession
                    )
                }
            }

            // History Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Session History",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "${uiState.history.size} total",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.history.isEmpty()) {
                item {
                    EmptyHistoryCard(onStartClick = onStartNewClick)
                }
            } else {
                items(uiState.history, key = { it.session.id }) { item ->
                    SessionHistoryItemCard(
                        item = item,
                        onDeleteClick = { sessionToDelete = item },
                        onNavigateToJob = onNavigateToJob,
                        onNavigateToTask = onNavigateToTask
                    )
                }
            }
        }
    }

    // Delete Confirmation Dialog
    sessionToDelete?.let { sessionRel ->
        AlertDialog(
            onDismissRequest = { sessionToDelete = null },
            title = { Text("Delete Session History?") },
            text = {
                Text("Are you sure you want to delete this recorded session log from history? This action cannot be undone.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteSession(sessionRel.session.id)
                        sessionToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { sessionToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

/**
 * Statistics Overview Grid Card showing today's focus, weekly focus, daily streak, and total sessions.
 */
@Composable
private fun StatsOverviewCard(stats: WorkBlockStats) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "Focus Metrics",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatItem(
                    label = "Today",
                    value = formatMinutes(stats.todayFocusMinutes),
                    icon = Icons.Default.Schedule,
                    tint = MaterialTheme.colorScheme.primary
                )
                StatItem(
                    label = "This Week",
                    value = formatMinutes(stats.weekFocusMinutes),
                    icon = Icons.Default.Timer,
                    tint = Color(0xFF00B4D8)
                )
                StatItem(
                    label = "Streak",
                    value = "${stats.currentStreakDays}d",
                    icon = Icons.Default.LocalFireDepartment,
                    tint = Color(0xFFFF5722)
                )
                StatItem(
                    label = "Completed",
                    value = "${stats.completedSessionsCount}",
                    icon = Icons.Default.CheckCircle,
                    tint = Color(0xFF2E7D32)
                )
            }
        }
    }
}

@Composable
private fun StatItem(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Banner shown when a Work Block session is currently active or paused.
 */
@Composable
private fun ActiveSessionBanner(
    activeSession: WorkBlockSessionWithRelations,
    onResume: () -> Unit
) {
    val isPaused = activeSession.session.status == WorkBlockSessionStatus.PAUSED.name
    val minutes = activeSession.session.remainingSecondsInInterval / 60
    val seconds = activeSession.session.remainingSecondsInInterval % 60
    val timeFormatted = String.format("%02d:%02d", minutes, seconds)

    val intervalType = try {
        WorkBlockIntervalType.valueOf(activeSession.session.currentIntervalType)
    } catch (_: Exception) {
        WorkBlockIntervalType.FOCUS
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onResume() }
            .testTag("active_session_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFF0D0D12)
        ),
        border = androidx.compose.foundation.BorderStroke(
            width = 1.5.dp,
            color = if (intervalType == WorkBlockIntervalType.FOCUS) Color(0xFFFF2E88) else Color(0xFF2EE6FF)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(
                                if (isPaused) Color(0xFFFFB703)
                                else if (intervalType == WorkBlockIntervalType.FOCUS) Color(0xFFFF2E88)
                                else Color(0xFF2EE6FF)
                            )
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isPaused) "ACTIVE SESSION (PAUSED)" else "ACTIVE SESSION IN PROGRESS",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (intervalType == WorkBlockIntervalType.FOCUS) Color(0xFFFF2E88) else Color(0xFF2EE6FF)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Cycle ${activeSession.session.currentCycleIndex} of 5 · ${intervalType.name}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Text(
                    text = "$timeFormatted remaining",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }

            Surface(
                shape = CircleShape,
                color = if (intervalType == WorkBlockIntervalType.FOCUS) Color(0xFFFF2E88) else Color(0xFF2EE6FF),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Resume",
                        tint = Color.Black,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

/**
 * Empty state card when no history exists.
 */
@Composable
private fun EmptyHistoryCard(onStartClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                Icons.Default.Timer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "No Work Blocks Recorded",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Each Work Block provides 150 minutes of structured deep work partitioned into 5 focused cycles.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onStartClick) {
                Text("Start Your First Work Block")
            }
        }
    }
}

/**
 * Individual session card in history list.
 */
@Composable
private fun SessionHistoryItemCard(
    item: WorkBlockSessionWithRelations,
    onDeleteClick: () -> Unit,
    onNavigateToJob: (Long) -> Unit,
    onNavigateToTask: () -> Unit
) {
    val session = item.session
    val isCompleted = session.status == WorkBlockSessionStatus.COMPLETED.name
    val dateString = formatDateTime(session.completedAt ?: session.startedAt)
    val templateName = item.template?.name ?: "OneT Work Block"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Text(
                        text = templateName,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // Status Pill
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isCompleted) Color(0xFF2E7D32).copy(alpha = 0.15f) else Color(0xFFFF9800).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (isCompleted) "COMPLETED" else "ABANDONED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (isCompleted) Color(0xFF2E7D32) else Color(0xFFE65100),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Delete record",
                        tint = MaterialTheme.colorScheme.outline,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateString,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Duration & Cycle Details
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (isCompleted) "120 min focus (5 cycles completed)" else "Ended early at Cycle ${session.currentCycleIndex}",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Linked Deliverable / Task Chip
            if (item.linkedJob != null || item.linkedTask != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (item.linkedJob != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.clickable { onNavigateToJob(item.linkedJob.id) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.Default.Work,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = item.linkedJob.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    } else if (item.linkedTask != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f),
                            modifier = Modifier.clickable { onNavigateToTask() }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Assignment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = item.linkedTask.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatMinutes(minutes: Int): String {
    return if (minutes >= 60) {
        val hours = minutes / 60
        val rem = minutes % 60
        if (rem == 0) "${hours}h" else "${hours}h ${rem}m"
    } else {
        "${minutes}m"
    }
}

private fun formatDateTime(millis: Long): String {
    val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
    return sdf.format(Date(millis))
}
