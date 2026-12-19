package com.aero.travel

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityInstrumentedTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun launchApp_displaysLoginAndSupportsKyotoDemoPreview() {
        composeRule.onNodeWithTag("login_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("kyoto_demo_button").performScrollTo().performClick()
        composeRule.onNodeWithTag("kyoto_demo_preview").assertIsDisplayed()
        composeRule.onNodeWithText("Lunch Consensus: Soba or Kaiseki?").performScrollTo().assertIsDisplayed()
    }
}
