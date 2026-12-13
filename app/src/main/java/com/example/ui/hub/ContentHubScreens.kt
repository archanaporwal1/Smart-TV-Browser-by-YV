package com.example.ui.hub

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VpnKey
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.DownloadRecordEntity
import com.example.data.local.QuicklinkEntity
import com.example.data.model.HubSection
import com.example.data.model.NewsArticle
import com.example.data.model.NewsLanguage
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.VideoCategory
import com.example.data.model.VideoFeedItem
import com.example.ui.BrowserUiState
import com.example.ui.components.QuicklinkBrandLogo
import com.example.ui.components.RevealPlacement
import com.example.ui.components.TvClickButton
import com.example.ui.components.TvClickCard
import com.example.ui.components.TvClickIconButton
import com.example.ui.components.TvClickSurface
import com.example.ui.components.TvRevealIconButton
import com.example.ui.components.VoiceSmartOmnibox
import com.example.ui.components.YouTubeBrandLogo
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

@Composable
fun ContentHubStage(
    uiState: BrowserUiState,
    isCompactWidth: Boolean,
    onOmniboxChange: (String) -> Unit,
    onSubmitOmnibox: () -> Unit,
    onStartVoiceSearch: () -> Unit,
    onOpenEnginePicker: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onToggleAdBlocker: () -> Unit,
    onToggleKidsMode: () -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenVpn: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenHelp: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSelectVideoCategory: (VideoCategory) -> Unit,
    onPlayVideo: (VideoFeedItem) -> Unit,
    onSelectNewsLanguage: (NewsLanguage) -> Unit,
    onRetryNews: () -> Unit,
    onOpenAddQuicklink: () -> Unit,
    onDeleteQuicklink: (Long) -> Unit,
    onOpenPdf: (DownloadRecordEntity) -> Unit,
    onDeleteDownload: (Long) -> Unit,
    onRefreshDownloads: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val compactLayout = isCompactWidth || maxWidth < 560.dp
        val horizPad = if (compactLayout) 14.dp else 24.dp
        val vertPad = if (compactLayout) 12.dp else 18.dp
        val totalBlocked = uiState.tabs.sumOf { it.blockedCount }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = horizPad, vertical = vertPad),
            verticalArrangement = Arrangement.spacedBy(if (compactLayout) 12.dp else 16.dp)
        ) {
            val adBlockRevealLabel = if (uiState.preferences.adBlockerEnabled) {
                if (totalBlocked > 0) "AdBlock ON ($totalBlocked blocked)" else "AdBlock ON"
            } else {
                "AdBlock OFF"
            }

            if (compactLayout) {
                // Phone / Narrow Split-Screen Header: Full-width Omnibox + Clean Icon Utility Strip
                VoiceSmartOmnibox(
                    query = uiState.omniboxInput,
                    activeEngine = uiState.preferences.searchEngine,
                    isVoiceListening = uiState.isVoiceListening,
                    onQueryChange = onOmniboxChange,
                    onSubmit = onSubmitOmnibox,
                    onVoiceClick = onStartVoiceSearch,
                    onOpenEnginePicker = onOpenEnginePicker,
                    compact = true,
                    suggestions = uiState.omniboxSuggestions,
                    onSelectSuggestion = { onOpenUrl(it.url) },
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TvRevealIconButton(
                        label = adBlockRevealLabel,
                        onClick = onToggleAdBlocker,
                        active = uiState.preferences.adBlockerEnabled,
                        activeColor = EmeraldShield,
                        showActiveDot = true,
                        badgeText = if (uiState.preferences.adBlockerEnabled && totalBlocked > 0) "$totalBlocked" else null,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_adblocker_button")
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(20.dp))
                    }

                    TvRevealIconButton(
                        label = "Tabs (${uiState.tabs.size})",
                        onClick = onOpenTabSwitcher,
                        active = uiState.isIncognitoMode,
                        activeColor = IncognitoPurple,
                        badgeText = "${uiState.tabs.size}",
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_tabs_button")
                    ) {
                        Icon(Icons.Default.Tab, contentDescription = null, modifier = Modifier.size(20.dp))
                    }

                    TvRevealIconButton(
                        label = "Bookmarks (${uiState.bookmarks.size})",
                        onClick = onOpenBookmarks,
                        active = uiState.isBookmarksDrawerOpen && uiState.bookmarksDrawerInitialTab == 0,
                        activeColor = GoldAccent,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_library_button")
                    ) {
                        Icon(Icons.Default.Bookmarks, contentDescription = null, modifier = Modifier.size(20.dp))
                    }

                    TvRevealIconButton(
                        label = "History (${uiState.history.size})",
                        onClick = onOpenHistory,
                        active = uiState.isBookmarksDrawerOpen && uiState.bookmarksDrawerInitialTab == 1,
                        activeColor = ElectricCyan,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_history_button")
                    ) {
                        Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(20.dp))
                    }

                    TvRevealIconButton(
                        label = if (uiState.preferences.kidsModeEnabled) "Kids Mode ON" else "Kids Mode",
                        onClick = onToggleKidsMode,
                        active = uiState.preferences.kidsModeEnabled,
                        activeColor = KidsTeal,
                        showActiveDot = true,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_kids_button")
                    ) {
                        Icon(Icons.Default.ChildCare, contentDescription = null, modifier = Modifier.size(20.dp))
                    }

                    TvRevealIconButton(
                        label = if (uiState.isIncognitoMode) "Incognito ON" else "Incognito",
                        onClick = onToggleIncognito,
                        active = uiState.isIncognitoMode,
                        activeColor = IncognitoPurple,
                        showActiveDot = true,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_incognito_button")
                    ) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(20.dp))
                    }

                    TvRevealIconButton(
                        label = if (uiState.vpnStatus.isConnected) {
                            "VPN ON • ${uiState.vpnStatus.activeRegion.label} (${uiState.vpnStatus.queriesSecured} DNS)"
                        } else {
                            "VPN Shield"
                        },
                        onClick = onOpenVpn,
                        active = uiState.vpnStatus.isConnected,
                        activeColor = EmeraldShield,
                        showActiveDot = true,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_vpn_button")
                    ) {
                        Icon(Icons.Default.VpnKey, contentDescription = null, modifier = Modifier.size(20.dp))
                    }

                    TvRevealIconButton(
                        label = if (uiState.preferences.isDarkTheme) "Light Mode" else "Dark Mode",
                        onClick = onToggleTheme,
                        active = !uiState.preferences.isDarkTheme,
                        activeColor = GoldAccent,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_theme_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.preferences.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    TvRevealIconButton(
                        label = "Help, Privacy & Terms",
                        onClick = onOpenHelp,
                        active = uiState.activeComplianceTab != null,
                        activeColor = ElectricCyan,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_help_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(20.dp))
                    }

                    TvRevealIconButton(
                        label = "Settings",
                        onClick = onOpenSettings,
                        active = false,
                        activeColor = ElectricCyan,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hub_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            } else {
                // Medium / Expanded / TV Header Row: Omnibox + Clean Icon-Only Theme, AdBlock, Tabs & Help Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VoiceSmartOmnibox(
                        query = uiState.omniboxInput,
                        activeEngine = uiState.preferences.searchEngine,
                        isVoiceListening = uiState.isVoiceListening,
                        onQueryChange = onOmniboxChange,
                        onSubmit = onSubmitOmnibox,
                        onVoiceClick = onStartVoiceSearch,
                        onOpenEnginePicker = onOpenEnginePicker,
                        suggestions = uiState.omniboxSuggestions,
                        onSelectSuggestion = { onOpenUrl(it.url) },
                        modifier = Modifier.weight(1f)
                    )

                    TvRevealIconButton(
                        label = if (uiState.preferences.isDarkTheme) "Light Mode" else "Dark Mode",
                        onClick = onToggleTheme,
                        active = !uiState.preferences.isDarkTheme,
                        activeColor = GoldAccent,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("hub_theme_button")
                    ) {
                        Icon(
                            imageVector = if (uiState.preferences.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    TvRevealIconButton(
                        label = adBlockRevealLabel,
                        onClick = onToggleAdBlocker,
                        active = uiState.preferences.adBlockerEnabled,
                        activeColor = EmeraldShield,
                        showActiveDot = true,
                        badgeText = if (uiState.preferences.adBlockerEnabled && totalBlocked > 0) "$totalBlocked" else null,
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("hub_adblocker_button")
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(22.dp))
                    }

                    TvRevealIconButton(
                        label = "Tabs (${uiState.tabs.size})",
                        onClick = onOpenTabSwitcher,
                        active = uiState.isIncognitoMode,
                        activeColor = IncognitoPurple,
                        badgeText = "${uiState.tabs.size}",
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("hub_tabs_button")
                    ) {
                        Icon(Icons.Default.Tab, contentDescription = null, modifier = Modifier.size(22.dp))
                    }
                }
            }

            // Active Mode Banners (Kids Mode / Incognito / Secure + VPN)
            val hasModeBadges = uiState.preferences.kidsModeEnabled ||
                uiState.isIncognitoMode ||
                uiState.preferences.secureModeEnabled ||
                uiState.vpnStatus.isConnected
            if (hasModeBadges) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (uiState.preferences.kidsModeEnabled) {
                        ModeBadgePill(
                            label = "Kids Safe Mode • Educational Allowlist",
                            color = KidsTeal,
                            icon = Icons.Default.ChildCare
                        )
                    }
                    if (uiState.isIncognitoMode) {
                        ModeBadgePill(
                            label = "Incognito Active",
                            color = IncognitoPurple,
                            icon = Icons.Default.VisibilityOff
                        )
                    }
                    if (uiState.preferences.secureModeEnabled) {
                        ModeBadgePill(
                            label = "Secure HTTPS & Anti-Fingerprint",
                            color = EmeraldShield,
                            icon = Icons.Default.Shield
                        )
                    }
                    if (uiState.vpnStatus.isConnected) {
                        val vpnLabel = buildString {
                            append("DoH VPN: ${uiState.vpnStatus.activeRegion.label}")
                            if (uiState.vpnStatus.queriesSecured > 0L) {
                                append(" • ${uiState.vpnStatus.queriesSecured} DNS")
                            }
                            if (uiState.vpnStatus.domainsBlocked > 0L) {
                                append(" • ${uiState.vpnStatus.domainsBlocked} filtered")
                            }
                        }
                        ModeBadgePill(
                            label = vpnLabel,
                            color = ElectricCyan,
                            icon = Icons.Default.Shield
                        )
                    }
                }
            }

            // Hub Body
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                when (uiState.activeHubSection) {
                    HubSection.HOME -> HomeHubFeed(
                        uiState = uiState,
                        compactLayout = compactLayout,
                        onOpenUrl = onOpenUrl,
                        onPlayVideo = onPlayVideo,
                        onOpenAddQuicklink = onOpenAddQuicklink,
                        onOpenBookmarks = onOpenBookmarks,
                        onOpenHistory = onOpenHistory
                    )
                    HubSection.VIDEOS -> VideosHubFeed(
                        uiState = uiState,
                        compactLayout = compactLayout,
                        onSelectCategory = onSelectVideoCategory,
                        onPlayVideo = onPlayVideo,
                        onOpenUrl = onOpenUrl
                    )
                    HubSection.NEWS -> NewsHubFeed(
                        uiState = uiState,
                        compactLayout = compactLayout,
                        onSelectLanguage = onSelectNewsLanguage,
                        onRetry = onRetryNews,
                        onOpenArticle = onOpenUrl
                    )
                    HubSection.QUICKLINKS -> QuicklinksHubGrid(
                        quicklinks = uiState.quicklinks,
                        compactLayout = compactLayout,
                        onOpenUrl = onOpenUrl,
                        onAddQuicklink = onOpenAddQuicklink,
                        onDeleteQuicklink = onDeleteQuicklink
                    )
                    HubSection.DOWNLOADS -> DownloadsHubList(
                        downloads = uiState.downloads,
                        compactLayout = compactLayout,
                        onRefresh = onRefreshDownloads,
                        onOpenPdf = onOpenPdf,
                        onDelete = onDeleteDownload
                    )
                }
            }
        }
    }
}


@Composable
private fun AdaptiveSectionHeader(
    title: String,
    compactLayout: Boolean,
    subtitle: String? = null,
    actions: @Composable () -> Unit
) {
    if (compactLayout) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column {
                Text(title, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, fontSize = 13.sp, color = MutedSlate)
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                actions()
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(title, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                if (!subtitle.isNullOrBlank()) {
                    Text(subtitle, fontSize = 13.sp, color = MutedSlate)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                actions()
            }
        }
    }
}

@Composable
private fun HomeHubFeed(
    uiState: BrowserUiState,
    compactLayout: Boolean,
    onOpenUrl: (String) -> Unit,
    onPlayVideo: (VideoFeedItem) -> Unit,
    onOpenAddQuicklink: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(if (compactLayout) 18.dp else 22.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            AdaptiveSectionHeader(
                title = "Quicklinks",
                compactLayout = compactLayout
            ) {
                TvRevealIconButton(
                    label = "Bookmarks (${uiState.bookmarks.size})",
                    onClick = onOpenBookmarks,
                    badgeText = if (uiState.bookmarks.isNotEmpty()) "${uiState.bookmarks.size}" else null,
                    activeColor = GoldAccent,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_bookmarks_btn")
                ) {
                    Icon(Icons.Default.Bookmarks, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                TvRevealIconButton(
                    label = "History (${uiState.history.size})",
                    onClick = onOpenHistory,
                    badgeText = if (uiState.history.isNotEmpty() && !uiState.isIncognitoMode) "${uiState.history.size.coerceAtMost(99)}" else null,
                    activeColor = ElectricCyan,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_history_btn")
                ) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(20.dp))
                }
                TvRevealIconButton(
                    label = "Pin Link",
                    onClick = onOpenAddQuicklink,
                    contentColor = GoldAccent,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("home_add_quicklink_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(uiState.quicklinks, key = { it.id }) { link ->
                    QuicklinkTile(
                        item = link,
                        onClick = { onOpenUrl(link.url) },
                        modifier = Modifier.width(if (compactLayout) 156.dp else 184.dp)
                    )
                }
            }
        }

        item {
            AdaptiveSectionHeader(
                title = if (uiState.preferences.kidsModeEnabled) "Kids Cinema" else "Trending on YouTube",
                compactLayout = compactLayout
            ) {
                if (!uiState.preferences.kidsModeEnabled) {
                    TvRevealIconButton(
                        label = "Open YouTube",
                        onClick = { onOpenUrl("https://www.youtube.com") },
                        borderColor = Color(0x66FF0000),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_youtube_trending_btn")
                    ) {
                        YouTubeBrandLogo(size = 20.dp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(uiState.videos.take(8), key = { it.id }) { video ->
                    VideoFeedCard(
                        video = video,
                        onClick = { onPlayVideo(video) },
                        modifier = Modifier.width(if (compactLayout) 220.dp else 260.dp)
                    )
                }
            }
        }

        if (!uiState.preferences.kidsModeEnabled) {
            item {
                AdaptiveSectionHeader(
                    title = "YourView News (${uiState.preferences.newsLanguage.displayName})",
                    compactLayout = compactLayout
                ) {
                    TvRevealIconButton(
                        label = "Open news.yourview.in",
                        onClick = { onOpenUrl("https://news.yourview.in") },
                        borderColor = GoldAccent.copy(alpha = 0.55f),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_visit_news_btn")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.yv_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                if (uiState.newsArticles.isEmpty() && !uiState.isNewsLoading) {
                    Text(
                        text = uiState.newsError ?: "Switch to the News tab to load headlines from news.yourview.in.",
                        fontSize = 15.sp,
                        color = MutedSlate
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        uiState.newsArticles.take(4).forEach { article ->
                            NewsArticleRow(
                                article = article,
                                compactLayout = compactLayout,
                                onClick = { onOpenUrl(article.linkUrl) }
                            )
                        }
                    }
                }
            }

            if (uiState.history.isNotEmpty() && !uiState.isIncognitoMode) {
                item {
                    AdaptiveSectionHeader(
                        title = "Recently Visited",
                        compactLayout = compactLayout
                    ) {
                        TvRevealIconButton(
                            label = "View All History (${uiState.history.size})",
                            onClick = onOpenHistory,
                            activeColor = ElectricCyan,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("home_view_all_history_btn")
                        ) {
                            Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(uiState.history.take(8), key = { it.id }) { hist ->
                            TvClickSurface(
                                onClick = { onOpenUrl(hist.url) },
                                shape = RoundedCornerShape(12.dp),
                                containerColor = TheaterSurface,
                                contentColor = CrispWhite,
                                focusedContainerColor = TheaterSurfaceElevated,
                                focusedContentColor = CrispWhite,
                                borderColor = SubtleBorder,
                                focusedBorderColor = ElectricCyan,
                                modifier = Modifier
                                    .width(if (compactLayout) 200.dp else 230.dp)
                                    .height(74.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text(hist.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(SmartOmniboxResolver.extractHost(hist.url), fontSize = 12.sp, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                val totalBlocked = uiState.tabs.sumOf { it.blockedCount }
                val heroSubtitle =
                    "Profile: ${uiState.preferences.userAgentMode.displayName} • Ads Blocked: $totalBlocked • ${if (uiState.preferences.adBlockerEnabled) "Shield Active" else "Shield Off"}"

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TheaterSurface, RoundedCornerShape(14.dp))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.yv_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "YourView Living Room Engine",
                                fontSize = if (compactLayout) 16.sp else 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = CrispWhite
                            )
                            Text(text = heroSubtitle, fontSize = if (compactLayout) 12.sp else 13.sp, color = MutedSlate)
                        }
                    }
                    TvRevealIconButton(
                        label = "Open news.yourview.in",
                        onClick = { onOpenUrl("https://news.yourview.in") },
                        containerColor = GoldAccent.copy(alpha = 0.16f),
                        borderColor = GoldAccent.copy(alpha = 0.55f),
                        revealPlacement = RevealPlacement.Above,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("hero_yourview_news_btn")
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.yv_logo),
                            contentDescription = null,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VideosHubFeed(
    uiState: BrowserUiState,
    compactLayout: Boolean,
    onSelectCategory: (VideoCategory) -> Unit,
    onPlayVideo: (VideoFeedItem) -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val visibleCategories = if (uiState.preferences.kidsModeEnabled) {
        listOf(VideoCategory.KIDS)
    } else {
        VideoCategory.entries
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AdaptiveSectionHeader(
            title = if (uiState.preferences.kidsModeEnabled) "Kids Cinema" else "Videos • YouTube Trending",
            subtitle = if (uiState.preferences.kidsModeEnabled) {
                "Kid-safe educational & animated clips"
            } else {
                "Select any trending video to watch full-screen"
            },
            compactLayout = compactLayout
        ) {
            if (!uiState.preferences.kidsModeEnabled) {
                TvRevealIconButton(
                    label = "Open YouTube",
                    onClick = { onOpenUrl("https://www.youtube.com") },
                    borderColor = Color(0x66FF0000),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("open_youtube_trending_btn")
                ) {
                    YouTubeBrandLogo(size = 20.dp)
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visibleCategories) { cat ->
                val selected = cat == uiState.activeVideoCategory
                TvClickSurface(
                    onClick = { onSelectCategory(cat) },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = if (selected) ElectricCyan else TheaterSurfaceElevated,
                    contentColor = if (selected) TheaterVoid else CrispWhite,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    borderColor = if (selected) ElectricCyan else SubtleBorder,
                    focusedBorderColor = ElectricCyan,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("video_category_${cat.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(cat.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (uiState.isVideosLoading) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = if (compactLayout) 200.dp else 240.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                items(uiState.videos, key = { it.id }) { video ->
                    VideoFeedCard(
                        video = video,
                        onClick = { onPlayVideo(video) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun NewsHubFeed(
    uiState: BrowserUiState,
    compactLayout: Boolean,
    onSelectLanguage: (NewsLanguage) -> Unit,
    onRetry: () -> Unit,
    onOpenArticle: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AdaptiveSectionHeader(
            title = "News • news.yourview.in",
            subtitle = "Live headlines from YourView News & regional feeds",
            compactLayout = compactLayout
        ) {
            TvRevealIconButton(
                label = "Refresh News",
                onClick = onRetry,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("news_refresh_btn")
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
            }
            TvRevealIconButton(
                label = "Open news.yourview.in",
                onClick = { onOpenArticle("https://news.yourview.in") },
                borderColor = GoldAccent.copy(alpha = 0.6f),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("open_yourview_news_site")
            ) {
                Image(
                    painter = painterResource(id = R.drawable.yv_logo),
                    contentDescription = null,
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(NewsLanguage.entries) { lang ->
                val selected = lang == uiState.preferences.newsLanguage
                TvClickSurface(
                    onClick = { onSelectLanguage(lang) },
                    shape = RoundedCornerShape(12.dp),
                    containerColor = if (selected) GoldAccent else TheaterSurfaceElevated,
                    contentColor = if (selected) TheaterVoid else CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    borderColor = if (selected) GoldAccent else SubtleBorder,
                    focusedBorderColor = CrispWhite,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("news_lang_${lang.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${lang.displayName} (${lang.nativeLabel})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        when {
            uiState.isNewsLoading -> {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = ElectricCyan)
                }
            }
            uiState.newsError != null -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TheaterSurface, RoundedCornerShape(16.dp))
                        .padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(uiState.newsError, fontSize = 17.sp, color = CrispWhite)
                    TvClickButton(
                        onClick = onRetry,
                        containerColor = ElectricCyan,
                        contentColor = TheaterVoid,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Retry RSS Feed", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(uiState.newsArticles, key = { it.id }) { article ->
                        NewsArticleRow(
                            article = article,
                            compactLayout = compactLayout,
                            onClick = { onOpenArticle(article.linkUrl) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuicklinksHubGrid(
    quicklinks: List<QuicklinkEntity>,
    compactLayout: Boolean,
    onOpenUrl: (String) -> Unit,
    onAddQuicklink: () -> Unit,
    onDeleteQuicklink: (Long) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = if (compactLayout) 160.dp else 220.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(quicklinks, key = { it.id }) { link ->
            val fallbackAccent = ElectricCyan
            val accent = remember(link.accentHex, fallbackAccent) {
                try {
                    Color(android.graphics.Color.parseColor(link.accentHex))
                } catch (_: Exception) {
                    fallbackAccent
                }
            }
            val host = remember(link.url) { SmartOmniboxResolver.extractHost(link.url).ifEmpty { link.url } }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(TheaterSurface, RoundedCornerShape(14.dp))
                    .border(1.5.dp, SubtleBorder, RoundedCornerShape(14.dp))
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TvClickSurface(
                    onClick = { onOpenUrl(link.url) },
                    shape = RoundedCornerShape(10.dp),
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    borderColor = Color.Transparent,
                    focusedBorderColor = CrispWhite,
                    focusScale = 1.02f,
                    modifier = Modifier
                        .weight(1f)
                        .height(74.dp)
                        .testTag("quicklink_grid_open_${link.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuicklinkBrandLogo(
                            title = link.title,
                            url = link.url,
                            accentColor = accent,
                            size = 40.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(link.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = host,
                                fontSize = 12.sp,
                                color = LocalContentColor.current.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                TvRevealIconButton(
                    label = "Remove ${link.title}",
                    onClick = { onDeleteQuicklink(link.id) },
                    containerColor = TheaterSurface,
                    contentColor = CoralDanger,
                    focusedContainerColor = CoralDanger,
                    focusedContentColor = TheaterVoid,
                    borderColor = CoralDanger.copy(alpha = 0.35f),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("quicklink_grid_delete_${link.id}")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                }
            }
        }

        item(key = "add_quicklink_card") {
            TvClickCard(
                onClick = onAddQuicklink,
                containerColor = TheaterSurface.copy(alpha = 0.7f),
                focusedContainerColor = TheaterSurfaceElevated,
                borderColor = SubtleBorder,
                focusedBorderColor = ElectricCyan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
                    .testTag("add_quicklink_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Quicklink", tint = ElectricCyan, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Quicklink", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = CrispWhite)
                }
            }
        }
    }
}

@Composable
private fun DownloadsHubList(
    downloads: List<DownloadRecordEntity>,
    compactLayout: Boolean,
    onRefresh: () -> Unit,
    onOpenPdf: (DownloadRecordEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AdaptiveSectionHeader(
            title = "Downloads & Native PDF Reader",
            compactLayout = compactLayout
        ) {
            TvRevealIconButton(
                label = "Refresh Downloads",
                onClick = onRefresh,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(20.dp))
            }
        }

        if (downloads.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TheaterSurface, RoundedCornerShape(16.dp))
                    .padding(if (compactLayout) 20.dp else 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(44.dp))
                Text("No downloads yet. Any PDF or file downloaded while browsing appears here.", color = MutedSlate, fontSize = 15.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(downloads, key = { it.id }) { item ->
                    val isPdf = item.fileName.endsWith(".pdf", true) || item.mimeType.contains("pdf", true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TvClickSurface(
                            onClick = { if (isPdf && item.localUri.isNotBlank()) onOpenPdf(item) },
                            shape = RoundedCornerShape(12.dp),
                            containerColor = TheaterSurface,
                            contentColor = CrispWhite,
                            focusedContainerColor = TheaterSurfaceElevated,
                            focusedContentColor = CrispWhite,
                            borderColor = SubtleBorder,
                            focusedBorderColor = ElectricCyan,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(if (compactLayout) 12.dp else 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Download,
                                    contentDescription = null,
                                    tint = if (isPdf) GoldAccent else ElectricCyan
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.fileName, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.statusLabel} • ${if (isPdf && item.localUri.isNotBlank()) "Select to read PDF" else item.mimeType}", fontSize = 13.sp, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }

                        TvClickIconButton(
                            onClick = { onDelete(item.id) },
                            containerColor = TheaterSurface,
                            contentColor = CoralDanger,
                            focusedContainerColor = CoralDanger,
                            focusedContentColor = TheaterVoid,
                            revealLabel = "Remove ${item.fileName}",
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Remove download")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuicklinkTile(
    item: QuicklinkEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fallbackAccent = ElectricCyan
    val accent = remember(item.accentHex, fallbackAccent) {
        try {
            Color(android.graphics.Color.parseColor(item.accentHex))
        } catch (_: Exception) {
            fallbackAccent
        }
    }
    val host = remember(item.url) { SmartOmniboxResolver.extractHost(item.url).ifEmpty { item.url } }

    TvClickCard(
        onClick = onClick,
        containerColor = TheaterSurface,
        focusedContainerColor = TheaterSurfaceElevated,
        borderColor = SubtleBorder,
        focusedBorderColor = ElectricCyan,
        modifier = modifier
            .height(132.dp)
            .testTag("quicklink_${item.title}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            QuicklinkBrandLogo(
                title = item.title,
                url = item.url,
                accentColor = accent,
                size = 40.dp
            )
            Column {
                Text(item.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(host, fontSize = 12.sp, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun VideoFeedCard(
    video: VideoFeedItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TvClickCard(
        onClick = onClick,
        containerColor = TheaterSurface,
        focusedContainerColor = TheaterSurfaceElevated,
        borderColor = SubtleBorder,
        focusedBorderColor = ElectricCyan,
        modifier = modifier
            .height(216.dp)
            .testTag("video_card_${video.id}")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(126.dp)
                    .background(TheaterVoid)
            ) {
                if (video.thumbnailUrl.isNotBlank()) {
                    AsyncImage(
                        model = video.thumbnailUrl,
                        contentDescription = video.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .size(44.dp)
                        .background(TheaterVoid.copy(alpha = 0.78f), RoundedCornerShape(22.dp))
                        .border(1.dp, ElectricCyan.copy(alpha = 0.7f), RoundedCornerShape(22.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = "Play ${video.title}", tint = ElectricCyan, modifier = Modifier.size(26.dp))
                }
                if (video.youtubeVideoId.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp)
                            .background(TheaterVoid.copy(alpha = 0.8f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 5.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        YouTubeBrandLogo(size = 15.dp)
                    }
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .background(TheaterVoid.copy(alpha = 0.85f), RoundedCornerShape(6.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(video.durationLabel, fontSize = 12.sp, color = CrispWhite, fontWeight = FontWeight.SemiBold)
                }
            }
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(video.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${video.channel} • ${video.category.label}", fontSize = 13.sp, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun NewsArticleRow(
    article: NewsArticle,
    compactLayout: Boolean,
    onClick: () -> Unit
) {
    TvClickSurface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        containerColor = TheaterSurface,
        contentColor = CrispWhite,
        focusedContainerColor = TheaterSurfaceElevated,
        focusedContentColor = CrispWhite,
        borderColor = if (article.isFromYourView) GoldAccent.copy(alpha = 0.45f) else SubtleBorder,
        focusedBorderColor = ElectricCyan,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("news_article_${article.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compactLayout) 12.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compactLayout) 10.dp else 14.dp)
        ) {
            if (article.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(
                            width = if (compactLayout) 84.dp else 112.dp,
                            height = if (compactLayout) 60.dp else 68.dp
                        )
                        .clip(RoundedCornerShape(10.dp))
                        .background(TheaterVoid)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = article.title,
                    fontSize = if (compactLayout) 15.sp else 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (article.summary.isNotBlank()) {
                    Text(article.summary, fontSize = 13.sp, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (article.isFromYourView) {
                        Text(
                            text = "news.yourview.in",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = GoldAccent
                        )
                    }
                    Text(
                        text = listOfNotNull(
                            article.source.takeIf { it.isNotBlank() },
                            article.publishedAt.takeIf { it.isNotBlank() }
                        ).joinToString(" • "),
                        fontSize = 12.sp,
                        color = if (article.isFromYourView) ElectricCyan else GoldAccent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = "Read article", tint = ElectricCyan)
        }
    }
}

@Composable
private fun ModeBadgePill(
    label: String,
    color: Color,
    icon: ImageVector
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = color)
    }
}
