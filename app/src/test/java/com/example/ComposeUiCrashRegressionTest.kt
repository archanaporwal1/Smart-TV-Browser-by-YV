package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.requestFocus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ComposeUiCrashRegressionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-television")
    fun `smart tv hub sections drawers dialogs and focus popups operate without crashing`() {
        composeRule.waitForIdle()

        // Core rail & header buttons are present
        composeRule.onNodeWithTag("rail_home").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_adblocker").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_adblocker_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_tabs_button").assertIsDisplayed()

        // Focus reveal popup does not crash when focused via D-pad
        composeRule.onNodeWithTag("rail_adblocker").requestFocus()
        composeRule.waitForIdle()

        // Navigate across all Hub sections
        composeRule.onNodeWithTag("rail_videos").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_news").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_quicklinks").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_downloads").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_home").performClick()
        composeRule.waitForIdle()

        // Open Bookmarks -> switch to History -> close with X
        composeRule.onNodeWithTag("rail_library").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bookmarks_history_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("library_tab_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("library_close_button").performClick()
        composeRule.waitForIdle()

        // Open History directly from rail -> close with X
        composeRule.onNodeWithTag("rail_history").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("bookmarks_history_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("library_close_button").performClick()
        composeRule.waitForIdle()

        // Tab Switcher -> New Tab -> Close with X
        composeRule.onNodeWithTag("hub_tabs_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_switcher_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("new_tab_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tabs_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_switcher_close_button").performClick()
        composeRule.waitForIdle()

        // Search Engine Picker
        composeRule.onNodeWithTag("omnibox_engine_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("search_engine_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("engine_option_BING").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("search_engine_dialog").fetchSemanticsNodes().isEmpty()
        }

        // VPN Dialog open & close with X
        composeRule.onNodeWithTag("rail_vpn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("vpn_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("vpn_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("vpn_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("vpn_dialog").fetchSemanticsNodes().isEmpty()
        }

        // Settings Dialog -> toggle AdBlocker -> close with X
        composeRule.onNodeWithTag("rail_settings").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_adblocker_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_dialog").fetchSemanticsNodes().isEmpty()
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-port")
    fun `compact phone layout renders controls and switches sections without crashing`() {
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("hub_adblocker_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_library_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_history_button").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_videos").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_downloads").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_home").performClick()
        composeRule.waitForIdle()

        // Open & close Settings in compact mode
        composeRule.onNodeWithTag("hub_settings_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()
        assert(composeRule.onAllNodesWithTag("settings_dialog").fetchSemanticsNodes().isEmpty())
    }
}
