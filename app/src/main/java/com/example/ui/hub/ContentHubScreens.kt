package com.example.ui.hub

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChildCare
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Tab
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.tv.foundation.lazy.grid.TvGridCells
import androidx.tv.foundation.lazy.grid.TvLazyVerticalGrid
import androidx.tv.foundation.lazy.grid.items
import androidx.tv.material3.Border
import androidx.tv.material3.Button
import androidx.tv.material3.ButtonDefaults
import androidx.tv.material3.Card
import androidx.tv.material3.CardDefaults
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Glow
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.IconButtonDefaults
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import coil.compose.AsyncImage
import com.example.data.local.DownloadRecordEntity
import com.example.data.local.QuicklinkEntity
import com.example.data.model.HubSection
import com.example.data.model.NewsArticle
import com.example.data.model.NewsLanguage
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.VideoCategory
import com.example.data.model.VideoFeedItem
import com.example.ui.BrowserUiState
import com.example.ui.components.VoiceSmartOmnibox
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
fun ContentHubStage(
    uiState: BrowserUiState,
    onOmniboxChange: (String) -> Unit,
    onSubmitOmnibox: () -> Unit,
    onStartVoiceSearch: () -> Unit,
    onOpenEnginePicker: () -> Unit,
    onOpenTabSwitcher: () -> Unit,
    onOpenBookmarks: () -> Unit,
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
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Persistent Top Search, Voice & Tab Status Row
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
                modifier = Modifier.weight(1f)
            )

            Surface(
                onClick = onOpenTabSwitcher,
                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                colors = ClickableSurfaceDefaults.colors(
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid
                ),
                border = ClickableSurfaceDefaults.border(
                    border = Border(BorderStroke(1.dp, SubtleBorder)),
                    focusedBorder = Border(BorderStroke(2.5.dp, CrispWhite))
                ),
                modifier = Modifier
                    .height(52.dp)
                    .testTag("hub_tabs_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Tab, contentDescription = "Tabs", modifier = Modifier.size(20.dp))
                    Text("${uiState.tabs.size}", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Active Mode Banners (Kids Mode / Incognito / Secure + VPN)
        Row(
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
                ModeBadgePill(
                    label = "VPN: ${uiState.vpnStatus.activeRegion.label}",
                    color = ElectricCyan,
                    icon = Icons.Default.Shield
                )
            }
        }

        // Hub Body
        when (uiState.activeHubSection) {
            HubSection.HOME -> HomeHubFeed(
                uiState = uiState,
                onOpenUrl = onOpenUrl,
                onPlayVideo = onPlayVideo,
                onOpenAddQuicklink = onOpenAddQuicklink,
                onOpenBookmarks = onOpenBookmarks
            )
            HubSection.VIDEOS -> VideosHubFeed(
                uiState = uiState,
                onSelectCategory = onSelectVideoCategory,
                onPlayVideo = onPlayVideo
            )
            HubSection.NEWS -> NewsHubFeed(
                uiState = uiState,
                onSelectLanguage = onSelectNewsLanguage,
                onRetry = onRetryNews,
                onOpenArticle = onOpenUrl
            )
            HubSection.QUICKLINKS -> QuicklinksHubGrid(
                quicklinks = uiState.quicklinks,
                onOpenUrl = onOpenUrl,
                onAddQuicklink = onOpenAddQuicklink,
                onDeleteQuicklink = onDeleteQuicklink
            )
            HubSection.DOWNLOADS -> DownloadsHubList(
                downloads = uiState.downloads,
                onRefresh = onRefreshDownloads,
                onOpenPdf = onOpenPdf,
                onDelete = onDeleteDownload
            )
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun HomeHubFeed(
    uiState: BrowserUiState,
    onOpenUrl: (String) -> Unit,
    onPlayVideo: (VideoFeedItem) -> Unit,
    onOpenAddQuicklink: () -> Unit,
    onOpenBookmarks: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(22.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        if (!uiState.preferences.kidsModeEnabled) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(TheaterSurface, RoundedCornerShape(16.dp))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "YourView Living Room Engine",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = CrispWhite
                        )
                        val totalBlocked = uiState.tabs.sumOf { it.blockedCount }
                        Text(
                            text = "Profile: ${uiState.preferences.userAgentMode.displayName} • Ads Blocked: $totalBlocked • ${if (uiState.preferences.adBlockerEnabled) "Shield Active" else "Shield Off"}",
                            fontSize = 13.sp,
                            color = MutedSlate
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onOpenUrl("https://news.yourview.in") },
                            colors = ButtonDefaults.colors(
                                containerColor = GoldAccent.copy(alpha = 0.2f),
                                contentColor = GoldAccent,
                                focusedContainerColor = GoldAccent,
                                focusedContentColor = TheaterVoid
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("hero_yourview_news_btn")
                        ) {
                            Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("news.yourview.in", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Quicklinks", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onOpenBookmarks,
                        colors = ButtonDefaults.colors(
                            containerColor = TheaterSurfaceElevated,
                            contentColor = CrispWhite,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Bookmarks (${uiState.bookmarks.size})", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = onOpenAddQuicklink,
                        colors = ButtonDefaults.colors(
                            containerColor = TheaterSurfaceElevated,
                            contentColor = GoldAccent,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pin Link", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(uiState.quicklinks, key = { it.id }) { link ->
                    QuicklinkTile(
                        item = link,
                        onClick = { onOpenUrl(link.url) }
                    )
                }
            }
        }

        item {
            Text(
                text = if (uiState.preferences.kidsModeEnabled) "Kids Cinema" else "Trending Videos",
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = CrispWhite
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                items(uiState.videos.take(8), key = { it.id }) { video ->
                    VideoFeedCard(
                        video = video,
                        onClick = { onPlayVideo(video) },
                        modifier = Modifier.width(260.dp)
                    )
                }
            }
        }

        if (!uiState.preferences.kidsModeEnabled) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "YourView News (${uiState.preferences.newsLanguage.displayName})",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrispWhite
                    )
                    Button(
                        onClick = { onOpenUrl("https://news.yourview.in") },
                        colors = ButtonDefaults.colors(
                            containerColor = TheaterSurfaceElevated,
                            contentColor = GoldAccent,
                            focusedContainerColor = ElectricCyan,
                            focusedContentColor = TheaterVoid
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Visit Site", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
                                onClick = { onOpenUrl(article.linkUrl) }
                            )
                        }
                    }
                }
            }

            if (uiState.history.isNotEmpty() && !uiState.isIncognitoMode) {
                item {
                    Text(
                        text = "Recently Visited",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CrispWhite
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(uiState.history.take(8), key = { it.id }) { hist ->
                            Surface(
                                onClick = { onOpenUrl(hist.url) },
                                shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                                colors = ClickableSurfaceDefaults.colors(
                                    containerColor = TheaterSurface,
                                    contentColor = CrispWhite,
                                    focusedContainerColor = TheaterSurfaceElevated,
                                    focusedContentColor = CrispWhite
                                ),
                                border = ClickableSurfaceDefaults.border(
                                    border = Border(BorderStroke(1.dp, SubtleBorder)),
                                    focusedBorder = Border(BorderStroke(2.5.dp, ElectricCyan))
                                ),
                                modifier = Modifier
                                    .width(230.dp)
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
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun VideosHubFeed(
    uiState: BrowserUiState,
    onSelectCategory: (VideoCategory) -> Unit,
    onPlayVideo: (VideoFeedItem) -> Unit
) {
    val visibleCategories = if (uiState.preferences.kidsModeEnabled) {
        listOf(VideoCategory.KIDS)
    } else {
        VideoCategory.entries
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visibleCategories) { cat ->
                val selected = cat == uiState.activeVideoCategory
                Surface(
                    onClick = { onSelectCategory(cat) },
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (selected) ElectricCyan else TheaterSurfaceElevated,
                        contentColor = if (selected) TheaterVoid else CrispWhite,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.dp, SubtleBorder)),
                        focusedBorder = Border(BorderStroke(2.5.dp, ElectricCyan))
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("video_category_${cat.id}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(cat.label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (uiState.isVideosLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = ElectricCyan)
            }
        } else {
            TvLazyVerticalGrid(
                columns = TvGridCells.Adaptive(minSize = 240.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = 24.dp),
                modifier = Modifier.fillMaxSize()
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NewsHubFeed(
    uiState: BrowserUiState,
    onSelectLanguage: (NewsLanguage) -> Unit,
    onRetry: () -> Unit,
    onOpenArticle: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("News • news.yourview.in", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                Text("Live headlines from YourView News & regional feeds", fontSize = 13.sp, color = MutedSlate)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Refresh")
                }
                Button(
                    onClick = { onOpenArticle("https://news.yourview.in") },
                    colors = ButtonDefaults.colors(
                        containerColor = GoldAccent,
                        contentColor = TheaterVoid,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("open_yourview_news_site")
                ) {
                    Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open news.yourview.in", fontWeight = FontWeight.Bold)
                }
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(NewsLanguage.entries) { lang ->
                val selected = lang == uiState.preferences.newsLanguage
                Surface(
                    onClick = { onSelectLanguage(lang) },
                    shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                    colors = ClickableSurfaceDefaults.colors(
                        containerColor = if (selected) GoldAccent else TheaterSurfaceElevated,
                        contentColor = if (selected) TheaterVoid else CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid
                    ),
                    border = ClickableSurfaceDefaults.border(
                        border = Border(BorderStroke(1.dp, SubtleBorder)),
                        focusedBorder = Border(BorderStroke(2.5.dp, CrispWhite))
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("news_lang_${lang.id}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 16.dp),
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
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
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
                    Button(
                        onClick = onRetry,
                        colors = ButtonDefaults.colors(
                            containerColor = ElectricCyan,
                            contentColor = TheaterVoid
                        ),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Retry RSS Feed", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            else -> {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(uiState.newsArticles, key = { it.id }) { article ->
                        NewsArticleRow(article = article, onClick = { onOpenArticle(article.linkUrl) })
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuicklinksHubGrid(
    quicklinks: List<QuicklinkEntity>,
    onOpenUrl: (String) -> Unit,
    onAddQuicklink: () -> Unit,
    onDeleteQuicklink: (Long) -> Unit
) {
    TvLazyVerticalGrid(
        columns = TvGridCells.Adaptive(minSize = 200.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 24.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(quicklinks, key = { it.id }) { link ->
            Box(modifier = Modifier.fillMaxWidth()) {
                QuicklinkTile(
                    item = link,
                    onClick = { onOpenUrl(link.url) },
                    modifier = Modifier.fillMaxWidth()
                )
                IconButton(
                    onClick = { onDeleteQuicklink(link.id) },
                    colors = IconButtonDefaults.colors(
                        containerColor = TheaterSurfaceElevated,
                        contentColor = MutedSlate,
                        focusedContainerColor = Color(0xFFEF4444),
                        focusedContentColor = CrispWhite
                    ),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(48.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Remove ${link.title}", modifier = Modifier.size(18.dp))
                }
            }
        }

        item(key = "add_quicklink_card") {
            Card(
                onClick = onAddQuicklink,
                scale = CardDefaults.scale(focusedScale = 1.05f),
                colors = CardDefaults.colors(
                    containerColor = TheaterSurface.copy(alpha = 0.7f),
                    contentColor = ElectricCyan,
                    focusedContainerColor = TheaterSurfaceElevated,
                    focusedContentColor = ElectricCyan
                ),
                border = CardDefaults.border(
                    border = Border(BorderStroke(1.5.dp, SubtleBorder)),
                    focusedBorder = Border(BorderStroke(3.dp, ElectricCyan))
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Quicklink", modifier = Modifier.size(28.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Add Quicklink", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = CrispWhite)
                }
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun DownloadsHubList(
    downloads: List<DownloadRecordEntity>,
    onRefresh: () -> Unit,
    onOpenPdf: (DownloadRecordEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Downloads & Native PDF Reader", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
            Button(
                onClick = onRefresh,
                colors = ButtonDefaults.colors(
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Refresh", fontSize = 15.sp)
            }
        }

        if (downloads.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(TheaterSurface, RoundedCornerShape(16.dp))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.Download, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(44.dp))
                Text("No downloads yet. Any PDF or file downloaded while browsing appears here.", color = MutedSlate, fontSize = 16.sp)
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(downloads, key = { it.id }) { item ->
                    val isPdf = item.fileName.endsWith(".pdf", true) || item.mimeType.contains("pdf", true)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { if (isPdf && item.localUri.isNotBlank()) onOpenPdf(item) },
                            shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(12.dp)),
                            colors = ClickableSurfaceDefaults.colors(
                                containerColor = TheaterSurface,
                                contentColor = CrispWhite,
                                focusedContainerColor = TheaterSurfaceElevated,
                                focusedContentColor = CrispWhite
                            ),
                            border = ClickableSurfaceDefaults.border(
                                border = Border(BorderStroke(1.dp, SubtleBorder)),
                                focusedBorder = Border(BorderStroke(2.5.dp, ElectricCyan))
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPdf) Icons.Default.PictureAsPdf else Icons.Default.Download,
                                    contentDescription = null,
                                    tint = if (isPdf) GoldAccent else ElectricCyan
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.fileName, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.statusLabel} • ${if (isPdf && item.localUri.isNotBlank()) "Select to read PDF" else item.mimeType}", fontSize = 13.sp, color = MutedSlate)
                                }
                            }
                        }

                        IconButton(
                            onClick = { onDelete(item.id) },
                            colors = IconButtonDefaults.colors(
                                containerColor = TheaterSurface,
                                contentColor = Color(0xFFF87171),
                                focusedContainerColor = Color(0xFFF87171),
                                focusedContentColor = TheaterVoid
                            ),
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

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun QuicklinkTile(
    item: QuicklinkEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = remember(item.accentHex) {
        try {
            Color(android.graphics.Color.parseColor(item.accentHex))
        } catch (_: Exception) {
            ElectricCyan
        }
    }
    val host = remember(item.url) { SmartOmniboxResolver.extractHost(item.url).ifEmpty { item.url } }

    Card(
        onClick = onClick,
        scale = CardDefaults.scale(focusedScale = 1.05f),
        colors = CardDefaults.colors(
            containerColor = TheaterSurface,
            contentColor = CrispWhite,
            focusedContainerColor = TheaterSurfaceElevated,
            focusedContentColor = CrispWhite
        ),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.5.dp, SubtleBorder)),
            focusedBorder = Border(BorderStroke(3.dp, ElectricCyan))
        ),
        glow = CardDefaults.glow(focusedGlow = Glow(ElectricCyan.copy(alpha = 0.45f), 14.dp)),
        modifier = modifier
            .width(184.dp)
            .height(132.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(accent.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                    .border(1.dp, accent, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(item.title.take(1).uppercase(), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = accent)
            }
            Column {
                Text(item.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(host, fontSize = 13.sp, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun VideoFeedCard(
    video: VideoFeedItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        scale = CardDefaults.scale(focusedScale = 1.04f),
        colors = CardDefaults.colors(
            containerColor = TheaterSurface,
            contentColor = CrispWhite,
            focusedContainerColor = TheaterSurfaceElevated,
            focusedContentColor = CrispWhite
        ),
        border = CardDefaults.border(
            border = Border(BorderStroke(1.5.dp, SubtleBorder)),
            focusedBorder = Border(BorderStroke(3.dp, ElectricCyan))
        ),
        glow = CardDefaults.glow(focusedGlow = Glow(ElectricCyan.copy(alpha = 0.45f), 14.dp)),
        modifier = modifier.height(216.dp)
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
                        .size(42.dp)
                        .background(TheaterVoid.copy(alpha = 0.72f), RoundedCornerShape(21.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(26.dp))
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
                Text(video.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text("${video.channel} • ${video.category.label}", fontSize = 13.sp, color = MutedSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun NewsArticleRow(
    article: NewsArticle,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = ClickableSurfaceDefaults.shape(RoundedCornerShape(14.dp)),
        colors = ClickableSurfaceDefaults.colors(
            containerColor = TheaterSurface,
            contentColor = CrispWhite,
            focusedContainerColor = TheaterSurfaceElevated,
            focusedContentColor = CrispWhite
        ),
        border = ClickableSurfaceDefaults.border(
            border = Border(BorderStroke(1.dp, if (article.isFromYourView) GoldAccent.copy(alpha = 0.45f) else SubtleBorder)),
            focusedBorder = Border(BorderStroke(2.5.dp, ElectricCyan))
        ),
        glow = ClickableSurfaceDefaults.glow(focusedGlow = Glow(ElectricCyan.copy(alpha = 0.4f), 10.dp)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (article.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = article.imageUrl,
                    contentDescription = article.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 112.dp, height = 68.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(TheaterVoid)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(article.title, fontSize = 17.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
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
                        fontSize = 13.sp,
                        color = if (article.isFromYourView) ElectricCyan else GoldAccent
                    )
                }
            }
            Icon(Icons.Default.OpenInNew, contentDescription = "Read article", tint = ElectricCyan)
        }
    }
}

@OptIn(ExperimentalTvMaterial3Api::class)
@Composable
private fun ModeBadgePill(
    label: String,
    color: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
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
