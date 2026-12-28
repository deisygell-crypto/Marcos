package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MainActivitySmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchesAndRespondsToTouchesAcrossTabs() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dialect_EG").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("dialect_SA").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("engine_nutq_mp3").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("engine_gemini_studio").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("category_man").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("style_excited").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_voices").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_library").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("nav_studio").assertIsDisplayed().performClick()
        composeRule.waitForIdle()
    }
}
