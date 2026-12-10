package com.example.ui.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.R
import com.example.data.model.HubSection
import com.example.ui.BrowserUiState
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.IncognitoPurple
import com.example.ui.theme.KidsTeal
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterVoid

@Composable
fun TvNavigationRail(
    uiState: BrowserUiState,
    onSelectSection: (HubSection) -> Unit,
    onToggleKidsMode: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenVpn: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(216.dp)
            .fillMaxHeight()
            .background(TheaterSurface)
            .border(1.dp, SubtleBorder)
            .padding(horizontal = 14.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // YV Brand Crest
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.yv_logo),
                    contentDescription = "YV Logo",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .border(1.5.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                )
                Column {
                    Text(
                        text = "Smart TV",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrispWhite
                    )
                    Text(
                        text = "Browser by YV",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = GoldAccent
                    )
                }
            }

            RailNavItem(
                label = "Home",
                icon = Icons.Default.Home,
                selected = uiState.activeHubSection == HubSection.HOME,
                onClick = { onSelectSection(HubSection.HOME) },
                modifier = Modifier.testTag("rail_home")
            )

            RailNavItem(
                label = "Videos",
                icon = Icons.Default.PlayCircle,
                selected = uiState.activeHubSection == HubSection.VIDEOS,
                onClick = { onSelectSection(HubSection.VIDEOS) },
                modifier = Modifier.testTag("rail_videos")
            )

            if (!uiState.preferences.kidsModeEnabled) {
                RailNavItem(
                    label = "News",
                    icon = Icons.Default.Newspaper,
                    selected = uiState.activeHubSection == HubSection.NEWS,
                    onClick = { onSelectSection(HubSection.NEWS) },
                    modifier = Modifier.testTag("rail_news")
                )
            }

            RailNavItem(
                label = "Quicklinks",
                icon = Icons.Default.GridView,
                selected = uiState.activeHubSection == HubSection.QUICKLINKS,
                onClick = { onSelectSection(HubSection.QUICKLINKS) },
                modifier = Modifier.testTag("rail_quicklinks")
            )

            RailNavItem(
                label = "Downloads",
                icon = Icons.Default.Download,
                selected = uiState.activeHubSection == HubSection.DOWNLOADS,
                onClick = { onSelectSection(HubSection.DOWNLOADS) },
                modifier = Modifier.testTag("rail_downloads")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            RailUtilityButton(
                label = if (uiState.preferences.kidsModeEnabled) "Kids Mode ON" else "Kids Mode",
                icon = Icons.Default.ChildCare,
                active = uiState.preferences.kidsModeEnabled,
                activeColor = KidsTeal,
                onClick = onToggleKidsMode,
                modifier = Modifier.testTag("rail_kids_mode")
            )

            RailUtilityButton(
                label = if (uiState.isIncognitoMode) "Incognito ON" else "Incognito",
                icon = Icons.Default.VisibilityOff,
                active = uiState.isIncognitoMode,
                activeColor = IncognitoPurple,
                onClick = onToggleIncognito,
                modifier = Modifier.testTag("rail_incognito")
            )

            RailUtilityButton(
                label = if (uiState.vpnStatus.isConnected) "VPN ON" else "VPN Shield",
                icon = Icons.Default.VpnKey,
                active = uiState.vpnStatus.isConnected,
                activeColor = EmeraldShield,
                onClick = onOpenVpn,
                modifier = Modifier.testTag("rail_vpn")
            )

            RailUtilityButton(
                label = "Settings",
                icon = Icons.Default.Settings,
                active = false,
                activeColor = ElectricCyan,
                onClick = onOpenSettings,
                modifier = Modifier.testTag("rail_settings")
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun RailNavItem(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (selected) ElectricCyan.copy(alpha = 0.16f) else Color.Transparent,
            contentColor = if (selected) ElectricCyan else CrispWhite,
            focusedContainerColor = ElectricCyan,
            focusedContentColor = TheaterVoid
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(1.5.dp, if (selected) ElectricCyan.copy(alpha = 0.7f) else Color.Transparent)
            ),
            focusedBorder = Border(BorderStroke(2.5.dp, CrispWhite))
        ),
        glow = ClickableSurfaceDefaults.glow(
            focusedGlow = Glow(ElectricCyan.copy(alpha = 0.45f), 10.dp)
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = label,
                fontSize = 17.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun RailUtilityButton(
    label: String,
    icon: ImageVector,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = if (active) activeColor.copy(alpha = 0.18f) else TheaterSurfaceElevated,
            contentColor = if (active) activeColor else MutedSlate,
            focusedContainerColor = ElectricCyan,
            focusedContentColor = TheaterVoid
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(
                BorderStroke(1.dp, if (active) activeColor else SubtleBorder)
            ),
            focusedBorder = Border(BorderStroke(2.5.dp, CrispWhite))
        ),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(19.dp))
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
