package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class StartupAndLottoUiTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `app starts directly on discover and opens lotto eurojackpot dialogs and settings without crashing`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("discover_google_login_button").assertIsDisplayed()

        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("discover_google_calendar_app_card"))
        composeTestRule.onNodeWithTag("discover_google_calendar_app_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("discover_gmail_app_card").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Grünes vierblättriges Kleeblatt").assertExists()

        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("discover_lotto_app_card"))
        composeTestRule.onNodeWithTag("discover_lotto_app_card")
            .performClick()

        composeTestRule.waitForIdle()
        // Switch between LOTTO 6aus49 and Eurojackpot in Scanner & open manual Tippfeld
        composeTestRule.onNodeWithTag("lotto_game_switch_eurojackpot").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lotto_game_switch_6aus49").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lotto_add_row_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lotto_number_picker_dialog").assertExists()
        composeTestRule.onNodeWithTag("lotto_picker_cancel").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // My Tickets tab + annual counter + New Ticket game choice dialog
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("lotto_tab_my_tickets"))
        composeTestRule.onNodeWithTag("lotto_tab_my_tickets").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lotto_annual_counter_card").assertExists()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("lotto_my_tickets_new_button"))
        composeTestRule.onNodeWithTag("lotto_my_tickets_new_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lotto_game_choice_dialog").assertExists()
        composeTestRule.onNodeWithTag("lotto_choice_eurojackpot").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lotto_ticket_editor_dialog").assertExists()
        composeTestRule.onNodeWithText("Abbrechen").performScrollTo().performClick()
        composeTestRule.waitForIdle()

        // Generator tab + Eurojackpot switch
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("lotto_tab_generator"))
        composeTestRule.onNodeWithTag("lotto_tab_generator").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("lotto_game_switch_eurojackpot").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("lotto_back_button").performClick()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("open_settings_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("settings_google_account_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("settings_google_login_button").assertIsDisplayed()
        composeTestRule.onNode(hasScrollToNodeAction())
            .performScrollToNode(hasTestTag("settings_local_backup_card"))
        composeTestRule.onNodeWithTag("settings_local_backup_card").assertIsDisplayed()
    }
}
