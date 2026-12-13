package com.example.ui.overlays

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Cookie
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BrowserPreferencesState
import com.example.data.model.AdBlockLevel
import com.example.data.model.BrowserTab
import com.example.data.model.SearchEngine
import com.example.data.model.UserAgentMode
import com.example.data.model.VpnRegion
import com.example.ui.PinPromptMode
import com.example.ui.components.SearchEngineBrandLogo
import com.example.ui.components.TvClickButton
import com.example.ui.components.TvClickIconButton
import com.example.ui.components.TvClickSurface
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
internal fun ModalScrim(
    onDismiss: () -> Unit,
    alignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit
) {
    BackHandler { onDismiss() }
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .pointerInput(onDismiss) {
                detectTapGestures { onDismiss() }
            }
    ) {
        val hPad = if (maxWidth < 600.dp) 14.dp else 32.dp
        val vPad = if (maxHeight < 520.dp) 12.dp else 20.dp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = hPad, vertical = vPad),
            contentAlignment = alignment
        ) {
            Box(
                modifier = Modifier.pointerInput(Unit) {
                    detectTapGestures { }
                }
            ) {
                content()
            }
        }
    }
}

@Composable
fun TabSwitcherDialog(
    tabs: List<BrowserTab>,
    activeTabId: String,
    recentlyClosedCount: Int = 0,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (incognito: Boolean) -> Unit,
    onDuplicateTab: (String) -> Unit = {},
    onCloseOtherTabs: (String) -> Unit = {},
    onReopenClosedTab: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    ModalScrim(onDismiss = onDismiss) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp)
                .heightIn(max = 520.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .padding(20.dp)
                .testTag("tab_switcher_dialog")
        ) {
            val narrowHeader = maxWidth < 580.dp
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (narrowHeader) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Open Tabs (${tabs.size})",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrispWhite,
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp)
                            )
                            TvClickIconButton(
                                onClick = onDismiss,
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CrispWhite,
                                focusedContainerColor = ElectricCyan,
                                focusedContentColor = TheaterVoid,
                                revealLabel = "Close",
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("tab_switcher_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close Tab Switcher")
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TvClickButton(
                                onClick = { onNewTab(false) },
                                containerColor = ElectricCyan,
                                contentColor = TheaterVoid,
                                focusedContainerColor = CrispWhite,
                                focusedContentColor = TheaterVoid,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .focusRequester(focusRequester)
                                    .testTag("new_tab_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" New Tab", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            TvClickButton(
                                onClick = { onNewTab(true) },
                                containerColor = IncognitoPurple.copy(alpha = 0.22f),
                                contentColor = IncognitoPurple,
                                focusedContainerColor = IncognitoPurple,
                                focusedContentColor = TheaterVoid,
                                borderColor = IncognitoPurple.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("new_incognito_tab_button")
                            ) {
                                Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" Incognito", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Open Tabs (${tabs.size})",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrispWhite,
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp)
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (recentlyClosedCount > 0) {
                                TvClickButton(
                                    onClick = onReopenClosedTab,
                                    containerColor = TheaterSurfaceElevated,
                                    contentColor = GoldAccent,
                                    focusedContainerColor = GoldAccent,
                                    focusedContentColor = TheaterVoid,
                                    borderColor = GoldAccent.copy(alpha = 0.55f),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("reopen_closed_tab_button")
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(" Reopen ($recentlyClosedCount)", fontWeight = FontWeight.SemiBold)
                                }
                            }
                            TvClickButton(
                                onClick = { onNewTab(false) },
                                containerColor = ElectricCyan,
                                contentColor = TheaterVoid,
                                focusedContainerColor = CrispWhite,
                                focusedContentColor = TheaterVoid,
                                modifier = Modifier
                                    .height(48.dp)
                                    .focusRequester(focusRequester)
                                    .testTag("new_tab_button")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" New Tab", fontWeight = FontWeight.Bold)
                            }
                            TvClickButton(
                                onClick = { onNewTab(true) },
                                containerColor = IncognitoPurple.copy(alpha = 0.22f),
                                contentColor = IncognitoPurple,
                                focusedContainerColor = IncognitoPurple,
                                focusedContentColor = TheaterVoid,
                                borderColor = IncognitoPurple.copy(alpha = 0.5f),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("new_incognito_tab_button")
                            ) {
                                Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" Incognito", fontWeight = FontWeight.Bold)
                            }
                            TvClickIconButton(
                                onClick = onDismiss,
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CrispWhite,
                                focusedContainerColor = ElectricCyan,
                                focusedContentColor = TheaterVoid,
                                revealLabel = "Close",
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("tab_switcher_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close Tab Switcher")
                            }
                        }
                    }
                }
                if (narrowHeader && (recentlyClosedCount > 0 || tabs.size > 1)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (recentlyClosedCount > 0) {
                            TvClickButton(
                                onClick = onReopenClosedTab,
                                containerColor = TheaterSurfaceElevated,
                                contentColor = GoldAccent,
                                focusedContainerColor = GoldAccent,
                                focusedContentColor = TheaterVoid,
                                borderColor = GoldAccent.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("reopen_closed_tab_button")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" Reopen ($recentlyClosedCount)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                        if (tabs.size > 1) {
                            TvClickButton(
                                onClick = { onCloseOtherTabs(activeTabId) },
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CoralDanger,
                                focusedContainerColor = CoralDanger,
                                focusedContentColor = TheaterVoid,
                                borderColor = CoralDanger.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("close_other_tabs_button")
                            ) {
                                Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                                Text(" Close Others", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                            }
                        }
                    }
                } else if (!narrowHeader && tabs.size > 1) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TvClickButton(
                            onClick = { onCloseOtherTabs(activeTabId) },
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CoralDanger,
                            focusedContainerColor = CoralDanger,
                            focusedContentColor = TheaterVoid,
                            borderColor = CoralDanger.copy(alpha = 0.55f),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("close_other_tabs_button")
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Close Other Tabs", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                    }
                }

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.heightIn(max = 320.dp)
                ) {
                items(tabs, key = { it.id }) { tab ->
                    val isActive = tab.id == activeTabId
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvClickSurface(
                            onClick = { onSelectTab(tab.id) },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = if (isActive) ElectricCyan.copy(alpha = 0.16f) else TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            borderColor = when {
                                isActive -> ElectricCyan
                                tab.isIncognito -> IncognitoPurple
                                else -> SubtleBorder
                            },
                            focusedBorderColor = CrispWhite,
                            borderWidth = 1.5.dp,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (tab.isIncognito) {
                                    Icon(
                                        imageVector = Icons.Default.VisibilityOff,
                                        contentDescription = "Incognito Tab",
                                        tint = LocalContentColor.current
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tab.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        text = tab.url.ifBlank { "Home Hub" },
                                        fontSize = 13.sp,
                                        color = LocalContentColor.current.copy(alpha = 0.72f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (tab.zoomPercent != 100) {
                                    Box(
                                        modifier = Modifier
                                            .background(TheaterVoid.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("${tab.zoomPercent}%", fontSize = 12.sp, color = GoldAccent, fontWeight = FontWeight.Bold)
                                    }
                                }
                                if (tab.blockedCount > 0) {
                                    Box(
                                        modifier = Modifier
                                            .background(TheaterVoid.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text("${tab.blockedCount} ads", fontSize = 12.sp, color = EmeraldShield, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        TvClickIconButton(
                            onClick = { onDuplicateTab(tab.id) },
                            containerColor = TheaterSurfaceElevated,
                            contentColor = ElectricCyan,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Duplicate",
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("duplicate_tab_button_${tab.id}")
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Duplicate tab", modifier = Modifier.size(18.dp))
                        }

                        TvClickIconButton(
                            onClick = { onCloseTab(tab.id) },
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CoralDanger,
                            focusedContainerColor = CoralDanger,
                            focusedContentColor = TheaterVoid,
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
}

@Composable
fun SearchEnginePickerDialog(
    activeEngine: SearchEngine,
    onSelectEngine: (SearchEngine) -> Unit,
    onDismiss: () -> Unit
) {
    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp)
                .testTag("search_engine_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Choose Search Engine",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrispWhite,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 12.dp)
                )
                TvClickIconButton(
                    onClick = onDismiss,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    revealLabel = "Close",
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("search_engine_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Search Engine Picker")
                }
            }
            SearchEngine.entries.forEach { engine ->
                val selected = engine == activeEngine
                val engineHost = when (engine) {
                    SearchEngine.GOOGLE -> "google.com"
                    SearchEngine.BING -> "bing.com"
                    SearchEngine.YAHOO -> "search.yahoo.com"
                }
                TvClickSurface(
                    onClick = { onSelectEngine(engine) },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = if (selected) ElectricCyan.copy(alpha = 0.18f) else TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    borderColor = if (selected) ElectricCyan else SubtleBorder,
                    focusedBorderColor = CrispWhite,
                    borderWidth = 1.5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(60.dp)
                        .testTag("engine_option_${engine.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SearchEngineBrandLogo(engine = engine, size = 28.dp)
                            Column {
                                Text(engine.displayName, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    text = engineHost,
                                    fontSize = 12.sp,
                                    color = LocalContentColor.current.copy(alpha = 0.72f)
                                )
                            }
                        }
                        if (selected) {
                            Icon(Icons.Default.Check, contentDescription = "Selected", tint = LocalContentColor.current)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VpnControlDialog(
    vpnStatus: VpnStatus,
    selectedRegion: VpnRegion,
    dnsAdFilterEnabled: Boolean = true,
    onToggleVpn: () -> Unit,
    onSelectRegion: (VpnRegion) -> Unit,
    onToggleDnsAdFilter: (Boolean) -> Unit = {},
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focusRequester.requestFocus() } }

    ModalScrim(onDismiss = onDismiss) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 580.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp)
                .testTag("vpn_dialog")
        ) {
            val narrowHeader = maxWidth < 460.dp
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (narrowHeader) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.VpnKey,
                                    contentDescription = null,
                                    tint = if (vpnStatus.isConnected) EmeraldShield else GoldAccent
                                )
                                Column {
                                    Text("Built-in VPN Shield", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                                    Text(vpnStatus.statusDetail, fontSize = 13.sp, color = if (vpnStatus.isConnected) EmeraldShield else MutedSlate)
                                }
                            }
                            TvClickIconButton(
                                onClick = onDismiss,
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CrispWhite,
                                focusedContainerColor = ElectricCyan,
                                focusedContentColor = TheaterVoid,
                                revealLabel = "Close",
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("vpn_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close VPN Dialog")
                            }
                        }
                        TvClickButton(
                            onClick = onToggleVpn,
                            containerColor = if (vpnStatus.isConnected) CoralDanger else EmeraldShield,
                            contentColor = TheaterVoid,
                            focusedContainerColor = CrispWhite,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .fillMaxWidth()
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
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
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

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TvClickButton(
                                onClick = onToggleVpn,
                                containerColor = if (vpnStatus.isConnected) CoralDanger else EmeraldShield,
                                contentColor = TheaterVoid,
                                focusedContainerColor = CrispWhite,
                                focusedContentColor = TheaterVoid,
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
                            TvClickIconButton(
                                onClick = onDismiss,
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CrispWhite,
                                focusedContainerColor = ElectricCyan,
                                focusedContentColor = TheaterVoid,
                                revealLabel = "Close",
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("vpn_close_button")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Close VPN Dialog")
                            }
                        }
                    }
                }

                if (vpnStatus.isConnected) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(EmeraldShield.copy(alpha = 0.12f), RoundedCornerShape(14.dp))
                            .border(1.dp, EmeraldShield.copy(alpha = 0.5f), RoundedCornerShape(14.dp))
                            .padding(14.dp)
                            .testTag("vpn_telemetry_card"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            VpnMetricCell(
                                label = "DNS Encrypted",
                                value = "${vpnStatus.queriesSecured}",
                                accent = ElectricCyan,
                                modifier = Modifier.weight(1f)
                            )
                            VpnMetricCell(
                                label = "Trackers Blocked",
                                value = "${vpnStatus.domainsBlocked}",
                                accent = EmeraldShield,
                                modifier = Modifier.weight(1f)
                            )
                            VpnMetricCell(
                                label = "DoH Latency",
                                value = if (vpnStatus.lastLatencyMs > 0) "${vpnStatus.lastLatencyMs} ms" else "Ready",
                                accent = GoldAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (vpnStatus.lastBlockedDomain.isNotBlank()) {
                            Text(
                                text = "Last Sinkholed: ${vpnStatus.lastBlockedDomain}",
                                fontSize = 12.sp,
                                color = MutedSlate,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                SettingToggleRow(
                    title = "VPN DNS Ad-Firewall",
                    subtitle = "Sinkhole ad, analytics, and cookie-consent domains at DNS level before traffic connects",
                    enabled = dnsAdFilterEnabled,
                    onClick = { onToggleDnsAdFilter(!dnsAdFilterEnabled) },
                    icon = Icons.Default.Shield,
                    accentColor = EmeraldShield,
                    modifier = Modifier.testTag("vpn_dns_filter_toggle")
                )

                Text("Encrypted DNS-over-HTTPS (RFC 8484) Resolver", fontSize = 14.sp, color = MutedSlate)

            VpnRegion.entries.forEach { region ->
                val isSelected = region == selectedRegion
                TvClickSurface(
                    onClick = { onSelectRegion(region) },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = if (isSelected) ElectricCyan.copy(alpha = 0.16f) else TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    borderColor = if (isSelected) ElectricCyan else SubtleBorder,
                    focusedBorderColor = CrispWhite,
                    borderWidth = 1.5.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .testTag("vpn_region_${region.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = region.label,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = region.dohHost,
                                fontSize = 11.sp,
                                color = LocalContentColor.current.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = region.pingHint,
                            fontSize = 12.sp,
                            color = LocalContentColor.current.copy(alpha = 0.82f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Text(
                text = "Uses Android VpnService locally to encrypt DNS over HTTPS and sinkhole tracker domains on-device without slowing down video streams or changing your external IP.",
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = MutedSlate
            )
        }
        }
    }
}

@Composable
private fun VpnMetricCell(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = accent)
        Text(label, fontSize = 11.sp, color = MutedSlate)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsDialog(
    preferences: BrowserPreferencesState,
    hasIncognitoPin: Boolean,
    onSelectUserAgent: (UserAgentMode) -> Unit,
    onToggleAdBlocker: (Boolean) -> Unit,
    onSelectAdBlockLevel: (AdBlockLevel) -> Unit = {},
    onToggleCookieBannerBlock: (Boolean) -> Unit = {},
    onToggleSecureMode: (Boolean) -> Unit,
    onToggleDarkTheme: (Boolean) -> Unit,
    onToggleWebDarkFilter: (Boolean) -> Unit = {},
    onToggleFullscreenBrowsing: (Boolean) -> Unit,
    onOpenCompliance: (ComplianceTab) -> Unit,
    onOpenSetIncognitoPin: () -> Unit,
    onClearIncognitoPin: () -> Unit,
    onClearHistory: () -> Unit,
    onClearCacheAndCookies: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalScrim(onDismiss = onDismiss) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp)
                .testTag("settings_dialog")
        ) {
            val compactDialog = maxWidth < 460.dp
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Browser & Privacy Settings",
                        fontSize = if (compactDialog) 19.sp else 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrispWhite,
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp)
                    )
                    TvClickIconButton(
                        onClick = onDismiss,
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid,
                        revealLabel = "Close",
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close Settings")
                    }
                }

                Text("User-Agent Profile", fontSize = 14.sp, color = MutedSlate)
                if (compactDialog) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        UserAgentMode.entries.forEach { mode ->
                            val selected = mode == preferences.userAgentMode
                            TvClickButton(
                                onClick = { onSelectUserAgent(mode) },
                                containerColor = if (selected) ElectricCyan else TheaterSurfaceElevated,
                                contentColor = if (selected) TheaterVoid else CrispWhite,
                                focusedContainerColor = CrispWhite,
                                focusedContentColor = TheaterVoid,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                            ) {
                                Text(mode.displayName, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        UserAgentMode.entries.forEach { mode ->
                            val selected = mode == preferences.userAgentMode
                            TvClickButton(
                                onClick = { onSelectUserAgent(mode) },
                                containerColor = if (selected) ElectricCyan else TheaterSurfaceElevated,
                                contentColor = if (selected) TheaterVoid else CrispWhite,
                                focusedContainerColor = CrispWhite,
                                focusedContentColor = TheaterVoid,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text(mode.displayName, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                SettingToggleRow(
                    title = "Ad & Tracker Blocker",
                    subtitle = "Blocks third-party ad networks, malvertising, and popup windows",
                    enabled = preferences.adBlockerEnabled,
                    onClick = { onToggleAdBlocker(!preferences.adBlockerEnabled) },
                    modifier = Modifier.testTag("settings_adblocker_toggle")
                )

                if (preferences.adBlockerEnabled) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(TheaterSurfaceElevated, RoundedCornerShape(12.dp))
                            .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "AdBlock Strength • ${preferences.adBlockLevel.description}",
                            fontSize = 12.sp,
                            color = MutedSlate
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdBlockLevel.entries.forEach { level ->
                                val selected = level == preferences.adBlockLevel
                                TvClickButton(
                                    onClick = { onSelectAdBlockLevel(level) },
                                    containerColor = if (selected) EmeraldShield else TheaterSurface,
                                    contentColor = if (selected) TheaterVoid else CrispWhite,
                                    focusedContainerColor = ElectricCyan,
                                    focusedContentColor = TheaterVoid,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("settings_adblock_level_${level.name.lowercase()}")
                                ) {
                                    Text(level.label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }

                    SettingToggleRow(
                        title = "Auto-Hide Cookie & Consent Banners",
                        subtitle = "Suppresses GDPR/cookie overlays and unlocks page scrolling",
                        enabled = preferences.cookieBannerBlockEnabled,
                        onClick = { onToggleCookieBannerBlock(!preferences.cookieBannerBlockEnabled) },
                        icon = Icons.Default.Cookie,
                        accentColor = GoldAccent,
                        modifier = Modifier.testTag("settings_cookie_banner_toggle")
                    )
                }

                SettingToggleRow(
                    title = "Secure Mode",
                    subtitle = "Blocks 3rd-party cookies, upgrades HTTP to HTTPS, strips tracking params & injects anti-fingerprinting JS",
                    enabled = preferences.secureModeEnabled,
                    onClick = { onToggleSecureMode(!preferences.secureModeEnabled) },
                    modifier = Modifier.testTag("settings_secure_mode_toggle")
                )

                SettingToggleRow(
                    title = "App Theme (Dark / Light)",
                    subtitle = if (preferences.isDarkTheme) {
                        "Dark Theater mode active — tap to switch to Light mode"
                    } else {
                        "Light mode active — tap to switch to Dark Theater mode"
                    },
                    enabled = preferences.isDarkTheme,
                    onClick = { onToggleDarkTheme(!preferences.isDarkTheme) },
                    icon = if (preferences.isDarkTheme) Icons.Default.DarkMode else Icons.Default.LightMode,
                    statusLabel = if (preferences.isDarkTheme) "DARK" else "LIGHT",
                    accentColor = GoldAccent,
                    modifier = Modifier.testTag("settings_theme_toggle")
                )

                SettingToggleRow(
                    title = "Web Night Filter",
                    subtitle = "Applies smart contrast-safe dark rendering to bright websites while keeping photos/video clear",
                    enabled = preferences.webDarkFilterEnabled,
                    onClick = { onToggleWebDarkFilter(!preferences.webDarkFilterEnabled) },
                    icon = Icons.Default.Contrast,
                    accentColor = GoldAccent,
                    modifier = Modifier.testTag("settings_web_dark_toggle")
                )

                SettingToggleRow(
                    title = "Full Screen Browsing",
                    subtitle = "Hides system bars and minimizes browser chrome while surfing websites",
                    enabled = preferences.fullscreenBrowsingEnabled,
                    onClick = { onToggleFullscreenBrowsing(!preferences.fullscreenBrowsingEnabled) },
                    icon = Icons.Default.Fullscreen,
                    accentColor = ElectricCyan,
                    modifier = Modifier.testTag("settings_fullscreen_toggle")
                )

                if (compactDialog) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        TvClickButton(
                            onClick = if (hasIncognitoPin) onClearIncognitoPin else onOpenSetIncognitoPin,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = IncognitoPurple,
                            focusedContainerColor = IncognitoPurple,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(if (hasIncognitoPin) " Remove Incognito PIN" else " Set Incognito PIN", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TvClickButton(
                                onClick = onClearHistory,
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CrispWhite,
                                focusedContainerColor = ElectricCyan,
                                focusedContentColor = TheaterVoid,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Clear History", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                            TvClickButton(
                                onClick = onClearCacheAndCookies,
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CoralDanger,
                                focusedContainerColor = CoralDanger,
                                focusedContentColor = TheaterVoid,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                            ) {
                                Text("Wipe Cache", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        TvClickButton(
                            onClick = if (hasIncognitoPin) onClearIncognitoPin else onOpenSetIncognitoPin,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = IncognitoPurple,
                            focusedContainerColor = IncognitoPurple,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(if (hasIncognitoPin) " Remove Incognito PIN" else " Set Incognito PIN", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        TvClickButton(
                            onClick = onClearHistory,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Clear History", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }

                        TvClickButton(
                            onClick = onClearCacheAndCookies,
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CoralDanger,
                            focusedContainerColor = CoralDanger,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Text("Wipe Cache", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TheaterSurfaceElevated, RoundedCornerShape(14.dp))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Help, Privacy & Terms",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrispWhite
                        )
                        Text(
                            text = SUPPORT_EMAIL_ADDRESS,
                            fontSize = 12.sp,
                            color = GoldAccent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TvClickButton(
                            onClick = { onOpenCompliance(ComplianceTab.HELP) },
                            containerColor = TheaterSurface,
                            contentColor = ElectricCyan,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_help_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Help & Support", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        TvClickButton(
                            onClick = { onOpenCompliance(ComplianceTab.PRIVACY) },
                            containerColor = TheaterSurface,
                            contentColor = EmeraldShield,
                            focusedContainerColor = EmeraldShield,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_privacy_button")
                        ) {
                            Icon(Icons.Default.PrivacyTip, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Privacy Policy", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                        TvClickButton(
                            onClick = { onOpenCompliance(ComplianceTab.TERMS) },
                            containerColor = TheaterSurface,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("settings_terms_button")
                        ) {
                            Icon(Icons.Default.Gavel, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text(" Terms of Service", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Default.Shield,
    statusLabel: String? = null,
    accentColor: Color = Color.Unspecified
) {
    val resolvedAccent = if (accentColor == Color.Unspecified) EmeraldShield else accentColor
    val effectiveAccent = if (enabled) resolvedAccent else MutedSlate
    TvClickSurface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        containerColor = TheaterSurfaceElevated,
        contentColor = CrispWhite,
        focusedContainerColor = ElectricCyan,
        focusedContentColor = TheaterVoid,
        borderColor = if (enabled || statusLabel != null) resolvedAccent.copy(alpha = 0.72f) else SubtleBorder,
        focusedBorderColor = CrispWhite,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text(subtitle, fontSize = 12.sp, color = LocalContentColor.current.copy(alpha = 0.74f))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                modifier = Modifier
                    .background(TheaterVoid.copy(alpha = 0.85f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (statusLabel != null) resolvedAccent else effectiveAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = statusLabel ?: if (enabled) "ON" else "OFF",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (statusLabel != null) resolvedAccent else effectiveAccent
                )
            }
        }
    }
}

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
        PinPromptMode.AUTHORIZE_PARENT_ACCESS -> Triple("Parent PIN Required", "Enter your 4-digit parent PIN to access protected controls", KidsTeal)
        PinPromptMode.SET_INCOGNITO_PIN -> Triple("Set Incognito PIN Lock", "Protect private browsing tabs with a 4-digit PIN", IncognitoPurple)
        PinPromptMode.UNLOCK_INCOGNITO -> Triple("Enter Incognito PIN", "Unlock Incognito browsing mode", IncognitoPurple)
    }

    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, accent, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .testTag("pin_entry_dialog"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                    Text(subtitle, fontSize = 13.sp, color = MutedSlate)
                }
                TvClickIconButton(
                    onClick = onDismiss,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    revealLabel = "Close",
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pin_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close PIN Entry")
                }
            }

            // 4-dot PIN indicator
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rows.forEachIndexed { rIdx, row ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        row.forEachIndexed { cIdx, key ->
                            val mod = if (rIdx == 0 && cIdx == 0) {
                                Modifier.focusRequester(firstKeyFocus)
                            } else {
                                Modifier
                            }
                            TvClickButton(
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
                                containerColor = TheaterSurfaceElevated,
                                contentColor = CrispWhite,
                                focusedContainerColor = ElectricCyan,
                                focusedContentColor = TheaterVoid,
                                modifier = mod
                                    .weight(1f)
                                    .height(48.dp)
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
                TvClickButton(
                    onClick = onDismiss,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = MutedSlate,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pin_cancel_button")
                ) {
                    Text("Cancel")
                }
                TvClickButton(
                    onClick = { onSubmitPin(pinDigits) },
                    enabled = pinDigits.length == 4,
                    containerColor = accent,
                    contentColor = TheaterVoid,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("pin_confirm_button")
                ) {
                    Text("Confirm", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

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
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(22.dp)
                .testTag("add_quicklink_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pin Quicklink",
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = CrispWhite,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 8.dp)
                )
                TvClickIconButton(
                    onClick = onDismiss,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    revealLabel = "Close",
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("add_quicklink_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Add Quicklink")
                }
            }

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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quicklink_title_input")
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
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quicklink_url_input")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvClickButton(
                    onClick = onDismiss,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = MutedSlate,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quicklink_cancel_button")
                ) {
                    Text("Cancel")
                }
                TvClickButton(
                    onClick = { onAddQuicklink(title, url) },
                    enabled = url.isNotBlank(),
                    containerColor = ElectricCyan,
                    contentColor = TheaterVoid,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("quicklink_confirm_button")
                ) {
                    Text("Pin to Hub", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
