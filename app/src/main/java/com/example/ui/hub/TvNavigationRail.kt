package com.example.ui.hub

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HubSection
import com.example.ui.BrowserUiState
import com.example.ui.components.RevealPlacement
import com.example.ui.components.TvRevealIconButton
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncognitoPurple
import com.example.ui.theme.KidsTeal
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated

/**
 * Clean, icon-only side navigation rail for TV and Expanded screens.
 * Button names stay hidden until the user overlays a cursor or moves D-pad focus across items.
 */
@Composable
fun TvNavigationRail(
    uiState: BrowserUiState,
    onSelectSection: (HubSection) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onToggleAdBlocker: () -> Unit,
    onToggleKidsMode: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenVpn: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    RailColumnContent(
        uiState = uiState,
        railWidth = 88.dp,
        buttonSize = 52.dp,
        iconSize = 24.dp,
        onSelectSection = onSelectSection,
        onOpenBookmarks = onOpenBookmarks,
        onOpenHistory = onOpenHistory,
        onToggleAdBlocker = onToggleAdBlocker,
        onToggleKidsMode = onToggleKidsMode,
        onToggleIncognito = onToggleIncognito,
        onOpenVpn = onOpenVpn,
        onToggleTheme = onToggleTheme,
        onOpenHelp = onOpenHelp,
        onOpenSettings = onOpenSettings,
        modifier = modifier
    )
}

/**
 * Slim 76.dp icon-only side rail for Medium screens (foldables, small tablets, landscape phones).
 */
@Composable
fun TvCompactNavigationRail(
    uiState: BrowserUiState,
    onSelectSection: (HubSection) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onToggleAdBlocker: () -> Unit,
    onToggleKidsMode: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenVpn: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    RailColumnContent(
        uiState = uiState,
        railWidth = 76.dp,
        buttonSize = 48.dp,
        iconSize = 22.dp,
        onSelectSection = onSelectSection,
        onOpenBookmarks = onOpenBookmarks,
        onOpenHistory = onOpenHistory,
        onToggleAdBlocker = onToggleAdBlocker,
        onToggleKidsMode = onToggleKidsMode,
        onToggleIncognito = onToggleIncognito,
        onOpenVpn = onOpenVpn,
        onToggleTheme = onToggleTheme,
        onOpenHelp = onOpenHelp,
        onOpenSettings = onOpenSettings,
        modifier = modifier
    )
}

@Composable
private fun RailColumnContent(
    uiState: BrowserUiState,
    railWidth: Dp,
    buttonSize: Dp,
    iconSize: Dp,
    onSelectSection: (HubSection) -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onToggleAdBlocker: () -> Unit,
    onToggleKidsMode: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenVpn: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalBlocked = uiState.tabs.sumOf { it.blockedCount }

    Column(
        modifier = modifier
            .width(railWidth)
            .fillMaxHeight()
            .background(TheaterSurface)
            .border(1.dp, SubtleBorder)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.yv_logo),
            contentDescription = "Smart TV Browser by YV",
            modifier = Modifier
                .size(buttonSize - 6.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(1.5.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
        )

        Spacer(modifier = Modifier.height(2.dp))

        TvRevealIconButton(
            label = "Home",
            onClick = { onSelectSection(HubSection.HOME) },
            active = uiState.activeHubSection == HubSection.HOME,
            activeColor = ElectricCyan,
            containerColor = if (uiState.activeHubSection == HubSection.HOME) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
            borderColor = if (uiState.activeHubSection == HubSection.HOME) ElectricCyan.copy(alpha = 0.72f) else Color.Transparent,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_home")
        ) {
            Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(iconSize))
        }

        TvRevealIconButton(
            label = "Videos",
            onClick = { onSelectSection(HubSection.VIDEOS) },
            active = uiState.activeHubSection == HubSection.VIDEOS,
            activeColor = ElectricCyan,
            containerColor = if (uiState.activeHubSection == HubSection.VIDEOS) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
            borderColor = if (uiState.activeHubSection == HubSection.VIDEOS) ElectricCyan.copy(alpha = 0.72f) else Color.Transparent,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_videos")
        ) {
            Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(iconSize))
        }

        if (!uiState.preferences.kidsModeEnabled) {
            TvRevealIconButton(
                label = "News",
                onClick = { onSelectSection(HubSection.NEWS) },
                active = uiState.activeHubSection == HubSection.NEWS,
                activeColor = ElectricCyan,
                containerColor = if (uiState.activeHubSection == HubSection.NEWS) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
                borderColor = if (uiState.activeHubSection == HubSection.NEWS) ElectricCyan.copy(alpha = 0.72f) else Color.Transparent,
                revealPlacement = RevealPlacement.End,
                modifier = Modifier
                    .size(buttonSize)
                    .testTag("rail_news")
            ) {
                Icon(Icons.Default.Newspaper, contentDescription = null, modifier = Modifier.size(iconSize))
            }
        }

        TvRevealIconButton(
            label = "Quicklinks",
            onClick = { onSelectSection(HubSection.QUICKLINKS) },
            active = uiState.activeHubSection == HubSection.QUICKLINKS,
            activeColor = ElectricCyan,
            containerColor = if (uiState.activeHubSection == HubSection.QUICKLINKS) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
            borderColor = if (uiState.activeHubSection == HubSection.QUICKLINKS) ElectricCyan.copy(alpha = 0.72f) else Color.Transparent,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_quicklinks")
        ) {
            Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(iconSize))
        }

        TvRevealIconButton(
            label = "Downloads",
            onClick = { onSelectSection(HubSection.DOWNLOADS) },
            active = uiState.activeHubSection == HubSection.DOWNLOADS,
            activeColor = ElectricCyan,
            containerColor = if (uiState.activeHubSection == HubSection.DOWNLOADS) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
            borderColor = if (uiState.activeHubSection == HubSection.DOWNLOADS) ElectricCyan.copy(alpha = 0.72f) else Color.Transparent,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_downloads")
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(iconSize))
        }

        val bookmarksActive = uiState.isBookmarksDrawerOpen && uiState.bookmarksDrawerInitialTab == 0
        val historyActive = uiState.isBookmarksDrawerOpen && uiState.bookmarksDrawerInitialTab == 1

        TvRevealIconButton(
            label = "Bookmarks (${uiState.bookmarks.size})",
            onClick = onOpenBookmarks,
            active = bookmarksActive,
            activeColor = GoldAccent,
            containerColor = if (bookmarksActive) GoldAccent.copy(alpha = 0.16f) else Color.Transparent,
            borderColor = if (bookmarksActive) GoldAccent.copy(alpha = 0.72f) else Color.Transparent,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_library")
        ) {
            Icon(Icons.Default.Bookmarks, contentDescription = null, modifier = Modifier.size(iconSize))
        }

        TvRevealIconButton(
            label = "History (${uiState.history.size})",
            onClick = onOpenHistory,
            active = historyActive,
            activeColor = ElectricCyan,
            containerColor = if (historyActive) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
            borderColor = if (historyActive) ElectricCyan.copy(alpha = 0.72f) else Color.Transparent,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_history")
        ) {
            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(iconSize))
        }

        HorizontalDivider(
            color = SubtleBorder,
            modifier = Modifier.padding(vertical = 4.dp)
        )

        TvRevealIconButton(
            label = if (uiState.preferences.adBlockerEnabled) {
                if (totalBlocked > 0) "AdBlock ON ($totalBlocked blocked)" else "AdBlock ON"
            } else {
                "AdBlock OFF"
            },
            onClick = onToggleAdBlocker,
            active = uiState.preferences.adBlockerEnabled,
            activeColor = EmeraldShield,
            containerColor = if (uiState.preferences.adBlockerEnabled) EmeraldShield.copy(alpha = 0.16f) else TheaterSurfaceElevated.copy(alpha = 0.72f),
            contentColor = if (uiState.preferences.adBlockerEnabled) EmeraldShield else CrispWhite.copy(alpha = 0.85f),
            showActiveDot = true,
            badgeText = if (uiState.preferences.adBlockerEnabled && totalBlocked > 0) "$totalBlocked" else null,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_adblocker")
        ) {
            Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(iconSize - 2.dp))
        }

        TvRevealIconButton(
            label = if (uiState.preferences.kidsModeEnabled) "Kids Mode ON" else "Kids Mode",
            onClick = onToggleKidsMode,
            active = uiState.preferences.kidsModeEnabled,
            activeColor = KidsTeal,
            containerColor = if (uiState.preferences.kidsModeEnabled) KidsTeal.copy(alpha = 0.16f) else TheaterSurfaceElevated.copy(alpha = 0.72f),
            contentColor = if (uiState.preferences.kidsModeEnabled) KidsTeal else CrispWhite.copy(alpha = 0.85f),
            showActiveDot = true,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_kids_mode")
        ) {
            Icon(Icons.Default.ChildCare, contentDescription = null, modifier = Modifier.size(iconSize - 2.dp))
        }

        TvRevealIconButton(
            label = if (uiState.isIncognitoMode) "Incognito ON" else "Incognito",
            onClick = onToggleIncognito,
            active = uiState.isIncognitoMode,
            activeColor = IncognitoPurple,
            containerColor = if (uiState.isIncognitoMode) IncognitoPurple.copy(alpha = 0.16f) else TheaterSurfaceElevated.copy(alpha = 0.72f),
            contentColor = if (uiState.isIncognitoMode) IncognitoPurple else CrispWhite.copy(alpha = 0.85f),
            showActiveDot = true,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_incognito")
        ) {
            Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(iconSize - 2.dp))
        }

        TvRevealIconButton(
            label = if (uiState.vpnStatus.isConnected) "VPN ON (${uiState.vpnStatus.activeRegion.label})" else "VPN Shield",
            onClick = onOpenVpn,
            active = uiState.vpnStatus.isConnected,
            activeColor = EmeraldShield,
            containerColor = if (uiState.vpnStatus.isConnected) EmeraldShield.copy(alpha = 0.16f) else TheaterSurfaceElevated.copy(alpha = 0.72f),
            contentColor = if (uiState.vpnStatus.isConnected) EmeraldShield else CrispWhite.copy(alpha = 0.85f),
            showActiveDot = true,
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_vpn")
        ) {
            Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(iconSize - 2.dp))
        }

        TvRevealIconButton(
            label = if (uiState.preferences.isDarkTheme) "Light Mode" else "Dark Mode",
            onClick = onToggleTheme,
            active = !uiState.preferences.isDarkTheme,
            activeColor = GoldAccent,
            containerColor = if (!uiState.preferences.isDarkTheme) GoldAccent.copy(alpha = 0.16f) else TheaterSurfaceElevated.copy(alpha = 0.72f),
            contentColor = if (!uiState.preferences.isDarkTheme) GoldAccent else CrispWhite.copy(alpha = 0.85f),
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_theme")
        ) {
            Icon(
                imageVector = if (uiState.preferences.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                contentDescription = null,
                modifier = Modifier.size(iconSize - 2.dp)
            )
        }

        TvRevealIconButton(
            label = "Help, Privacy & Terms",
            onClick = onOpenHelp,
            active = uiState.activeComplianceTab != null,
            activeColor = ElectricCyan,
            containerColor = if (uiState.activeComplianceTab != null) ElectricCyan.copy(alpha = 0.16f) else TheaterSurfaceElevated.copy(alpha = 0.72f),
            contentColor = CrispWhite.copy(alpha = 0.85f),
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_help")
        ) {
            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(iconSize - 2.dp))
        }

        TvRevealIconButton(
            label = "Settings",
            onClick = onOpenSettings,
            active = false,
            activeColor = ElectricCyan,
            containerColor = TheaterSurfaceElevated.copy(alpha = 0.72f),
            contentColor = CrispWhite.copy(alpha = 0.85f),
            revealPlacement = RevealPlacement.End,
            modifier = Modifier
                .size(buttonSize)
                .testTag("rail_settings")
        ) {
            Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(iconSize - 2.dp))
        }
    }
}

/**
 * Clean icon-only bottom navigation bar for Compact screens (< 600.dp portrait phones / split windows).
 * Destination names reveal above each button on cursor hover, focus, or press.
 */
@Composable
fun MobileBottomNavigationBar(
    uiState: BrowserUiState,
    onSelectSection: (HubSection) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(TheaterSurface)
            .border(1.dp, SubtleBorder)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TvRevealIconButton(
            label = "Home",
            onClick = { onSelectSection(HubSection.HOME) },
            active = uiState.activeHubSection == HubSection.HOME,
            activeColor = ElectricCyan,
            containerColor = if (uiState.activeHubSection == HubSection.HOME) ElectricCyan.copy(alpha = 0.18f) else Color.Transparent,
            borderColor = if (uiState.activeHubSection == HubSection.HOME) ElectricCyan.copy(alpha = 0.7f) else Color.Transparent,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("rail_home")
        ) {
            Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(22.dp))
        }

        TvRevealIconButton(
            label = "Videos",
            onClick = { onSelectSection(HubSection.VIDEOS) },
            active = uiState.activeHubSection == HubSection.VIDEOS,
            activeColor = ElectricCyan,
            containerColor = if (uiState.activeHubSection == HubSection.VIDEOS) ElectricCyan.copy(alpha = 0.18f) else Color.Transparent,
            borderColor = if (uiState.activeHubSection == HubSection.VIDEOS) ElectricCyan.copy(alpha = 0.7f) else Color.Transparent,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("rail_videos")
        ) {
            Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(22.dp))
        }

        if (!uiState.preferences.kidsModeEnabled) {
            TvRevealIconButton(
                label = "News",
                onClick = { onSelectSection(HubSection.NEWS) },
                active = uiState.activeHubSection == HubSection.NEWS,
                activeColor = ElectricCyan,
                containerColor = if (uiState.activeHubSection == HubSection.NEWS) ElectricCyan.copy(alpha = 0.18f) else Color.Transparent,
                borderColor = if (uiState.activeHubSection == HubSection.NEWS) ElectricCyan.copy(alpha = 0.7f) else Color.Transparent,
                revealPlacement = RevealPlacement.Above,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("rail_news")
            ) {
                Icon(Icons.Default.Newspaper, contentDescription = null, modifier = Modifier.size(22.dp))
            }
        }

        TvRevealIconButton(
            label = "Quicklinks",
            onClick = { onSelectSection(HubSection.QUICKLINKS) },
            active = uiState.activeHubSection == HubSection.QUICKLINKS,
            activeColor = ElectricCyan,
            containerColor = if (uiState.activeHubSection == HubSection.QUICKLINKS) ElectricCyan.copy(alpha = 0.18f) else Color.Transparent,
            borderColor = if (uiState.activeHubSection == HubSection.QUICKLINKS) ElectricCyan.copy(alpha = 0.7f) else Color.Transparent,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("rail_quicklinks")
        ) {
            Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(22.dp))
        }

        TvRevealIconButton(
            label = "Downloads",
            onClick = { onSelectSection(HubSection.DOWNLOADS) },
            active = uiState.activeHubSection == HubSection.DOWNLOADS,
            activeColor = ElectricCyan,
            containerColor = if (uiState.activeHubSection == HubSection.DOWNLOADS) ElectricCyan.copy(alpha = 0.18f) else Color.Transparent,
            borderColor = if (uiState.activeHubSection == HubSection.DOWNLOADS) ElectricCyan.copy(alpha = 0.7f) else Color.Transparent,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("rail_downloads")
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(22.dp))
        }
    }
}
