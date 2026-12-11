package com.example.ui.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryEntity
import com.example.data.model.SmartOmniboxResolver
import com.example.ui.components.QuicklinkBrandLogo
import com.example.ui.components.RevealPlacement
import com.example.ui.components.TvClickButton
import com.example.ui.components.TvClickIconButton
import com.example.ui.components.TvClickSurface
import com.example.ui.components.TvRevealIconButton
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterVoid
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun BookmarksAndHistoryDrawer(
    bookmarks: List<BookmarkEntity>,
    history: List<HistoryEntity>,
    initialTab: Int = 0,
    onTabChanged: (Int) -> Unit = {},
    onOpenUrl: (String) -> Unit,
    onOpenInNewTab: (String) -> Unit,
    onPinQuicklink: (title: String, url: String) -> Unit,
    onBookmarkFromHistory: (title: String, url: String) -> Unit,
    onEditBookmark: (id: Long, title: String, url: String) -> Unit,
    onDeleteBookmark: (Long) -> Unit,
    onDeleteHistory: (Long) -> Unit,
    onClearHistoryLastHour: () -> Unit,
    onClearHistoryToday: () -> Unit,
    onClearHistory: () -> Unit,
    onDismiss: () -> Unit
) {
    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    var searchQuery by remember { mutableStateOf("") }
    var editingBookmarkId by remember { mutableStateOf<Long?>(null) }
    var editTitle by remember { mutableStateOf("") }
    var editUrl by remember { mutableStateOf("") }

    LaunchedEffect(initialTab) {
        activeTab = initialTab.coerceIn(0, 1)
    }

    val normalizedBookmarkUrls = remember(bookmarks) {
        bookmarks.map { SmartOmniboxResolver.normalizeUrlForMatch(it.url) }.toSet()
    }

    val filteredBookmarks = remember(bookmarks, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) bookmarks
        else bookmarks.filter {
            it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
        }
    }

    val filteredHistory = remember(history, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) history
        else history.filter {
            it.title.lowercase().contains(q) || it.url.lowercase().contains(q)
        }
    }

    val groupedHistory = remember(filteredHistory) {
        groupHistoryByDay(filteredHistory)
    }

    ModalScrim(onDismiss = onDismiss, alignment = Alignment.CenterEnd) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .fillMaxHeight()
                .background(TheaterSurface, RoundedCornerShape(20.dp))
                .border(1.5.dp, SubtleBorder, RoundedCornerShape(20.dp))
                .padding(18.dp)
                .testTag("bookmarks_history_drawer"),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Library", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                TvClickIconButton(
                    onClick = onDismiss,
                    containerColor = TheaterSurfaceElevated,
                    contentColor = CrispWhite,
                    focusedContainerColor = ElectricCyan,
                    focusedContentColor = TheaterVoid,
                    revealLabel = "Close",
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("library_close_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close Library")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TvClickButton(
                    onClick = {
                        activeTab = 0
                        onTabChanged(0)
                    },
                    containerColor = if (activeTab == 0) ElectricCyan else TheaterSurfaceElevated,
                    contentColor = if (activeTab == 0) TheaterVoid else CrispWhite,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("library_tab_bookmarks")
                ) {
                    Icon(Icons.Default.Bookmarks, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" Bookmarks (${bookmarks.size})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
                TvClickButton(
                    onClick = {
                        activeTab = 1
                        editingBookmarkId = null
                        onTabChanged(1)
                    },
                    containerColor = if (activeTab == 1) ElectricCyan else TheaterSurfaceElevated,
                    contentColor = if (activeTab == 1) TheaterVoid else CrispWhite,
                    focusedContainerColor = CrispWhite,
                    focusedContentColor = TheaterVoid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("library_tab_history")
                ) {
                    Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(" History (${history.size})", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            // Live Search / Filter Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .background(TheaterSurfaceElevated, RoundedCornerShape(12.dp))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Search, contentDescription = null, tint = MutedSlate, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = if (activeTab == 0) "Search bookmarks..." else "Search history...",
                            color = MutedSlate,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = TextStyle(color = CrispWhite, fontSize = 14.sp),
                        cursorBrush = SolidColor(ElectricCyan),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("library_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    TvClickIconButton(
                        onClick = { searchQuery = "" },
                        containerColor = TheaterVoid.copy(alpha = 0.6f),
                        contentColor = MutedSlate,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(16.dp))
                    }
                }
            }

            if (activeTab == 1 && history.isNotEmpty()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TvClickButton(
                        onClick = onClearHistoryLastHour,
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("clear_history_hour")
                    ) {
                        Text("Last Hour", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    TvClickButton(
                        onClick = onClearHistoryToday,
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("clear_history_today")
                    ) {
                        Text("Today", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    TvClickButton(
                        onClick = onClearHistory,
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CoralDanger,
                        focusedContainerColor = CoralDanger,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("clear_history_all")
                    ) {
                        Text("Clear All", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                if (activeTab == 0) {
                    if (filteredBookmarks.isEmpty()) {
                        item {
                            EmptyLibraryState(
                                message = if (searchQuery.isBlank()) {
                                    "No bookmarks yet. Tap the Star button while browsing to save favorite sites."
                                } else {
                                    "No bookmarks match \"$searchQuery\"."
                                }
                            )
                        }
                    } else {
                        items(filteredBookmarks, key = { it.id }) { bm ->
                            if (editingBookmarkId == bm.id) {
                                BookmarkInlineEditor(
                                    title = editTitle,
                                    url = editUrl,
                                    onTitleChange = { editTitle = it },
                                    onUrlChange = { editUrl = it },
                                    onSave = {
                                        onEditBookmark(bm.id, editTitle, editUrl)
                                        editingBookmarkId = null
                                    },
                                    onCancel = { editingBookmarkId = null }
                                )
                            } else {
                                BookmarkRow(
                                    bookmark = bm,
                                    onOpen = { onOpenUrl(bm.url) },
                                    onOpenNewTab = { onOpenInNewTab(bm.url) },
                                    onPinQuicklink = { onPinQuicklink(bm.title, bm.url) },
                                    onStartEdit = {
                                        editingBookmarkId = bm.id
                                        editTitle = bm.title
                                        editUrl = bm.url
                                    },
                                    onDelete = {
                                        if (editingBookmarkId == bm.id) editingBookmarkId = null
                                        onDeleteBookmark(bm.id)
                                    }
                                )
                            }
                        }
                    }
                } else {
                    if (filteredHistory.isEmpty()) {
                        item {
                            EmptyLibraryState(
                                message = if (searchQuery.isBlank()) {
                                    "Browsing history is empty. Pages you visit (outside Incognito) appear here."
                                } else {
                                    "No history entries match \"$searchQuery\"."
                                }
                            )
                        }
                    } else {
                        groupedHistory.forEach { (sectionLabel, itemsInGroup) ->
                            item(key = "header_$sectionLabel") {
                                Text(
                                    text = sectionLabel,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = ElectricCyan,
                                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                                )
                            }
                            items(itemsInGroup, key = { it.id }) { item ->
                                val alreadyBookmarked = SmartOmniboxResolver.normalizeUrlForMatch(item.url) in normalizedBookmarkUrls
                                HistoryRow(
                                    entry = item,
                                    sectionLabel = sectionLabel,
                                    isBookmarked = alreadyBookmarked,
                                    onOpen = { onOpenUrl(item.url) },
                                    onBookmark = { onBookmarkFromHistory(item.title, item.url) },
                                    onOpenNewTab = { onOpenInNewTab(item.url) },
                                    onDelete = { onDeleteHistory(item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(TheaterSurfaceElevated, RoundedCornerShape(12.dp))
            .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = message, fontSize = 14.sp, color = MutedSlate)
    }
}

@Composable
private fun BookmarkInlineEditor(
    title: String,
    url: String,
    onTitleChange: (String) -> Unit,
    onUrlChange: (String) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(TheaterSurfaceElevated, RoundedCornerShape(12.dp))
            .border(1.5.dp, ElectricCyan, RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Edit Bookmark", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = ElectricCyan)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(TheaterVoid, RoundedCornerShape(8.dp))
                .border(1.dp, SubtleBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = title,
                onValueChange = onTitleChange,
                singleLine = true,
                textStyle = TextStyle(color = CrispWhite, fontSize = 14.sp),
                cursorBrush = SolidColor(ElectricCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bookmark_edit_title_input")
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(TheaterVoid, RoundedCornerShape(8.dp))
                .border(1.dp, SubtleBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            BasicTextField(
                value = url,
                onValueChange = onUrlChange,
                singleLine = true,
                textStyle = TextStyle(color = CrispWhite, fontSize = 14.sp),
                cursorBrush = SolidColor(ElectricCyan),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bookmark_edit_url_input")
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TvClickButton(
                onClick = onCancel,
                containerColor = TheaterVoid,
                contentColor = MutedSlate,
                focusedContainerColor = ElectricCyan,
                focusedContentColor = TheaterVoid,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
            ) {
                Text("Cancel", fontSize = 13.sp)
            }
            TvClickButton(
                onClick = onSave,
                enabled = url.isNotBlank(),
                containerColor = ElectricCyan,
                contentColor = TheaterVoid,
                focusedContainerColor = CrispWhite,
                focusedContentColor = TheaterVoid,
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("bookmark_edit_save_button")
            ) {
                Text("Save", fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun BookmarkRow(
    bookmark: BookmarkEntity,
    onOpen: () -> Unit,
    onOpenNewTab: () -> Unit,
    onPinQuicklink: () -> Unit,
    onStartEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TvClickSurface(
            onClick = onOpen,
            shape = RoundedCornerShape(10.dp),
            containerColor = TheaterSurfaceElevated,
            contentColor = CrispWhite,
            focusedContainerColor = ElectricCyan,
            focusedContentColor = TheaterVoid,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuicklinkBrandLogo(
                    title = bookmark.title,
                    url = bookmark.url,
                    accentColor = GoldAccent,
                    size = 32.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(bookmark.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = SmartOmniboxResolver.extractHost(bookmark.url).ifBlank { bookmark.url },
                        fontSize = 12.sp,
                        color = LocalContentColor.current.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        TvRevealIconButton(
            label = "Open in New Tab",
            onClick = onOpenNewTab,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        TvRevealIconButton(
            label = "Pin to Quicklinks",
            onClick = onPinQuicklink,
            contentColor = GoldAccent,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        TvRevealIconButton(
            label = "Edit Bookmark",
            onClick = onStartEdit,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        TvRevealIconButton(
            label = "Delete Bookmark",
            onClick = onDelete,
            contentColor = CoralDanger,
            focusedContainerColor = CoralDanger,
            focusedContentColor = TheaterVoid,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntity,
    sectionLabel: String,
    isBookmarked: Boolean,
    onOpen: () -> Unit,
    onBookmark: () -> Unit,
    onOpenNewTab: () -> Unit,
    onDelete: () -> Unit
) {
    val timeLabel = remember(entry.visitedAt, sectionLabel) {
        formatHistoryTimestamp(entry.visitedAt, includeDate = sectionLabel == "Earlier")
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TvClickSurface(
            onClick = onOpen,
            shape = RoundedCornerShape(10.dp),
            containerColor = TheaterSurfaceElevated,
            contentColor = CrispWhite,
            focusedContainerColor = ElectricCyan,
            focusedContentColor = TheaterVoid,
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuicklinkBrandLogo(
                    title = entry.title,
                    url = entry.url,
                    accentColor = ElectricCyan,
                    size = 32.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${SmartOmniboxResolver.extractHost(entry.url).ifBlank { entry.url }} • $timeLabel",
                        fontSize = 12.sp,
                        color = LocalContentColor.current.copy(alpha = 0.72f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        TvRevealIconButton(
            label = if (isBookmarked) "Bookmarked" else "Save Bookmark",
            onClick = onBookmark,
            active = isBookmarked,
            activeColor = GoldAccent,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(
                imageVector = if (isBookmarked) Icons.Default.Star else Icons.Default.StarOutline,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }
        TvRevealIconButton(
            label = "Open in New Tab",
            onClick = onOpenNewTab,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        TvRevealIconButton(
            label = "Remove Entry",
            onClick = onDelete,
            contentColor = CoralDanger,
            focusedContainerColor = CoralDanger,
            focusedContentColor = TheaterVoid,
            revealPlacement = RevealPlacement.Above,
            modifier = Modifier.size(48.dp)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
        }
    }
}

private fun groupHistoryByDay(items: List<HistoryEntity>): List<Pair<String, List<HistoryEntity>>> {
    if (items.isEmpty()) return emptyList()
    val todayStart = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
    val yesterdayStart = todayStart - 24L * 60L * 60L * 1000L

    val today = mutableListOf<HistoryEntity>()
    val yesterday = mutableListOf<HistoryEntity>()
    val earlier = mutableListOf<HistoryEntity>()
    items.forEach { entry ->
        when {
            entry.visitedAt >= todayStart -> today.add(entry)
            entry.visitedAt >= yesterdayStart -> yesterday.add(entry)
            else -> earlier.add(entry)
        }
    }
    return buildList {
        if (today.isNotEmpty()) add("Today" to today)
        if (yesterday.isNotEmpty()) add("Yesterday" to yesterday)
        if (earlier.isNotEmpty()) add("Earlier" to earlier)
    }
}

private fun formatHistoryTimestamp(timestamp: Long, includeDate: Boolean): String {
    val pattern = if (includeDate) "MMM d, hh:mm a" else "hh:mm a"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(Date(timestamp))
}
