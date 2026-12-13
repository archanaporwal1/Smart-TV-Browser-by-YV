package com.example

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ComposeUiCrashRegressionTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-television")
    fun `smart tv hub sections drawers dialogs and focus popups operate without crashing`() {
        composeRule.waitForIdle()

        // Welcome screen appears on launch and enters cleanly
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("welcome_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("welcome_screen").assertIsDisplayed()
        composeRule.onNodeWithTag("welcome_continue_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("welcome_screen").fetchSemanticsNodes().isEmpty()
        }

        // Core rail & header buttons are present
        composeRule.onNodeWithTag("rail_home").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_adblocker").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_adblocker_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_tabs_button").assertIsDisplayed()

        // Focus reveal popup does not crash when focused via D-pad
        composeRule.onNodeWithTag("rail_adblocker").requestFocus()
        composeRule.waitForIdle()

        // Toggle Light / Dark Theme from Rail without crashing
        composeRule.onNodeWithTag("rail_theme").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_theme").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Navigate across all Hub sections and verify Back returns to Home cleanly
        composeRule.onNodeWithTag("rail_videos").performClick()
        composeRule.waitForIdle()
        composeRule.runOnUiThread {
            composeRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("omnibox_input").assertIsDisplayed()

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

        // Tab Switcher -> New Tab -> Duplicate Tab -> Close Other Tabs -> Close with X
        composeRule.onNodeWithTag("hub_tabs_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("tab_switcher_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("new_tab_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tabs_button").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodes(
            SemanticsMatcher("startsWith duplicate_tab_button_") { node ->
                node.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("duplicate_tab_button_") == true
            }
        ).onFirst().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_tabs_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("close_other_tabs_button").performClick()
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

        // VPN Dialog -> DNS Ad-Firewall toggle & DoH resolver selection -> close with X
        composeRule.onNodeWithTag("rail_vpn").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("vpn_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("vpn_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("vpn_dns_filter_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vpn_dns_filter_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vpn_region_cloudflare_sec").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vpn_region_adguard_doh").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("vpn_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("vpn_dialog").fetchSemanticsNodes().isEmpty()
        }

        // Settings Dialog -> AdBlock levels, Cookie hiding, Web Night Filter, AdBlocker & Theme -> Help/Privacy/Terms -> close with X
        composeRule.onNodeWithTag("rail_settings").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_adblock_level_strict").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_adblock_level_standard").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_cookie_banner_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_cookie_banner_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_web_dark_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_web_dark_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_adblocker_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_adblocker_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_theme_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_theme_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_fullscreen_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_fullscreen_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_help_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("compliance_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("compliance_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("compliance_tab_privacy").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compliance_tab_terms").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compliance_tab_help").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("help_copy_email_button").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("compliance_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("compliance_dialog").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("settings_dialog").fetchSemanticsNodes().isEmpty()
        }
    }

    @OptIn(ExperimentalTestApi::class)
    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-television")
    fun `tv full screen browsing opens cursor overlay and responds to dpad and toolbar toggle`() {
        composeRule.waitForIdle()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("welcome_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("welcome_continue_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("welcome_screen").fetchSemanticsNodes().isEmpty()
        }

        // Launch browser from omnibox on Smart TV
        composeRule.onNodeWithTag("omnibox_input").performTextInput("wikipedia.org")
        composeRule.onNodeWithTag("omnibox_go_button").performClick()
        composeRule.waitForIdle()

        // Virtual cursor overlay auto-activates on Smart TV and non-overlapping top pill is shown
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("virtual_cursor_overlay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("virtual_cursor_overlay").assertIsDisplayed()
        composeRule.onNodeWithTag("show_top_bar_button").assertIsDisplayed()

        // D-pad movement on cursor overlay executes smoothly without crashing
        composeRule.onNodeWithTag("virtual_cursor_overlay").performKeyInput {
            pressKey(Key.DirectionDown)
            pressKey(Key.DirectionRight)
            pressKey(Key.DirectionLeft)
        }
        composeRule.waitForIdle()

        // Open toolbar via top handle pill and verify Full Screen, Cursor, Web Night Filter, Bookmarks & History buttons
        composeRule.onNodeWithTag("show_top_bar_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("top_fullscreen_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("top_bookmark_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_library_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_history_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_fullscreen_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_cursor_button").assertIsDisplayed()
        composeRule.onNodeWithTag("top_web_dark_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("top_web_dark_button").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Clicking History button from WebView toolbar opens Bookmarks & History drawer
        composeRule.onNodeWithTag("top_history_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("bookmarks_history_drawer").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("bookmarks_history_drawer").assertIsDisplayed()
        composeRule.onNodeWithTag("library_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("bookmarks_history_drawer").fetchSemanticsNodes().isEmpty()
        }

        // Open Page Info menu on WebView and verify per-site AdBlock toggle, zoom presets, and History beside Bookmarks
        composeRule.onNodeWithTag("top_page_info_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("page_info_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("page_info_site_adblock_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("page_info_site_adblock_toggle").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("page_info_zoom_125").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("page_info_zoom_100").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("page_info_bookmarks_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("page_info_history_button").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("page_info_history_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("bookmarks_history_drawer").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("library_close_button").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("top_hide_button").performClick()
        composeRule.waitForIdle()

        // Single Back key press while Virtual Cursor is active disables Cursor Mode without exiting the browser stage
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("virtual_cursor_overlay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("virtual_cursor_overlay").requestFocus()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("virtual_cursor_overlay").performKeyInput {
            pressKey(Key.Back)
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("virtual_cursor_overlay").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("show_top_bar_button").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w360dp-h780dp-port")
    fun `compact phone layout renders controls and switches sections without crashing`() {
        composeRule.waitForIdle()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("welcome_screen").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("welcome_continue_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("welcome_screen").fetchSemanticsNodes().isEmpty()
        }

        composeRule.onNodeWithTag("hub_adblocker_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_library_button").assertIsDisplayed()
        composeRule.onNodeWithTag("hub_history_button").assertIsDisplayed()
        composeRule.onNodeWithTag("rail_videos").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_downloads").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("rail_home").performClick()
        composeRule.waitForIdle()

        // Toggle theme & open Help/Privacy/Terms in compact phone mode
        composeRule.onNodeWithTag("hub_theme_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("hub_help_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("compliance_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("compliance_close_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("compliance_dialog").fetchSemanticsNodes().isEmpty()
        }

        // Open & close Settings in compact mode
        composeRule.onNodeWithTag("hub_settings_button").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("settings_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_close_button").performClick()
        composeRule.waitForIdle()
        assert(composeRule.onAllNodesWithTag("settings_dialog").fetchSemanticsNodes().isEmpty())
    }
}
