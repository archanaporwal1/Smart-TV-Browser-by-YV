package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserPreferencesState
import com.example.data.local.HistoryEntity
import com.example.data.model.BrowserTab
import com.example.data.model.SearchEngine
import com.example.data.model.UserAgentMode
import com.example.data.model.VpnRegion
import com.example.ui.PinPromptMode
import com.example.ui.theme.CoralDanger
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
import com.example.vpn.VpnStatus

@Composable
private fun ModalScrim(
    onDismiss: () -> Unit,
    alignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit
) {
    BackHandler { onDismiss() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            )
            .padding(32.dp),
        contentAlignment = alignment
    ) {
        Box(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun TabSwitcherDialog(
    tabs: List<BrowserTab>,
    activeTabId: String,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (incognito: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 520.dp, max = 720.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .padding(24.dp)
                .testTag("tab_switcher_dialog"),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Open Tabs (${tabs.size})", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onNewTab(false) },
                        colors = ButtonDefaults.colors(
                            containerColor = ElectricCyan,
                            contentColor = TheaterVoid,
                            focusedContainerColor = CrispWhite,
                            focusedContentColor = TheaterVoid
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .focusRequester(focusRequester)
                            .testTag("new_tab_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" New Tab", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onNewTab(true) },
                        colors = ButtonDefaults.colors(
                            containerColor = IncognitoPurple.copy(alpha = 0.22f),
                            contentColor = IncognitoPurple,
                            focusedContainerColor = IncognitoPurple,
                            focusedContentColor = TheaterVoid
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("new_incognito_tab_button")
                    ) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Incognito", fontWeight = FontWeight.Bold)
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.height(300.dp)
            ) {
                items(tabs, key = { it.id }) { tab ->
                    val isActive = tab.id == activeTabId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { onSelectTab(tab.id) },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = if (isActive) ElectricCyan.copy(alpha = 0.16f) else TheaterSurfaceElevated,
                                contentColor = CrispWhite,
                                focusedContainerColor = ElectricCyan,
                                focusedContentColor = TheaterVoid
                            ),
                            border = ClickableSurfaceDefaults.border(
                                border = Border(
                                    BorderStroke(
                                        1.5.dp,
                                        when {
                                            isActive -> ElectricCyan
                                            tab.isIncognito -> IncognitoPurple
                                            else -> SubtleBorder
                                        }
                                    )
                                ),
                                focusedBorder = Border(BorderStroke(2.5.dp, CrispWhite))
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (tab.isIncognito) {
                                    Icon(Icons.Default.VisibilityOff, contentDescription = "Incognito Tab", tint = IncognitoPurple)
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tab.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = tab.url.ifBlank { "Home Hub" },
                                        fontSize = 13.sp,
                                        color = MutedSlate,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (tab.blockedCount > 0) {
                                    Text("${tab.blockedCount} ads", fontSize = 12.sp, color = EmeraldShield, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        IconButton(
                            onClick = { onCloseTab(tab.id) },
                            colors = IconButtonDefaults.colors(
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CoralDanger,
                                focusedContainerColor = CoralDanger,
                                focusedContentColor = TheaterVoid
                            ),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close tab")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SearchEnginePickerDialog(
    activeEngine: SearchEngine,
    onSelectEngine: (SearchEngine) -> Unit,
    onDismiss: () -> Unit
) {
    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 420.dp, max = 520.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .padding(24.dp)
                .testTag("search_engine_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("Choose Search Engine", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
            SearchEngine.entries.forEach { engine ->
                val selected = engine == activeEngine
                Surface(
                    onClick = { onSelectEngine(engine) },
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (selected) ElectricCyan.copy(alpha = 0.18f) else TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.5.dp, if (selected) ElectricCyan else SubtleBorder)),
                        focusedBorder = Border(BorderStroke(2.5.dp, CrispWhite))
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("engine_option_${engine.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(engine.displayName, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        if (selected) {
                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = GoldAccent)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun VpnControlDialog(
    vpnStatus: VpnStatus,
    selectedRegion: VpnRegion,
    onToggleVpn: () -> Unit,
    onSelectRegion: (VpnRegion) -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 480.dp, max = 600.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .padding(24.dp)
                .testTag("vpn_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.VpnKey,
                        contentDescription = null,
                        tint = if (vpnStatus.isConnected) EmeraldShield else GoldAccent
                    )
                    Column {
                        Text("Built-in VPN Shield", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                        Text(vpnStatus.statusDetail, fontSize = 13.sp, color = if (vpnStatus.isConnected) EmeraldShield else MutedSlate)
                    }
                }

                Button(
                    onClick = onToggleVpn,
                    colors = ButtonDefaults.colors(
                        containerColor = if (vpnStatus.isConnected) CoralDanger else EmeraldShield,
                        contentColor = TheaterVoid,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .focusRequester(focusRequester)
                        .testTag("vpn_toggle_button")
                ) {
                    Text(
                        text = if (vpnStatus.isConnected) "Disconnect" else "Connect VPN",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text("Server Region (Local VpnService Scaffold)", fontSize = 14.sp, color = MutedSlate)

            VpnRegion.entries.forEach { region ->
                val isSelected = region == selectedRegion
                Surface(
                    onClick = { onSelectRegion(region) },
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (isSelected) ElectricCyan.copy(alpha = 0.16f) else TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.5.dp, if (isSelected) ElectricCyan else SubtleBorder)),
                        focusedBorder = Border(BorderStroke(2.5.dp, CrispWhite))
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(region.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(region.pingHint, fontSize = 13.sp, color = GoldAccent)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun SettingsDialog(
    preferences: BrowserPreferencesState,
    hasIncognitoPin: Boolean,
    onSelectUserAgent: (UserAgentMode) -> Unit,
    onToggleAdBlocker: (Boolean) -> Unit,
    onToggleSecureMode: (Boolean) -> Unit,
    onOpenSetIncognitoPin: () -> Unit,
    onClearIncognitoPin: () -> Unit,
    onClearHistory: () -> Unit,
    onClearCacheAndCookies: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .widthIn(min = 540.dp, max = 660.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .padding(24.dp)
                .testTag("settings_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Browser & Privacy Settings", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                IconButton(
                    onClick = onDismiss,
                    colors = IconButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Settings")
                }
            }

            Text("User-Agent Profile", fontSize = 14.sp, color = MutedSlate)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                UserAgentMode.entries.forEach { mode ->
                    val selected = mode == preferences.userAgentMode
                    Button(
                        onClick = { onSelectUserAgent(mode) },
                        colors = ButtonDefaults.colors(
                            containerColor = if (selected) ElectricCyan else TheaterSurfaceElevated,
                            contentColor = if (selected) TheaterVoid else CrispWhite,
                            focusedContainerColor = CrispWhite,
                            focusedContentColor = TheaterVoid
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(mode.displayName, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            SettingToggleRow(
                title = "Ad & Tracker Blocker",
                subtitle = "Blocks third-party ad networks and popup windows",
                enabled = preferences.adBlockerEnabled,
                onClick = { onToggleAdBlocker(!preferences.adBlockerEnabled) }
            )

            SettingToggleRow(
                title = "Secure Mode",
                subtitle = "Blocks 3rd-party cookies, upgrades HTTP to HTTPS, and injects anti-fingerprinting JS",
                enabled = preferences.secureModeEnabled,
                onClick = { onToggleSecureMode(!preferences.secureModeEnabled) }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = if (hasIncognitoPin) onClearIncognitoPin else onOpenSetIncognitoPin,
                    colors = ButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = IncognitoPurple,
                        focusedContainerColor = IncognitoPurple,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (hasIncognitoPin) " Remove Incognito PIN" else " Set Incognito PIN", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onClearHistory,
                    colors = ButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Clear History", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = onClearCacheAndCookies,
                    colors = ButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CoralDanger,
                        focusedContainerColor = CoralDanger,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Wipe Cache", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = TheaterSurfaceElevated,
            contentColor = CrispWhite,
            focusedContainerColor = ElectricCyan,
            focusedContentColor = TheaterVoid
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (enabled) EmeraldShield else SubtleBorder)),
            focusedBorder = Border(BorderStroke(2.5.dp, CrispWhite))
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 12.sp, color = MutedSlate)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Shield,
                    contentDescription = null,
                    tint = if (enabled) EmeraldShield else MutedSlate,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (enabled) "ON" else "OFF",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (enabled) EmeraldShield else MutedSlate
                )
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun BookmarksAndHistoryDrawer(
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    onOpenUrl: (String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(0) }

    ModalScrim(onDismiss = onDismiss, alignment = Alignment.CenterEnd) {
        Column(
            modifier = Modifier
                .width(440.dp)
                .fillMaxHeight()
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .padding(20.dp)
                .testTag("bookmarks_history_drawer"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                IconButton(
                    onClick = onDismiss,
                    colors = IconButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Drawer")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = { activeTab = 0 },
                    colors = ButtonDefaults.colors(
                        containerColor = if (activeTab == 0) ElectricCyan else TheaterSurfaceElevated,
                        contentColor = if (activeTab == 0) TheaterVoid else CrispWhite,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Bookmarks (${bookmarks.size})", fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { activeTab = 1 },
                    colors = ButtonDefaults.colors(
                        containerColor = if (activeTab == 1) ElectricCyan else TheaterSurfaceElevated,
                        contentColor = if (activeTab == 1) TheaterVoid else CrispWhite,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("History (${history.size})", fontWeight = FontWeight.SemiBold)
                }
            }

            if (activeTab == 1 && history.isNotEmpty()) {
                Button(
                    onClick = onClearHistory,
                    colors = ButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CoralDanger,
                        focusedContainerColor = CoralDanger,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Clear All History", fontWeight = FontWeight.SemiBold)
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (activeTab == 0) {
                    items(bookmarks, key = { it.id }) { bm ->
                        LibraryRow(
                            title = bm.title,
                            url = bm.url,
                            onOpen = { onOpenUrl(bm.url) },
                            onDelete = { onDeleteBookmark(bm.id) }
                        )
                    }
                } else {
                    items(history, key = { it.id }) { item ->
                        LibraryRow(
                            title = item.title,
                            url = item.url,
                            onOpen = { onOpenUrl(item.url) },
                            onDelete = { onDeleteHistory(item.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun LibraryRow(
    title: String,
    url: String,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            onClick = onOpen,
            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(10.dp)),
            colors = ClickableSurfaceDefaults.colors(
                containerColor = TheaterSurfaceElevated,
                contentColor = CrispWhite,
                focusedContainerColor = ElectricCyan,
                focusedContentColor = TheaterVoid
            ),
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(url, fontSize = 12.sp, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        IconButton(
            onClick = onDelete,
            colors = IconButtonDefaults.colors(
                containerColor = TheaterSurfaceElevated,
                contentColor = CoralDanger,
                focusedContainerColor = CoralDanger,
                focusedContentColor = TheaterVoid
            ),
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Default.Delete, contentDescription = "Delete item", modifier = Modifier.size(18.dp))
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun PinEntryDialog(
    mode: PinPromptMode,
    error: String?,
    onSubmitPin: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var pinDigits by remember(mode) { mutableStateOf("") }
    val firstKeyFocus = remember { FocusRequester() }
    LaunchedEffect(mode) { runCatching { firstKeyFocus.requestFocus() } }

    val (title, subtitle, accent) = when (mode) {
        PinPromptMode.SET_KIDS_PIN -> Triple("Set 4-Digit Kids Mode PIN", "Required to exit Kids Safe Mode later", KidsTeal)
        PinPromptMode.UNLOCK_KIDS_MODE -> Triple("Unlock Kids Safe Mode", "Enter your 4-digit parent PIN", KidsTeal)
        PinPromptMode.SET_INCOGNITO_PIN -> Triple("Set Incognito PIN Lock", "Protect private browsing tabs with a 4-digit PIN", IncognitoPurple)
        PinPromptMode.UNLOCK_INCOGNITO -> Triple("Enter Incognito PIN", "Unlock Incognito browsing mode", IncognitoPurple)
    }

    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .width(420.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, accent, RoundedCornerShape(20.dp))
                .padding(24.dp)
                .testTag("pin_entry_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, fontSize = 21.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
            Text(subtitle, fontSize = 14.sp, color = MutedSlate)

            // 4-dot PIN indicator
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(4) { index ->
                    val filled = index < pinDigits.length
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                if (filled) accent.copy(alpha = 0.25f) else TheaterSurfaceElevated,
                                RoundedCornerShape(10.dp)
                            )
                            .border(1.5.dp, if (filled) accent else SubtleBorder, RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(if (filled) "•" else "", fontSize = 24.sp, color = CrispWhite, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (!error.isNullOrBlank()) {
                Text(error, fontSize = 13.sp, color = CoralDanger, fontWeight = FontWeight.SemiBold)
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("CLR", "0", "DEL")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEachIndexed { rIdx, row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEachIndexed { cIdx, key ->
                            val mod = if (rIdx == 0 && cIdx == 0) {
                                Modifier.focusRequester(firstKeyFocus)
                            } else {
                                Modifier
                            }
                            Button(
                                onClick = {
                                    when (key) {
                                        "CLR" -> pinDigits = ""
                                        "DEL" -> if (pinDigits.isNotEmpty()) pinDigits = pinDigits.dropLast(1)
                                        else -> if (pinDigits.length < 4) {
                                            val updated = pinDigits + key
                                            pinDigits = updated
                                            if (updated.length == 4) {
                                                onSubmitPin(updated)
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.colors(
                                    containerColor = TheaterSurfaceElevated,
                                    contentColor = CrispWhite,
                                    focusedContainerColor = ElectricCyan,
                                    focusedContentColor = TheaterVoid
                                ),
                                modifier = mod
                                    .size(width = 96.dp, height = 48.dp)
                                    .testTag("pin_key_$key")
                            ) {
                                if (key == "DEL") {
                                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Backspace", modifier = Modifier.size(18.dp))
                                } else {
                                    Text(key, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = MutedSlate,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSubmitPin(pinDigits) },
                    enabled = pinDigits.length == 4,
                    colors = ButtonDefaults.colors(
                        containerColor = accent,
                        contentColor = TheaterVoid,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Confirm", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun AddQuicklinkDialog(
    onAddQuicklink: (title: String, url: String) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }

    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .width(480.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .padding(24.dp)
                .testTag("add_quicklink_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("Pin Quicklink", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Title", fontSize = 14.sp, color = MutedSlate)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(TheaterSurfaceElevated, RoundedCornerShape(10.dp))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (title.isEmpty()) Text("e.g. Wikipedia", color = MutedSlate, fontSize = 15.sp)
                    BasicTextField(
                        value = title,
                        onValueChange = { title = it },
                        singleLine = true,
                        textStyle = TextStyle(color = CrispWhite, fontSize = 15.sp),
                        cursorBrush = SolidColor(ElectricCyan),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Website URL", fontSize = 14.sp, color = MutedSlate)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .background(TheaterSurfaceElevated, RoundedCornerShape(10.dp))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(10.dp))
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (url.isEmpty()) Text("e.g. wikipedia.org", color = MutedSlate, fontSize = 15.sp)
                    BasicTextField(
                        value = url,
                        onValueChange = { url = it },
                        singleLine = true,
                        textStyle = TextStyle(color = CrispWhite, fontSize = 15.sp),
                        cursorBrush = SolidColor(ElectricCyan),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = MutedSlate,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onAddQuicklink(title, url) },
                    enabled = url.isNotBlank(),
                    colors = ButtonDefaults.colors(
                        containerColor = ElectricCyan,
                        contentColor = TheaterVoid,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Pin to Hub", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
