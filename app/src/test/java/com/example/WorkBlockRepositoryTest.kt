package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.model.WorkBlockIntervalType
import com.example.data.local.model.WorkBlockSessionStatus
import com.example.data.local.repository.AdvanceOutcome
import com.example.data.local.repository.CycleInput
import com.example.data.local.repository.TemplateValidationResult
import com.example.data.local.repository.WorkBlockRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WorkBlockRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: WorkBlockRepository

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = WorkBlockRepository(db.workBlockTemplateDao(), db.workBlockSessionDao())
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun `validate standard 5-cycle template passes`() {
        val cycles = listOf(
            CycleInput(1, 24, 7),
            CycleInput(2, 34, 7),
            CycleInput(3, 24, 6),
            CycleInput(4, 24, 10),
            CycleInput(5, 14, 0)
        )
        val result = repository.validateTemplate("OneT Work Block", cycles)
        assertTrue(result is TemplateValidationResult.Valid)
    }

    @Test
    fun `validate template fails when focus sum is not 120`() {
        val cycles = listOf(
            CycleInput(1, 20, 7),
            CycleInput(2, 34, 7),
            CycleInput(3, 24, 6),
            CycleInput(4, 24, 10),
            CycleInput(5, 14, 0)
        )
        val result = repository.validateTemplate("Invalid Focus", cycles)
        assertTrue(result is TemplateValidationResult.Invalid)
    }

    @Test
    fun `validate template fails when rest sum is not 30`() {
        val cycles = listOf(
            CycleInput(1, 24, 5),
            CycleInput(2, 34, 7),
            CycleInput(3, 24, 6),
            CycleInput(4, 24, 10),
            CycleInput(5, 14, 0)
        )
        val result = repository.validateTemplate("Invalid Rest", cycles)
        assertTrue(result is TemplateValidationResult.Invalid)
    }

    @Test
    fun `validate template fails when cycle 5 has rest time`() {
        val cycles = listOf(
            CycleInput(1, 24, 6),
            CycleInput(2, 34, 7),
            CycleInput(3, 24, 6),
            CycleInput(4, 24, 6),
            CycleInput(5, 14, 5)
        )
        val result = repository.validateTemplate("Invalid Cycle 5 Rest", cycles)
        assertTrue(result is TemplateValidationResult.Invalid)
    }

    @Test
    fun `start session and acknowledge progression across cycles`() = runBlocking {
        val cycles = listOf(
            CycleInput(1, 24, 7),
            CycleInput(2, 34, 7),
            CycleInput(3, 24, 6),
            CycleInput(4, 24, 10),
            CycleInput(5, 14, 0)
        )
        val templateId = repository.createCustomTemplate("Test Template", cycles).getOrThrow()
        val sessionId = repository.startSession(templateId)

        var session = repository.getSessionByIdOnce(sessionId)!!
        assertEquals(1, session.currentCycleIndex)
        assertEquals(WorkBlockIntervalType.FOCUS.name, session.currentIntervalType)
        assertEquals(WorkBlockSessionStatus.IN_PROGRESS.name, session.status)

        // Advance 1: Cycle 1 Focus -> Cycle 1 Rest
        val advance1 = repository.acknowledgeAndAdvance(sessionId)
        assertTrue(advance1 is AdvanceOutcome.NextInterval)
        val next1 = advance1 as AdvanceOutcome.NextInterval
        assertEquals(1, next1.cycleIndex)
        assertEquals(WorkBlockIntervalType.REST, next1.intervalType)

        // Advance 2: Cycle 1 Rest -> Cycle 2 Focus
        val advance2 = repository.acknowledgeAndAdvance(sessionId)
        assertTrue(advance2 is AdvanceOutcome.NextInterval)
        val next2 = advance2 as AdvanceOutcome.NextInterval
        assertEquals(2, next2.cycleIndex)
        assertEquals(WorkBlockIntervalType.FOCUS, next2.intervalType)

        // Fast forward through cycles 2, 3, 4
        repository.acknowledgeAndAdvance(sessionId) // 2 Rest
        repository.acknowledgeAndAdvance(sessionId) // 3 Focus
        repository.acknowledgeAndAdvance(sessionId) // 3 Rest
        repository.acknowledgeAndAdvance(sessionId) // 4 Focus
        repository.acknowledgeAndAdvance(sessionId) // 4 Rest
        repository.acknowledgeAndAdvance(sessionId) // 5 Focus

        session = repository.getSessionByIdOnce(sessionId)!!
        assertEquals(5, session.currentCycleIndex)
        assertEquals(WorkBlockIntervalType.FOCUS.name, session.currentIntervalType)

        // Advance 9: Cycle 5 Focus finished -> Session Completed!
        val advanceFinal = repository.acknowledgeAndAdvance(sessionId)
        assertEquals(AdvanceOutcome.SessionCompleted, advanceFinal)

        session = repository.getSessionByIdOnce(sessionId)!!
        assertEquals(WorkBlockSessionStatus.COMPLETED.name, session.status)
    }
}
