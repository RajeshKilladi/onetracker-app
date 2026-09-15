package com.example.ui.screens.jobtracker

import android.app.DatePickerDialog
import android.widget.DatePicker
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.model.JobStatus
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class StatusTransitionRequest(
    val jobId: Long,
    val jobTitle: String,
    val fromStatus: JobStatus,
    val toStatus: JobStatus,
    val currentHoldDate: Long? = null
)

@Composable
fun StatusTransitionDialog(
    request: StatusTransitionRequest,
    onDismiss: () -> Unit,
    onConfirm: (reason: String, holdDueDate: Long?) -> Unit
) {
    val context = LocalContext.current
    var reason by remember { mutableStateOf("") }
    var holdDueDateMillis by remember { mutableStateOf(request.currentHoldDate) }
    val focusRequester = remember { FocusRequester() }
    val dateFormat = remember { SimpleDateFormat("MMM d, yyyy", Locale.getDefault()) }

    val (icon, iconTint) = when (request.toStatus) {
        JobStatus.BACKLOG -> Pair(Icons.Default.Inbox, StatusColorBacklog)
        JobStatus.IN_PROGRESS -> Pair(Icons.Default.HourglassTop, StatusColorInProgress)
        JobStatus.ON_HOLD -> Pair(Icons.Default.PauseCircle, StatusColorOnHold)
        JobStatus.COMPLETED -> Pair(Icons.Default.CheckCircle, StatusColorCompleted)
    }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(150)
        try {
            focusRequester.requestFocus()
        } catch (e: Exception) {
            // Ignore if view is not attached yet
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("status_transition_dialog"),
        icon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint
            )
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Move to ${request.toStatus.displayName}",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleLarge
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = request.jobTitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Status Transition indicator badge
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = request.fromStatus.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "  →  ",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = request.toStatus.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = iconTint
                        )
                    }
                }

                // Reason input field
                val labelText = if (request.toStatus == JobStatus.ON_HOLD) "Hold Reason *" else "Reason *"
                val placeholderText = when (request.toStatus) {
                    JobStatus.ON_HOLD -> "e.g. Blocked on third-party security review, waiting for design"
                    JobStatus.COMPLETED -> "e.g. All requirements tested and accepted"
                    JobStatus.BACKLOG -> "e.g. Deprioritized for this cycle"
                    JobStatus.IN_PROGRESS -> "e.g. Beginning development sprint"
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text(labelText) },
                    placeholder = { Text(placeholderText, fontSize = 12.sp) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .testTag("status_reason_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                // Hold Due Date picker (only when moving to ON_HOLD)
                if (request.toStatus == JobStatus.ON_HOLD) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StatusColorOnHold.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, StatusColorOnHold.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = StatusColorOnHold,
                                        modifier = Modifier.padding(end = 4.dp)
                                    )
                                    Text(
                                        text = "Pending Until (Hold Due Date)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = StatusColorOnHold
                                    )
                                }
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
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(reason.trim(), holdDueDateMillis)
                },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = iconTint),
                modifier = Modifier.testTag("confirm_status_transition_button")
            ) {
                Text(
                    text = if (request.toStatus == JobStatus.ON_HOLD) "Put On Hold" else "Confirm",
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
