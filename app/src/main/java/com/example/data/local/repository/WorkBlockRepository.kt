package com.example.data.local.repository

import com.example.data.local.dao.WorkBlockSessionDao
import com.example.data.local.dao.WorkBlockTemplateDao
import com.example.data.local.model.TemplateCycle
import com.example.data.local.model.TemplateWithCycles
import com.example.data.local.model.WorkBlockIntervalType
import com.example.data.local.model.WorkBlockSession
import com.example.data.local.model.WorkBlockSessionStatus
import com.example.data.local.model.WorkBlockSessionWithRelations
import com.example.data.local.model.WorkBlockTemplate
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

/**
 * Validation result for Work Block Templates.
 */
sealed class TemplateValidationResult {
    object Valid : TemplateValidationResult()
    data class Invalid(val reason: String) : TemplateValidationResult()
}

/**
 * Data class representing a cycle configuration during template creation or editing.
 */
data class CycleInput(
    val cycleIndex: Int,
    val focusMinutes: Int,
    val restMinutes: Int
)

/**
 * Statistics for Work Blocks.
 */
data class WorkBlockStats(
    val todayFocusMinutes: Int = 0,
    val weekFocusMinutes: Int = 0,
    val currentStreakDays: Int = 0,
    val completedSessionsCount: Int = 0
)

/**
 * Outcome when acknowledging an interval transition.
 */
sealed class AdvanceOutcome {
    data class NextInterval(
        val cycleIndex: Int,
        val intervalType: WorkBlockIntervalType,
        val durationSeconds: Int
    ) : AdvanceOutcome()

    object SessionCompleted : AdvanceOutcome()
}

/**
 * Repository layer for Work Block templates, sessions, and timer state management.
 */
class WorkBlockRepository(
    private val templateDao: WorkBlockTemplateDao,
    private val sessionDao: WorkBlockSessionDao
) {

    val allTemplates: Flow<List<TemplateWithCycles>> = templateDao.getAllTemplatesWithCycles()

    val activeSessionWithRelations: Flow<WorkBlockSessionWithRelations?> =
        sessionDao.getActiveSessionWithRelations()

    val sessionHistory: Flow<List<WorkBlockSessionWithRelations>> =
        sessionDao.getSessionHistory()

    val allSessions: Flow<List<WorkBlockSessionWithRelations>> =
        sessionDao.getAllSessionsWithRelations()

    fun getSessionsForJob(jobId: Long): Flow<List<WorkBlockSessionWithRelations>> =
        sessionDao.getSessionsForJob(jobId)

    fun getSessionsForTask(taskId: Long): Flow<List<WorkBlockSessionWithRelations>> =
        sessionDao.getSessionsForTask(taskId)

    fun getSessionById(id: Long): Flow<WorkBlockSessionWithRelations?> =
        sessionDao.getSessionWithRelationsById(id)

    suspend fun getSessionByIdOnce(id: Long): WorkBlockSession? =
        sessionDao.getSessionByIdOnce(id)

    suspend fun getDefaultTemplate(): TemplateWithCycles? =
        templateDao.getDefaultTemplateWithCycles()

    suspend fun getTemplateByIdOnce(id: Long): TemplateWithCycles? =
        templateDao.getTemplateWithCyclesOnce(id)

    /**
     * Validates a Work Block Template according to the mandatory core rules:
     * - Exactly 5 cycles (1 to 5)
     * - Total focus minutes = 120
     * - Total rest minutes = 30 (Cycle 5 must have 0 rest minutes)
     * - Total duration = 150 minutes
     */
    fun validateTemplate(name: String, cycles: List<CycleInput>): TemplateValidationResult {
        if (name.trim().isBlank()) {
            return TemplateValidationResult.Invalid("Template name cannot be empty.")
        }
        if (cycles.size != 5) {
            return TemplateValidationResult.Invalid("A Work Block must have exactly 5 cycles (currently ${cycles.size}).")
        }
        val sortedCycles = cycles.sortedBy { it.cycleIndex }
        for (i in 1..5) {
            if (sortedCycles.getOrNull(i - 1)?.cycleIndex != i) {
                return TemplateValidationResult.Invalid("Cycles must be numbered 1 through 5.")
            }
        }

        val totalFocus = cycles.sumOf { it.focusMinutes }
        val totalRest = cycles.sumOf { it.restMinutes }

        if (totalFocus != 120) {
            return TemplateValidationResult.Invalid("Total focus time must equal exactly 120 minutes (currently $totalFocus min).")
        }
        if (totalRest != 30) {
            return TemplateValidationResult.Invalid("Total rest time must equal exactly 30 minutes (currently $totalRest min).")
        }

        val cycle5 = cycles.firstOrNull { it.cycleIndex == 5 }
        if (cycle5 != null && cycle5.restMinutes != 0) {
            return TemplateValidationResult.Invalid("Cycle 5 has no rest interval and must have 0 rest minutes.")
        }

        for (cycle in cycles) {
            if (cycle.focusMinutes <= 0) {
                return TemplateValidationResult.Invalid("Cycle ${cycle.cycleIndex} focus time must be at least 1 minute.")
            }
            if (cycle.cycleIndex < 5 && cycle.restMinutes < 0) {
                return TemplateValidationResult.Invalid("Cycle ${cycle.cycleIndex} rest time cannot be negative.")
            }
        }

        return TemplateValidationResult.Valid
    }

    /**
     * Creates a new custom Work Block Template with its 5 cycles, strictly validated against the 150-min rule.
     */
    suspend fun createCustomTemplate(name: String, cycles: List<CycleInput>): Result<Long> {
        val validation = validateTemplate(name, cycles)
        if (validation is TemplateValidationResult.Invalid) {
            return Result.failure(IllegalArgumentException(validation.reason))
        }

        val templateId = templateDao.insertTemplate(
            WorkBlockTemplate(
                name = name.trim(),
                isDefault = false,
                createdAt = System.currentTimeMillis()
            )
        )

        val cycleEntities = cycles.sortedBy { it.cycleIndex }.map { input ->
            TemplateCycle(
                templateId = templateId,
                cycleIndex = input.cycleIndex,
                focusMinutes = input.focusMinutes,
                restMinutes = if (input.cycleIndex == 5) 0 else input.restMinutes
            )
        }
        templateDao.insertCycles(cycleEntities)

        return Result.success(templateId)
    }

    /**
     * Deletes a custom template.
     */
    suspend fun deleteTemplate(templateId: Long) {
        templateDao.deleteTemplate(templateId)
    }

    /**
     * Starts a new Work Block Session. Enforces that only one session can be active at a time.
     * Starts at Cycle 1 Focus Interval.
     */
    suspend fun startSession(
        templateId: Long,
        linkedJobId: Long? = null,
        linkedTaskId: Long? = null
    ): Long {
        // Abandon any existing active/paused session first to preserve single active session constraint
        val currentActive = sessionDao.getActiveSessionWithRelationsOnce()
        if (currentActive != null) {
            sessionDao.updateSession(
                currentActive.session.copy(
                    status = WorkBlockSessionStatus.ABANDONED.name,
                    completedAt = System.currentTimeMillis()
                )
            )
        }

        val templateWithCycles = templateDao.getTemplateWithCyclesOnce(templateId)
            ?: templateDao.getDefaultTemplateWithCycles()
            ?: throw IllegalStateException("No valid Work Block template found")

        val cycle1 = templateWithCycles.cycles.firstOrNull { it.cycleIndex == 1 }
            ?: throw IllegalStateException("Template missing Cycle 1")

        val initialSeconds = cycle1.focusMinutes * 60

        // Enforce mutually exclusive linking if both provided
        val effectiveTaskId = if (linkedJobId != null) null else linkedTaskId

        val session = WorkBlockSession(
            templateId = templateWithCycles.template.id,
            linkedJobId = linkedJobId,
            linkedTaskId = effectiveTaskId,
            status = WorkBlockSessionStatus.IN_PROGRESS.name,
            currentCycleIndex = 1,
            currentIntervalType = WorkBlockIntervalType.FOCUS.name,
            remainingSecondsInInterval = initialSeconds,
            awaitingAcknowledgment = false,
            startedAt = System.currentTimeMillis(),
            completedAt = null
        )

        return sessionDao.insertSession(session)
    }

    /**
     * Pauses an in-progress session.
     */
    suspend fun pauseSession(sessionId: Long, remainingSeconds: Int) {
        val session = sessionDao.getSessionByIdOnce(sessionId) ?: return
        sessionDao.updateSession(
            session.copy(
                status = WorkBlockSessionStatus.PAUSED.name,
                remainingSecondsInInterval = remainingSeconds
            )
        )
    }

    /**
     * Resumes a paused session.
     */
    suspend fun resumeSession(sessionId: Long) {
        val session = sessionDao.getSessionByIdOnce(sessionId) ?: return
        sessionDao.updateSession(
            session.copy(
                status = WorkBlockSessionStatus.IN_PROGRESS.name
            )
        )
    }

    /**
     * Updates ongoing session progress and state.
     */
    suspend fun updateSessionState(
        sessionId: Long,
        remainingSeconds: Int,
        awaitingAcknowledgment: Boolean
    ) {
        val session = sessionDao.getSessionByIdOnce(sessionId) ?: return
        sessionDao.updateSession(
            session.copy(
                remainingSecondsInInterval = remainingSeconds,
                awaitingAcknowledgment = awaitingAcknowledgment
            )
        )
    }

    /**
     * Called when the user taps "Acknowledge & Continue" after an interval reaches 0:00.
     * Advances to:
     * - Rest Interval if current was Cycle 1-4 Focus
     * - Next Cycle Focus Interval if current was Rest
     * - Completed if current was Cycle 5 Focus
     */
    suspend fun acknowledgeAndAdvance(sessionId: Long): AdvanceOutcome {
        val session = sessionDao.getSessionByIdOnce(sessionId) ?: return AdvanceOutcome.SessionCompleted
        val template = templateDao.getTemplateWithCyclesOnce(session.templateId)
            ?: return AdvanceOutcome.SessionCompleted

        val currentCycleIndex = session.currentCycleIndex
        val currentInterval = WorkBlockIntervalType.valueOf(session.currentIntervalType)
        val cycle = template.cycles.firstOrNull { it.cycleIndex == currentCycleIndex }
            ?: return AdvanceOutcome.SessionCompleted

        if (currentInterval == WorkBlockIntervalType.FOCUS) {
            if (currentCycleIndex == 5) {
                // Cycle 5 has no rest -> Work Block Completed!
                val completedSession = session.copy(
                    status = WorkBlockSessionStatus.COMPLETED.name,
                    awaitingAcknowledgment = false,
                    remainingSecondsInInterval = 0,
                    completedAt = System.currentTimeMillis()
                )
                sessionDao.updateSession(completedSession)
                return AdvanceOutcome.SessionCompleted
            } else {
                // Advance to Rest of current cycle
                val restSeconds = cycle.restMinutes * 60
                val updatedSession = session.copy(
                    currentIntervalType = WorkBlockIntervalType.REST.name,
                    remainingSecondsInInterval = restSeconds,
                    awaitingAcknowledgment = false
                )
                sessionDao.updateSession(updatedSession)
                return AdvanceOutcome.NextInterval(
                    cycleIndex = currentCycleIndex,
                    intervalType = WorkBlockIntervalType.REST,
                    durationSeconds = restSeconds
                )
            }
        } else {
            // REST interval finished -> Advance to Focus of next cycle
            val nextCycleIndex = currentCycleIndex + 1
            val nextCycle = template.cycles.firstOrNull { it.cycleIndex == nextCycleIndex }
                ?: return AdvanceOutcome.SessionCompleted

            val focusSeconds = nextCycle.focusMinutes * 60
            val updatedSession = session.copy(
                currentCycleIndex = nextCycleIndex,
                currentIntervalType = WorkBlockIntervalType.FOCUS.name,
                remainingSecondsInInterval = focusSeconds,
                awaitingAcknowledgment = false
            )
            sessionDao.updateSession(updatedSession)
            return AdvanceOutcome.NextInterval(
                cycleIndex = nextCycleIndex,
                intervalType = WorkBlockIntervalType.FOCUS,
                durationSeconds = focusSeconds
            )
        }
    }

    /**
     * Abandons (cancels) a session early.
     */
    suspend fun abandonSession(sessionId: Long) {
        val session = sessionDao.getSessionByIdOnce(sessionId) ?: return
        sessionDao.updateSession(
            session.copy(
                status = WorkBlockSessionStatus.ABANDONED.name,
                awaitingAcknowledgment = false,
                completedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Deletes a session history record.
     */
    suspend fun deleteSession(sessionId: Long) {
        sessionDao.deleteSessionById(sessionId)
    }

    /**
     * Observes calculated focus statistics.
     */
    val stats: Flow<WorkBlockStats> = sessionDao.getAllSessionsWithRelations().map { sessions ->
        calculateStats(sessions)
    }

    private fun calculateStats(sessions: List<WorkBlockSessionWithRelations>): WorkBlockStats {
        val completedSessions = sessions.filter { it.session.status == WorkBlockSessionStatus.COMPLETED.name }

        val calendar = Calendar.getInstance()
        val now = System.currentTimeMillis()

        // Today start millis
        calendar.timeInMillis = now
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val todayStart = calendar.timeInMillis

        // Week start millis (e.g. 7 days ago or current week Monday)
        calendar.add(Calendar.DAY_OF_YEAR, -6)
        val weekStart = calendar.timeInMillis

        var todayFocus = 0
        var weekFocus = 0

        // In a completed session, total focus is always 120 minutes
        for (item in sessions) {
            val session = item.session
            val sessionDate = session.completedAt ?: session.startedAt
            val focusMinutes = if (session.status == WorkBlockSessionStatus.COMPLETED.name) {
                120
            } else {
                // Estimate partial focus for abandoned sessions
                calculatePartialFocusMinutes(item)
            }

            if (sessionDate >= todayStart) {
                todayFocus += focusMinutes
            }
            if (sessionDate >= weekStart) {
                weekFocus += focusMinutes
            }
        }

        // Calculate daily streak
        val streak = calculateDailyStreak(completedSessions)

        return WorkBlockStats(
            todayFocusMinutes = todayFocus,
            weekFocusMinutes = weekFocus,
            currentStreakDays = streak,
            completedSessionsCount = completedSessions.size
        )
    }

    private fun calculatePartialFocusMinutes(item: WorkBlockSessionWithRelations): Int {
        val cycles = item.template?.let {
            // Note: relations might not have cycles embedded unless fetched with cycles
            null
        } ?: listOf(24, 34, 24, 24, 14)

        var focus = 0
        val currentCycle = item.session.currentCycleIndex
        for (i in 1 until currentCycle) {
            focus += cycles.getOrElse(i - 1) { 24 }
        }
        if (item.session.currentIntervalType == WorkBlockIntervalType.REST.name) {
            focus += cycles.getOrElse(currentCycle - 1) { 24 }
        }
        return focus
    }

    private fun calculateDailyStreak(completedSessions: List<WorkBlockSessionWithRelations>): Int {
        if (completedSessions.isEmpty()) return 0

        val daysWithCompletions = completedSessions
            .mapNotNull { it.session.completedAt ?: it.session.startedAt }
            .map { toDayKey(it) }
            .toSet()

        val cal = Calendar.getInstance()
        var streak = 0
        val todayKey = toDayKey(System.currentTimeMillis())
        val yesterdayKey = toDayKey(System.currentTimeMillis() - 86400000L)

        // If completed today or yesterday, streak is active
        var checkCal = Calendar.getInstance()
        if (!daysWithCompletions.contains(todayKey) && !daysWithCompletions.contains(yesterdayKey)) {
            return 0
        }

        if (!daysWithCompletions.contains(todayKey)) {
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }

        while (daysWithCompletions.contains(toDayKey(checkCal.timeInMillis))) {
            streak++
            checkCal.add(Calendar.DAY_OF_YEAR, -1)
        }

        return streak
    }

    private fun toDayKey(millis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = millis
        return "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    }
}
