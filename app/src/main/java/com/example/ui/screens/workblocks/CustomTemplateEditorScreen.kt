package com.example.ui.screens.workblocks

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.repository.CycleInput

/**
 * Screen 2B: Custom 5-Cycle Work Block Template Editor.
 * Enforces the strict rule: exactly 5 cycles, 120 focus min, 30 rest min, 150 total min.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTemplateEditorScreen(
    onNavigateBack: () -> Unit,
    onSaveTemplate: (name: String, cycles: List<CycleInput>) -> Unit
) {
    var templateName by remember { mutableStateOf("Custom Work Block") }

    // Initialize with balanced default starting values
    val cycleFocusMinutes = remember {
        mutableStateListOf(24, 34, 24, 24, 14)
    }
    val cycleRestMinutes = remember {
        mutableStateListOf(7, 7, 6, 10, 0)
    }

    var showDiscardDialog by remember { mutableStateOf(false) }

    val focusSum by remember {
        derivedStateOf { cycleFocusMinutes.sum() }
    }
    val restSum by remember {
        derivedStateOf { cycleRestMinutes.sum() }
    }
    val totalSum by remember {
        derivedStateOf { focusSum + restSum }
    }

    val isValid by remember {
        derivedStateOf {
            templateName.trim().isNotBlank() &&
            focusSum == 120 &&
            restSum == 30 &&
            cycleFocusMinutes.all { it > 0 } &&
            cycleRestMinutes.take(4).all { it >= 0 } &&
            cycleRestMinutes[4] == 0
        }
    }

    fun handleBack() {
        val isDefaultPreset = templateName == "Custom Work Block" &&
                cycleFocusMinutes.toList() == listOf(24, 34, 24, 24, 14) &&
                cycleRestMinutes.toList() == listOf(7, 7, 6, 10, 0)
        if (isDefaultPreset) {
            onNavigateBack()
        } else {
            showDiscardDialog = true
        }
    }

    BackHandler {
        handleBack()
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Custom Template",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "5 Cycles · 120m Focus · 30m Rest",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = { handleBack() },
                        modifier = Modifier.testTag("custom_template_back_button")
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (isValid) {
                                val cycles = (1..5).map { index ->
                                    CycleInput(
                                        cycleIndex = index,
                                        focusMinutes = cycleFocusMinutes[index - 1],
                                        restMinutes = if (index == 5) 0 else cycleRestMinutes[index - 1]
                                    )
                                }
                                onSaveTemplate(templateName.trim(), cycles)
                            }
                        },
                        enabled = isValid,
                        modifier = Modifier.testTag("save_custom_template_button")
                    ) {
                        Icon(
                            Icons.Default.Save,
                            contentDescription = "Save Template",
                            tint = if (isValid) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            // Live Balance Validation Footer Bar
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Running Totals Meter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Focus Indicator
                        val focusColor = if (focusSum == 120) Color(0xFF2E7D32) else Color(0xFFD81B60)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(focusColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Focus: $focusSum/120 min",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = focusColor
                            )
                        }

                        // Rest Indicator
                        val restColor = if (restSum == 30) Color(0xFF2E7D32) else Color(0xFF0097A7)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(restColor)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Rest: $restSum/30 min",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = restColor
                            )
                        }

                        // Total Indicator
                        val totalColor = if (totalSum == 150) Color(0xFF2E7D32) else MaterialTheme.colorScheme.error
                        Text(
                            text = "Total: $totalSum/150 min",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = totalColor
                        )
                    }

                    if (!isValid) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (focusSum != 120) "Focus must total exactly 120 min (currently $focusSum min)"
                                else if (restSum != 30) "Rest must total exactly 30 min (currently $restSum min)"
                                else "Template name cannot be empty",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            val cycles = (1..5).map { index ->
                                CycleInput(
                                    cycleIndex = index,
                                    focusMinutes = cycleFocusMinutes[index - 1],
                                    restMinutes = if (index == 5) 0 else cycleRestMinutes[index - 1]
                                )
                            }
                            onSaveTemplate(templateName.trim(), cycles)
                        },
                        enabled = isValid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_and_use_template_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Save Template (150 min)")
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Template Name Input
            item {
                OutlinedTextField(
                    value = templateName,
                    onValueChange = { templateName = it },
                    label = { Text("Template Name") },
                    placeholder = { Text("e.g. Deep Sprint 150") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("template_name_input"),
                    shape = RoundedCornerShape(12.dp)
                )
            }

            // 5 Cycle Cards
            items(5) { index ->
                val cycleNumber = index + 1
                val isLastCycle = cycleNumber == 5

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Cycle $cycleNumber",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.surface
                            ) {
                                Text(
                                    text = "${cycleFocusMinutes[index] + if (isLastCycle) 0 else cycleRestMinutes[index]} min total",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Focus Minutes Adjuster
                        IntervalAdjusterRow(
                            label = "Focus Interval",
                            minutes = cycleFocusMinutes[index],
                            color = Color(0xFFD81B60),
                            onMinus = {
                                if (cycleFocusMinutes[index] > 1) {
                                    cycleFocusMinutes[index] = cycleFocusMinutes[index] - 1
                                }
                            },
                            onPlus = {
                                cycleFocusMinutes[index] = cycleFocusMinutes[index] + 1
                            }
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Rest Minutes Adjuster
                        if (isLastCycle) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Rest Interval",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.outline
                                )
                                Text(
                                    text = "0 min (Session concludes)",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        } else {
                            IntervalAdjusterRow(
                                label = "Rest Interval",
                                minutes = cycleRestMinutes[index],
                                color = Color(0xFF0097A7),
                                onMinus = {
                                    if (cycleRestMinutes[index] > 0) {
                                        cycleRestMinutes[index] = cycleRestMinutes[index] - 1
                                    }
                                },
                                onPlus = {
                                    cycleRestMinutes[index] = cycleRestMinutes[index] + 1
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Discard Unsaved Changes Dialog
    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Discard Template Changes?") },
            text = {
                Text("You have unsaved cycle duration modifications. Are you sure you want to discard them?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDiscardDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Continue Editing")
                }
            }
        )
    }
}

/**
 * Increment / Decrement Stepper row for adjusting interval minutes.
 */
@Composable
private fun IntervalAdjusterRow(
    label: String,
    minutes: Int,
    color: Color,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onMinus,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Icon(Icons.Default.Remove, contentDescription = "Decrease", modifier = Modifier.size(16.dp))
            }

            Surface(
                shape = RoundedCornerShape(8.dp),
                color = color.copy(alpha = 0.12f),
                modifier = Modifier.width(56.dp)
            ) {
                Text(
                    text = "${minutes}m",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = color,
                    modifier = Modifier.padding(vertical = 4.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }

            IconButton(
                onClick = onPlus,
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Increase", modifier = Modifier.size(16.dp))
            }
        }
    }
}
