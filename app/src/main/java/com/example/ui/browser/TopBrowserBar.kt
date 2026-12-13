package com.example.ui.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CenterFocusWeak
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.OmniboxSuggestion
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.UserAgentMode
import com.example.ui.BrowserUiState
import com.example.ui.components.RevealPlacement
import com.example.ui.components.TvClickIconButton
import com.example.ui.components.TvRevealIconButton
import com.example.ui.components.VoiceSmartOmnibox
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncognitoPurple
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterSurfaceGlass
import com.example.ui.theme.TheaterVoid

/**
 * Clean, icon-only floating browser toolbar.
 * Button names stay hidden until the user overlays a cursor on a button or steps across with D-pad focus.
 */
@Composable
fun AutoHidingTopBrowserBar(
    uiState: BrowserUiState,
    isVisible: Boolean,
    isPipSupported: Boolean,
    onReturnToHub: () -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onOmniboxChange: (String) -> Unit,
    onSubmitOmnibox: () -> Unit,
    onVoiceSearch: () -> Unit,
    onOpenEnginePicker: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onCycleUserAgent: () -> Unit,
    onToggleBookmark: () -> Unit,
    onOpenBookmarksDrawer: () -> Unit,
    onOpenHistoryDrawer: () -> Unit,
    onCloseActiveTab: () -> Unit,
    onOpenPageInfo: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onCloseFindInPage: () -> Unit,
    onScrollToTop: () -> Unit,
    onToggleCursorMode: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onResetZoom: () -> Unit,
    onPlayYouTubeAsGuest: () -> Unit,
    onToggleIncognito: () -> Unit,
    onToggleAdBlocker: () -> Unit,
    onOpenVpnDialog: () -> Unit,
    onToggleWebDarkFilter: () -> Unit = {},
    onSelectSuggestion: (OmniboxSuggestion) -> Unit = {},
    onEnterPip: () -> Unit,
    onToggleFullscreenBrowsing: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    onHideBar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab = uiState.activeTab
    val isHttps = activeTab.url.startsWith("https://", ignoreCase = true)
    val isYouTubeVideo = SmartOmniboxResolver.extractYouTubeVideoId(activeTab.url) != null

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .background(TheaterSurfaceGlass)
                .border(1.dp, SubtleBorder)
        ) {
            val isNarrowBar = maxWidth < 720.dp
            val horizPad = if (isNarrowBar) 10.dp else 16.dp

            val uaIcon = when (uiState.preferences.userAgentMode) {
                UserAgentMode.TV -> Icons.Default.Tv
                UserAgentMode.DESKTOP -> Icons.Default.DesktopWindows
                UserAgentMode.MOBILE -> Icons.Default.Smartphone
            }
            val adBlockLabel = if (uiState.preferences.adBlockerEnabled) {
                if (activeTab.blockedCount > 0) "AdBlock ON (${activeTab.blockedCount} blocked)" else "AdBlock ON"
            } else {
                "AdBlock OFF"
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                // Row 1: Natural browser bar (Back / Forward / Reload + Omnibox + Bookmark + Tabs + Home on >= 720dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = horizPad, end = horizPad, top = 8.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!isNarrowBar) {
                        TopIconBtn(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            label = "Back",
                            enabled = activeTab.canGoBack,
                            onClick = onBack,
                            modifier = Modifier.testTag("top_back_button")
                        )

                        TopIconBtn(
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            label = "Forward",
                            enabled = activeTab.canGoForward,
                            onClick = onForward,
                            modifier = Modifier.testTag("top_forward_button")
                        )

                        TopIconBtn(
                            icon = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                            label = if (activeTab.isLoading) "Stop Loading" else "Reload",
                            onClick = onReloadOrStop,
                            modifier = Modifier.testTag("top_reload_button")
                        )
                    }

                    TopIconBtn(
                        icon = if (isHttps) Icons.Default.Lock else Icons.Default.Warning,
                        label = if (isHttps) "HTTPS Encrypted • Page Info" else "Not Secure (HTTP) • Page Info",
                        active = true,
                        activeColor = if (isHttps) EmeraldShield else GoldAccent,
                        onClick = onOpenPageInfo,
                        modifier = Modifier.testTag("top_page_info_button")
                    )

                    VoiceSmartOmnibox(
                        query = uiState.omniboxInput,
                        activeEngine = uiState.preferences.searchEngine,
                        isVoiceListening = uiState.isVoiceListening,
                        onQueryChange = onOmniboxChange,
                        onSubmit = onSubmitOmnibox,
                        onVoiceClick = onVoiceSearch,
                        onOpenEnginePicker = onOpenEnginePicker,
                        compact = true,
                        suggestions = uiState.omniboxSuggestions,
                        onSelectSuggestion = onSelectSuggestion,
                        modifier = Modifier.weight(1f)
                    )

                    if (!isNarrowBar) {
                        TopIconBtn(
                            icon = if (uiState.isCurrentUrlBookmarked) Icons.Default.Star else Icons.Default.StarOutline,
                            label = if (uiState.isCurrentUrlBookmarked) "Bookmarked" else "Bookmark",
                            active = uiState.isCurrentUrlBookmarked,
                            activeColor = GoldAccent,
                            onClick = onToggleBookmark,
                            modifier = Modifier.testTag("top_bookmark_button")
                        )

                        TopToolIcon(
                            icon = Icons.Default.Bookmarks,
                            label = "Bookmarks (${uiState.bookmarks.size})",
                            active = uiState.isBookmarksDrawerOpen && uiState.bookmarksDrawerInitialTab == 0,
                            activeColor = GoldAccent,
                            onClick = onOpenBookmarksDrawer,
                            modifier = Modifier.testTag("top_library_button")
                        )

                        TopToolIcon(
                            icon = Icons.Default.History,
                            label = "History (${uiState.history.size})",
                            active = uiState.isBookmarksDrawerOpen && uiState.bookmarksDrawerInitialTab == 1,
                            activeColor = ElectricCyan,
                            onClick = onOpenHistoryDrawer,
                            modifier = Modifier.testTag("top_history_button")
                        )
                    }

                    TvRevealIconButton(
                        label = "Tabs (${uiState.tabs.size})",
                        onClick = onOpenTabSwitcher,
                        active = activeTab.isIncognito,
                        activeColor = IncognitoPurple,
                        badgeText = "${uiState.tabs.size}",
                        revealPlacement = RevealPlacement.Below,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("top_tabs_button")
                    ) {
                        Icon(Icons.Default.Tab, contentDescription = null, modifier = Modifier.size(20.dp))
                    }

                    if (!isNarrowBar) {
                        TopIconBtn(
                            icon = Icons.Default.Home,
                            label = "Home",
                            onClick = onReturnToHub,
                            modifier = Modifier.testTag("top_home_button")
                        )
                    }
                }

                // Row 2: Clean icon-only grouped tools (Navigation [narrow] | Protection | View & Media | Tools)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(start = horizPad, end = horizPad, top = 2.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isNarrowBar) {
                        TopIconBtn(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            label = "Back",
                            enabled = activeTab.canGoBack,
                            onClick = onBack,
                            modifier = Modifier.testTag("top_back_button")
                        )

                        TopIconBtn(
                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                            label = "Forward",
                            enabled = activeTab.canGoForward,
                            onClick = onForward,
                            modifier = Modifier.testTag("top_forward_button")
                        )

                        TopIconBtn(
                            icon = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                            label = if (activeTab.isLoading) "Stop Loading" else "Reload",
                            onClick = onReloadOrStop,
                            modifier = Modifier.testTag("top_reload_button")
                        )

                        TopIconBtn(
                            icon = Icons.Default.Home,
                            label = "Home",
                            onClick = onReturnToHub,
                            modifier = Modifier.testTag("top_home_button")
                        )

                        TopIconBtn(
                            icon = if (uiState.isCurrentUrlBookmarked) Icons.Default.Star else Icons.Default.StarOutline,
                            label = if (uiState.isCurrentUrlBookmarked) "Bookmarked" else "Bookmark",
                            active = uiState.isCurrentUrlBookmarked,
                            activeColor = GoldAccent,
                            onClick = onToggleBookmark,
                            modifier = Modifier.testTag("top_bookmark_button")
                        )

                        TopToolIcon(
                            icon = Icons.Default.Bookmarks,
                            label = "Bookmarks (${uiState.bookmarks.size})",
                            active = uiState.isBookmarksDrawerOpen && uiState.bookmarksDrawerInitialTab == 0,
                            activeColor = GoldAccent,
                            onClick = onOpenBookmarksDrawer,
                            modifier = Modifier.testTag("top_library_button")
                        )

                        TopToolIcon(
                            icon = Icons.Default.History,
                            label = "History (${uiState.history.size})",
                            active = uiState.isBookmarksDrawerOpen && uiState.bookmarksDrawerInitialTab == 1,
                            activeColor = ElectricCyan,
                            onClick = onOpenHistoryDrawer,
                            modifier = Modifier.testTag("top_history_button")
                        )

                        ToolbarDivider()
                    }

                    // Protection Group
                    TopToolIcon(
                        icon = Icons.Default.Shield,
                        label = adBlockLabel,
                        active = uiState.preferences.adBlockerEnabled,
                        activeColor = EmeraldShield,
                        showActiveDot = true,
                        badgeText = if (uiState.preferences.adBlockerEnabled && activeTab.blockedCount > 0) "${activeTab.blockedCount}" else null,
                        onClick = onToggleAdBlocker,
                        modifier = Modifier.testTag("top_shield_button")
                    )

                    TopToolIcon(
                        icon = Icons.Default.VpnKey,
                        label = if (uiState.vpnStatus.isConnected) {
                            "VPN ON (${uiState.vpnStatus.activeRegion.label} • ${uiState.vpnStatus.queriesSecured} DNS)"
                        } else {
                            "VPN Shield"
                        },
                        active = uiState.vpnStatus.isConnected,
                        activeColor = EmeraldShield,
                        showActiveDot = true,
                        onClick = onOpenVpnDialog,
                        modifier = Modifier.testTag("top_vpn_button")
                    )

                    TopToolIcon(
                        icon = Icons.Default.VisibilityOff,
                        label = if (uiState.isIncognitoMode) "Incognito ON" else "Incognito",
                        active = uiState.isIncognitoMode,
                        activeColor = IncognitoPurple,
                        showActiveDot = true,
                        onClick = onToggleIncognito,
                        modifier = Modifier.testTag("top_incognito_button")
                    )

                    ToolbarDivider()

                    // View & Media Group
                    TopToolIcon(
                        icon = Icons.Default.Search,
                        label = "Find in Page",
                        active = uiState.isFindBarVisible,
                        activeColor = ElectricCyan,
                        onClick = {
                            if (uiState.isFindBarVisible) onCloseFindInPage() else onOpenFindInPage()
                        },
                        modifier = Modifier.testTag("top_find_button")
                    )

                    TopIconBtn(
                        icon = Icons.Default.VerticalAlignTop,
                        label = "Scroll to Top",
                        onClick = onScrollToTop,
                        modifier = Modifier.testTag("top_scroll_top_button")
                    )

                    TopToolIcon(
                        icon = Icons.Default.Mouse,
                        label = if (uiState.isCursorModeEnabled) "Cursor ON" else "Cursor Mode",
                        active = uiState.isCursorModeEnabled,
                        activeColor = ElectricCyan,
                        showActiveDot = true,
                        onClick = onToggleCursorMode,
                        modifier = Modifier.testTag("top_cursor_button")
                    )

                    TopIconBtn(
                        icon = Icons.Default.ZoomOut,
                        label = "Zoom Out (${activeTab.zoomPercent}%)",
                        onClick = onZoomOut,
                        modifier = Modifier.testTag("top_zoom_out_button")
                    )

                    TopIconBtn(
                        icon = Icons.Default.ZoomIn,
                        label = "Zoom In (${activeTab.zoomPercent}%)",
                        onClick = onZoomIn,
                        modifier = Modifier.testTag("top_zoom_in_button")
                    )

                    if (activeTab.zoomPercent != 100) {
                        TopToolIcon(
                            icon = Icons.Default.CenterFocusWeak,
                            label = "Reset Zoom (${activeTab.zoomPercent}% → 100%)",
                            active = true,
                            activeColor = GoldAccent,
                            onClick = onResetZoom,
                            modifier = Modifier.testTag("top_zoom_reset_button")
                        )
                    }

                    if (isYouTubeVideo) {
                        TopToolIcon(
                            icon = Icons.Default.OndemandVideo,
                            label = "Watch Without Sign-In (Guest Player)",
                            active = true,
                            activeColor = GoldAccent,
                            onClick = onPlayYouTubeAsGuest,
                            modifier = Modifier.testTag("top_youtube_guest_button")
                        )
                    }

                    TopToolIcon(
                        icon = uaIcon,
                        label = "Mode: ${uiState.preferences.userAgentMode.displayName}",
                        active = true,
                        activeColor = GoldAccent,
                        onClick = onCycleUserAgent,
                        modifier = Modifier.testTag("top_ua_button")
                    )

                    if (isPipSupported) {
                        TopToolIcon(
                            icon = Icons.Default.PictureInPictureAlt,
                            label = "Picture-in-Picture",
                            active = uiState.isFullscreenVideo || uiState.isHtml5VideoPlaying,
                            activeColor = GoldAccent,
                            showActiveDot = true,
                            onClick = onEnterPip,
                            modifier = Modifier.testTag("top_pip_button")
                        )
                    }

                    TopToolIcon(
                        icon = Icons.Default.Contrast,
                        label = if (uiState.preferences.webDarkFilterEnabled) "Web Night Filter ON" else "Web Night Filter",
                        active = uiState.preferences.webDarkFilterEnabled,
                        activeColor = GoldAccent,
                        showActiveDot = true,
                        onClick = onToggleWebDarkFilter,
                        modifier = Modifier.testTag("top_web_dark_button")
                    )

                    TopToolIcon(
                        icon = if (uiState.preferences.fullscreenBrowsingEnabled) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                        label = if (uiState.preferences.fullscreenBrowsingEnabled) "Full Screen ON" else "Full Screen",
                        active = uiState.preferences.fullscreenBrowsingEnabled,
                        activeColor = ElectricCyan,
                        showActiveDot = true,
                        onClick = onToggleFullscreenBrowsing,
                        modifier = Modifier.testTag("top_fullscreen_button")
                    )

                    ToolbarDivider()

                    // Tools Group
                    TopToolIcon(
                        icon = Icons.Default.Download,
                        label = "Downloads & PDF",
                        onClick = onOpenDownloads,
                        modifier = Modifier.testTag("top_downloads_button")
                    )

                    TopToolIcon(
                        icon = Icons.Default.Settings,
                        label = "Settings",
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("top_settings_button")
                    )

                    TopToolIcon(
                        icon = Icons.Default.KeyboardArrowUp,
                        label = "Hide Toolbar",
                        onClick = onHideBar,
                        modifier = Modifier.testTag("top_hide_button")
                    )

                    TopIconBtn(
                        icon = Icons.Default.Close,
                        label = "Close Tab",
                        active = true,
                        activeColor = com.example.ui.theme.CoralDanger,
                        onClick = onCloseActiveTab,
                        modifier = Modifier.testTag("top_close_tab_button")
                    )
                }

                if (uiState.isFindBarVisible) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = horizPad, end = horizPad, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .background(TheaterSurfaceElevated, RoundedCornerShape(10.dp))
                                .border(1.dp, ElectricCyan.copy(alpha = 0.65f), RoundedCornerShape(10.dp))
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.Search, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                if (uiState.findQuery.isEmpty()) {
                                    Text("Find on page...", color = MutedSlate, fontSize = 14.sp)
                                }
                                BasicTextField(
                                    value = uiState.findQuery,
                                    onValueChange = onFindQueryChange,
                                    singleLine = true,
                                    textStyle = TextStyle(color = CrispWhite, fontSize = 14.sp),
                                    cursorBrush = SolidColor(ElectricCyan),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("find_in_page_input")
                                )
                            }
                            if (uiState.findQuery.isNotBlank()) {
                                Text(
                                    text = "${uiState.findCurrentMatch}/${uiState.findTotalMatches}",
                                    color = GoldAccent,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        TopIconBtn(
                            icon = Icons.Default.KeyboardArrowUp,
                            label = "Previous Match",
                            enabled = uiState.findTotalMatches > 0,
                            onClick = { onFindNext(false) },
                            modifier = Modifier.testTag("find_prev_button")
                        )

                        TopIconBtn(
                            icon = Icons.Default.KeyboardArrowDown,
                            label = "Next Match",
                            enabled = uiState.findTotalMatches > 0,
                            onClick = { onFindNext(true) },
                            modifier = Modifier.testTag("find_next_button")
                        )

                        TopIconBtn(
                            icon = Icons.Default.Close,
                            label = "Close Find",
                            onClick = onCloseFindInPage,
                            modifier = Modifier.testTag("find_close_button")
                        )
                    }
                }

                if (activeTab.isLoading) {
                    LinearProgressIndicator(
                        progress = { (activeTab.loadProgress.coerceIn(5, 100)) / 100f },
                        color = ElectricCyan,
                        trackColor = TheaterVoid,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ToolbarDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(24.dp)
            .background(SubtleBorder)
    )
}

@Composable
private fun TopToolIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    activeColor: Color = Color.Unspecified,
    showActiveDot: Boolean = false,
    badgeText: String? = null
) {
    val resolvedActive = if (activeColor == Color.Unspecified) ElectricCyan else activeColor
    TvRevealIconButton(
        label = label,
        onClick = onClick,
        active = active,
        activeColor = resolvedActive,
        shape = RoundedCornerShape(10.dp),
        showActiveDot = showActiveDot,
        badgeText = badgeText,
        revealPlacement = RevealPlacement.Below,
        modifier = modifier.size(48.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun TopIconBtn(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    activeColor: Color = Color.Unspecified
) {
    val resolvedActive = if (activeColor == Color.Unspecified) ElectricCyan else activeColor
    TvClickIconButton(
        onClick = onClick,
        enabled = enabled,
        containerColor = if (active) resolvedActive.copy(alpha = 0.22f) else TheaterSurfaceElevated,
        contentColor = if (active) resolvedActive else CrispWhite,
        focusedContainerColor = ElectricCyan,
        focusedContentColor = TheaterVoid,
        borderColor = if (active) resolvedActive.copy(alpha = 0.7f) else SubtleBorder,
        revealLabel = label,
        revealPlacement = RevealPlacement.Below,
        modifier = modifier.size(48.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
    }
}
