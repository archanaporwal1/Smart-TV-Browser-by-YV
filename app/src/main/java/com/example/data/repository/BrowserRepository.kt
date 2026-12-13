package com.example.data.repository

import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserDao
import com.example.data.local.BrowserPreferences
import com.example.data.local.BrowserPreferencesState
import com.example.data.local.DownloadRecordEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PinSecurityManager
import com.example.data.local.QuicklinkEntity
import com.example.data.model.AdBlockLevel
import com.example.data.model.NewsArticle
import com.example.data.model.NewsLanguage
import com.example.data.model.SearchEngine
import com.example.data.model.UserAgentMode
import com.example.data.model.VideoCategory
import com.example.data.model.VideoFeedItem
import com.example.data.model.VpnRegion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class BrowserRepository(
    private val dao: BrowserDao,
    private val preferences: BrowserPreferences,
    private val pinSecurity: PinSecurityManager,
    private val feedRepository: ContentFeedRepository
) {
    val quicklinksFlow: Flow<List<QuicklinkEntity>> = dao.observeQuicklinks()
    val bookmarksFlow: Flow<List<BookmarkEntity>> = dao.observeBookmarks()
    val historyFlow: Flow<List<HistoryEntity>> = dao.observeHistory()
    val downloadsFlow: Flow<List<DownloadRecordEntity>> = dao.observeDownloads()
    val preferencesFlow: Flow<BrowserPreferencesState> = preferences.preferencesFlow

    suspend fun ensureDefaultQuicklinks() {
        val state = preferences.preferencesFlow.first()
        if (state.hasSeededQuicklinks) return
        if (dao.getQuicklinkCount() == 0) {
            val defaults = listOf(
                QuicklinkEntity(title = "YourView News", url = "https://news.yourview.in", accentHex = "#D4AF37", isKidSafe = false, pinOrder = 1),
                QuicklinkEntity(title = "YouTube", url = "https://www.youtube.com", accentHex = "#EF4444", isKidSafe = false, pinOrder = 2),
                QuicklinkEntity(title = "Google", url = "https://www.google.com", accentHex = "#4285F4", isKidSafe = false, pinOrder = 3),
                QuicklinkEntity(title = "Wikipedia", url = "https://www.wikipedia.org", accentHex = "#94A3B8", isKidSafe = true, pinOrder = 4),
                QuicklinkEntity(title = "Khan Academy", url = "https://www.khanacademy.org", accentHex = "#14B8A6", isKidSafe = true, pinOrder = 5),
                QuicklinkEntity(title = "NASA Kids", url = "https://spaceplace.nasa.gov", accentHex = "#38BDF8", isKidSafe = true, pinOrder = 6),
                QuicklinkEntity(title = "DIKSHA NCERT", url = "https://diksha.gov.in", accentHex = "#F59E0B", isKidSafe = true, pinOrder = 7)
            )
            dao.insertQuicklinksIgnore(defaults)
        }
        preferences.markQuicklinksSeeded()
    }

    suspend fun addQuicklink(title: String, url: String, isKidSafe: Boolean = false) {
        val nextOrder = dao.getMaxQuicklinkOrder() + 1
        dao.insertQuicklink(
            QuicklinkEntity(
                title = title,
                url = url,
                isKidSafe = isKidSafe,
                pinOrder = nextOrder
            )
        )
    }

    suspend fun deleteQuicklink(id: Long) = dao.deleteQuicklinkById(id)

    suspend fun toggleBookmark(title: String, url: String): Boolean {
        val targetNorm = com.example.data.model.SmartOmniboxResolver.normalizeUrlForMatch(url)
        val existing = dao.getBookmarkByUrl(url)
            ?: dao.getAllBookmarks().firstOrNull {
                com.example.data.model.SmartOmniboxResolver.normalizeUrlForMatch(it.url) == targetNorm
            }
        return if (existing != null) {
            dao.deleteBookmarkById(existing.id)
            false
        } else {
            dao.insertBookmark(BookmarkEntity(title = title.ifBlank { url }, url = url))
            true
        }
    }

    suspend fun saveBookmarkIfMissing(title: String, url: String): Boolean {
        if (url.isBlank() || url.startsWith("about:")) return false
        val targetNorm = com.example.data.model.SmartOmniboxResolver.normalizeUrlForMatch(url)
        val existing = dao.getBookmarkByUrl(url)
            ?: dao.getAllBookmarks().firstOrNull {
                com.example.data.model.SmartOmniboxResolver.normalizeUrlForMatch(it.url) == targetNorm
            }
        if (existing != null) return false
        dao.insertBookmark(BookmarkEntity(title = title.ifBlank { url }, url = url))
        return true
    }

    suspend fun updateBookmark(id: Long, title: String, url: String) {
        val cleanUrl = url.trim()
        val cleanTitle = title.trim().ifEmpty { cleanUrl }
        if (cleanUrl.isNotEmpty()) {
            dao.updateBookmark(id, cleanTitle, cleanUrl)
        }
    }

    suspend fun deleteBookmark(id: Long) = dao.deleteBookmarkById(id)

    suspend fun recordHistory(title: String, url: String) {
        val cleanUrl = url.trim()
        if (cleanUrl.isBlank() || cleanUrl.startsWith("about:")) return
        dao.deleteHistoryByUrl(cleanUrl)
        if (cleanUrl.endsWith("/")) {
            dao.deleteHistoryByUrl(cleanUrl.trimEnd('/'))
        } else {
            dao.deleteHistoryByUrl("$cleanUrl/")
        }
        dao.insertHistory(HistoryEntity(title = title.ifBlank { cleanUrl }, url = cleanUrl))
    }

    suspend fun deleteHistory(id: Long) = dao.deleteHistoryById(id)

    suspend fun clearHistorySince(sinceTimestamp: Long) = dao.clearHistorySince(sinceTimestamp)

    suspend fun clearHistory() = dao.clearHistory()

    suspend fun recordDownload(
        systemDownloadId: Long,
        fileName: String,
        sourceUrl: String,
        mimeType: String
    ) {
        dao.insertDownload(
            DownloadRecordEntity(
                systemDownloadId = systemDownloadId,
                fileName = fileName,
                sourceUrl = sourceUrl,
                mimeType = mimeType
            )
        )
    }

    suspend fun updateDownloadStatus(systemDownloadId: Long, status: String, localUri: String) {
        dao.updateDownloadStatus(systemDownloadId, status, localUri)
    }

    suspend fun deleteDownload(id: Long) = dao.deleteDownloadById(id)

    suspend fun fetchRegionalNews(language: NewsLanguage): Result<List<NewsArticle>> =
        feedRepository.fetchRegionalNews(language)

    suspend fun fetchCuratedVideos(category: VideoCategory): Result<List<VideoFeedItem>> =
        feedRepository.fetchCuratedVideos(category)

    suspend fun setSearchEngine(engine: SearchEngine) = preferences.setSearchEngine(engine)
    suspend fun setUserAgentMode(mode: UserAgentMode) = preferences.setUserAgentMode(mode)
    suspend fun setAdBlockerEnabled(enabled: Boolean) = preferences.setAdBlockerEnabled(enabled)
    suspend fun setAdBlockLevel(level: AdBlockLevel) = preferences.setAdBlockLevel(level)
    suspend fun setCookieBannerBlockEnabled(enabled: Boolean) = preferences.setCookieBannerBlockEnabled(enabled)
    suspend fun setSecureModeEnabled(enabled: Boolean) = preferences.setSecureModeEnabled(enabled)
    suspend fun setKidsModeEnabled(enabled: Boolean) = preferences.setKidsModeEnabled(enabled)
    suspend fun setDarkTheme(isDark: Boolean) = preferences.setDarkTheme(isDark)
    suspend fun setWebDarkFilterEnabled(enabled: Boolean) = preferences.setWebDarkFilterEnabled(enabled)
    suspend fun setFullscreenBrowsingEnabled(enabled: Boolean) = preferences.setFullscreenBrowsingEnabled(enabled)
    suspend fun setNewsLanguage(language: NewsLanguage) = preferences.setNewsLanguage(language)
    suspend fun setVpnRegion(region: VpnRegion) = preferences.setVpnRegion(region)
    suspend fun setVpnDnsFilterEnabled(enabled: Boolean) = preferences.setVpnDnsFilterEnabled(enabled)
    suspend fun setHostAdAllowlisted(host: String, allowlisted: Boolean) = preferences.setHostAdAllowlisted(host, allowlisted)

    fun hasIncognitoPin(): Boolean = pinSecurity.hasIncognitoPin()
    fun setIncognitoPin(pin: String) = pinSecurity.setIncognitoPin(pin)
    fun clearIncognitoPin() = pinSecurity.clearIncognitoPin()
    fun verifyIncognitoPin(pin: String): Boolean = pinSecurity.verifyIncognitoPin(pin)

    fun hasKidsPin(): Boolean = pinSecurity.hasKidsPin()
    fun setKidsPin(pin: String) = pinSecurity.setKidsPin(pin)
    fun verifyKidsPin(pin: String): Boolean = pinSecurity.verifyKidsPin(pin)
}
