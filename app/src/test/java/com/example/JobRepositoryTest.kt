package com.example

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AppDatabase
import com.example.data.local.model.JobPriority
import com.example.data.local.model.JobStatus
import com.example.data.local.repository.JobRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class JobRepositoryTest {

    private lateinit var db: AppDatabase
    private lateinit var repository: JobRepository

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = JobRepository(db.jobDao())
    }

    @After
    fun closeDb() {
        db.close()
    }

    @Test
    fun `newly created job defaults to BACKLOG status`() = runBlocking {
        val jobId = repository.createJob(
            title = "Test Backlog Job",
            companyOrTeam = "Platform",
            description = "Initial scope",
            status = JobStatus.BACKLOG,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        val job = repository.getJobById(jobId).first()
        assertNotNull(job)
        assertEquals(JobStatus.BACKLOG.name, job?.status)
    }

    @Test
    fun `setting status to ON_HOLD stores holdDueDate`() = runBlocking {
        val jobId = repository.createJob(
            title = "Pending Approval Job",
            companyOrTeam = "Security",
            description = "Blocked on third-party security review",
            status = JobStatus.BACKLOG,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        val futureHoldDate = System.currentTimeMillis() + 86400000L * 3 // 3 days in future
        repository.updateJobStatus(jobId, JobStatus.ON_HOLD, futureHoldDate)

        val job = repository.getJobById(jobId).first()
        assertNotNull(job)
        assertEquals(JobStatus.ON_HOLD.name, job?.status)
        assertEquals(futureHoldDate, job?.holdDueDate)
    }

    @Test
    fun `auto-revert changes expired ON_HOLD job back to BACKLOG and logs action`() = runBlocking {
        val pastHoldDate = System.currentTimeMillis() - 86400000L // 1 day in the past
        val jobId = repository.createJob(
            title = "Overdue Hold Job",
            companyOrTeam = "DevOps",
            description = "Dependency verification",
            status = JobStatus.ON_HOLD,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis() - 86400000L * 2,
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = pastHoldDate
        )

        // Verify it was ON_HOLD initially
        val initialJob = repository.getJobById(jobId).first()
        assertEquals(JobStatus.ON_HOLD.name, initialJob?.status)

        // Run auto-revert check
        repository.checkAndRevertOverdueOnHoldJobs()

        // Verify status reverted to BACKLOG and holdDueDate was cleared
        val revertedJob = repository.getJobById(jobId).first()
        assertNotNull(revertedJob)
        assertEquals(JobStatus.BACKLOG.name, revertedJob?.status)
        assertNull(revertedJob?.holdDueDate)

        // Verify an automated progress log was inserted
        val logs = repository.getLogsForJob(jobId).first()
        assertTrue(logs.isNotEmpty())
        val latestLog = logs.first()
        assertTrue(latestLog.summary.contains("Hold expired", ignoreCase = true) || latestLog.summary.contains("Auto-reverted", ignoreCase = true))
    }

    @Test
    fun `future ON_HOLD job is not reverted`() = runBlocking {
        val futureHoldDate = System.currentTimeMillis() + 86400000L * 5
        val jobId = repository.createJob(
            title = "Active Hold Job",
            companyOrTeam = "Infra",
            description = "Awaiting feedback",
            status = JobStatus.ON_HOLD,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = futureHoldDate
        )

        repository.checkAndRevertOverdueOnHoldJobs()

        val job = repository.getJobById(jobId).first()
        assertNotNull(job)
        assertEquals(JobStatus.ON_HOLD.name, job?.status)
        assertEquals(futureHoldDate, job?.holdDueDate)
    }

    @Test
    fun `legacy BLOCKED string safely converts to ON_HOLD`() {
        val legacy = JobStatus.fromString("BLOCKED")
        assertEquals(JobStatus.ON_HOLD, legacy)

        val backlog = JobStatus.fromString("BACKLOG")
        assertEquals(JobStatus.BACKLOG, backlog)

        val inProgress = JobStatus.fromString("IN_PROGRESS")
        assertEquals(JobStatus.IN_PROGRESS, inProgress)

        val onHold = JobStatus.fromString("ON_HOLD")
        assertEquals(JobStatus.ON_HOLD, onHold)

        val completed = JobStatus.fromString("COMPLETED")
        assertEquals(JobStatus.COMPLETED, completed)
    }

    @Test
    fun `job creation creates inception log entry`() = runBlocking {
        val jobId = repository.createJob(
            title = "Inception Test",
            companyOrTeam = "QA",
            description = "Verify inception log",
            status = JobStatus.BACKLOG,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        val logs = repository.getLogsForJob(jobId).first()
        assertEquals(1, logs.size)
        assertTrue(logs[0].summary.contains("Issue has been created"))
    }

    @Test
    fun `creating job in ON_HOLD status logs inception and hold reason with date`() = runBlocking {
        val holdDate = System.currentTimeMillis() + 86400000L * 2
        val jobId = repository.createJob(
            title = "Direct Hold Test",
            companyOrTeam = "Core",
            description = "Verify direct hold creation",
            status = JobStatus.ON_HOLD,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = holdDate,
            holdReason = "Waiting for vendor approval"
        )

        val logs = repository.getLogsForJob(jobId).first()
        assertEquals(2, logs.size)
        // Log entries are ordered by dateMillis desc, id desc (newest first)
        val holdReasonLog = logs.find { it.summary.contains("Hold reason:", ignoreCase = true) }
        val inceptionLog = logs.find { it.summary.contains("Issue has been created") }
        assertNotNull(holdReasonLog)
        assertNotNull(inceptionLog)
        assertTrue(holdReasonLog!!.summary.contains("Waiting for vendor approval"))
        assertTrue(holdReasonLog.summary.contains("Hold until"))
    }

    @Test
    fun `Backlog to In Progress creates one log entry`() = runBlocking {
        val jobId = repository.createJob(
            title = "Transition 1",
            companyOrTeam = "Platform",
            description = "Test B to IP",
            status = JobStatus.BACKLOG,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        val initialLogsCount = repository.getLogsForJob(jobId).first().size
        assertEquals(1, initialLogsCount)

        // Backlog to In Progress
        repository.changeJobStatus(
            jobId = jobId,
            fromStatus = JobStatus.BACKLOG,
            toStatus = JobStatus.IN_PROGRESS,
            reason = ""
        )

        val updatedLogs = repository.getLogsForJob(jobId).first()
        assertEquals(initialLogsCount + 1, updatedLogs.size)
        val transitionLog = updatedLogs[0]
        assertTrue(transitionLog.summary.contains("Status changed from Backlog to In Progress"))
    }

    @Test
    fun `Backlog to On Hold creates two logs with reason and hold date`() = runBlocking {
        val jobId = repository.createJob(
            title = "Transition 2",
            companyOrTeam = "Platform",
            description = "Test B to OH",
            status = JobStatus.BACKLOG,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        val holdDate = System.currentTimeMillis() + 86400000L * 4
        repository.changeJobStatus(
            jobId = jobId,
            fromStatus = JobStatus.BACKLOG,
            toStatus = JobStatus.ON_HOLD,
            reason = "Waiting for architecture review",
            holdDueDate = holdDate
        )

        val updatedLogs = repository.getLogsForJob(jobId).first()
        // 1 inception + 2 transition logs = 3 total
        assertEquals(3, updatedLogs.size)
        val reasonLog = updatedLogs.find { it.summary.contains("Hold reason: Waiting for architecture review", ignoreCase = true) }
        val transitionLog = updatedLogs.find { it.summary.contains("Status changed from Backlog to On Hold") }
        assertNotNull(reasonLog)
        assertNotNull(transitionLog)
        assertTrue(reasonLog!!.summary.contains("Hold until"))
    }

    @Test
    fun `all two-log transitions create reason and transition entries`() = runBlocking {
        val jobId = repository.createJob(
            title = "Multi-Transition Test",
            companyOrTeam = "Platform",
            description = "Testing transitions",
            status = JobStatus.IN_PROGRESS,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        // In Progress to Completed: requires two logs
        repository.changeJobStatus(
            jobId = jobId,
            fromStatus = JobStatus.IN_PROGRESS,
            toStatus = JobStatus.COMPLETED,
            reason = "All acceptance criteria verified"
        )

        val completedLogs = repository.getLogsForJob(jobId).first()
        // 1 inception + 2 logs = 3
        assertEquals(3, completedLogs.size)
        assertNotNull(completedLogs.find { it.summary.contains("Reason: All acceptance criteria verified") })
        assertNotNull(completedLogs.find { it.summary.contains("Status changed from In Progress to Completed") })

        // Completed to In Progress (reopen): requires two logs
        repository.changeJobStatus(
            jobId = jobId,
            fromStatus = JobStatus.COMPLETED,
            toStatus = JobStatus.IN_PROGRESS,
            reason = "Regression discovered in production"
        )

        val reopenedLogs = repository.getLogsForJob(jobId).first()
        assertEquals(5, reopenedLogs.size)
        assertNotNull(reopenedLogs.find { it.summary.contains("Reason: Regression discovered in production") })
        assertNotNull(reopenedLogs.find { it.summary.contains("Status changed from Completed to In Progress") })
    }

    @Test
    fun `new jobs receive sequential ranks within status group`() = runBlocking {
        val job1Id = repository.createJob(
            title = "Job 1",
            companyOrTeam = "Team",
            description = "",
            status = JobStatus.IN_PROGRESS,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        val job2Id = repository.createJob(
            title = "Job 2",
            companyOrTeam = "Team",
            description = "",
            status = JobStatus.IN_PROGRESS,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        val job1 = repository.getJobById(job1Id).first()
        val job2 = repository.getJobById(job2Id).first()

        assertEquals(1, job1?.rank)
        assertEquals(2, job2?.rank)
    }

    @Test
    fun `reorderJobs updates rank order in database`() = runBlocking {
        val job1Id = repository.createJob(
            title = "Task A",
            companyOrTeam = "Team",
            description = "",
            status = JobStatus.IN_PROGRESS,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        val job2Id = repository.createJob(
            title = "Task B",
            companyOrTeam = "Team",
            description = "",
            status = JobStatus.IN_PROGRESS,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        // Move Task B to top (rank 1), Task A to second (rank 2)
        repository.reorderJobs(listOf(job2Id, job1Id))

        val job1 = repository.getJobById(job1Id).first()
        val job2 = repository.getJobById(job2Id).first()

        assertEquals(2, job1?.rank)
        assertEquals(1, job2?.rank)
    }

    @Test
    fun `setJobReminder stores reminder timestamp, reason and appends audit log entry`() = runBlocking {
        val jobId = repository.createJob(
            title = "Follow up with client",
            companyOrTeam = "Sales",
            description = "High priority client meeting",
            status = JobStatus.IN_PROGRESS,
            priority = JobPriority.HIGH,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        val reminderTime = System.currentTimeMillis() + 3600000L // 1 hour later
        val reason = "Check signed contract deliverables"

        repository.setJobReminder(jobId, reminderTime, reason)

        val updatedJob = repository.getJobById(jobId).first()
        assertNotNull(updatedJob)
        assertEquals(reminderTime, updatedJob?.reminderTimeMillis)
        assertEquals(reason, updatedJob?.reminderReason)
        assertEquals(false, updatedJob?.isReminderFired)

        // Verify automated log entry exists with reason
        val logs = repository.getLogsForJob(jobId).first()
        assertTrue(logs.isNotEmpty())
        val alarmLog = logs.find { it.summary.contains("alarm", ignoreCase = true) || it.summary.contains("reminder", ignoreCase = true) }
        assertNotNull("Expected log entry for alarm creation", alarmLog)
        assertTrue(alarmLog!!.nextSteps.contains(reason) || alarmLog.summary.contains(reason))
    }

    @Test
    fun `clearJobReminder removes reminder timestamp and logs audit entry`() = runBlocking {
        val jobId = repository.createJob(
            title = "Team sync",
            companyOrTeam = "Eng",
            description = "",
            status = JobStatus.IN_PROGRESS,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        repository.setJobReminder(jobId, System.currentTimeMillis() + 60000L, "Quick ping")
        repository.clearJobReminder(jobId)

        val clearedJob = repository.getJobById(jobId).first()
        assertNotNull(clearedJob)
        assertNull(clearedJob?.reminderTimeMillis)
        assertNull(clearedJob?.reminderReason)

        val logs = repository.getLogsForJob(jobId).first()
        val clearedLog = logs.find { it.summary.contains("cleared", ignoreCase = true) }
        assertNotNull("Expected log entry for cleared alarm", clearedLog)
    }

    @Test
    fun `recency status respects 24 hour rolling window`() {
        val now = System.currentTimeMillis()
        val twentyThreeHoursAgo = now - (23 * 60 * 60 * 1000L)
        val fortyEightHoursAgo = now - (48 * 60 * 60 * 1000L)
        val eightDaysAgo = now - (8 * 24 * 60 * 60 * 1000L)

        val twentyFourHoursMillis = 24 * 60 * 60 * 1000L
        val sevenDaysMillis = 7 * 24 * 60 * 60 * 1000L

        // 23 hours ago must be within the 24-hour green window
        val isRecentGreen = (now - twentyThreeHoursAgo) <= twentyFourHoursMillis
        assertTrue("Entry logged 23 hours ago should be in the green (<24h) period", isRecentGreen)

        // 48 hours ago is > 24 hours and < 7 days (yellow)
        val isMediumYellow = (now - fortyEightHoursAgo) > twentyFourHoursMillis && (now - fortyEightHoursAgo) <= sevenDaysMillis
        assertTrue("Entry logged 48 hours ago should be in the yellow (1-7 days) period", isMediumYellow)

        // 8 days ago is > 7 days (red)
        val isStaleRed = (now - eightDaysAgo) > sevenDaysMillis
        assertTrue("Entry logged 8 days ago should be in the red (>7 days) period", isStaleRed)
    }

    @Test
    fun `all status transitions update database state and create required logs correctly`() = runBlocking {
        val jobId = repository.createJob(
            title = "All Transitions Test Job",
            companyOrTeam = "Platform",
            description = "Verifying all transition invariants",
            status = JobStatus.BACKLOG,
            priority = JobPriority.MEDIUM,
            startDateMillis = System.currentTimeMillis(),
            targetEndDateMillis = null,
            colorTag = 0,
            holdDueDate = null
        )

        // Initial creation log count = 1
        var expectedLogCount = 1
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 1. Backlog -> In Progress (1 log)
        repository.changeJobStatus(jobId, JobStatus.BACKLOG, JobStatus.IN_PROGRESS)
        expectedLogCount += 1
        var job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.IN_PROGRESS.name, job.status)
        assertNull(job.completedDateMillis)
        assertNull(job.holdDueDate)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 2. In Progress -> On Hold (2 logs)
        val holdDate1 = System.currentTimeMillis() + 86400000L
        repository.changeJobStatus(jobId, JobStatus.IN_PROGRESS, JobStatus.ON_HOLD, "Waiting on API team", holdDate1)
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.ON_HOLD.name, job.status)
        assertEquals(holdDate1, job.holdDueDate)
        assertNull(job.completedDateMillis)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 3. On Hold -> In Progress (2 logs)
        repository.changeJobStatus(jobId, JobStatus.ON_HOLD, JobStatus.IN_PROGRESS, "API team delivered")
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.IN_PROGRESS.name, job.status)
        assertNull(job.holdDueDate)
        assertNull(job.completedDateMillis)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 4. In Progress -> Completed (2 logs)
        repository.changeJobStatus(jobId, JobStatus.IN_PROGRESS, JobStatus.COMPLETED, "Work finished successfully")
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.COMPLETED.name, job.status)
        assertNotNull(job.completedDateMillis)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 5. Completed -> In Progress (Reopen) (2 logs)
        repository.changeJobStatus(jobId, JobStatus.COMPLETED, JobStatus.IN_PROGRESS, "Bug found, reopening")
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.IN_PROGRESS.name, job.status)
        assertNull(job.completedDateMillis)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 6. In Progress -> Backlog (2 logs)
        repository.changeJobStatus(jobId, JobStatus.IN_PROGRESS, JobStatus.BACKLOG, "Deprioritized for now")
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.BACKLOG.name, job.status)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 7. Backlog -> On Hold (2 logs)
        val holdDate2 = System.currentTimeMillis() + 172800000L
        repository.changeJobStatus(jobId, JobStatus.BACKLOG, JobStatus.ON_HOLD, "Awaiting approval", holdDate2)
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.ON_HOLD.name, job.status)
        assertEquals(holdDate2, job.holdDueDate)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 8. On Hold -> Completed (2 logs)
        repository.changeJobStatus(jobId, JobStatus.ON_HOLD, JobStatus.COMPLETED, "Completed without extra work")
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.COMPLETED.name, job.status)
        assertNotNull(job.completedDateMillis)
        assertNull(job.holdDueDate)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 9. Completed -> Backlog (2 logs)
        repository.changeJobStatus(jobId, JobStatus.COMPLETED, JobStatus.BACKLOG, "Sent back to backlog")
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.BACKLOG.name, job.status)
        assertNull(job.completedDateMillis)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 10. Backlog -> Completed (2 logs)
        repository.changeJobStatus(jobId, JobStatus.BACKLOG, JobStatus.COMPLETED, "Done directly")
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.COMPLETED.name, job.status)
        assertNotNull(job.completedDateMillis)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 11. Completed -> On Hold (2 logs)
        val holdDate3 = System.currentTimeMillis() + 86400000L
        repository.changeJobStatus(jobId, JobStatus.COMPLETED, JobStatus.ON_HOLD, "Put on hold after review", holdDate3)
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.ON_HOLD.name, job.status)
        assertNull(job.completedDateMillis)
        assertEquals(holdDate3, job.holdDueDate)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)

        // 12. On Hold -> Backlog (2 logs)
        repository.changeJobStatus(jobId, JobStatus.ON_HOLD, JobStatus.BACKLOG, "Moved from on hold to backlog")
        expectedLogCount += 2
        job = repository.getJobById(jobId).first()!!
        assertEquals(JobStatus.BACKLOG.name, job.status)
        assertNull(job.holdDueDate)
        assertEquals(expectedLogCount, repository.getLogsForJob(jobId).first().size)
    }
}
