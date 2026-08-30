package com.example.ui.screens.tasks

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.model.NoteEntity
import com.example.data.local.model.TaskEntity
import com.example.ui.screens.notes.NoteEditorDialog
import com.example.ui.screens.notes.stripMarkdown
import com.example.ui.theme.ChecklistTagColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasksScreen(
    activeTasks: List<TaskEntity>,
    completedTasks: List<TaskEntity>,
    onCreateTask: (title: String, notes: String, dueDateMillis: Long?, dueTimeString: String?) -> Unit,
    onCompleteTask: (taskId: Long) -> Unit,
    onReviveTask: (taskId: Long) -> Unit,
    onUpdateTask: (TaskEntity) -> Unit,
    onDeleteTask: (taskId: Long) -> Unit,
    onClearCompleted: () -> Unit,
    allNotes: List<NoteEntity> = emptyList(),
    onCreateNote: (title: String, content: String, colorTag: Int?, isPinned: Boolean, linkedJobId: Long?, linkedTaskId: Long?) -> Unit = { _, _, _, _, _, _ -> },
    onUpdateNote: (NoteEntity) -> Unit = {},
    onDeleteNote: (Long) -> Unit = {},
    onTogglePinNote: (Long, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    var showAddTaskSheet by remember { mutableStateOf(false) }
    var taskToEdit by remember { mutableStateOf<TaskEntity?>(null) }
    var taskToDelete by remember { mutableStateOf<TaskEntity?>(null) }
    var isCompletedSectionExpanded by remember { mutableStateOf(true) }
    var showClearCompletedDialog by remember { mutableStateOf(false) }

    var showAddNoteForTaskId by remember { mutableStateOf<Long?>(null) }
    var noteToEdit by remember { mutableStateOf<NoteEntity?>(null) }
    var noteToDelete by remember { mutableStateOf<NoteEntity?>(null) }

    val linkedNotesByTaskId = remember(allNotes) {
        allNotes.filter { it.linkedTaskId != null }.groupBy { it.linkedTaskId!! }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddTaskSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("add_task_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add Task"
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .testTag("tasks_list"),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Header / Active Count Summary
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, top = 4.dp, bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (activeTasks.isEmpty()) "Tasks" else "Tasks (${activeTasks.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (completedTasks.isNotEmpty()) {
                        TextButton(
                            onClick = { showClearCompletedDialog = true },
                            modifier = Modifier.testTag("clear_completed_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Clear Done",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }

            // Active Tasks List or Empty Active State
            if (activeTasks.isEmpty()) {
                item {
                    if (completedTasks.isEmpty()) {
                        // Completely Empty State
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp)
                                .testTag("tasks_all_empty_state"),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TaskAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "All Caught Up!",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "No active tasks. Tap the '+' button to capture a new task.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { showAddTaskSheet = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.testTag("empty_add_task_button")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("New Task")
                            }
                        }
                    } else {
                        // All Active Completed
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = "All active tasks completed! Good work.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            } else {
                items(activeTasks, key = { it.id }) { task ->
                    val taskNotes = linkedNotesByTaskId[task.id] ?: emptyList()
                    ActiveTaskItem(
                        task = task,
                        linkedNotesCount = taskNotes.size,
                        onComplete = { onCompleteTask(task.id) },
                        onClick = { taskToEdit = task },
                        onDelete = { taskToDelete = task }
                    )
                }
            }

            // Completed / Archived Tasks Section
            if (completedTasks.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        onClick = { isCompletedSectionExpanded = !isCompletedSectionExpanded },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("completed_section_header")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Completed (${completedTasks.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Icon(
                                imageVector = if (isCompletedSectionExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                contentDescription = if (isCompletedSectionExpanded) "Collapse completed" else "Expand completed",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (isCompletedSectionExpanded) {
                    items(completedTasks, key = { it.id }) { task ->
                        val taskNotes = linkedNotesByTaskId[task.id] ?: emptyList()
                        CompletedTaskItem(
                            task = task,
                            linkedNotesCount = taskNotes.size,
                            onRevive = { onReviveTask(task.id) },
                            onClick = { taskToEdit = task },
                            onDelete = { taskToDelete = task }
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    // Add Task Bottom Sheet / Dialog
    if (showAddTaskSheet) {
        TaskEditorDialog(
            title = "New Task",
            initialTitle = "",
            initialNotes = "",
            initialDueDateMillis = null,
            initialDueTimeString = null,
            confirmButtonText = "Save Task",
            onDismiss = { showAddTaskSheet = false },
            onConfirm = { title, notes, dueDateMillis, dueTimeString ->
                onCreateTask(title, notes, dueDateMillis, dueTimeString)
                showAddTaskSheet = false
            }
        )
    }

    // Edit Task Dialog
    if (taskToEdit != null) {
        val target = taskToEdit!!
        val taskNotes = linkedNotesByTaskId[target.id] ?: emptyList()
        TaskEditorDialog(
            title = "Edit Task",
            initialTitle = target.title,
            initialNotes = target.notes,
            initialDueDateMillis = target.dueDateMillis,
            initialDueTimeString = target.dueTimeString,
            confirmButtonText = "Update",
            taskId = target.id,
            linkedNotes = taskNotes,
            onAddNoteForTask = { showAddNoteForTaskId = target.id },
            onEditNote = { noteToEdit = it },
            onDeleteNote = { noteToDelete = it },
            onTogglePinNote = onTogglePinNote,
            onDismiss = { taskToEdit = null },
            onConfirm = { title, notes, dueDateMillis, dueTimeString ->
                onUpdateTask(
                    target.copy(
                        title = title,
                        notes = notes,
                        dueDateMillis = dueDateMillis,
                        dueTimeString = dueTimeString
                    )
                )
                taskToEdit = null
            }
        )
    }

    // Delete Task Confirmation Dialog
    if (taskToDelete != null) {
        val target = taskToDelete!!
        AlertDialog(
            onDismissRequest = { taskToDelete = null },
            title = { Text("Delete Task?") },
            text = { Text("Are you sure you want to delete \"${target.title}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTask(target.id)
                        taskToDelete = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("confirm_delete_task_button")
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { taskToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Clear All Completed Dialog
    if (showClearCompletedDialog) {
        AlertDialog(
            onDismissRequest = { showClearCompletedDialog = false },
            title = { Text("Clear Completed Tasks?") },
            text = { Text("This will permanently remove all ${completedTasks.size} completed tasks.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearCompleted()
                        showClearCompletedDialog = false
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("confirm_clear_completed_button")
                ) {
                    Text("Clear All")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCompletedDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Add Note for Task Dialog
    showAddNoteForTaskId?.let { taskId ->
        NoteEditorDialog(
            prefillTaskId = taskId,
            onDismiss = { showAddNoteForTaskId = null },
            onSave = { title, content, colorTag, isPinned, linkedJobId, linkedTaskId ->
                onCreateNote(title, content, colorTag, isPinned, linkedJobId, linkedTaskId)
                showAddNoteForTaskId = null
            }
        )
    }

    // Edit Linked Note Dialog
    noteToEdit?.let { note ->
        NoteEditorDialog(
            noteToEdit = note,
            prefillTaskId = note.linkedTaskId,
            prefillJobId = note.linkedJobId,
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
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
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
}

@Composable
private fun ActiveTaskItem(
    task: TaskEntity,
    linkedNotesCount: Int = 0,
    onComplete: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isOverdue = task.dueDateMillis != null && task.dueDateMillis < System.currentTimeMillis() - 86400000L

    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_${task.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.Top
        ) {
            // Radio/Checkbox toggle to complete
            IconButton(
                onClick = onComplete,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("complete_task_button_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.RadioButtonUnchecked,
                    contentDescription = "Mark task completed",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(top = 4.dp, bottom = 4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                if (task.notes.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (task.dueDateMillis != null || !task.dueTimeString.isNullOrBlank()) {
                        val dateFormatted = task.dueDateMillis?.let { formatDate(it) } ?: ""
                        val timeText = if (!task.dueTimeString.isNullOrBlank()) " at ${task.dueTimeString}" else ""
                        val displayText = "$dateFormatted$timeText".trim()

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isOverdue)
                                MaterialTheme.colorScheme.errorContainer
                            else
                                MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CalendarToday,
                                    contentDescription = null,
                                    tint = if (isOverdue)
                                        MaterialTheme.colorScheme.onErrorContainer
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = displayText,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isOverdue)
                                        MaterialTheme.colorScheme.onErrorContainer
                                    else
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (linkedNotesCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Description,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "$linkedNotesCount note${if (linkedNotesCount > 1) "s" else ""}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("delete_task_button_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete task",
                    tint = MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CompletedTaskItem(
    task: TaskEntity,
    linkedNotesCount: Int = 0,
    onRevive: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("completed_task_item_${task.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Checked Icon button -> click to Revive!
            IconButton(
                onClick = onRevive,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("revive_task_button_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Revive task",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(vertical = 4.dp)
            ) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    textDecoration = TextDecoration.LineThrough
                )
                if (task.notes.isNotBlank()) {
                    Text(
                        text = task.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (linkedNotesCount > 0) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "📝 $linkedNotesCount note${if (linkedNotesCount > 1) "s" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Revive Action Button
            TextButton(
                onClick = onRevive,
                modifier = Modifier.testTag("revive_text_button_${task.id}")
            ) {
                Icon(
                    imageVector = Icons.Default.Restore,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Revive",
                    style = MaterialTheme.typography.labelMedium
                )
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(36.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete task",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorDialog(
    title: String,
    initialTitle: String,
    initialNotes: String,
    initialDueDateMillis: Long?,
    initialDueTimeString: String?,
    confirmButtonText: String,
    taskId: Long? = null,
    linkedNotes: List<NoteEntity> = emptyList(),
    onAddNoteForTask: () -> Unit = {},
    onEditNote: (NoteEntity) -> Unit = {},
    onDeleteNote: (NoteEntity) -> Unit = {},
    onTogglePinNote: (Long, Boolean) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onConfirm: (title: String, notes: String, dueDateMillis: Long?, dueTimeString: String?) -> Unit
) {
    var taskTitle by remember { mutableStateOf(initialTitle) }
    var taskNotes by remember { mutableStateOf(initialNotes) }
    var selectedDueDateMillis by remember { mutableStateOf(initialDueDateMillis) }
    var selectedDueTimeString by remember { mutableStateOf(initialDueTimeString ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(150)
        try {
            focusRequester.requestFocus()
        } catch (e: Exception) {
            // View not yet attached
        }
    }

    val hasUnsavedChanges = taskTitle != initialTitle ||
            taskNotes != initialNotes ||
            selectedDueDateMillis != initialDueDateMillis ||
            selectedDueTimeString != (initialDueTimeString ?: "")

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
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_discard_task_button")
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                androidx.compose.material3.OutlinedButton(
                    onClick = { showDiscardConfirm = false },
                    modifier = Modifier.testTag("cancel_discard_task_button")
                ) {
                    Text("Keep Editing")
                }
            }
        )
    }

    AlertDialog(
        onDismissRequest = handleAttemptDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = taskTitle,
                    onValueChange = { taskTitle = it },
                    label = { Text("Task description *") },
                    placeholder = { Text("e.g. Finish quarterly project roadmap") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("task_input_title"),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = taskNotes,
                    onValueChange = { taskNotes = it },
                    label = { Text("Details / Notes (optional)") },
                    placeholder = { Text("Add any extra context or steps...") },
                    singleLine = false,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("task_input_notes"),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences
                    )
                )

                // Date selection row
                Text(
                    text = "Deadline & Time",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedCard(
                        onClick = { showDatePicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("task_pick_date_button"),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Event,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = selectedDueDateMillis?.let { formatDate(it) } ?: "Set Date",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (selectedDueDateMillis != null) {
                        IconButton(
                            onClick = {
                                selectedDueDateMillis = null
                                selectedDueTimeString = ""
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear Date",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Quick Date Preset Chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val calendar = Calendar.getInstance()
                    val todayMillis = calendar.timeInMillis
                    calendar.add(Calendar.DAY_OF_YEAR, 1)
                    val tomorrowMillis = calendar.timeInMillis

                    FilterChip(
                        selected = selectedDueDateMillis != null && isSameDay(selectedDueDateMillis!!, todayMillis),
                        onClick = { selectedDueDateMillis = todayMillis },
                        label = { Text("Today", fontSize = 12.sp) }
                    )

                    FilterChip(
                        selected = selectedDueDateMillis != null && isSameDay(selectedDueDateMillis!!, tomorrowMillis),
                        onClick = { selectedDueDateMillis = tomorrowMillis },
                        label = { Text("Tomorrow", fontSize = 12.sp) }
                    )
                }

                if (selectedDueDateMillis != null) {
                    OutlinedTextField(
                        value = selectedDueTimeString,
                        onValueChange = { selectedDueTimeString = it },
                        label = { Text("Time (e.g. 5:00 PM)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.AccessTime,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    )
                }

                // Linked Notes section when editing an existing task
                if (taskId != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Linked Notes (${linkedNotes.size})",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        TextButton(onClick = onAddNoteForTask) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Add Note", fontSize = 13.sp)
                        }
                    }

                    if (linkedNotes.isEmpty()) {
                        Text(
                            text = "No linked notes for this task yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            linkedNotes.take(3).forEach { noteItem ->
                                val accentColor = noteItem.colorTag?.let {
                                    if (it in ChecklistTagColors.indices) ChecklistTagColors[it] else null
                                }
                                val preview = remember(noteItem.content) { stripMarkdown(noteItem.content) }
                                Card(
                                    onClick = { onEditNote(noteItem) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                                    ),
                                    border = BorderStroke(
                                        width = if (accentColor != null) 1.5.dp else 1.dp,
                                        color = accentColor ?: MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = noteItem.title.ifBlank { "Untitled Note" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (preview.isNotBlank()) {
                                                Text(
                                                    text = preview,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { onTogglePinNote(noteItem.id, !noteItem.isPinned) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (noteItem.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                    contentDescription = null,
                                                    tint = if (noteItem.isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onDeleteNote(noteItem) },
                                                modifier = Modifier.size(28.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Delete,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (linkedNotes.size > 3) {
                                Text(
                                    text = "+ ${linkedNotes.size - 3} more notes in Notes tab",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (taskTitle.isNotBlank()) {
                        onConfirm(
                            taskTitle.trim(),
                            taskNotes.trim(),
                            selectedDueDateMillis,
                            selectedDueTimeString.ifBlank { null }
                        )
                    }
                },
                enabled = taskTitle.isNotBlank(),
                modifier = Modifier.testTag("task_editor_confirm_button")
            ) {
                Text(confirmButtonText)
            }
        },
        dismissButton = {
            TextButton(onClick = handleAttemptDismiss) {
                Text("Cancel")
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDueDateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedDueDateMillis = datePickerState.selectedDateMillis
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

private fun formatDate(millis: Long): String {
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = millis }

    if (now.get(Calendar.YEAR) == target.get(Calendar.YEAR)) {
        if (now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR)) {
            return "Today"
        }
        if (now.get(Calendar.DAY_OF_YEAR) + 1 == target.get(Calendar.DAY_OF_YEAR)) {
            return "Tomorrow"
        }
        return SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))
    }
    return SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(millis))
}

private fun isSameDay(millis1: Long, millis2: Long): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = millis1 }
    val c2 = Calendar.getInstance().apply { timeInMillis = millis2 }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
            c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
}
