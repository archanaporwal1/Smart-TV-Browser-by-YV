package com.example.ui.browser

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mouse
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.ui.BrowserUiState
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

@OptIn(ExperimentalTvMaterial3Api::class)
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
    onToggleCursorMode: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomIn: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenVpnDialog: () -> Unit,
    onEnterPip: () -> Unit,
    onOpenDownloads: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeTab = uiState.activeTab

    AnimatedVisibility(
        visible = isVisible,
        enter = slideInVertically { -it } + fadeIn(),
        exit = slideOutVertically { -it } + fadeOut(),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(TheaterSurfaceGlass)
                .border(1.dp, SubtleBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TopIconBtn(
                    icon = Icons.Default.Home,
                    contentDescription = "Return to Content Hub",
                    onClick = onReturnToHub,
                    modifier = Modifier.testTag("top_home_button")
                )

                TopIconBtn(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Page Back",
                    enabled = activeTab.canGoBack,
                    onClick = onBack,
                    modifier = Modifier.testTag("top_back_button")
                )

                TopIconBtn(
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Page Forward",
                    enabled = activeTab.canGoForward,
                    onClick = onForward,
                    modifier = Modifier.testTag("top_forward_button")
                )

                TopIconBtn(
                    icon = if (activeTab.isLoading) Icons.Default.Close else Icons.Default.Refresh,
                    contentDescription = if (activeTab.isLoading) "Stop Loading" else "Reload Page",
                    onClick = onReloadOrStop,
                    modifier = Modifier.testTag("top_reload_button")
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
                    modifier = Modifier.weight(1f)
                )

                // Tab Switcher Pill
                Surface(
                    onClick = onOpenTabSwitcher,
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (activeTab.isIncognito) IncognitoPurple.copy(alpha = 0.22f) else TheaterSurfaceElevated,
                        contentColor = if (activeTab.isIncognito) IncognitoPurple else CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.dp, SubtleBorder)),
                        focusedBorder = Border(BorderStroke(2.dp, CrispWhite))
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("top_tabs_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Tab, contentDescription = "Tabs", modifier = Modifier.size(18.dp))
                        Text("${uiState.tabs.size}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // User-Agent Switch Chip (TV / Desktop / Mobile)
                Surface(
                    onClick = onCycleUserAgent,
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = GoldAccent,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.dp, SubtleBorder)),
                        focusedBorder = Border(BorderStroke(2.dp, CrispWhite))
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("top_ua_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.preferences.userAgentMode.displayName,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Ad & Secure Shield Counter Pill
                Surface(
                    onClick = onOpenSettings,
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (uiState.preferences.adBlockerEnabled) EmeraldShield.copy(alpha = 0.16f) else TheaterSurfaceElevated,
                        contentColor = if (uiState.preferences.adBlockerEnabled) EmeraldShield else MutedSlate,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.dp, SubtleBorder)),
                        focusedBorder = Border(BorderStroke(2.dp, CrispWhite))
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("top_shield_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = "AdBlocker Shield", modifier = Modifier.size(17.dp))
                        Text("${activeTab.blockedCount}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }

                TopIconBtn(
                    icon = Icons.Default.Mouse,
                    contentDescription = "Toggle Virtual Mouse Cursor",
                    active = uiState.isCursorModeEnabled,
                    activeColor = ElectricCyan,
                    onClick = onToggleCursorMode,
                    modifier = Modifier.testTag("top_cursor_button")
                )

                TopIconBtn(
                    icon = Icons.Default.ZoomOut,
                    contentDescription = "Zoom Out Page",
                    onClick = onZoomOut,
                    modifier = Modifier.testTag("top_zoom_out_button")
                )

                TopIconBtn(
                    icon = Icons.Default.ZoomIn,
                    contentDescription = "Zoom In Page",
                    onClick = onZoomIn,
                    modifier = Modifier.testTag("top_zoom_in_button")
                )

                TopIconBtn(
                    icon = if (uiState.isCurrentUrlBookmarked) Icons.Default.Star else Icons.Default.StarOutline,
                    contentDescription = "Toggle Bookmark",
                    active = uiState.isCurrentUrlBookmarked,
                    activeColor = GoldAccent,
                    onClick = onToggleBookmark,
                    modifier = Modifier.testTag("top_bookmark_button")
                )

                TopIconBtn(
                    icon = Icons.Default.Bookmarks,
                    contentDescription = "Bookmarks & History",
                    onClick = onOpenBookmarksDrawer,
                    modifier = Modifier.testTag("top_library_button")
                )

                TopIconBtn(
                    icon = Icons.Default.VisibilityOff,
                    contentDescription = "Toggle Incognito Mode",
                    active = uiState.isIncognitoMode,
                    activeColor = IncognitoPurple,
                    onClick = onToggleIncognito,
                    modifier = Modifier.testTag("top_incognito_button")
                )

                TopIconBtn(
                    icon = Icons.Default.VpnKey,
                    contentDescription = "VPN Shield",
                    active = uiState.vpnStatus.isConnected,
                    activeColor = EmeraldShield,
                    onClick = onOpenVpnDialog,
                    modifier = Modifier.testTag("top_vpn_button")
                )

                if (isPipSupported) {
                    TopIconBtn(
                        icon = Icons.Default.PictureInPictureAlt,
                        contentDescription = "Enter Picture-in-Picture",
                        active = uiState.isFullscreenVideo || uiState.isHtml5VideoPlaying,
                        activeColor = GoldAccent,
                        onClick = onEnterPip,
                        modifier = Modifier.testTag("top_pip_button")
                    )
                }

                TopIconBtn(
                    icon = Icons.Default.Download,
                    contentDescription = "Downloads & PDF Reader",
                    onClick = onOpenDownloads,
                    modifier = Modifier.testTag("top_downloads_button")
                )

                TopIconBtn(
                    icon = Icons.Default.Settings,
                    contentDescription = "Browser Settings",
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("top_settings_button")
                )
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun TopIconBtn(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    active: Boolean = false,
    activeColor: Color = ElectricCyan
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        colors = IconButtonDefaults.colors(
            containerColor = if (active) activeColor.copy(alpha = 0.22f) else TheaterSurfaceElevated,
            contentColor = when {
                !enabled -> MutedSlate.copy(alpha = 0.45f)
                active -> activeColor
                else -> CrispWhite
            },
            focusedContainerColor = ElectricCyan,
            focusedContentColor = TheaterVoid,
            disabledContainerColor = TheaterSurfaceElevated.copy(alpha = 0.5f),
            disabledContentColor = MutedSlate.copy(alpha = 0.35f)
        ),
        border = IconButtonDefaults.border(
            focusedBorder = Border(BorderStroke(2.dp, CrispWhite))
        ),
        modifier = modifier.size(48.dp)
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(20.dp))
    }
}
