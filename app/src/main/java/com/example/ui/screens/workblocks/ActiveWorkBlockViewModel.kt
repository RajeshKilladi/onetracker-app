package com.example.ui.screens.workblocks

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.model.JobEntity
import com.example.data.local.model.TaskEntity
import com.example.data.local.model.TemplateWithCycles
import com.example.data.local.model.WorkBlockIntervalType
import com.example.data.local.model.WorkBlockSession
import com.example.data.local.model.WorkBlockSessionStatus
import com.example.data.local.model.WorkBlockSessionWithRelations
import com.example.data.local.repository.AdvanceOutcome
import com.example.data.local.repository.WorkBlockRepository
import com.example.service.WorkBlockTimerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

/**
 * UI State for Active Focus Mode screen.
 */
data class ActiveWorkBlockUiState(
    val sessionWithRelations: WorkBlockSessionWithRelations? = null,
    val templateWithCycles: TemplateWithCycles? = null,
    val currentCycleIndex: Int = 1,
    val currentIntervalType: WorkBlockIntervalType = WorkBlockIntervalType.FOCUS,
    val remainingSeconds: Int = 24 * 60,
    val totalSecondsInInterval: Int = 24 * 60,
    val status: WorkBlockSessionStatus = WorkBlockSessionStatus.IN_PROGRESS,
    val awaitingAcknowledgment: Boolean = false,
    val burnInRandomOffsetFractionX: Float = 0.5f,
    val burnInRandomOffsetFractionY: Float = 0.5f,
    val lastBurnInRepositionSeconds: Int = -1,
    val isFinished: Boolean = false
)

/**
 * ViewModel for Active Focus Mode (Immersive Screen).
 * Coordinates countdown state, interval acknowledging, OLED burn-in prevention random offsets,
 * and foreground service lifecycle.
 */
class ActiveWorkBlockViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: WorkBlockRepository
    private val app = application

    private val _burnInFraction = MutableStateFlow(Pair(0.5f, 0.5f))
    private var lastBurnInRepositionSecondMark = -1

    init {
        val db = AppDatabase.getInstance(application)
        repository = WorkBlockRepository(db.workBlockTemplateDao(), db.workBlockSessionDao())
    }

    val activeSession: StateFlow<WorkBlockSessionWithRelations?> =
        repository.activeSessionWithRelations.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = null
        )

    val allTemplates: StateFlow<List<TemplateWithCycles>> =
        repository.allTemplates.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val uiState: StateFlow<ActiveWorkBlockUiState> =
        combine(
            repository.activeSessionWithRelations,
            repository.allTemplates,
            _burnInFraction
        ) { activeSessionRel, templates, burnInPos ->
            if (activeSessionRel == null) {
                ActiveWorkBlockUiState(
                    sessionWithRelations = null,
                    templateWithCycles = null,
                    isFinished = true
                )
            } else {
                val session = activeSessionRel.session
                val template = templates.firstOrNull { it.template.id == session.templateId }
                    ?: activeSessionRel.template?.let { tmpl ->
                        templates.firstOrNull { it.template.id == tmpl.id }
                    }

                val intervalType = try {
                    WorkBlockIntervalType.valueOf(session.currentIntervalType)
                } catch (_: Exception) {
                    WorkBlockIntervalType.FOCUS
                }

                val cycle = template?.cycles?.firstOrNull { it.cycleIndex == session.currentCycleIndex }
                val totalSeconds = if (intervalType == WorkBlockIntervalType.FOCUS) {
                    (cycle?.focusMinutes ?: 24) * 60
                } else {
                    (cycle?.restMinutes ?: 7) * 60
                }

                val status = try {
                    WorkBlockSessionStatus.valueOf(session.status)
                } catch (_: Exception) {
                    WorkBlockSessionStatus.IN_PROGRESS
                }

                // Check 60-second burn-in reposition trigger
                checkAndTriggerBurnInReposition(session.remainingSecondsInInterval, totalSeconds)

                ActiveWorkBlockUiState(
                    sessionWithRelations = activeSessionRel,
                    templateWithCycles = template,
                    currentCycleIndex = session.currentCycleIndex,
                    currentIntervalType = intervalType,
                    remainingSeconds = session.remainingSecondsInInterval,
                    totalSecondsInInterval = if (totalSeconds > 0) totalSeconds else 1,
                    status = status,
                    awaitingAcknowledgment = session.awaitingAcknowledgment,
                    burnInRandomOffsetFractionX = burnInPos.first,
                    burnInRandomOffsetFractionY = burnInPos.second,
                    isFinished = status == WorkBlockSessionStatus.COMPLETED || status == WorkBlockSessionStatus.ABANDONED
                )
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ActiveWorkBlockUiState()
        )

    /**
     * Checks if 60 seconds of interval time have elapsed since the last reposition,
     * and generates a new random normalized position (0.15f to 0.85f).
     */
    private fun checkAndTriggerBurnInReposition(remainingSeconds: Int, totalSeconds: Int) {
        val elapsedSeconds = (totalSeconds - remainingSeconds).coerceAtLeast(0)
        val current60sBlock = elapsedSeconds / 60
        if (current60sBlock != lastBurnInRepositionSecondMark) {
            lastBurnInRepositionSecondMark = current60sBlock
            // Generate random fraction avoiding extreme screen edges
            val newX = Random.nextFloat() * 0.7f + 0.15f // 0.15f to 0.85f
            val newY = Random.nextFloat() * 0.7f + 0.15f // 0.15f to 0.85f
            _burnInFraction.value = Pair(newX, newY)
        }
    }

    /**
     * Starts a new Work Block session and foreground countdown service.
     */
    fun startNewSession(
        templateId: Long,
        linkedJobId: Long? = null,
        linkedTaskId: Long? = null,
        onStarted: (sessionId: Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val sessionId = repository.startSession(templateId, linkedJobId, linkedTaskId)
            lastBurnInRepositionSecondMark = 0
            _burnInFraction.value = Pair(0.5f, 0.5f)
            WorkBlockTimerService.startSession(app, sessionId)
            onStarted(sessionId)
        }
    }

    /**
     * Toggles Play / Pause for the active session.
     */
    fun togglePlayPause() {
        val session = uiState.value.sessionWithRelations?.session ?: return
        if (session.status == WorkBlockSessionStatus.IN_PROGRESS.name) {
            WorkBlockTimerService.pauseSession(app)
        } else if (session.status == WorkBlockSessionStatus.PAUSED.name) {
            WorkBlockTimerService.resumeSession(app)
        }
    }

    /**
     * Acknowledges the interval completion (e.g. from the prominent "Acknowledge & Continue" UI button).
     */
    fun acknowledgeAndContinue() {
        lastBurnInRepositionSecondMark = 0
        _burnInFraction.value = Pair(0.5f, 0.5f)
        WorkBlockTimerService.acknowledgeInterval(app)
    }

    /**
     * Abandons (cancels) the session early.
     */
    fun abandonSession(onAbandoned: () -> Unit = {}) {
        val session = uiState.value.sessionWithRelations?.session
        if (session != null) {
            WorkBlockTimerService.abandonSession(app)
        }
        onAbandoned()
    }
}
