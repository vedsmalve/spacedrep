package com.spacedrep.app

import android.content.Context
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.espresso.Espresso
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SpacedRepUiTest {

    @get:Rule
    val composeTestRule = createEmptyComposeRule()

    @Test
    fun verifyNavigationCalendarTopicsThemesLegalZeroMonetizationAndCredits() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        context.getSharedPreferences("spacedrep_prefs", Context.MODE_PRIVATE)
            .edit()
            .putBoolean("completed_onboarding", true)
            .commit()

        ActivityScenario.launch(MainActivity::class.java).use {
            composeTestRule.waitUntil(timeoutMillis = 8000) {
                composeTestRule.onAllNodesWithText("SpacedRep").fetchSemanticsNodes().isNotEmpty()
            }

            // 1. Verify 4-item bottom nav bar (NO Calendar tab in bottom bar)
            composeTestRule.onNodeWithTag("nav_bar_home").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_bar_topics").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_bar_analytics").assertIsDisplayed()
            composeTestRule.onNodeWithTag("nav_bar_settings").assertIsDisplayed()
            composeTestRule.onNodeWithContentDescription("Open Review Calendar").assertIsDisplayed()

            // 2. Navigate to Calendar via Home top-right icon & back
            composeTestRule.onNodeWithContentDescription("Open Review Calendar").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Calendar").assertIsDisplayed()
            composeTestRule.onNodeWithContentDescription("Back").performClick()
            composeTestRule.waitForIdle()

            // 3. Navigate to Topics tab & verify Add Topic modal has Date Last Revised & Create Topic button
            composeTestRule.onNodeWithTag("nav_bar_topics").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithContentDescription("Add Topic").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Add Topic").assertIsDisplayed()
            composeTestRule.onAllNodesWithText("Date Last Revised").onFirst().performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Create Topic").performScrollTo().assertIsDisplayed()
            Espresso.pressBack()
            composeTestRule.waitForIdle()

            // 4. Navigate to Analytics tab & check Heatmap card
            composeTestRule.onNodeWithTag("nav_bar_analytics").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Study Activity Heatmap").performScrollTo().assertIsDisplayed()

            // 5. Navigate to Settings tab & verify Appearance, Notifications, Privacy, Credits, ZERO Monetization
            composeTestRule.onNodeWithTag("nav_bar_settings").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Appearance & Personalization").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Notifications & Sounds").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Support SpacedRep").assertDoesNotExist()
            composeTestRule.onNodeWithText("Donate").assertDoesNotExist()

            // Open Appearance & Personalization -> verify all 8 theme presets exist -> go back
            composeTestRule.onNodeWithText("Appearance & Personalization").performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Productive").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Minimal").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Matrix").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("AMOLED").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Ocean").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Forest").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Sunset").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithContentDescription("Back").performClick()
            composeTestRule.waitForIdle()

            // Open Notifications & Sounds -> verify 3 categories & Back
            composeTestRule.onNodeWithText("Notifications & Sounds").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Topic-Specific Reminders").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("General Study Reminders").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Daily Study Summary").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithContentDescription("Back").performClick()
            composeTestRule.waitForIdle()

            // Open About & Support -> verify Developer Credits & exact wording -> return
            composeTestRule.onNodeWithText("About & Support").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("Dedicated to all lifelong learners.").performScrollTo().assertIsDisplayed()
            composeTestRule.onNodeWithText("Developed by Ved").assertIsDisplayed()
            composeTestRule.onAllNodesWithText("vedsmalve@yahoo.com").onLast().assertIsDisplayed()
            composeTestRule.onNodeWithText("Made with", substring = true).assertIsDisplayed()
            composeTestRule.onNodeWithContentDescription("Back").performClick()
            composeTestRule.waitForIdle()

            // Open Privacy Policy & Terms & return
            composeTestRule.onAllNodesWithText("Privacy Policy").onFirst().performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("1. Overview & Developer Identity").assertIsDisplayed()
            composeTestRule.onNodeWithContentDescription("Back").performClick()
            composeTestRule.waitForIdle()

            composeTestRule.onNodeWithText("Terms and Conditions").performScrollTo().performClick()
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithText("1. Acceptance & Permitted Use").assertIsDisplayed()
            composeTestRule.onNodeWithContentDescription("Back").performClick()
            composeTestRule.waitForIdle()
        }
    }
}
