package com.example.ui.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OndemandVideo
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.VerticalAlignTop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BrowserPreferencesState
import com.example.data.model.BrowserTab
import com.example.data.model.LinkContextInfo
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.WebLoadFailure
import com.example.data.model.WebSafetyAlert
import com.example.ui.components.TvClickButton
import com.example.ui.components.TvClickIconButton
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldShield
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterSurfaceGlass
import com.example.ui.theme.TheaterVoid

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PageInfoDialog(
    tab: BrowserTab,
    isBookmarked: Boolean,
    preferences: BrowserPreferencesState,
    vpnConnected: Boolean,
    isSiteAdAllowlisted: Boolean = false,
    onToggleSiteAdBlock: (String) -> Unit = {},
    onSetZoomPercent: (Int) -> Unit = {},
    onToggleBookmark: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onPinQuicklink: () -> Unit,
    onCopyUrl: (String) -> Unit,
    onShareUrl: (String, String) -> Unit,
    onScrollToTop: () -> Unit,
    onReload: () -> Unit,
    onPlayYouTubeAsGuest: () -> Unit,
    onDismiss: () -> Unit
) {
    val isHttps = tab.url.startsWith("https://", ignoreCase = true)
    val host = SmartOmniboxResolver.extractHost(tab.url).ifBlank { "Current Page" }
    val youtubeVideoId = SmartOmniboxResolver.extractYouTubeVideoId(tab.url)
    val securityColor = if (isHttps) EmeraldShield else GoldAccent

    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, securityColor.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .testTag("page_info_dialog"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isHttps) Icons.Default.Lock else Icons.Default.Warning,
                        contentDescription = null,
                        tint = securityColor,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = if (isHttps) "HTTPS Encrypted Connection" else "Unencrypted Connection (HTTP)",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = securityColor
                        )
                        Text(host, fontSize = 14.sp, color = CrispWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        .testTag("page_info_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Page Info")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TheaterSurfaceElevated, RoundedCornerShape(12.dp))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(tab.title.ifBlank { host }, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = CrispWhite, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(tab.url, fontSize = 12.sp, color = MutedSlate, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val adPillLabel = when {
                    !preferences.adBlockerEnabled -> "AdBlock: OFF"
                    isSiteAdAllowlisted -> "AdBlock: Paused on Site"
                    else -> "AdBlock (${preferences.adBlockLevel.label}): ${tab.blockedCount} blocked"
                }
                val adPillColor = if (preferences.adBlockerEnabled && !isSiteAdAllowlisted) EmeraldShield else GoldAccent
                InfoPill(adPillLabel, adPillColor)
                InfoPill("Secure Mode: ${if (preferences.secureModeEnabled) "ON" else "OFF"}", if (preferences.secureModeEnabled) EmeraldShield else MutedSlate)
                InfoPill("Zoom: ${tab.zoomPercent}%", ElectricCyan)
                if (vpnConnected) {
                    InfoPill("DoH VPN Active", EmeraldShield)
                }
            }

            if (preferences.adBlockerEnabled && host.isNotBlank() && host != "Current Page") {
                TvClickButton(
                    onClick = { onToggleSiteAdBlock(host) },
                    containerColor = if (isSiteAdAllowlisted) EmeraldShield.copy(alpha = 0.2f) else TheaterSurfaceElevated,
                    contentColor = if (isSiteAdAllowlisted) EmeraldShield else GoldAccent,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("page_info_site_adblock_toggle")
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (isSiteAdAllowlisted) " Re-enable AdBlock on $host" else " Allow Ads on $host (Whitelist)",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (tab.blockedDomainCounts.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TheaterSurfaceElevated, RoundedCornerShape(12.dp))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "Trackers Blocked on This Page",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldShield
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        tab.blockedDomainCounts.entries
                            .sortedByDescending { it.value }
                            .take(6)
                            .forEach { (domain, count) ->
                                InfoPill("$domain ×$count", MutedSlate)
                            }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Zoom:", fontSize = 13.sp, color = MutedSlate, fontWeight = FontWeight.SemiBold)
                listOf(85, 100, 125, 150).forEach { pct ->
                    val selected = tab.zoomPercent == pct
                    TvClickButton(
                        onClick = { onSetZoomPercent(pct) },
                        containerColor = if (selected) ElectricCyan else TheaterSurfaceElevated,
                        contentColor = if (selected) TheaterVoid else CrispWhite,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("page_info_zoom_$pct")
                    ) {
                        Text("$pct%", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (youtubeVideoId != null) {
                TvClickButton(
                    onClick = onPlayYouTubeAsGuest,
                    containerColor = GoldAccent,
                    contentColor = TheaterVoid,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("page_info_yt_guest_button")
                ) {
                    Icon(Icons.Default.OndemandVideo, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Watch YouTube in Guest Player (No Sign-In)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvClickButton(
                    onClick = onToggleBookmark,
                    containerColor = if (isBookmarked) GoldAccent else TheaterSurfaceElevated,
                    contentColor = if (isBookmarked) TheaterVoid else CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(if (isBookmarked) Icons.Default.Star else Icons.Default.StarOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (isBookmarked) " Bookmarked" else " Bookmark", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = { onDismiss(); onOpenBookmarks() },
                    containerColor = TheaterSurfaceElevated,
                    contentColor = GoldAccent,
                    focusedContainerColor = GoldAccent,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("page_info_bookmarks_button")
                ) {
                    Icon(Icons.Default.Bookmarks, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Bookmarks", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = { onDismiss(); onOpenHistory() },
                    containerColor = TheaterSurfaceElevated,
                    contentColor = ElectricCyan,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("page_info_history_button")
                ) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" History", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = { onPinQuicklink(); onDismiss() },
                    containerColor = TheaterSurfaceElevated,
                    contentColor = GoldAccent,
                    focusedContainerColor = GoldAccent,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Pin Quicklink", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = { onCopyUrl(tab.url); onDismiss() },
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Copy Link", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = { onShareUrl(tab.url, tab.title); onDismiss() },
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Share", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = { onScrollToTop(); onDismiss() },
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.VerticalAlignTop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Top", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = { onReload(); onDismiss() },
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Reload", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun InfoPill(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(8.dp))
            .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(text, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LinkContextDialog(
    linkInfo: LinkContextInfo,
    onOpenInCurrentTab: () -> Unit,
    onOpenInNewTab: () -> Unit,
    onBookmarkLink: () -> Unit,
    onPinQuicklink: () -> Unit,
    onCopyLink: () -> Unit,
    onDismiss: () -> Unit
) {
    val host = SmartOmniboxResolver.extractHost(linkInfo.url).ifBlank { linkInfo.url }
    val displayLabel = linkInfo.label.ifBlank { host }

    ModalScrim(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 500.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, ElectricCyan.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
                .testTag("link_context_dialog"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Link Options", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                TvClickIconButton(
                    onClick = onDismiss,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    revealLabel = "Close",
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("link_context_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Link Menu")
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TheaterSurfaceElevated, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(displayLabel, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = CrispWhite, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(linkInfo.url, fontSize = 12.sp, color = MutedSlate, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvClickButton(
                    onClick = onOpenInCurrentTab,
                    containerColor = ElectricCyan,
                    contentColor = TheaterVoid,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("Open Here", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = onOpenInNewTab,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" New Tab", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = onBookmarkLink,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = GoldAccent,
                    focusedContainerColor = GoldAccent,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.StarOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Bookmark", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = onPinQuicklink,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Pin Quicklink", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = onCopyLink,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Text(" Copy Link", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun WebSafetyAlertScreen(
    alert: WebSafetyAlert,
    onGoBackToSafety: () -> Unit,
    onProceedAnyway: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(alert) { runCatching { focusRequester.requestFocus() } }

    ModalScrim(onDismiss = onGoBackToSafety) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 560.dp)
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(2.dp, CoralDanger, RoundedCornerShape(20.dp))
                .verticalScroll(rememberScrollState())
                .padding(24.dp)
                .testTag("web_safety_alert"),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = CoralDanger, modifier = Modifier.size(32.dp))
                    Column {
                        Text(
                            text = if (alert.isSslWarning) "Connection Not Private" else "Unsafe Site Blocked",
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold,
                            color = CoralDanger
                        )
                        Text(
                            text = SmartOmniboxResolver.extractHost(alert.url).ifBlank { alert.url },
                            fontSize = 14.sp,
                            color = CrispWhite,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TvClickIconButton(
                    onClick = onGoBackToSafety,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = EmeraldShield,
                    focusedContentColor = TheaterVoid,
                    revealLabel = "Close Alert",
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("safety_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close safety alert")
                }
            }

            Text(alert.reason, fontSize = 15.sp, color = CrispWhite)
            if (alert.url.isNotBlank()) {
                Text(alert.url, fontSize = 12.sp, color = MutedSlate, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvClickButton(
                    onClick = onGoBackToSafety,
                    containerColor = EmeraldShield,
                    contentColor = TheaterVoid,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .focusRequester(focusRequester)
                        .testTag("safety_go_back_button")
                ) {
                    Text("Back to Safety", fontWeight = FontWeight.Bold)
                }

                if (alert.allowUnsafeProceed) {
                    TvClickButton(
                        onClick = onProceedAnyway,
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CoralDanger,
                        focusedContainerColor = CoralDanger,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("safety_proceed_unsafe_button")
                    ) {
                        Text("Proceed Anyway", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun WebLoadErrorOverlay(
    failure: WebLoadFailure,
    canGoBack: Boolean,
    onRetry: () -> Unit,
    onGoBack: () -> Unit,
    onReturnToHub: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TheaterVoid.copy(alpha = 0.94f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .background(TheaterSurfaceGlass, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .padding(24.dp)
                .testTag("web_load_error_overlay"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.Warning, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(28.dp))
                    Text("Could Not Open Page", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                }
                TvClickIconButton(
                    onClick = onReturnToHub,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    revealLabel = "Close",
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("error_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close error screen")
                }
            }
            Text(failure.description, fontSize = 14.sp, color = CrispWhite)
            if (failure.url.isNotBlank()) {
                Text(failure.url, fontSize = 12.sp, color = MutedSlate, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TvClickButton(
                    onClick = onRetry,
                    containerColor = ElectricCyan,
                    contentColor = TheaterVoid,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("error_retry_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Retry", fontWeight = FontWeight.Bold)
                }
                if (canGoBack) {
                    TvClickButton(
                        onClick = onGoBack,
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(" Back", fontWeight = FontWeight.SemiBold)
                    }
                }
                TvClickButton(
                    onClick = onReturnToHub,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = GoldAccent,
                    focusedContainerColor = GoldAccent,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Home, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Hub", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
