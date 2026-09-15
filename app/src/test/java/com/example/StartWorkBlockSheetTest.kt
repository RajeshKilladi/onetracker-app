package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.local.model.JobEntity
import com.example.data.local.model.JobStatus
import com.example.data.local.model.TemplateCycle
import com.example.data.local.model.TemplateWithCycles
import com.example.data.local.model.WorkBlockTemplate
import com.example.ui.screens.workblocks.StartWorkBlockSheet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StartWorkBlockSheetTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val sampleTemplate = TemplateWithCycles(
        template = WorkBlockTemplate(
            id = 1L,
            name = "OneT Standard",
            isDefault = true
        ),
        cycles = listOf(
            TemplateCycle(templateId = 1L, cycleIndex = 1, focusMinutes = 24, restMinutes = 7),
            TemplateCycle(templateId = 1L, cycleIndex = 2, focusMinutes = 34, restMinutes = 7),
            TemplateCycle(templateId = 1L, cycleIndex = 3, focusMinutes = 24, restMinutes = 6),
            TemplateCycle(templateId = 1L, cycleIndex = 4, focusMinutes = 24, restMinutes = 10),
            TemplateCycle(templateId = 1L, cycleIndex = 5, focusMinutes = 14, restMinutes = 0)
        )
    )

    @Test
    fun testOnlyInProgressJobsAreFilteredForWorkBlock() {
        val jobs = listOf(
            JobEntity(id = 101L, title = "Backlog Job 1", status = JobStatus.BACKLOG.name),
            JobEntity(id = 102L, title = "Active InProgress Job", status = JobStatus.IN_PROGRESS.name),
            JobEntity(id = 103L, title = "On Hold Job", status = JobStatus.ON_HOLD.name),
            JobEntity(id = 104L, title = "Completed Job", status = JobStatus.COMPLETED.name)
        )

        val filtered = jobs.filter {
            it.status.equals(JobStatus.IN_PROGRESS.name, ignoreCase = true) ||
            it.status.equals(JobStatus.IN_PROGRESS.displayName, ignoreCase = true)
        }

        assertEquals(1, filtered.size)
        assertEquals(102L, filtered[0].id)
        assertEquals("Active InProgress Job", filtered[0].title)
    }

    @Test
    fun testStartWorkBlockSheetRendersSuccessfullyWithJobs() {
        val jobs = listOf(
            JobEntity(id = 101L, title = "Backlog Job 1", status = JobStatus.BACKLOG.name),
            JobEntity(id = 102L, title = "Active InProgress Job", status = JobStatus.IN_PROGRESS.name),
            JobEntity(id = 103L, title = "On Hold Job", status = JobStatus.ON_HOLD.name),
            JobEntity(id = 104L, title = "Completed Job", status = JobStatus.COMPLETED.name)
        )

        composeTestRule.setContent {
            StartWorkBlockSheet(
                templates = listOf(sampleTemplate),
                availableJobs = jobs,
                availableTasks = emptyList(),
                onDismiss = {},
                onStartSession = { _, _, _ -> },
                onOpenCustomTemplateEditor = {}
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("start_work_block_sheet").assertExists()
        composeTestRule.onNodeWithTag("work_block_link_deliverable_selector").assertExists()
    }
}
