package com.example.ui.screens.notes

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Title
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.local.model.JobEntity
import com.example.data.local.model.NoteEntity
import com.example.data.local.model.TaskEntity
import com.example.ui.theme.ChecklistTagColors

/**
 * Dialog for creating or editing a Note.
 *
 * Supports title, rich Markdown content with inline formatting toolbar,
 * color accents, pin toggle, mutually exclusive Job vs Task link picker,
 * and unsaved changes discard confirmation.
 */
@Composable
fun NoteEditorDialog(
    noteToEdit: NoteEntity? = null,
    prefillJobId: Long? = null,
    prefillTaskId: Long? = null,
    availableJobs: List<JobEntity> = emptyList(),
    availableTasks: List<TaskEntity> = emptyList(),
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        content: String,
        colorTag: Int?,
        isPinned: Boolean,
        linkedJobId: Long?,
        linkedTaskId: Long?
    ) -> Unit
) {
    val initialTitle = noteToEdit?.title ?: ""
    val initialContent = noteToEdit?.content ?: ""
    val initialColorTag = noteToEdit?.colorTag
    val initialIsPinned = noteToEdit?.isPinned ?: false
    val initialJobId = noteToEdit?.linkedJobId ?: prefillJobId
    val initialTaskId = noteToEdit?.linkedTaskId ?: (if (prefillJobId != null) null else prefillTaskId)

    var title by remember { mutableStateOf(initialTitle) }
    var contentValue by remember { mutableStateOf(TextFieldValue(initialContent)) }
    var selectedColorTag by remember { mutableStateOf<Int?>(initialColorTag) }
    var isPinned by remember { mutableStateOf(initialIsPinned) }

    // Mutually exclusive linking state: "NONE", "JOB", "TASK"
    var linkType by remember {
        mutableStateOf(
            when {
                initialJobId != null -> "JOB"
                initialTaskId != null -> "TASK"
                else -> "NONE"
            }
        )
    }
    var selectedJobId by remember { mutableStateOf(initialJobId) }
    var selectedTaskId by remember { mutableStateOf(initialTaskId) }

    var showJobDropdown by remember { mutableStateOf(false) }
    var showTaskDropdown by remember { mutableStateOf(false) }
    var showDiscardConfirm by remember { mutableStateOf(false) }
    val enableTaskLinking = false // Dormant: Task option hidden from UI, code preserved for revival

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(100)
        try {
            focusRequester.requestFocus()
        } catch (e: Exception) {
            // view not yet ready
        }
    }

    val hasUnsavedChanges = title != initialTitle ||
            contentValue.text != initialContent ||
            selectedColorTag != initialColorTag ||
            isPinned != initialIsPinned ||
            (linkType == "JOB" && selectedJobId != initialJobId) ||
            (linkType == "TASK" && selectedTaskId != initialTaskId) ||
            (linkType == "NONE" && (initialJobId != null || initialTaskId != null))

    val handleDismiss = {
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
                Text("You have unsaved edits in this note. Are you sure you want to discard them?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDiscardConfirm = false
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.testTag("confirm_discard_note_button")
                ) {
                    Text("Discard")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDiscardConfirm = false },
                    modifier = Modifier.testTag("cancel_discard_note_button")
                ) {
                    Text("Keep Editing")
                }
            }
        )
    }

    Dialog(
        onDismissRequest = handleDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .padding(vertical = 24.dp)
                .testTag("note_editor_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (noteToEdit == null) "New Note" else "Edit Note",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        // Pin quick toggle icon
                        IconButton(
                            onClick = { isPinned = !isPinned },
                            modifier = Modifier
                                .size(32.dp)
                                .testTag("note_pin_toggle")
                        ) {
                            Icon(
                                imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isPinned) "Unpin note" else "Pin note",
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    // Color tag indicator circle if chosen
                    selectedColorTag?.let { tagIdx ->
                        if (tagIdx in ChecklistTagColors.indices) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(ChecklistTagColors[tagIdx])
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Title field
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Note Title") },
                    placeholder = { Text("e.g. Sprint Goals, Architecture Memo...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("note_title_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Markdown formatting toolbar
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Bold
                        IconButton(
                            onClick = {
                                val currentText = contentValue.text
                                val start = contentValue.selection.start
                                val end = contentValue.selection.end
                                val newText = if (start != end) {
                                    val selected = currentText.substring(start, end)
                                    currentText.substring(0, start) + "**$selected**" + currentText.substring(end)
                                } else {
                                    currentText.substring(0, start) + "**bold**" + currentText.substring(start)
                                }
                                contentValue = TextFieldValue(newText)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.FormatBold, contentDescription = "Bold", modifier = Modifier.size(18.dp))
                        }

                        // Italic
                        IconButton(
                            onClick = {
                                val currentText = contentValue.text
                                val start = contentValue.selection.start
                                val end = contentValue.selection.end
                                val newText = if (start != end) {
                                    val selected = currentText.substring(start, end)
                                    currentText.substring(0, start) + "*$selected*" + currentText.substring(end)
                                } else {
                                    currentText.substring(0, start) + "*italic*" + currentText.substring(start)
                                }
                                contentValue = TextFieldValue(newText)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(18.dp))
                        }

                        // Heading
                        IconButton(
                            onClick = {
                                val currentText = contentValue.text
                                val start = contentValue.selection.start
                                val prefix = if (start == 0 || currentText.getOrNull(start - 1) == '\n') "## " else "\n## "
                                val newText = currentText.substring(0, start) + prefix + currentText.substring(start)
                                contentValue = TextFieldValue(newText)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.Title, contentDescription = "Heading", modifier = Modifier.size(18.dp))
                        }

                        // Bullet list
                        IconButton(
                            onClick = {
                                val currentText = contentValue.text
                                val start = contentValue.selection.start
                                val prefix = if (start == 0 || currentText.getOrNull(start - 1) == '\n') "- " else "\n- "
                                val newText = currentText.substring(0, start) + prefix + currentText.substring(start)
                                contentValue = TextFieldValue(newText)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.FormatListBulleted, contentDescription = "Bullet List", modifier = Modifier.size(18.dp))
                        }

                        // Quote
                        IconButton(
                            onClick = {
                                val currentText = contentValue.text
                                val start = contentValue.selection.start
                                val prefix = if (start == 0 || currentText.getOrNull(start - 1) == '\n') "> " else "\n> "
                                val newText = currentText.substring(0, start) + prefix + currentText.substring(start)
                                contentValue = TextFieldValue(newText)
                            },
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(Icons.Default.FormatQuote, contentDescription = "Quote", modifier = Modifier.size(18.dp))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Content text area
                OutlinedTextField(
                    value = contentValue,
                    onValueChange = { contentValue = it },
                    label = { Text("Content (Markdown supported)") },
                    placeholder = { Text("Write your thoughts, bullet points, checklists, or meeting minutes...") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .testTag("note_content_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Color accent picker
                Text(
                    text = "Color Accent",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // "None / Default" chip
                    Surface(
                        shape = CircleShape,
                        color = if (selectedColorTag == null) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (selectedColorTag == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .size(32.dp)
                            .clickable { selectedColorTag = null }
                            .testTag("note_color_none")
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedColorTag == null) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = "No color",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Default.Block,
                                    contentDescription = "No color",
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }

                    // 6 palette colors
                    ChecklistTagColors.forEachIndexed { index, color ->
                        val isSelected = selectedColorTag == index
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColorTag = index }
                                .testTag("note_color_$index"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selected color",
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                Spacer(modifier = Modifier.height(12.dp))

                // Mutually exclusive Link Picker Section
                Text(
                    text = "Link to Existing Item (Optional)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Notes can link to ONE Job OR ONE Task, or remain Standalone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(8.dp))

                // Link selector chips
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = linkType == "NONE",
                        onClick = {
                            linkType = "NONE"
                            selectedJobId = null
                            selectedTaskId = null
                        },
                        label = { Text("Standalone") },
                        leadingIcon = {
                            Icon(Icons.Default.LinkOff, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("link_standalone_chip")
                    )

                    FilterChip(
                        selected = linkType == "JOB",
                        onClick = {
                            linkType = "JOB"
                            selectedTaskId = null
                            if (selectedJobId == null && availableJobs.isNotEmpty()) {
                                selectedJobId = availableJobs.first().id
                            }
                        },
                        label = { Text("Job") },
                        leadingIcon = {
                            Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        modifier = Modifier.testTag("link_job_chip")
                    )

                    // Task option is dormant in UI; code preserved for future revival
                    if (enableTaskLinking) {
                        FilterChip(
                            selected = linkType == "TASK",
                            onClick = {
                                linkType = "TASK"
                                selectedJobId = null
                                if (selectedTaskId == null && availableTasks.isNotEmpty()) {
                                    selectedTaskId = availableTasks.first().id
                                }
                            },
                            label = { Text("Task") },
                            leadingIcon = {
                                Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("link_task_chip")
                        )
                    }
                }

                // If Job Link is chosen -> show Job Selector Dropdown
                if (linkType == "JOB") {
                    Spacer(modifier = Modifier.height(8.dp))
                    val selectedJob = availableJobs.find { it.id == selectedJobId }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(
                            onClick = { showJobDropdown = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("select_job_dropdown_trigger")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.Default.Work,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = selectedJob?.title ?: if (availableJobs.isEmpty()) "No jobs available" else "Select a Job",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Default.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showJobDropdown,
                            onDismissRequest = { showJobDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            if (availableJobs.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No jobs found") },
                                    onClick = { showJobDropdown = false }
                                )
                            } else {
                                availableJobs.forEach { job ->
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.Default.Work, contentDescription = null, modifier = Modifier.size(18.dp))
                                        },
                                        text = {
                                            Column {
                                                Text(
                                                    text = job.title,
                                                    fontWeight = if (job.id == selectedJobId) FontWeight.Bold else FontWeight.Normal,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (job.companyOrTeam.isNotBlank()) {
                                                    Text(
                                                        text = job.companyOrTeam,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.outline
                                                    )
                                                }
                                            }
                                        },
                                        trailingIcon = {
                                            if (job.id == selectedJobId) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        },
                                        onClick = {
                                            selectedJobId = job.id
                                            showJobDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // If Task Link is chosen -> show Task Selector Dropdown (dormant in UI; code preserved)
                if (enableTaskLinking && linkType == "TASK") {
                    Spacer(modifier = Modifier.height(8.dp))
                    val selectedTask = availableTasks.find { it.id == selectedTaskId }
                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedCard(
                            onClick = { showTaskDropdown = true },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("select_task_dropdown_trigger")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Assignment,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = selectedTask?.title ?: if (availableTasks.isEmpty()) "No tasks available" else "Select a Task",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    Icons.Default.Link,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showTaskDropdown,
                            onDismissRequest = { showTaskDropdown = false },
                            modifier = Modifier.fillMaxWidth(0.85f)
                        ) {
                            if (availableTasks.isEmpty()) {
                                DropdownMenuItem(
                                    text = { Text("No tasks found") },
                                    onClick = { showTaskDropdown = false }
                                )
                            } else {
                                availableTasks.forEach { task ->
                                    DropdownMenuItem(
                                        leadingIcon = {
                                            Icon(Icons.AutoMirrored.Filled.Assignment, contentDescription = null, modifier = Modifier.size(18.dp))
                                        },
                                        text = {
                                            Text(
                                                text = task.title,
                                                fontWeight = if (task.id == selectedTaskId) FontWeight.Bold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        trailingIcon = {
                                            if (task.id == selectedTaskId) {
                                                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        },
                                        onClick = {
                                            selectedTaskId = task.id
                                            showTaskDropdown = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = handleDismiss,
                        modifier = Modifier.testTag("cancel_note_button")
                    ) {
                        Text("Cancel")
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val canSave = title.isNotBlank() || contentValue.text.isNotBlank()
                    Button(
                        onClick = {
                            if (canSave) {
                                val effectiveJobId = if (linkType == "JOB") selectedJobId else null
                                val effectiveTaskId = if (linkType == "TASK") selectedTaskId else null
                                onSave(
                                    title.ifBlank { "Untitled Note" },
                                    contentValue.text,
                                    selectedColorTag,
                                    isPinned,
                                    effectiveJobId,
                                    effectiveTaskId
                                )
                                onDismiss()
                            }
                        },
                        enabled = canSave,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("save_note_button")
                    ) {
                        Text(if (noteToEdit == null) "Create Note" else "Save Changes")
                    }
                }
            }
        }
    }
}
