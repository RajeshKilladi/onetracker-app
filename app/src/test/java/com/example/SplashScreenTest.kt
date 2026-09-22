package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.ui.screens.splash.SplashScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SplashScreenTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testSplashScreenElementsDisplayed() {
        var finished = false

        composeTestRule.setContent {
            SplashScreen(
                displayDurationMillis = 5000L,
                onFinish = { finished = true }
            )
        }

        composeTestRule.onNodeWithTag("splash_screen").assertExists()
        composeTestRule.onNodeWithTag("splash_duck_image", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("splash_app_name", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithTag("splash_tagline", useUnmergedTree = true).assertExists()
    }

    @Test
    fun testSplashScreenTapToDismiss() {
        var finished = false

        composeTestRule.setContent {
            SplashScreen(
                displayDurationMillis = 10000L,
                onFinish = { finished = true }
            )
        }

        composeTestRule.onNodeWithTag("splash_screen").performClick()
        assertTrue("SplashScreen onFinish should be called on tap", finished)
    }
}
