package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.example.data.local.model.JobStatus
import com.example.ui.screens.jobtracker.StatusTransitionDialog
import com.example.ui.screens.jobtracker.StatusTransitionRequest
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StatusTransitionCrashTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testStatusTransitionDialogRenderAndConfirm() {
        var confirmedReason: String? = null
        val request = StatusTransitionRequest(
            jobId = 1L,
            jobTitle = "Test Job",
            fromStatus = JobStatus.IN_PROGRESS,
            toStatus = JobStatus.COMPLETED
        )

        composeTestRule.setContent {
            StatusTransitionDialog(
                request = request,
                onDismiss = {},
                onConfirm = { reason, _ -> confirmedReason = reason }
            )
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("status_reason_input").performTextInput("Work completed")
        composeTestRule.onNodeWithTag("confirm_status_transition_button").performClick()
        assert(confirmedReason == "Work completed")
    }
}
