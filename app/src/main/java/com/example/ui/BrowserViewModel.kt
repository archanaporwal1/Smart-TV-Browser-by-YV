package com.example.ui

import android.app.Application
import android.app.DownloadManager
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Environment
import android.webkit.CookieManager
import android.webkit.URLUtil
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.adblock.AdBlockerEngine
import com.example.data.local.AppDatabase
import com.example.data.local.BookmarkEntity
import com.example.data.local.BrowserPreferences
import com.example.data.local.BrowserPreferencesState
import com.example.data.local.DownloadRecordEntity
import com.example.data.local.HistoryEntity
import com.example.data.local.PinSecurityManager
import com.example.data.local.QuicklinkEntity
import com.example.data.model.AdBlockLevel
import com.example.data.model.BrowserTab
import com.example.data.model.HubSection
import com.example.data.model.KidsAllowlist
import com.example.data.model.LinkContextInfo
import com.example.data.model.NewsArticle
import com.example.data.model.NewsLanguage
import com.example.data.model.OmniboxSuggestion
import com.example.data.model.SearchEngine
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.SuggestionSource
import com.example.data.model.UserAgentMode
import com.example.data.model.VideoCategory
import com.example.data.model.VideoFeedItem
import com.example.data.model.VpnRegion
import com.example.data.model.WebLoadFailure
import com.example.data.model.WebSafetyAlert
import com.example.data.repository.BrowserRepository
import com.example.data.repository.ContentFeedRepository
import com.example.ui.browser.TabWebCommand
import com.example.ui.overlays.ComplianceTab
import com.example.vpn.BrowserVpnService
import com.example.vpn.VpnStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PinPromptMode {
    SET_KIDS_PIN,
    UNLOCK_KIDS_MODE,
    AUTHORIZE_PARENT_ACCESS,
    SET_INCOGNITO_PIN,
    UNLOCK_INCOGNITO
}

enum class ParentProtectedTarget {
    NONE,
    SETTINGS,
    LIBRARY,
    ADD_QUICKLINK
}

data class PendingPopup(
    val id: Long = System.currentTimeMillis(),
    val targetUrl: String
)

data class BrowserUiState(
    val isBrowserOpen: Boolean = false,
    val activeHubSection: HubSection = HubSection.HOME,
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val recentlyClosedTabs: List<BrowserTab> = emptyList(),
    val activeTabId: String = "",
    val isIncognitoMode: Boolean = false,
    val omniboxInput: String = "",
    val omniboxSuggestions: List<OmniboxSuggestion> = emptyList(),
    val isVoiceListening: Boolean = false,
    val isTopBarVisible: Boolean = true,
    val isCursorModeEnabled: Boolean = false,
    val isFullscreenVideo: Boolean = false,
    val isHtml5VideoPlaying: Boolean = false,
    val isInPictureInPictureMode: Boolean = false,
    val activeVideoCategory: VideoCategory = VideoCategory.TRENDING,
    val videos: List<VideoFeedItem> = emptyList(),
    val isVideosLoading: Boolean = false,
    val newsArticles: List<NewsArticle> = emptyList(),
    val isNewsLoading: Boolean = false,
    val newsError: String? = null,
    val activePlayerVideo: VideoFeedItem? = null,
    val activePdfDownload: DownloadRecordEntity? = null,
    val isTabSwitcherOpen: Boolean = false,
    val isSearchEnginePickerOpen: Boolean = false,
    val isVpnDialogOpen: Boolean = false,
    val isSettingsOpen: Boolean = false,
    val isBookmarksDrawerOpen: Boolean = false,
    val bookmarksDrawerInitialTab: Int = 0,
    val isAddQuicklinkOpen: Boolean = false,
    val isPageInfoOpen: Boolean = false,
    val activeComplianceTab: ComplianceTab? = null,
    val isInitialReady: Boolean = false,
    val isWelcomeVisible: Boolean = true,
    val isFindBarVisible: Boolean = false,
    val findQuery: String = "",
    val findCurrentMatch: Int = 0,
    val findTotalMatches: Int = 0,
    val webSafetyAlert: WebSafetyAlert? = null,
    val webLoadFailure: WebLoadFailure? = null,
    val pendingLinkContext: LinkContextInfo? = null,
    val pinPromptMode: PinPromptMode? = null,
    val pinError: String? = null,
    val pendingPopup: PendingPopup? = null,
    val statusToast: String? = null,
    val preferences: BrowserPreferencesState = BrowserPreferencesState(),
    val quicklinks: List<QuicklinkEntity> = emptyList(),
    val bookmarks: List<BookmarkEntity> = emptyList(),
    val history: List<HistoryEntity> = emptyList(),
    val downloads: List<DownloadRecordEntity> = emptyList(),
    val vpnStatus: VpnStatus = VpnStatus(),
    val hasIncognitoPin: Boolean = false,
    val hasKidsPin: Boolean = false
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull() ?: BrowserTab()

    val isCurrentUrlBookmarked: Boolean
        get() {
            val url = activeTab.url
            if (url.isBlank()) return false
            val norm = SmartOmniboxResolver.normalizeUrlForMatch(url)
            return bookmarks.any { SmartOmniboxResolver.normalizeUrlForMatch(it.url) == norm }
        }
}

class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val database = AppDatabase.getInstance(application)
    private val preferences = BrowserPreferences(application)
    private val pinSecurity = PinSecurityManager(application)
    private val feedRepository = ContentFeedRepository()
    private val repository = BrowserRepository(
        dao = database.browserDao(),
        preferences = preferences,
        pinSecurity = pinSecurity,
        feedRepository = feedRepository
    )
    val adBlockerEngine = AdBlockerEngine(application)

    private val initialTab = BrowserTab()
    private val _session = MutableStateFlow(
        BrowserUiState(
            tabs = listOf(initialTab),
            activeTabId = initialTab.id,
            hasIncognitoPin = repository.hasIncognitoPin(),
            hasKidsPin = repository.hasKidsPin()
        )
    )
    private val _webCommands = MutableSharedFlow<TabWebCommand>(extraBufferCapacity = 32)
    val webCommands: SharedFlow<TabWebCommand> = _webCommands.asSharedFlow()

    private var toastJob: Job? = null
    private var popupJob: Job? = null
    private var lastHistoryUrl = ""
    private var pendingParentTarget = ParentProtectedTarget.NONE
    private var pendingLibraryTab = 0
    private val guestFallbackAttempted = HashSet<String>()
    private var userOverrodeCursorMode = false
    private var registeredTvEnvironment = false
    private val _fullscreenOverride = MutableStateFlow<Boolean?>(null)
    private var fullscreenWriteVersion = 0L

    private fun effectiveFullscreenBrowsing(): Boolean =
        _fullscreenOverride.value ?: uiState.value.preferences.fullscreenBrowsingEnabled

    private fun detectTvOrNonTouchDevice(): Boolean = runCatching {
        if (registeredTvEnvironment) return true
        val app = getApplication<Application>()
        val uiModeManager = app.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        val configUiMode = app.resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
        val isTvUi = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            configUiMode == Configuration.UI_MODE_TYPE_TELEVISION
        val pm = app.packageManager
        val isLeanback = pm?.hasSystemFeature(PackageManager.FEATURE_LEANBACK) == true
        val hasTouch = pm?.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN) != false
        isTvUi || isLeanback || !hasTouch
    }.getOrDefault(false)

    fun registerTvEnvironment(isTv: Boolean) {
        if (isTv) {
            registeredTvEnvironment = true
        }
    }

    private fun resolvedCursorStateForNavigation(currentEnabled: Boolean): Boolean {
        return if (userOverrodeCursorMode) currentEnabled else (detectTvOrNonTouchDevice() || currentEnabled)
    }

    private data class LocalDataSnapshot(
        val prefs: BrowserPreferencesState,
        val quicklinks: List<QuicklinkEntity>,
        val bookmarks: List<BookmarkEntity>,
        val history: List<HistoryEntity>,
        val downloads: List<DownloadRecordEntity>
    )

    private val dataSnapshotFlow = combine(
        repository.preferencesFlow,
        repository.quicklinksFlow,
        repository.bookmarksFlow,
        repository.historyFlow,
        repository.downloadsFlow
    ) { prefs, quicklinks, bookmarks, history, downloads ->
        LocalDataSnapshot(prefs, quicklinks, bookmarks, history, downloads)
    }.onStart {
        emit(
            LocalDataSnapshot(
                prefs = BrowserPreferencesState(),
                quicklinks = emptyList(),
                bookmarks = emptyList(),
                history = emptyList(),
                downloads = emptyList()
            )
        )
    }

    val uiState: StateFlow<BrowserUiState> = combine(
        _session,
        dataSnapshotFlow,
        BrowserVpnService.vpnStatus,
        _fullscreenOverride
    ) { session, data, vpn, fsOverride ->
        adBlockerEngine.updateConfig(
            level = data.prefs.adBlockLevel,
            cookieBannerBlockEnabled = data.prefs.cookieBannerBlockEnabled,
            allowlistedHosts = data.prefs.allowlistedAdHosts
        )
        val effectivePrefs = if (fsOverride != null) {
            data.prefs.copy(fullscreenBrowsingEnabled = fsOverride)
        } else {
            data.prefs
        }
        val effectiveSection = if (effectivePrefs.kidsModeEnabled && session.activeHubSection == HubSection.NEWS) {
            HubSection.HOME
        } else {
            session.activeHubSection
        }
        val effectiveQuicklinks = if (effectivePrefs.kidsModeEnabled) {
            data.quicklinks.filter { it.isKidSafe || KidsAllowlist.isUrlAllowed(it.url) }
        } else {
            data.quicklinks
        }
        val suggestions = buildOmniboxSuggestions(
            query = session.omniboxInput,
            activeTabUrl = session.activeTab.url,
            kidsModeEnabled = effectivePrefs.kidsModeEnabled,
            incognitoMode = session.isIncognitoMode,
            quicklinks = effectiveQuicklinks,
            bookmarks = data.bookmarks,
            history = data.history
        )
        session.copy(
            activeHubSection = effectiveSection,
            omniboxSuggestions = suggestions,
            preferences = effectivePrefs,
            quicklinks = effectiveQuicklinks,
            bookmarks = data.bookmarks,
            history = data.history,
            downloads = data.downloads,
            vpnStatus = vpn
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = _session.value
    )

    init {
        viewModelScope.launch {
            runCatching {
                adBlockerEngine.preload()
                repository.ensureDefaultQuicklinks()
                val savedPrefs = repository.preferencesFlow.first()
                val initialCategory = if (savedPrefs.kidsModeEnabled) VideoCategory.KIDS else VideoCategory.TRENDING
                _session.update { it.copy(activeVideoCategory = initialCategory, isInitialReady = true) }
                loadVideos(initialCategory)
                loadRegionalNews(savedPrefs.newsLanguage)
            }.onFailure {
                _session.update { it.copy(isInitialReady = true) }
            }
        }
        viewModelScope.launch {
            _session.first { it.isInitialReady }
            delay(1100)
            _session.update { it.copy(isWelcomeVisible = false) }
        }
    }

    fun selectHubSection(section: HubSection) {
        if (uiState.value.preferences.kidsModeEnabled && section == HubSection.NEWS) {
            showToast("News is hidden in Kids Safe Mode")
            return
        }
        _session.update {
            it.copy(
                isBrowserOpen = false,
                activeHubSection = section,
                isBookmarksDrawerOpen = false
            )
        }
        if (section == HubSection.VIDEOS && _session.value.videos.isEmpty()) {
            loadVideos(_session.value.activeVideoCategory)
        } else if (section == HubSection.NEWS && _session.value.newsArticles.isEmpty()) {
            loadRegionalNews(uiState.value.preferences.newsLanguage)
        } else if (section == HubSection.DOWNLOADS) {
            refreshDownloadsStatus()
        }
    }

    fun updateOmniboxInput(text: String) {
        _session.update { it.copy(omniboxInput = text) }
    }

    fun setVoiceListening(listening: Boolean) {
        _session.update { it.copy(isVoiceListening = listening) }
    }

    private fun buildOmniboxSuggestions(
        query: String,
        activeTabUrl: String,
        kidsModeEnabled: Boolean,
        incognitoMode: Boolean,
        quicklinks: List<QuicklinkEntity>,
        bookmarks: List<BookmarkEntity>,
        history: List<HistoryEntity>
    ): List<OmniboxSuggestion> {
        val cleanQuery = query.trim().lowercase()
        if (cleanQuery.length < 2) return emptyList()
        val activeNorm = SmartOmniboxResolver.normalizeUrlForMatch(activeTabUrl)
        if (activeNorm.isNotEmpty() && SmartOmniboxResolver.normalizeUrlForMatch(query) == activeNorm) {
            return emptyList()
        }

        val seenUrls = HashSet<String>(12)
        if (activeNorm.isNotEmpty()) seenUrls.add(activeNorm)
        val out = ArrayList<OmniboxSuggestion>(5)

        fun tryAdd(title: String, url: String, source: SuggestionSource) {
            if (out.size >= 5 || url.isBlank()) return
            if (kidsModeEnabled && !KidsAllowlist.isUrlAllowed(url)) return
            val norm = SmartOmniboxResolver.normalizeUrlForMatch(url)
            if (norm.isEmpty() || !seenUrls.add(norm)) return
            if (title.lowercase().contains(cleanQuery) || url.lowercase().contains(cleanQuery)) {
                out.add(
                    OmniboxSuggestion(
                        title = title.ifBlank { SmartOmniboxResolver.extractHost(url).ifBlank { url } },
                        url = url,
                        source = source
                    )
                )
            }
        }

        quicklinks.forEach { tryAdd(it.title, it.url, SuggestionSource.QUICKLINK) }
        bookmarks.forEach { tryAdd(it.title, it.url, SuggestionSource.BOOKMARK) }
        if (!incognitoMode && !kidsModeEnabled) {
            history.forEach { tryAdd(it.title, it.url, SuggestionSource.HISTORY) }
        }
        return out
    }

    fun openSuggestion(suggestion: OmniboxSuggestion) {
        openUrlInActiveTab(suggestion.url)
    }

    fun submitOmnibox(rawInput: String = _session.value.omniboxInput) {
        val state = uiState.value
        val resolved = SmartOmniboxResolver.resolveInput(
            rawInput = rawInput,
            searchEngine = state.preferences.searchEngine,
            forceHttps = state.preferences.secureModeEnabled
        )
        if (resolved.isNotBlank()) {
            openUrlInActiveTab(resolved)
        }
    }

    private fun sanitizeNavigationUrl(rawUrl: String): String {
        val state = uiState.value
        val upgraded = SmartOmniboxResolver.upgradeToHttpsIfNeeded(
            rawUrl.trim(),
            state.preferences.secureModeEnabled
        )
        return adBlockerEngine.stripTrackingParams(upgraded, state.preferences.secureModeEnabled)
    }

    fun openUrlInActiveTab(rawUrl: String) {
        val state = uiState.value
        val safeUrl = sanitizeNavigationUrl(rawUrl)
        if (safeUrl.isBlank()) return
        if (state.preferences.kidsModeEnabled && !KidsAllowlist.isUrlAllowed(safeUrl)) {
            showToast("Blocked by Kids Mode • Educational sites only")
            return
        }

        val currentTabs = _session.value.tabs
        val targetId = _session.value.activeTabId.ifBlank { currentTabs.first().id }
        guestFallbackAttempted.removeAll { it.startsWith("$targetId:") }
        val updatedTabs = currentTabs.map { tab ->
            if (tab.id == targetId) {
                tab.copy(
                    url = safeUrl,
                    isLoading = true,
                    loadProgress = 10,
                    blockedCount = 0,
                    blockedDomainCounts = emptyMap()
                )
            } else {
                tab
            }
        }
        _session.update {
            it.copy(
                isWelcomeVisible = false,
                isBrowserOpen = true,
                tabs = updatedTabs,
                activeTabId = targetId,
                omniboxInput = safeUrl,
                isTopBarVisible = !effectiveFullscreenBrowsing(),
                isCursorModeEnabled = resolvedCursorStateForNavigation(it.isCursorModeEnabled),
                isTabSwitcherOpen = false,
                isBookmarksDrawerOpen = false,
                isPageInfoOpen = false,
                isFindBarVisible = false,
                findQuery = "",
                findCurrentMatch = 0,
                findTotalMatches = 0,
                webSafetyAlert = if (it.webSafetyAlert?.tabId == targetId) null else it.webSafetyAlert,
                webLoadFailure = if (it.webLoadFailure?.tabId == targetId) null else it.webLoadFailure,
                pendingLinkContext = null
            )
        }
        _webCommands.tryEmit(TabWebCommand.LoadUrl(targetId, safeUrl))
    }

    fun openUrlInNewTab(rawUrl: String, incognito: Boolean = _session.value.isIncognitoMode) {
        val state = uiState.value
        val safeUrl = sanitizeNavigationUrl(rawUrl)
        if (safeUrl.isBlank()) return
        if (state.preferences.kidsModeEnabled) {
            if (incognito) {
                showToast("Incognito is disabled in Kids Safe Mode")
                return
            }
            if (!KidsAllowlist.isUrlAllowed(safeUrl)) {
                showToast("Blocked by Kids Mode • Educational sites only")
                return
            }
        }
        openNewTab(url = safeUrl, incognito = incognito)
        _session.update {
            it.copy(
                isBookmarksDrawerOpen = false,
                isPageInfoOpen = false,
                pendingLinkContext = null
            )
        }
        showToast("Opened in new tab")
    }

    fun openNewTab(url: String = "", incognito: Boolean = _session.value.isIncognitoMode) {
        if (incognito && uiState.value.preferences.kidsModeEnabled) {
            showToast("Incognito is disabled in Kids Safe Mode")
            return
        }
        val safeUrl = if (url.isNotBlank()) sanitizeNavigationUrl(url) else ""
        if (safeUrl.isNotBlank() && uiState.value.preferences.kidsModeEnabled && !KidsAllowlist.isUrlAllowed(safeUrl)) {
            showToast("Blocked by Kids Mode • Educational sites only")
            return
        }
        val fullscreenPref = effectiveFullscreenBrowsing()
        val newTab = BrowserTab(
            title = if (incognito) "Incognito Tab" else "New Tab",
            url = safeUrl,
            isIncognito = incognito
        )
        _session.update {
            it.copy(
                tabs = it.tabs + newTab,
                activeTabId = newTab.id,
                isIncognitoMode = incognito,
                isBrowserOpen = safeUrl.isNotBlank(),
                omniboxInput = safeUrl,
                isTabSwitcherOpen = false,
                isTopBarVisible = safeUrl.isBlank() || !fullscreenPref,
                isCursorModeEnabled = if (safeUrl.isNotBlank()) resolvedCursorStateForNavigation(it.isCursorModeEnabled) else it.isCursorModeEnabled,
                isFindBarVisible = false,
                findQuery = "",
                findCurrentMatch = 0,
                findTotalMatches = 0,
                webSafetyAlert = null,
                webLoadFailure = null
            )
        }
        if (safeUrl.isNotBlank()) {
            _webCommands.tryEmit(TabWebCommand.LoadUrl(newTab.id, safeUrl))
        }
    }

    fun selectTab(tabId: String) {
        val state = uiState.value
        val target = _session.value.tabs.firstOrNull { it.id == tabId } ?: return
        if (state.preferences.kidsModeEnabled &&
            target.url.isNotBlank() &&
            !KidsAllowlist.isUrlAllowed(target.url)
        ) {
            showToast("Tab blocked by Kids Safe Mode • Educational sites only")
            return
        }
        val openingPage = target.url.isNotBlank()
        val fullscreenPref = effectiveFullscreenBrowsing()
        _session.update {
            it.copy(
                activeTabId = target.id,
                isIncognitoMode = target.isIncognito,
                omniboxInput = target.url,
                isBrowserOpen = openingPage,
                isTopBarVisible = if (openingPage) !fullscreenPref else true,
                isCursorModeEnabled = if (openingPage) resolvedCursorStateForNavigation(it.isCursorModeEnabled) else false,
                isFullscreenVideo = false,
                isHtml5VideoPlaying = false,
                pendingPopup = null,
                pendingLinkContext = null,
                isTabSwitcherOpen = false,
                isFindBarVisible = false,
                findQuery = "",
                findCurrentMatch = 0,
                findTotalMatches = 0,
                webSafetyAlert = if (it.webSafetyAlert?.tabId == target.id) it.webSafetyAlert else null,
                webLoadFailure = if (it.webLoadFailure?.tabId == target.id) it.webLoadFailure else null
            )
        }
    }

    fun closeTab(tabId: String) {
        val closingTab = _session.value.tabs.firstOrNull { it.id == tabId }
        guestFallbackAttempted.removeAll { it.startsWith("$tabId:") }
        _webCommands.tryEmit(TabWebCommand.CloseTab(tabId))
        val updatedClosedStack = if (closingTab != null && !closingTab.isIncognito && closingTab.url.isNotBlank()) {
            (listOf(closingTab) + _session.value.recentlyClosedTabs).take(10)
        } else {
            _session.value.recentlyClosedTabs
        }

        val remaining = _session.value.tabs.filterNot { it.id == tabId }
        if (closingTab?.isIncognito == true && remaining.none { it.isIncognito }) {
            _webCommands.tryEmit(TabWebCommand.WipeIncognitoData(listOf(tabId)))
        }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(isIncognito = false)
            _session.update {
                it.copy(
                    tabs = listOf(fresh),
                    recentlyClosedTabs = updatedClosedStack,
                    activeTabId = fresh.id,
                    isIncognitoMode = false,
                    isBrowserOpen = false,
                    isFullscreenVideo = false,
                    isHtml5VideoPlaying = false,
                    isCursorModeEnabled = false,
                    isTopBarVisible = true,
                    isFindBarVisible = false,
                    omniboxInput = "",
                    isTabSwitcherOpen = false,
                    webSafetyAlert = null,
                    webLoadFailure = null
                )
            }
        } else {
            val wasActiveTab = _session.value.activeTabId == tabId
            val nextActive = if (wasActiveTab) {
                remaining.last()
            } else {
                remaining.firstOrNull { it.id == _session.value.activeTabId } ?: remaining.last()
            }
            _session.update {
                val stayInBrowser = nextActive.url.isNotBlank() && it.isBrowserOpen
                it.copy(
                    tabs = remaining,
                    recentlyClosedTabs = updatedClosedStack,
                    activeTabId = nextActive.id,
                    isIncognitoMode = nextActive.isIncognito,
                    omniboxInput = nextActive.url,
                    isBrowserOpen = stayInBrowser,
                    isFullscreenVideo = if (stayInBrowser && !wasActiveTab) it.isFullscreenVideo else false,
                    isHtml5VideoPlaying = if (stayInBrowser && !wasActiveTab) it.isHtml5VideoPlaying else false,
                    webSafetyAlert = if (it.webSafetyAlert?.tabId == nextActive.id) it.webSafetyAlert else null,
                    webLoadFailure = if (it.webLoadFailure?.tabId == nextActive.id) it.webLoadFailure else null
                )
            }
        }
    }

    fun reopenLastClosedTab() {
        val closed = _session.value.recentlyClosedTabs.firstOrNull() ?: return
        val state = uiState.value
        if (state.preferences.kidsModeEnabled && !KidsAllowlist.isUrlAllowed(closed.url)) {
            showToast("Closed tab blocked by Kids Safe Mode")
            return
        }
        val restored = closed.copy(
            id = java.util.UUID.randomUUID().toString(),
            isLoading = true,
            loadProgress = 10
        )
        _session.update {
            it.copy(
                tabs = it.tabs + restored,
                recentlyClosedTabs = it.recentlyClosedTabs.drop(1),
                activeTabId = restored.id,
                isIncognitoMode = restored.isIncognito,
                isBrowserOpen = restored.url.isNotBlank(),
                omniboxInput = restored.url,
                isTabSwitcherOpen = false,
                isTopBarVisible = restored.url.isBlank() || !effectiveFullscreenBrowsing(),
                isCursorModeEnabled = if (restored.url.isNotBlank()) resolvedCursorStateForNavigation(it.isCursorModeEnabled) else it.isCursorModeEnabled
            )
        }
        if (restored.url.isNotBlank()) {
            _webCommands.tryEmit(TabWebCommand.LoadUrl(restored.id, restored.url))
        }
        showToast("Reopened ${closed.title}")
    }

    fun duplicateTab(tabId: String) {
        val source = _session.value.tabs.firstOrNull { it.id == tabId } ?: return
        val state = uiState.value
        if (state.preferences.kidsModeEnabled &&
            (source.isIncognito || (source.url.isNotBlank() && !KidsAllowlist.isUrlAllowed(source.url)))
        ) {
            showToast("Blocked by Kids Safe Mode")
            return
        }
        val copyTab = BrowserTab(
            title = source.title.ifBlank { "New Tab" },
            url = source.url,
            isIncognito = source.isIncognito,
            zoomPercent = source.zoomPercent,
            isLoading = source.url.isNotBlank(),
            loadProgress = if (source.url.isNotBlank()) 10 else 0
        )
        val fullscreenPref = effectiveFullscreenBrowsing()
        _session.update {
            val idx = it.tabs.indexOfFirst { t -> t.id == tabId }
            val updated = it.tabs.toMutableList().apply {
                if (idx >= 0) add(idx + 1, copyTab) else add(copyTab)
            }
            it.copy(
                tabs = updated,
                activeTabId = copyTab.id,
                isIncognitoMode = copyTab.isIncognito,
                isBrowserOpen = copyTab.url.isNotBlank(),
                omniboxInput = copyTab.url,
                isTabSwitcherOpen = false,
                isTopBarVisible = copyTab.url.isBlank() || !fullscreenPref
            )
        }
        if (copyTab.url.isNotBlank()) {
            _webCommands.tryEmit(TabWebCommand.LoadUrl(copyTab.id, copyTab.url))
        }
        showToast("Duplicated tab")
    }

    fun closeOtherTabs(keepTabId: String) {
        val tabs = _session.value.tabs
        if (tabs.size <= 1) return
        val keep = tabs.firstOrNull { it.id == keepTabId } ?: return
        val toClose = tabs.filterNot { it.id == keep.id }
        val closedIncognitoIds = toClose.filter { it.isIncognito }.map { it.id }
        toClose.forEach { tab ->
            guestFallbackAttempted.removeAll { it.startsWith("${tab.id}:") }
            _webCommands.tryEmit(TabWebCommand.CloseTab(tab.id))
        }
        if (closedIncognitoIds.isNotEmpty() && !keep.isIncognito) {
            _webCommands.tryEmit(TabWebCommand.WipeIncognitoData(closedIncognitoIds))
        }
        val recentlyClosedToAdd = toClose.filter { !it.isIncognito && it.url.isNotBlank() }
        _session.update { state ->
            state.copy(
                tabs = listOf(keep),
                activeTabId = keep.id,
                isIncognitoMode = keep.isIncognito,
                omniboxInput = keep.url,
                isBrowserOpen = keep.url.isNotBlank() && state.isBrowserOpen,
                recentlyClosedTabs = (recentlyClosedToAdd + state.recentlyClosedTabs).take(10),
                isTabSwitcherOpen = false
            )
        }
        showToast("Closed ${toClose.size} other tab${if (toClose.size == 1) "" else "s"}")
    }

    fun returnToContentHub() {
        _session.update {
            it.copy(
                isBrowserOpen = false,
                isCursorModeEnabled = false,
                isFullscreenVideo = false,
                isHtml5VideoPlaying = false,
                isTopBarVisible = true,
                isFindBarVisible = false,
                pendingPopup = null,
                pendingLinkContext = null,
                webSafetyAlert = null,
                webLoadFailure = null
            )
        }
    }

    fun goBack() {
        val activeId = _session.value.activeTab.id
        _session.update {
            it.copy(
                webSafetyAlert = if (it.webSafetyAlert?.tabId == activeId) null else it.webSafetyAlert,
                webLoadFailure = if (it.webLoadFailure?.tabId == activeId) null else it.webLoadFailure
            )
        }
        _webCommands.tryEmit(TabWebCommand.GoBack(activeId))
    }

    fun goForward() {
        val activeId = _session.value.activeTab.id
        _webCommands.tryEmit(TabWebCommand.GoForward(activeId))
    }

    fun reloadOrStop() {
        val tab = _session.value.activeTab
        if (tab.isLoading) {
            _webCommands.tryEmit(TabWebCommand.Stop(tab.id))
        } else {
            guestFallbackAttempted.removeAll { it.startsWith("${tab.id}:") }
            _session.update {
                it.copy(
                    webLoadFailure = if (it.webLoadFailure?.tabId == tab.id) null else it.webLoadFailure,
                    webSafetyAlert = if (it.webSafetyAlert?.tabId == tab.id) null else it.webSafetyAlert
                )
            }
            _webCommands.tryEmit(TabWebCommand.Reload(tab.id))
        }
    }

    fun scrollToTopActiveTab() {
        _webCommands.tryEmit(TabWebCommand.ScrollToTop(_session.value.activeTab.id))
    }

    fun zoomInActiveTab() {
        val tab = _session.value.activeTab
        val next = (tab.zoomPercent + 15).coerceAtMost(200)
        updateTabZoom(tab.id, next)
    }

    fun zoomOutActiveTab() {
        val tab = _session.value.activeTab
        val next = (tab.zoomPercent - 15).coerceAtLeast(60)
        updateTabZoom(tab.id, next)
    }

    fun resetZoomActiveTab() {
        val tab = _session.value.activeTab
        updateTabZoom(tab.id, 100)
    }

    fun setZoomPercentActiveTab(percent: Int) {
        val tab = _session.value.activeTab
        updateTabZoom(tab.id, percent.coerceIn(60, 200))
    }

    private fun updateTabZoom(tabId: String, nextZoom: Int) {
        _session.update { state ->
            state.copy(
                tabs = state.tabs.map { if (it.id == tabId) it.copy(zoomPercent = nextZoom) else it }
            )
        }
        _webCommands.tryEmit(TabWebCommand.ZoomTo(tabId, nextZoom))
        showToast("Page Zoom: $nextZoom%")
    }

    // Find in Page
    fun openFindInPage() {
        _session.update { it.copy(isTopBarVisible = true, isFindBarVisible = true) }
    }

    fun closeFindInPage() {
        val activeId = _session.value.activeTab.id
        _session.update {
            it.copy(
                isFindBarVisible = false,
                findQuery = "",
                findCurrentMatch = 0,
                findTotalMatches = 0
            )
        }
        _webCommands.tryEmit(TabWebCommand.ClearFind(activeId))
    }

    fun updateFindQuery(query: String) {
        val activeId = _session.value.activeTab.id
        _session.update {
            it.copy(
                findQuery = query,
                findCurrentMatch = 0,
                findTotalMatches = 0
            )
        }
        _webCommands.tryEmit(TabWebCommand.FindInPage(activeId, query))
    }

    fun findNextMatch(forward: Boolean) {
        val activeId = _session.value.activeTab.id
        if (_session.value.findQuery.isBlank()) return
        _webCommands.tryEmit(TabWebCommand.FindNext(activeId, forward))
    }

    fun onFindResultsUpdated(tabId: String, activeOrdinal: Int, totalMatches: Int) {
        if (_session.value.activeTabId != tabId) return
        _session.update {
            it.copy(
                findCurrentMatch = activeOrdinal,
                findTotalMatches = totalMatches
            )
        }
    }

    fun toggleActiveWebVideoPlayPause() {
        _webCommands.tryEmit(TabWebCommand.ToggleVideoPlayPause(_session.value.activeTab.id))
    }

    fun setTopBarVisible(visible: Boolean) {
        _session.update {
            it.copy(
                isTopBarVisible = visible,
                isFindBarVisible = if (!visible) false else it.isFindBarVisible
            )
        }
    }

    fun toggleCursorMode() {
        userOverrodeCursorMode = true
        _session.update {
            val next = !it.isCursorModeEnabled
            it.copy(
                isCursorModeEnabled = next,
                isTopBarVisible = if (next) false else it.isTopBarVisible
            )
        }
    }

    fun setFullscreenVideo(fullscreen: Boolean) {
        _session.update { it.copy(isFullscreenVideo = fullscreen) }
    }

    fun setHtml5VideoPlaying(playing: Boolean) {
        _session.update { it.copy(isHtml5VideoPlaying = playing) }
    }

    fun setInPictureInPictureMode(inPip: Boolean) {
        _session.update {
            it.copy(
                isInPictureInPictureMode = inPip,
                isTopBarVisible = if (inPip) false else it.isTopBarVisible
            )
        }
    }

    fun onWebPageStarted(tabId: String, url: String) {
        val newHost = SmartOmniboxResolver.extractHost(url)
        _session.update { state ->
            val updated = state.tabs.map { tab ->
                if (tab.id == tabId) {
                    val prevHost = SmartOmniboxResolver.extractHost(tab.url)
                    val hostChanged = newHost.isNotEmpty() && prevHost.isNotEmpty() && newHost != prevHost
                    tab.copy(
                        url = url,
                        isLoading = true,
                        loadProgress = 12,
                        blockedCount = if (hostChanged) 0 else tab.blockedCount,
                        blockedDomainCounts = if (hostChanged) emptyMap() else tab.blockedDomainCounts
                    )
                } else {
                    tab
                }
            }
            state.copy(
                tabs = updated,
                omniboxInput = if (state.activeTabId == tabId) url else state.omniboxInput,
                webLoadFailure = if (state.webLoadFailure?.tabId == tabId) null else state.webLoadFailure
            )
        }
    }

    fun onWebPageProgress(tabId: String, progress: Int) {
        _session.update { state ->
            val updated = state.tabs.map {
                if (it.id == tabId) it.copy(loadProgress = progress, isLoading = progress < 100) else it
            }
            state.copy(tabs = updated)
        }
    }

    fun onWebPageFinished(
        tabId: String,
        url: String,
        title: String,
        canBack: Boolean,
        canFwd: Boolean
    ) {
        val cleanTitle = title.ifBlank { SmartOmniboxResolver.extractHost(url).ifBlank { url } }
        var isIncognitoTab = false
        _session.update { state ->
            val updated = state.tabs.map {
                if (it.id == tabId) {
                    isIncognitoTab = it.isIncognito
                    it.copy(
                        url = url,
                        title = cleanTitle,
                        canGoBack = canBack,
                        canGoForward = canFwd,
                        isLoading = false,
                        loadProgress = 100
                    )
                } else {
                    it
                }
            }
            state.copy(
                tabs = updated,
                omniboxInput = if (state.activeTabId == tabId) url else state.omniboxInput
            )
        }

        if (!isIncognitoTab &&
            !_session.value.isIncognitoMode &&
            url != lastHistoryUrl &&
            !url.startsWith("about:") &&
            _session.value.webLoadFailure?.tabId != tabId
        ) {
            lastHistoryUrl = url
            viewModelScope.launch {
                repository.recordHistory(cleanTitle, url)
            }
        }
    }

    fun onAdBlocked(tabId: String, blockedHost: String = "") {
        val cleanHost = blockedHost.trim().lowercase().removePrefix("www.")
        _session.update { state ->
            state.copy(
                tabs = state.tabs.map { tab ->
                    if (tab.id == tabId) {
                        val updatedDomains = if (cleanHost.isNotEmpty()) {
                            val mutable = tab.blockedDomainCounts.toMutableMap()
                            mutable[cleanHost] = (mutable[cleanHost] ?: 0) + 1
                            if (mutable.size > 15) {
                                mutable.entries
                                    .sortedByDescending { it.value }
                                    .take(15)
                                    .associate { it.key to it.value }
                            } else {
                                mutable
                            }
                        } else {
                            tab.blockedDomainCounts
                        }
                        tab.copy(
                            blockedCount = tab.blockedCount + 1,
                            blockedDomainCounts = updatedDomains
                        )
                    } else {
                        tab
                    }
                }
            )
        }
    }

    fun onWebSafetyAlert(alert: WebSafetyAlert) {
        _session.update { it.copy(webSafetyAlert = alert) }
    }

    fun dismissWebSafetyAlertAndGoBack() {
        val alert = _session.value.webSafetyAlert ?: return
        _webCommands.tryEmit(TabWebCommand.CancelPendingSsl(alert.tabId))
        _session.update { it.copy(webSafetyAlert = null) }
        val activeTab = uiState.value.activeTab
        if (activeTab.canGoBack) {
            _webCommands.tryEmit(TabWebCommand.GoBack(alert.tabId))
        } else {
            returnToContentHub()
        }
    }

    fun proceedUnsafeSslOnce() {
        val alert = _session.value.webSafetyAlert ?: return
        if (!alert.allowUnsafeProceed || uiState.value.preferences.secureModeEnabled) {
            showToast("Blocked by Secure Mode")
            return
        }
        _webCommands.tryEmit(TabWebCommand.ProceedPendingSsl(alert.tabId))
        _session.update { it.copy(webSafetyAlert = null) }
    }

    fun onWebLoadFailure(failure: WebLoadFailure) {
        _session.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.id == failure.tabId) it.copy(isLoading = false, loadProgress = 100) else it
                },
                webLoadFailure = failure
            )
        }
    }

    fun retryFailedPage() {
        val failure = _session.value.webLoadFailure ?: return
        guestFallbackAttempted.removeAll { it.startsWith("${failure.tabId}:") }
        _session.update { it.copy(webLoadFailure = null) }
        if (failure.url.isNotBlank()) {
            _webCommands.tryEmit(TabWebCommand.LoadUrl(failure.tabId, failure.url))
        } else {
            _webCommands.tryEmit(TabWebCommand.Reload(failure.tabId))
        }
    }

    fun onRendererRecovered(tabId: String, lastUrl: String) {
        showToast("Recovered tab from memory reset")
        if (lastUrl.isNotBlank()) {
            _webCommands.tryEmit(TabWebCommand.LoadUrl(tabId, lastUrl))
        }
    }

    fun onLinkLongPressed(url: String, label: String) {
        _session.update {
            it.copy(pendingLinkContext = LinkContextInfo(url = url, label = label))
        }
    }

    fun dismissLinkContext() {
        _session.update { it.copy(pendingLinkContext = null) }
    }

    fun onYouTubeSignInGate(tabId: String, videoId: String) {
        val cleanId = videoId.trim()
        if (cleanId.isBlank()) return
        if (uiState.value.preferences.kidsModeEnabled) {
            showToast("YouTube is blocked in Kids Safe Mode")
            return
        }
        val key = "$tabId:$cleanId"
        if (!guestFallbackAttempted.add(key)) return
        _webCommands.tryEmit(TabWebCommand.PlayYouTubeGuest(tabId, cleanId))
        showToast("Sign-in skipped • Playing YouTube as guest")
    }

    fun playCurrentYouTubeAsGuest() {
        if (uiState.value.preferences.kidsModeEnabled) {
            showToast("YouTube is blocked in Kids Safe Mode")
            return
        }
        val tab = uiState.value.activeTab
        val videoId = SmartOmniboxResolver.extractYouTubeVideoId(tab.url)
        if (videoId.isNullOrBlank()) {
            showToast("Open a YouTube video first to switch to Guest Player")
            return
        }
        guestFallbackAttempted.add("${tab.id}:$videoId")
        _session.update { it.copy(isPageInfoOpen = false) }
        _webCommands.tryEmit(TabWebCommand.PlayYouTubeGuest(tab.id, videoId))
        showToast("Switched to YouTube Guest Player (No Sign-In)")
    }

    fun onPopupBlocked(targetUrl: String) {
        val popup = PendingPopup(targetUrl = targetUrl)
        _session.update { it.copy(pendingPopup = popup) }
        popupJob?.cancel()
        popupJob = viewModelScope.launch {
            delay(5000)
            _session.update {
                if (it.pendingPopup?.id == popup.id) it.copy(pendingPopup = null) else it
            }
        }
    }

    fun allowPendingPopup() {
        val popup = _session.value.pendingPopup ?: return
        popupJob?.cancel()
        _session.update { it.copy(pendingPopup = null) }
        if (popup.targetUrl.isNotBlank()) {
            openUrlInActiveTab(popup.targetUrl)
        }
    }

    fun dismissPendingPopup() {
        popupJob?.cancel()
        _session.update { it.copy(pendingPopup = null) }
    }

    // Incognito Mode & PIN lock
    fun requestToggleIncognito() {
        if (uiState.value.preferences.kidsModeEnabled) {
            showToast("Incognito is disabled in Kids Safe Mode")
            return
        }
        if (_session.value.isIncognitoMode) {
            exitIncognitoSession()
        } else if (repository.hasIncognitoPin()) {
            _session.update { it.copy(pinPromptMode = PinPromptMode.UNLOCK_INCOGNITO, pinError = null) }
        } else {
            enterIncognitoSession()
        }
    }

    private fun enterIncognitoSession() {
        val incTab = BrowserTab(title = "Incognito Tab", isIncognito = true)
        _session.update {
            it.copy(
                isIncognitoMode = true,
                tabs = it.tabs + incTab,
                activeTabId = incTab.id,
                isBrowserOpen = false,
                omniboxInput = "",
                pinPromptMode = null,
                pinError = null
            )
        }
        showToast("Incognito Mode ON • Zero history saved")
    }

    private fun exitIncognitoSession() {
        val incognitoIds = _session.value.tabs.filter { it.isIncognito }.map { it.id }
        incognitoIds.forEach { id -> guestFallbackAttempted.removeAll { it.startsWith("$id:") } }
        _webCommands.tryEmit(TabWebCommand.WipeIncognitoData(incognitoIds))
        val nonIncognito = _session.value.tabs.filterNot { it.isIncognito }
        val nextTabs = nonIncognito.ifEmpty { listOf(BrowserTab()) }
        val active = nextTabs.last()
        _session.update {
            it.copy(
                isIncognitoMode = false,
                tabs = nextTabs,
                activeTabId = active.id,
                isBrowserOpen = false,
                isFullscreenVideo = false,
                isHtml5VideoPlaying = false,
                isFindBarVisible = false,
                omniboxInput = "",
                isCursorModeEnabled = false
            )
        }
        showToast("Incognito exited • Session data wiped")
    }

    fun openSetIncognitoPin() {
        _session.update { it.copy(pinPromptMode = PinPromptMode.SET_INCOGNITO_PIN, pinError = null) }
    }

    fun clearIncognitoPin() {
        repository.clearIncognitoPin()
        _session.update { it.copy(hasIncognitoPin = false) }
        showToast("Incognito PIN lock removed")
    }

    // Kids Mode & PIN lock
    fun requestToggleKidsMode() {
        val currentlyKids = uiState.value.preferences.kidsModeEnabled
        if (currentlyKids) {
            _session.update { it.copy(pinPromptMode = PinPromptMode.UNLOCK_KIDS_MODE, pinError = null) }
        } else if (!repository.hasKidsPin()) {
            _session.update { it.copy(pinPromptMode = PinPromptMode.SET_KIDS_PIN, pinError = null) }
        } else {
            _session.update {
                it.copy(
                    activeVideoCategory = VideoCategory.KIDS,
                    activeHubSection = HubSection.HOME,
                    isBrowserOpen = false,
                    isSettingsOpen = false,
                    isBookmarksDrawerOpen = false,
                    isAddQuicklinkOpen = false
                )
            }
            viewModelScope.launch {
                runCatching { repository.setKidsModeEnabled(true) }
                loadVideos(VideoCategory.KIDS)
                showToast("Kids Safe Mode Enabled")
            }
        }
    }

    fun submitPin(pin: String) {
        val mode = _session.value.pinPromptMode ?: return
        if (pin.length != 4 || !pin.all { it.isDigit() }) {
            _session.update { it.copy(pinError = "Enter a 4-digit numeric PIN") }
            return
        }
        when (mode) {
            PinPromptMode.SET_KIDS_PIN -> {
                repository.setKidsPin(pin)
                _session.update {
                    it.copy(
                        hasKidsPin = true,
                        pinPromptMode = null,
                        pinError = null,
                        activeVideoCategory = VideoCategory.KIDS,
                        activeHubSection = HubSection.HOME,
                        isBrowserOpen = false
                    )
                }
                viewModelScope.launch {
                    runCatching { repository.setKidsModeEnabled(true) }
                    loadVideos(VideoCategory.KIDS)
                    showToast("Kids PIN saved • Kids Mode active")
                }
            }
            PinPromptMode.UNLOCK_KIDS_MODE -> {
                if (repository.verifyKidsPin(pin)) {
                    _session.update {
                        it.copy(
                            pinPromptMode = null,
                            pinError = null,
                            activeVideoCategory = VideoCategory.TRENDING
                        )
                    }
                    viewModelScope.launch {
                        runCatching { repository.setKidsModeEnabled(false) }
                        loadVideos(VideoCategory.TRENDING)
                        showToast("Kids Safe Mode Unlocked")
                    }
                } else {
                    _session.update { it.copy(pinError = "Incorrect Kids Mode PIN") }
                }
            }
            PinPromptMode.AUTHORIZE_PARENT_ACCESS -> {
                if (repository.verifyKidsPin(pin)) {
                    val target = pendingParentTarget
                    val libTab = pendingLibraryTab
                    pendingParentTarget = ParentProtectedTarget.NONE
                    _session.update {
                        it.copy(
                            pinPromptMode = null,
                            pinError = null,
                            isSettingsOpen = target == ParentProtectedTarget.SETTINGS,
                            isBookmarksDrawerOpen = target == ParentProtectedTarget.LIBRARY,
                            bookmarksDrawerInitialTab = if (target == ParentProtectedTarget.LIBRARY) libTab else it.bookmarksDrawerInitialTab,
                            isAddQuicklinkOpen = target == ParentProtectedTarget.ADD_QUICKLINK
                        )
                    }
                } else {
                    _session.update { it.copy(pinError = "Incorrect Parent PIN") }
                }
            }
            PinPromptMode.SET_INCOGNITO_PIN -> {
                repository.setIncognitoPin(pin)
                _session.update {
                    it.copy(
                        hasIncognitoPin = true,
                        pinPromptMode = null,
                        pinError = null
                    )
                }
                showToast("Incognito 4-digit PIN lock set")
            }
            PinPromptMode.UNLOCK_INCOGNITO -> {
                if (repository.verifyIncognitoPin(pin)) {
                    enterIncognitoSession()
                } else {
                    _session.update { it.copy(pinError = "Incorrect Incognito PIN") }
                }
            }
        }
    }

    fun dismissPinPrompt() {
        pendingParentTarget = ParentProtectedTarget.NONE
        _session.update { it.copy(pinPromptMode = null, pinError = null) }
    }

    // Content Hub Feeds (OkHttp RSS)
    fun selectVideoCategory(category: VideoCategory) {
        if (uiState.value.preferences.kidsModeEnabled && category != VideoCategory.KIDS) {
            showToast("Only Kids videos are available in Kids Mode")
            return
        }
        loadVideos(category)
    }

    fun loadVideos(category: VideoCategory) {
        _session.update { it.copy(activeVideoCategory = category, isVideosLoading = true) }
        viewModelScope.launch {
            val result = repository.fetchCuratedVideos(category)
            _session.update {
                it.copy(
                    videos = result.getOrDefault(emptyList()),
                    isVideosLoading = false
                )
            }
        }
    }

    fun openVideoPlayer(video: VideoFeedItem) {
        val isKidsMode = uiState.value.preferences.kidsModeEnabled
        val isYouTubeVideo = video.youtubeVideoId.isNotBlank() ||
            video.watchUrl.contains("youtube.com", ignoreCase = true) ||
            video.watchUrl.contains("youtu.be", ignoreCase = true) ||
            video.streamUrl.contains("youtube.com", ignoreCase = true) ||
            video.streamUrl.contains("youtu.be", ignoreCase = true)

        if (isKidsMode) {
            if (!isYouTubeVideo && video.streamUrl.isNotBlank()) {
                _session.update { it.copy(activePlayerVideo = video) }
            } else {
                showToast("Only Kids Safe streams are allowed in Kids Mode")
            }
            return
        }

        if (isYouTubeVideo) {
            val targetUrl = video.watchUrl.ifBlank { "https://www.youtube.com/watch?v=${video.youtubeVideoId}" }
            openUrlInActiveTab(targetUrl)
        } else if (video.streamUrl.isNotBlank()) {
            _session.update { it.copy(activePlayerVideo = video) }
        }
    }

    fun closeVideoPlayer() {
        _session.update { it.copy(activePlayerVideo = null) }
    }

    fun selectNewsLanguage(language: NewsLanguage) {
        viewModelScope.launch {
            repository.setNewsLanguage(language)
            loadRegionalNews(language)
        }
    }

    fun loadRegionalNews(language: NewsLanguage = uiState.value.preferences.newsLanguage) {
        _session.update { it.copy(isNewsLoading = true, newsError = null) }
        viewModelScope.launch {
            val result = repository.fetchRegionalNews(language)
            _session.update { state ->
                if (result.isSuccess) {
                    state.copy(
                        newsArticles = result.getOrDefault(emptyList()),
                        isNewsLoading = false,
                        newsError = null
                    )
                } else {
                    state.copy(
                        isNewsLoading = false,
                        newsError = "Could not load ${language.displayName} RSS feed. Check connection and retry."
                    )
                }
            }
        }
    }

    // Quicklinks, Bookmarks & History
    fun addQuicklink(title: String, rawUrl: String) {
        val state = uiState.value
        val resolved = SmartOmniboxResolver.resolveInput(
            rawInput = rawUrl,
            searchEngine = state.preferences.searchEngine,
            forceHttps = state.preferences.secureModeEnabled
        )
        if (resolved.isBlank()) return
        val cleanTitle = title.trim().ifEmpty {
            SmartOmniboxResolver.extractHost(resolved).ifEmpty { resolved }
        }
        _session.update { it.copy(isAddQuicklinkOpen = false) }
        viewModelScope.launch {
            runCatching {
                repository.addQuicklink(cleanTitle, resolved, isKidSafe = KidsAllowlist.isUrlAllowed(resolved))
            }
            showToast("Pinned $cleanTitle")
        }
    }

    fun pinCurrentPageToQuicklinks() {
        val tab = uiState.value.activeTab
        if (tab.url.isBlank()) return
        pinLinkToQuicklinks(tab.title, tab.url)
    }

    fun pinLinkToQuicklinks(title: String, rawUrl: String) {
        val resolved = sanitizeNavigationUrl(rawUrl)
        if (resolved.isBlank()) return
        val cleanTitle = title.trim().ifEmpty {
            SmartOmniboxResolver.extractHost(resolved).ifEmpty { resolved }
        }
        viewModelScope.launch {
            repository.addQuicklink(cleanTitle, resolved, isKidSafe = KidsAllowlist.isUrlAllowed(resolved))
            showToast("Pinned $cleanTitle to Quicklinks")
        }
    }

    fun deleteQuicklink(id: Long) {
        viewModelScope.launch { repository.deleteQuicklink(id) }
    }

    fun toggleBookmarkCurrentPage() {
        val tab = uiState.value.activeTab
        if (tab.url.isBlank()) return
        viewModelScope.launch {
            val saved = repository.toggleBookmark(tab.title, tab.url)
            showToast(if (saved) "Saved to Bookmarks" else "Removed from Bookmarks")
        }
    }

    fun saveBookmark(title: String, url: String) {
        if (url.isBlank()) return
        viewModelScope.launch {
            val added = repository.saveBookmarkIfMissing(title, url)
            showToast(if (added) "Saved to Bookmarks" else "Already in Bookmarks")
        }
    }

    fun editBookmark(id: Long, title: String, rawUrl: String) {
        val state = uiState.value
        val resolved = SmartOmniboxResolver.resolveInput(
            rawInput = rawUrl,
            searchEngine = state.preferences.searchEngine,
            forceHttps = state.preferences.secureModeEnabled
        )
        if (resolved.isBlank()) return
        val cleanTitle = title.trim().ifEmpty { SmartOmniboxResolver.extractHost(resolved).ifEmpty { resolved } }
        viewModelScope.launch {
            repository.updateBookmark(id, cleanTitle, resolved)
            showToast("Bookmark updated")
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun deleteHistory(id: Long) {
        viewModelScope.launch { repository.deleteHistory(id) }
    }

    fun clearHistoryLastHour() {
        val since = System.currentTimeMillis() - 60L * 60L * 1000L
        lastHistoryUrl = ""
        viewModelScope.launch {
            repository.clearHistorySince(since)
            showToast("Cleared history from the last hour")
        }
    }

    fun clearHistoryToday() {
        val cal = java.util.Calendar.getInstance().apply {
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        lastHistoryUrl = ""
        viewModelScope.launch {
            repository.clearHistorySince(cal.timeInMillis)
            showToast("Cleared today's history")
        }
    }

    fun clearHistory() {
        lastHistoryUrl = ""
        viewModelScope.launch {
            repository.clearHistory()
            showToast("All browsing history cleared")
        }
    }

    // Preferences
    fun setSearchEngine(engine: SearchEngine) {
        _session.update { it.copy(isSearchEnginePickerOpen = false) }
        viewModelScope.launch {
            runCatching { repository.setSearchEngine(engine) }
            showToast("Search Engine: ${engine.displayName}")
        }
    }

    fun cycleUserAgentMode() {
        val next = uiState.value.preferences.userAgentMode.next()
        setUserAgentMode(next)
        showToast("User-Agent: ${next.displayName}")
    }

    fun setUserAgentMode(mode: UserAgentMode) {
        val state = uiState.value
        viewModelScope.launch {
            runCatching { repository.setUserAgentMode(mode) }
            if (state.isBrowserOpen) {
                _webCommands.tryEmit(
                    TabWebCommand.SyncSettingsAndReload(
                        tabId = state.activeTab.id,
                        userAgentMode = mode,
                        secureModeEnabled = state.preferences.secureModeEnabled,
                        adBlockerEnabled = state.preferences.adBlockerEnabled
                    )
                )
            }
        }
    }

    fun toggleAdBlocker() {
        val next = !uiState.value.preferences.adBlockerEnabled
        setAdBlockerEnabled(next)
        showToast(if (next) "Ad & Tracker Blocker ON" else "Ad & Tracker Blocker OFF")
    }

    fun setAdBlockerEnabled(enabled: Boolean) {
        val state = uiState.value
        viewModelScope.launch {
            runCatching { repository.setAdBlockerEnabled(enabled) }
            if (state.isBrowserOpen) {
                _webCommands.tryEmit(
                    TabWebCommand.SyncSettingsAndReload(
                        tabId = state.activeTab.id,
                        userAgentMode = state.preferences.userAgentMode,
                        secureModeEnabled = state.preferences.secureModeEnabled,
                        adBlockerEnabled = enabled
                    )
                )
            }
        }
    }

    fun setAdBlockLevel(level: AdBlockLevel) {
        val state = uiState.value
        adBlockerEngine.updateConfig(
            level = level,
            cookieBannerBlockEnabled = state.preferences.cookieBannerBlockEnabled,
            allowlistedHosts = state.preferences.allowlistedAdHosts
        )
        viewModelScope.launch {
            runCatching { repository.setAdBlockLevel(level) }
            if (state.isBrowserOpen) {
                _webCommands.tryEmit(TabWebCommand.Reload(state.activeTab.id))
            }
            showToast("AdBlock Filter: ${level.label}")
        }
    }

    fun setCookieBannerBlockEnabled(enabled: Boolean) {
        val state = uiState.value
        adBlockerEngine.updateConfig(
            level = state.preferences.adBlockLevel,
            cookieBannerBlockEnabled = enabled,
            allowlistedHosts = state.preferences.allowlistedAdHosts
        )
        viewModelScope.launch {
            runCatching { repository.setCookieBannerBlockEnabled(enabled) }
            if (state.isBrowserOpen) {
                _webCommands.tryEmit(TabWebCommand.Reload(state.activeTab.id))
            }
            showToast(if (enabled) "Cookie Banner Blocker ON" else "Cookie Banner Blocker OFF")
        }
    }

    fun toggleSiteAdBlockAllowlist(rawHost: String) {
        val cleanHost = rawHost.trim().lowercase().removePrefix("www.")
        if (cleanHost.isBlank()) return
        val state = uiState.value
        val currentlyAllowlisted = adBlockerEngine.isHostAllowlisted(cleanHost)
        val nextAllowlisted = !currentlyAllowlisted
        val nextSet = state.preferences.allowlistedAdHosts.toMutableSet().apply {
            if (nextAllowlisted) add(cleanHost) else remove(cleanHost)
        }
        adBlockerEngine.updateConfig(
            level = state.preferences.adBlockLevel,
            cookieBannerBlockEnabled = state.preferences.cookieBannerBlockEnabled,
            allowlistedHosts = nextSet
        )
        viewModelScope.launch {
            runCatching { repository.setHostAdAllowlisted(cleanHost, nextAllowlisted) }
            if (state.isBrowserOpen) {
                _webCommands.tryEmit(TabWebCommand.Reload(state.activeTab.id))
            }
            showToast(
                if (nextAllowlisted) "Ads allowed on $cleanHost" else "AdBlock restored on $cleanHost"
            )
        }
    }

    fun setSecureModeEnabled(enabled: Boolean) {
        val state = uiState.value
        viewModelScope.launch {
            runCatching { repository.setSecureModeEnabled(enabled) }
            if (state.isBrowserOpen) {
                _webCommands.tryEmit(
                    TabWebCommand.SyncSettingsAndReload(
                        tabId = state.activeTab.id,
                        userAgentMode = state.preferences.userAgentMode,
                        secureModeEnabled = enabled,
                        adBlockerEnabled = state.preferences.adBlockerEnabled
                    )
                )
            }
        }
    }

    fun setDarkTheme(isDark: Boolean) {
        viewModelScope.launch {
            runCatching { repository.setDarkTheme(isDark) }
            showToast(if (isDark) "Dark Theater Mode enabled" else "Light Mode enabled")
        }
    }

    fun toggleDarkTheme() {
        setDarkTheme(!uiState.value.preferences.isDarkTheme)
    }

    fun setWebDarkFilterEnabled(enabled: Boolean) {
        val state = uiState.value
        if (state.isBrowserOpen) {
            _webCommands.tryEmit(TabWebCommand.ApplyWebDarkFilter(state.activeTab.id, enabled))
        }
        viewModelScope.launch {
            runCatching { repository.setWebDarkFilterEnabled(enabled) }
            showToast(if (enabled) "Web Night Filter ON" else "Web Night Filter OFF")
        }
    }

    fun toggleWebDarkFilter() {
        setWebDarkFilterEnabled(!uiState.value.preferences.webDarkFilterEnabled)
    }

    fun setFullscreenBrowsingEnabled(enabled: Boolean) {
        val writeVer = ++fullscreenWriteVersion
        _fullscreenOverride.value = enabled
        if (_session.value.isBrowserOpen) {
            _session.update {
                it.copy(
                    isTopBarVisible = !enabled,
                    isFindBarVisible = if (enabled) false else it.isFindBarVisible
                )
            }
        }
        viewModelScope.launch {
            runCatching { repository.setFullscreenBrowsingEnabled(enabled) }
            if (fullscreenWriteVersion == writeVer) {
                _fullscreenOverride.value = null
            }
            showToast(if (enabled) "Full Screen Browsing ON" else "Full Screen Browsing OFF")
        }
    }

    fun toggleFullscreenBrowsing() {
        setFullscreenBrowsingEnabled(!uiState.value.preferences.fullscreenBrowsingEnabled)
    }

    fun dismissWelcomeScreen() {
        _session.update { it.copy(isWelcomeVisible = false) }
    }

    fun openComplianceDialog(tab: ComplianceTab) {
        _session.update { it.copy(activeComplianceTab = tab) }
    }

    fun closeComplianceDialog() {
        _session.update { it.copy(activeComplianceTab = null) }
    }

    fun selectVpnRegion(region: VpnRegion) {
        viewModelScope.launch {
            repository.setVpnRegion(region)
            if (uiState.value.vpnStatus.isConnected) {
                startVpnService(region)
            }
        }
    }

    fun setVpnDnsFilterEnabled(enabled: Boolean) {
        viewModelScope.launch {
            runCatching { repository.setVpnDnsFilterEnabled(enabled) }
            if (uiState.value.vpnStatus.isConnected) {
                val app = getApplication<Application>()
                val intent = Intent(app, BrowserVpnService::class.java).apply {
                    action = BrowserVpnService.ACTION_UPDATE_FILTER
                    putExtra(BrowserVpnService.EXTRA_DNS_FILTER_ENABLED, enabled)
                }
                runCatching { app.startService(intent) }
            }
            showToast(if (enabled) "VPN DNS Ad-Firewall ON" else "VPN DNS Ad-Firewall OFF")
        }
    }

    fun startVpnService(
        region: VpnRegion = uiState.value.preferences.vpnRegion,
        dnsFilterEnabled: Boolean = uiState.value.preferences.vpnDnsFilterEnabled
    ) {
        val app = getApplication<Application>()
        val intent = Intent(app, BrowserVpnService::class.java).apply {
            action = BrowserVpnService.ACTION_CONNECT
            putExtra(BrowserVpnService.EXTRA_REGION_ID, region.id)
            putExtra(BrowserVpnService.EXTRA_DNS_FILTER_ENABLED, dnsFilterEnabled)
        }
        runCatching {
            app.startForegroundService(intent)
        }.onFailure {
            showToast("Could not start VPN shield on this device")
        }
    }

    fun stopVpnService() {
        val app = getApplication<Application>()
        val intent = Intent(app, BrowserVpnService::class.java).apply {
            action = BrowserVpnService.ACTION_DISCONNECT
        }
        runCatching {
            app.startService(intent)
        }
    }

    // DownloadManager & PDF Reader
    fun enqueueDownload(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String
    ) {
        if (uiState.value.preferences.kidsModeEnabled && !KidsAllowlist.isUrlAllowed(url)) {
            showToast("Downloads outside educational sites are blocked in Kids Mode")
            return
        }
        val parsedUri = runCatching { Uri.parse(url.trim()) }.getOrNull()
        val scheme = parsedUri?.scheme?.lowercase().orEmpty()
        if (parsedUri == null || (scheme != "http" && scheme != "https")) {
            showToast("Only HTTP/HTTPS downloads are supported")
            return
        }
        val app = getApplication<Application>()
        val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .ifBlank { "download_${System.currentTimeMillis()}" }
        val resolvedMime = mimeType.ifBlank {
            if (guessedName.endsWith(".pdf", true)) "application/pdf" else "application/octet-stream"
        }

        try {
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager
            if (dm == null) {
                showToast("Download manager is unavailable on this device")
                return
            }
            val request = DownloadManager.Request(parsedUri).apply {
                setTitle(guessedName)
                setDescription("Smart TV Browser by YV")
                if (userAgent.isNotBlank()) addRequestHeader("User-Agent", userAgent)
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalFilesDir(app, Environment.DIRECTORY_DOWNLOADS, guessedName)
            }
            val downloadId = dm.enqueue(request)
            viewModelScope.launch {
                repository.recordDownload(downloadId, guessedName, url, resolvedMime)
            }
            showToast("Downloading $guessedName")
            pollDownloadCompletion(downloadId)
        } catch (e: Exception) {
            showToast("Download failed: ${e.message ?: "Error"}")
        }
    }

    private fun pollDownloadCompletion(downloadId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repeat(30) {
                delay(1500)
                val statusUpdated = syncSingleDownload(downloadId)
                if (statusUpdated) return@launch
            }
        }
    }

    fun refreshDownloadsStatus() {
        viewModelScope.launch(Dispatchers.IO) {
            uiState.value.downloads.forEach { record ->
                syncSingleDownload(record.systemDownloadId)
            }
        }
    }

    private suspend fun syncSingleDownload(downloadId: Long): Boolean {
        val app = getApplication<Application>()
        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return false
        return runCatching {
            val query = DownloadManager.Query().setFilterById(downloadId)
            dm.query(query)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
                    val uriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                    val status = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
                    val localUri = if (uriIdx >= 0) cursor.getString(uriIdx).orEmpty() else ""
                    when (status) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            repository.updateDownloadStatus(downloadId, "Completed", localUri)
                            return@runCatching true
                        }
                        DownloadManager.STATUS_FAILED -> {
                            repository.updateDownloadStatus(downloadId, "Failed", localUri)
                            return@runCatching true
                        }
                    }
                }
            }
            false
        }.getOrDefault(false)
    }

    fun openPdfViewer(record: DownloadRecordEntity) {
        _session.update { it.copy(activePdfDownload = record) }
    }

    fun closePdfViewer() {
        _session.update { it.copy(activePdfDownload = null) }
    }

    fun deleteDownloadRecord(id: Long) {
        viewModelScope.launch { repository.deleteDownload(id) }
    }

    fun clearWebViewCacheAndCookies() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        _webCommands.tryEmit(TabWebCommand.ClearAllWebCache)
        showToast("Cache & cookies cleared")
    }

    // Dialog toggles (with Kids Safe Mode PIN guard for protected areas)
    fun setTabSwitcherOpen(open: Boolean) = _session.update { it.copy(isTabSwitcherOpen = open) }
    fun setSearchEnginePickerOpen(open: Boolean) = _session.update { it.copy(isSearchEnginePickerOpen = open) }
    fun setVpnDialogOpen(open: Boolean) = _session.update { it.copy(isVpnDialogOpen = open) }
    fun setPageInfoOpen(open: Boolean) = _session.update { it.copy(isPageInfoOpen = open) }

    fun setSettingsOpen(open: Boolean) {
        if (open && uiState.value.preferences.kidsModeEnabled) {
            if (repository.hasKidsPin()) {
                pendingParentTarget = ParentProtectedTarget.SETTINGS
                _session.update { it.copy(pinPromptMode = PinPromptMode.AUTHORIZE_PARENT_ACCESS, pinError = null) }
                return
            }
        }
        _session.update { it.copy(isSettingsOpen = open) }
    }

    fun setBookmarksDrawerOpen(open: Boolean, initialTab: Int = 0) {
        if (open && uiState.value.preferences.kidsModeEnabled) {
            if (repository.hasKidsPin()) {
                pendingParentTarget = ParentProtectedTarget.LIBRARY
                pendingLibraryTab = initialTab
                _session.update { it.copy(pinPromptMode = PinPromptMode.AUTHORIZE_PARENT_ACCESS, pinError = null) }
                return
            }
        }
        _session.update {
            it.copy(
                isBookmarksDrawerOpen = open,
                bookmarksDrawerInitialTab = if (open) initialTab else it.bookmarksDrawerInitialTab
            )
        }
    }

    fun setBookmarksDrawerTab(tabIndex: Int) {
        _session.update { it.copy(bookmarksDrawerInitialTab = tabIndex.coerceIn(0, 1)) }
    }

    fun setAddQuicklinkOpen(open: Boolean) {
        if (open && uiState.value.preferences.kidsModeEnabled) {
            if (repository.hasKidsPin()) {
                pendingParentTarget = ParentProtectedTarget.ADD_QUICKLINK
                _session.update { it.copy(pinPromptMode = PinPromptMode.AUTHORIZE_PARENT_ACCESS, pinError = null) }
                return
            }
        }
        _session.update { it.copy(isAddQuicklinkOpen = open) }
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _session.update { it.copy(statusToast = message) }
        toastJob = viewModelScope.launch {
            delay(3200)
            _session.update { if (it.statusToast == message) it.copy(statusToast = null) else it }
        }
    }
}
