package com.example.ui.screens.workblocks

import android.app.Activity
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.example.data.local.model.WorkBlockIntervalType
import com.example.data.local.model.WorkBlockSessionStatus
import kotlin.math.roundToInt

// Dark "Candy" Aesthetic Palette
private val BackgroundNearBlack = Color(0xFF0D0D12)
private val FocusAccentMagenta = Color(0xFFFF2E88)
private val FocusAccentCyan = Color(0xFF2EE6FF)
private val RestAccentCyan = Color(0xFF2EE6FF)
private val RestAccentGreen = Color(0xFF06D6A0)
private val CompletedAccentGreen = Color(0xFF3DDC84)
private val NotStartedNeutralGrey = Color(0xFF4A4A52)
private val CardSurfaceDark = Color(0xFF16161F)

/**
 * Screen 3: Active Focus Mode (Immersive Full-Screen Countdown).
 */
@Composable
fun ActiveWorkBlockScreen(
    uiState: ActiveWorkBlockUiState,
    onTogglePlayPause: () -> Unit,
    onAcknowledgeAndContinue: () -> Unit,
    onAbandonSession: () -> Unit,
    onSessionFinished: () -> Unit
) {
    val context = LocalContext.current
    var showAbandonConfirmDialog by remember { mutableStateOf(false) }

    // Immersive Mode Controller
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        if (window != null) {
            val insetsController = WindowCompat.getInsetsController(window, window.decorView)
            insetsController.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            insetsController.hide(WindowInsetsCompat.Type.systemBars())
        }

        onDispose {
            val win = (context as? Activity)?.window
            if (win != null) {
                val insetsController = WindowCompat.getInsetsController(win, win.decorView)
                insetsController.show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }

    // Navigate back to history when finished or completed
    LaunchedEffect(uiState.isFinished) {
        if (uiState.isFinished) {
            onSessionFinished()
        }
    }

    BackHandler {
        showAbandonConfirmDialog = true
    }

    val currentInterval = uiState.currentIntervalType
    val currentCycle = uiState.currentCycleIndex
    val isPaused = uiState.status == WorkBlockSessionStatus.PAUSED
    val isAwaitingAck = uiState.awaitingAcknowledgment

    val isTimerRunning = uiState.status == WorkBlockSessionStatus.IN_PROGRESS && !isPaused && !uiState.isFinished

    // Keep screen awake while timer is actively running (including overtime), allow normal screen timeout/locking when paused
    DisposableEffect(isTimerRunning) {
        val window = (context as? Activity)?.window
        if (isTimerRunning) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    val activeAccentColor = if (currentInterval == WorkBlockIntervalType.FOCUS) FocusAccentMagenta else RestAccentCyan

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundNearBlack)
            .testTag("active_focus_mode_screen")
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Main Canvas (~92% of height)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.92f)
                    .statusBarsPadding()
            ) {
                Row(
                    modifier = Modifier.fillMaxSize()
                ) {
                    // Left Rail (~18% of width): 5 Cycle Indicator Badges with Focus | Rest splits
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.18f)
                            .padding(vertical = 12.dp, horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LeftCycleRail(
                            currentCycleIndex = currentCycle,
                            currentIntervalType = currentInterval,
                            cycles = uiState.templateWithCycles?.cycles ?: emptyList()
                        )
                    }

                    // Vertical Straight Divider Line between Progress Rail and Timer Canvas (matched to badge stroke thickness & color)
                    Box(
                        modifier = Modifier
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(activeAccentColor.copy(alpha = 0.5f))
                    )

                    // Right Zone (~82% of width): Big Countdown + OLED Burn-In Repositioning
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(0.82f)
                            .padding(12.dp)
                    ) {
                        if (isAwaitingAck) {
                            // Prominent Acknowledge & Continue UI with negative overtime countdown
                            AcknowledgeTransitionView(
                                remainingSeconds = uiState.remainingSeconds,
                                currentCycleIndex = currentCycle,
                                currentIntervalType = currentInterval,
                                isPaused = isPaused,
                                onAcknowledge = onAcknowledgeAndContinue
                            )
                        } else {
                            // Large Countdown with animated smooth OLED burn-in prevention offset
                            BurnInProtectedTimerView(
                                remainingSeconds = uiState.remainingSeconds,
                                currentCycleIndex = currentCycle,
                                currentIntervalType = currentInterval,
                                isPaused = isPaused,
                                activeColor = activeAccentColor,
                                linkedJobTitle = uiState.sessionWithRelations?.linkedJob?.title,
                                linkedTaskTitle = uiState.sessionWithRelations?.linkedTask?.title,
                                burnInFractionX = uiState.burnInRandomOffsetFractionX,
                                burnInFractionY = uiState.burnInRandomOffsetFractionY
                            )
                        }
                    }
                }
            }

            // Horizontal Straight Divider Line between Main Canvas and Bottom Control Bar (matched to badge stroke thickness & color)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(activeAccentColor.copy(alpha = 0.5f))
            )

            // Bottom Control Bar (~8% of height, pinned to bottom above nav bar insets)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.08f)
                    .background(Color(0xFF07070A))
                    .navigationBarsPadding()
                    .padding(horizontal = 24.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Stop / Abandon button
                    IconButton(
                        onClick = { showAbandonConfirmDialog = true },
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .testTag("control_stop_session_button")
                    ) {
                        Icon(
                            Icons.Default.Stop,
                            contentDescription = "Stop Work Block",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    // Session title / template name
                    Text(
                        text = uiState.templateWithCycles?.template?.name ?: "OneT Work Block",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White.copy(alpha = 0.6f)
                    )

                    // Play / Pause toggle
                    IconButton(
                        onClick = onTogglePlayPause,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(activeAccentColor.copy(alpha = 0.2f))
                            .border(1.dp, activeAccentColor, CircleShape)
                            .testTag("control_play_pause_button")
                    ) {
                        Icon(
                            imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (isPaused) "Resume" else "Pause",
                            tint = activeAccentColor,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }

    // Abandon Confirmation Dialog
    if (showAbandonConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showAbandonConfirmDialog = false },
            title = { Text("End Work Block Session?") },
            text = {
                Text("Ending early will mark this session as ABANDONED in your history. Progress made so far will be saved.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showAbandonConfirmDialog = false
                        onAbandonSession()
                    }
                ) {
                    Text("End Session", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAbandonConfirmDialog = false }) {
                    Text("Resume")
                }
            }
        )
    }
}

/**
 * Left Rail with 5 vertical cycle badges.
 * Displays completed status (green tick) or cycle number (1..5), with Focus minutes (FocusAccentMagenta)
 * and Rest minutes (Green) on either side of the vertical line below each circle.
 */
@Composable
private fun LeftCycleRail(
    currentCycleIndex: Int,
    currentIntervalType: WorkBlockIntervalType,
    cycles: List<com.example.data.local.model.TemplateCycle>
) {
    Column(
        modifier = Modifier.fillMaxHeight(),
        verticalArrangement = Arrangement.SpaceBetween,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        for (cycleNum in 1..5) {
            val isCompleted = cycleNum < currentCycleIndex
            val isCurrent = cycleNum == currentCycleIndex

            val badgeColor = when {
                isCompleted -> CompletedAccentGreen
                isCurrent -> if (currentIntervalType == WorkBlockIntervalType.FOCUS) FocusAccentMagenta else RestAccentCyan
                else -> NotStartedNeutralGrey
            }

            val cycleData = cycles.find { it.cycleIndex == cycleNum }
            val focusMinutes = cycleData?.focusMinutes ?: when (cycleNum) {
                1 -> 24
                2 -> 34
                3 -> 24
                4 -> 24
                5 -> 14
                else -> 24
            }
            val restMinutes = cycleData?.restMinutes ?: when (cycleNum) {
                1 -> 7
                2 -> 7
                3 -> 6
                4 -> 10
                5 -> 0
                else -> 0
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                // Cycle Circle Badge
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            if (isCurrent) badgeColor.copy(alpha = 0.25f)
                            else if (isCompleted) badgeColor.copy(alpha = 0.2f)
                            else Color.Transparent
                        )
                        .border(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = badgeColor,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "Completed",
                            tint = CompletedAccentGreen,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text(
                            text = "$cycleNum",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isCurrent) badgeColor else NotStartedNeutralGrey
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Focus (FocusAccentMagenta) | Line | Rest (Green) interval duration indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "$focusMinutes",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isCompleted) CompletedAccentGreen.copy(alpha = 0.8f) else FocusAccentMagenta
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(
                                if (isCompleted) CompletedAccentGreen.copy(alpha = 0.5f)
                                else if (isCurrent) badgeColor.copy(alpha = 0.5f)
                                else NotStartedNeutralGrey.copy(alpha = 0.4f)
                            )
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (cycleNum == 5 && restMinutes == 0) "-" else "$restMinutes",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        color = if (isCompleted) CompletedAccentGreen.copy(alpha = 0.8f) else RestAccentGreen
                    )
                }
            }
        }
    }
}

/**
 * Right zone displaying the large countdown timer with smooth OLED burn-in prevention random repositioning.
 */
@Composable
private fun BurnInProtectedTimerView(
    remainingSeconds: Int,
    currentCycleIndex: Int,
    currentIntervalType: WorkBlockIntervalType,
    isPaused: Boolean,
    activeColor: Color,
    linkedJobTitle: String?,
    linkedTaskTitle: String?,
    burnInFractionX: Float,
    burnInFractionY: Float
) {
    val timeFormatted = com.example.service.formatWorkBlockTime(remainingSeconds)

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val maxWidthPx = constraints.maxWidth.toFloat()
        val maxHeightPx = constraints.maxHeight.toFloat()

        // Calculate animated target offset bounded safely within the right zone
        // Leaving 20% margin to prevent clipping
        val targetOffsetX = (maxWidthPx * (burnInFractionX - 0.5f) * 0.35f)
        val targetOffsetY = (maxHeightPx * (burnInFractionY - 0.5f) * 0.35f)

        val animatedOffset by animateOffsetAsState(
            targetValue = Offset(targetOffsetX, targetOffsetY),
            animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            label = "BurnInTimerOffset"
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .offset {
                    IntOffset(
                        animatedOffset.x.roundToInt(),
                        animatedOffset.y.roundToInt()
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(16.dp)
            ) {
                // Interval badge (FOCUS or REST)
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = activeColor.copy(alpha = 0.15f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, activeColor)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (currentIntervalType == WorkBlockIntervalType.FOCUS) "FOCUS INTERVAL" else "REST INTERVAL",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 2.sp
                            ),
                            color = activeColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Huge Bold Countdown Timer (supports negative overtime)
                Text(
                    text = timeFormatted,
                    fontSize = 68.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = if (isPaused) activeColor.copy(alpha = 0.5f) else Color.White,
                    letterSpacing = 2.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Cycle X of 5 Subtitle
                Text(
                    text = "Cycle $currentCycleIndex of 5",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = Color.White.copy(alpha = 0.7f)
                )

                if (isPaused) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFFB703).copy(alpha = 0.2f),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFFFB703))
                    ) {
                        Text(
                            text = "PAUSED",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFFB703),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
                }

                // Linked Deliverable / Task Pill
                if (linkedJobTitle != null || linkedTaskTitle != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (linkedJobTitle != null) Icons.Default.Work else Icons.AutoMirrored.Filled.Assignment,
                                contentDescription = null,
                                tint = activeColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = linkedJobTitle ?: linkedTaskTitle ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f),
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

/**
 * View displayed when interval reaches 0:00, showing real-time negative overtime countdown
 * and a prominent pulsing "Acknowledge & Continue" action.
 */
@Composable
private fun AcknowledgeTransitionView(
    remainingSeconds: Int,
    currentCycleIndex: Int,
    currentIntervalType: WorkBlockIntervalType,
    isPaused: Boolean,
    onAcknowledge: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "Pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "PulseScale"
    )

    val justCompletedText = if (currentIntervalType == WorkBlockIntervalType.FOCUS) {
        "Cycle $currentCycleIndex Focus Interval Complete!"
    } else {
        "Cycle $currentCycleIndex Rest Interval Complete!"
    }

    val upNextText = if (currentIntervalType == WorkBlockIntervalType.FOCUS) {
        if (currentCycleIndex == 5) {
            "All 5 Cycles Finished! Ready to complete session."
        } else {
            "Up Next: Rest Interval"
        }
    } else {
        "Up Next: Cycle ${currentCycleIndex + 1} Focus Interval"
    }

    val buttonColor = if (currentIntervalType == WorkBlockIntervalType.FOCUS) {
        if (currentCycleIndex == 5) CompletedAccentGreen else RestAccentCyan
    } else {
        FocusAccentMagenta
    }

    val timeFormatted = com.example.service.formatWorkBlockTime(remainingSeconds)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Completion celebration icon
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(buttonColor.copy(alpha = 0.2f))
                .border(2.dp, buttonColor, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = buttonColor,
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = justCompletedText,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = Color.White,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = upNextText,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.8f),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Negative Overtime Timer Display
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isPaused) Color(0xFFFFB703).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.08f),
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (isPaused) Color(0xFFFFB703).copy(alpha = 0.5f) else buttonColor.copy(alpha = 0.5f)
            )
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp)
            ) {
                Text(
                    text = if (isPaused) "AUTO-PAUSED" else "AWAITING ACKNOWLEDGMENT",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp
                    ),
                    color = if (isPaused) Color(0xFFFFB703) else buttonColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = timeFormatted,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Black,
                    fontFamily = FontFamily.Monospace,
                    color = if (isPaused) Color(0xFFFFB703) else Color.White,
                    letterSpacing = 2.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Prominent glowing "Acknowledge & Continue" Button
        Button(
            onClick = onAcknowledge,
            modifier = Modifier
                .scale(if (isPaused) 1.0f else pulseScale)
                .fillMaxWidth(0.9f)
                .height(56.dp)
                .testTag("acknowledge_and_continue_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = buttonColor,
                contentColor = Color.Black
            ),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (currentCycleIndex == 5 && currentIntervalType == WorkBlockIntervalType.FOCUS) "Complete Work Block" else "Acknowledge & Continue",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
