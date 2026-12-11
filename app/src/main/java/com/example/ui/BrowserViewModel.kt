package com.example.ui

import android.app.Application
import android.app.DownloadManager
import android.content.Context
import android.content.Intent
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
import com.example.data.model.BrowserTab
import com.example.data.model.HubSection
import com.example.data.model.KidsAllowlist
import com.example.data.model.NewsArticle
import com.example.data.model.NewsLanguage
import com.example.data.model.SearchEngine
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.UserAgentMode
import com.example.data.model.VideoCategory
import com.example.data.model.VideoFeedItem
import com.example.data.model.VpnRegion
import com.example.data.repository.BrowserRepository
import com.example.data.repository.ContentFeedRepository
import com.example.ui.browser.TabWebCommand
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PinPromptMode {
    SET_KIDS_PIN,
    UNLOCK_KIDS_MODE,
    SET_INCOGNITO_PIN,
    UNLOCK_INCOGNITO
}

data class PendingPopup(
    val id: Long = System.currentTimeMillis(),
    val targetUrl: String
)

data class BrowserUiState(
    val isBrowserOpen: Boolean = false,
    val activeHubSection: HubSection = HubSection.HOME,
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val activeTabId: String = "",
    val isIncognitoMode: Boolean = false,
    val omniboxInput: String = "",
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
    val isAddQuicklinkOpen: Boolean = false,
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
            return url.isNotBlank() && bookmarks.any { it.url.equals(url, ignoreCase = true) }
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
    }

    val uiState: StateFlow<BrowserUiState> = combine(
        _session,
        dataSnapshotFlow,
        BrowserVpnService.vpnStatus
    ) { session, data, vpn ->
        val effectiveSection = if (data.prefs.kidsModeEnabled && session.activeHubSection == HubSection.NEWS) {
            HubSection.HOME
        } else {
            session.activeHubSection
        }
        val effectiveQuicklinks = if (data.prefs.kidsModeEnabled) {
            data.quicklinks.filter { it.isKidSafe || KidsAllowlist.isUrlAllowed(it.url) }
        } else {
            data.quicklinks
        }
        session.copy(
            activeHubSection = effectiveSection,
            preferences = data.prefs,
            quicklinks = effectiveQuicklinks,
            bookmarks = data.bookmarks,
            history = data.history,
            downloads = data.downloads,
            vpnStatus = vpn
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _session.value
    )

    init {
        viewModelScope.launch {
            adBlockerEngine.preload()
            repository.ensureDefaultQuicklinks()
        }
        loadVideos(VideoCategory.TRENDING)
        loadRegionalNews(NewsLanguage.ENGLISH)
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

    fun openUrlInActiveTab(rawUrl: String) {
        val state = uiState.value
        val upgraded = SmartOmniboxResolver.upgradeToHttpsIfNeeded(
            rawUrl.trim(),
            state.preferences.secureModeEnabled
        )
        if (state.preferences.kidsModeEnabled && !KidsAllowlist.isUrlAllowed(upgraded)) {
            showToast("Blocked by Kids Mode • Educational sites only")
            return
        }

        val currentTabs = _session.value.tabs
        val targetId = _session.value.activeTabId.ifBlank { currentTabs.first().id }
        val updatedTabs = currentTabs.map { tab ->
            if (tab.id == targetId) {
                tab.copy(url = upgraded, isLoading = true, loadProgress = 10)
            } else {
                tab
            }
        }
        _session.update {
            it.copy(
                isBrowserOpen = true,
                tabs = updatedTabs,
                activeTabId = targetId,
                omniboxInput = upgraded,
                isTopBarVisible = false,
                isTabSwitcherOpen = false,
                isBookmarksDrawerOpen = false
            )
        }
        _webCommands.tryEmit(TabWebCommand.LoadUrl(targetId, upgraded))
    }

    fun openNewTab(url: String = "", incognito: Boolean = _session.value.isIncognitoMode) {
        val newTab = BrowserTab(
            title = if (incognito) "Incognito Tab" else "New Tab",
            url = url,
            isIncognito = incognito
        )
        _session.update {
            it.copy(
                tabs = it.tabs + newTab,
                activeTabId = newTab.id,
                isBrowserOpen = url.isNotBlank(),
                omniboxInput = url,
                isTabSwitcherOpen = false,
                isTopBarVisible = url.isBlank()
            )
        }
        if (url.isNotBlank()) {
            _webCommands.tryEmit(TabWebCommand.LoadUrl(newTab.id, url))
        }
    }

    fun selectTab(tabId: String) {
        val target = _session.value.tabs.firstOrNull { it.id == tabId } ?: return
        _session.update {
            it.copy(
                activeTabId = target.id,
                omniboxInput = target.url,
                isBrowserOpen = target.url.isNotBlank(),
                isTabSwitcherOpen = false
            )
        }
    }

    fun closeTab(tabId: String) {
        _webCommands.tryEmit(TabWebCommand.CloseTab(tabId))
        val remaining = _session.value.tabs.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab(isIncognito = _session.value.isIncognitoMode)
            _session.update {
                it.copy(
                    tabs = listOf(fresh),
                    activeTabId = fresh.id,
                    isBrowserOpen = false,
                    omniboxInput = "",
                    isTabSwitcherOpen = false
                )
            }
        } else {
            val nextActive = if (_session.value.activeTabId == tabId) {
                remaining.last()
            } else {
                remaining.firstOrNull { it.id == _session.value.activeTabId } ?: remaining.last()
            }
            _session.update {
                it.copy(
                    tabs = remaining,
                    activeTabId = nextActive.id,
                    omniboxInput = nextActive.url,
                    isBrowserOpen = nextActive.url.isNotBlank() && it.isBrowserOpen
                )
            }
        }
    }

    fun returnToContentHub() {
        _session.update {
            it.copy(
                isBrowserOpen = false,
                isCursorModeEnabled = false,
                isTopBarVisible = true,
                pendingPopup = null
            )
        }
    }

    fun goBack() {
        val activeId = uiState.value.activeTab.id
        _webCommands.tryEmit(TabWebCommand.GoBack(activeId))
    }

    fun goForward() {
        val activeId = uiState.value.activeTab.id
        _webCommands.tryEmit(TabWebCommand.GoForward(activeId))
    }

    fun reloadOrStop() {
        val tab = uiState.value.activeTab
        if (tab.isLoading) {
            _webCommands.tryEmit(TabWebCommand.Stop(tab.id))
        } else {
            _webCommands.tryEmit(TabWebCommand.Reload(tab.id))
        }
    }

    fun zoomInActiveTab() {
        _webCommands.tryEmit(TabWebCommand.ZoomIn(uiState.value.activeTab.id))
        showToast("Zoomed In")
    }

    fun zoomOutActiveTab() {
        _webCommands.tryEmit(TabWebCommand.ZoomOut(uiState.value.activeTab.id))
        showToast("Zoomed Out")
    }

    fun toggleActiveWebVideoPlayPause() {
        _webCommands.tryEmit(TabWebCommand.ToggleVideoPlayPause(uiState.value.activeTab.id))
    }

    fun setTopBarVisible(visible: Boolean) {
        _session.update { it.copy(isTopBarVisible = visible) }
    }

    fun toggleCursorMode() {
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
        _session.update { state ->
            val updated = state.tabs.map {
                if (it.id == tabId) it.copy(url = url, isLoading = true, loadProgress = 12) else it
            }
            state.copy(
                tabs = updated,
                omniboxInput = if (state.activeTabId == tabId) url else state.omniboxInput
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

        if (!isIncognitoTab && url != lastHistoryUrl && !url.startsWith("about:")) {
            lastHistoryUrl = url
            viewModelScope.launch {
                repository.recordHistory(cleanTitle, url)
            }
        }
    }

    fun onAdBlocked(tabId: String) {
        _session.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.id == tabId) it.copy(blockedCount = it.blockedCount + 1) else it
                }
            )
        }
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
        _webCommands.tryEmit(TabWebCommand.WipeIncognitoData)
        val nonIncognito = _session.value.tabs.filterNot { it.isIncognito }
        val nextTabs = nonIncognito.ifEmpty { listOf(BrowserTab()) }
        val active = nextTabs.last()
        _session.update {
            it.copy(
                isIncognitoMode = false,
                tabs = nextTabs,
                activeTabId = active.id,
                isBrowserOpen = false,
                omniboxInput = "",
                isCursorModeEnabled = false
            )
        }
        showToast("Incognito exited • Cache & cookies wiped")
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
            viewModelScope.launch {
                repository.setKidsModeEnabled(true)
                loadVideos(VideoCategory.KIDS)
                _session.update {
                    it.copy(
                        activeVideoCategory = VideoCategory.KIDS,
                        activeHubSection = HubSection.HOME,
                        isBrowserOpen = false
                    )
                }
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
                viewModelScope.launch {
                    repository.setKidsModeEnabled(true)
                    loadVideos(VideoCategory.KIDS)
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
                    showToast("Kids PIN saved • Kids Mode active")
                }
            }
            PinPromptMode.UNLOCK_KIDS_MODE -> {
                if (repository.verifyKidsPin(pin)) {
                    viewModelScope.launch {
                        repository.setKidsModeEnabled(false)
                        _session.update { it.copy(pinPromptMode = null, pinError = null) }
                        showToast("Kids Safe Mode Unlocked")
                    }
                } else {
                    _session.update { it.copy(pinError = "Incorrect Kids Mode PIN") }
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
        if (video.youtubeVideoId.isNotBlank() || video.watchUrl.contains("youtube.com", ignoreCase = true)) {
            val targetUrl = video.watchUrl.ifBlank { "https://www.youtube.com/watch?v=${video.youtubeVideoId}" }
            openUrlInActiveTab(targetUrl)
        } else {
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
        viewModelScope.launch {
            repository.addQuicklink(cleanTitle, resolved, isKidSafe = KidsAllowlist.isUrlAllowed(resolved))
            _session.update { it.copy(isAddQuicklinkOpen = false) }
            showToast("Pinned $cleanTitle")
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

    fun deleteBookmark(id: Long) {
        viewModelScope.launch { repository.deleteBookmark(id) }
    }

    fun deleteHistory(id: Long) {
        viewModelScope.launch { repository.deleteHistory(id) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            showToast("Browsing history cleared")
        }
    }

    // Preferences
    fun setSearchEngine(engine: SearchEngine) {
        viewModelScope.launch {
            repository.setSearchEngine(engine)
            _session.update { it.copy(isSearchEnginePickerOpen = false) }
            showToast("Search Engine: ${engine.displayName}")
        }
    }

    fun cycleUserAgentMode() {
        val next = uiState.value.preferences.userAgentMode.next()
        setUserAgentMode(next)
        showToast("User-Agent: ${next.displayName}")
    }

    fun setUserAgentMode(mode: UserAgentMode) {
        viewModelScope.launch {
            repository.setUserAgentMode(mode)
            if (uiState.value.isBrowserOpen) {
                _webCommands.tryEmit(TabWebCommand.Reload(uiState.value.activeTab.id))
            }
        }
    }

    fun setAdBlockerEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setAdBlockerEnabled(enabled)
            if (uiState.value.isBrowserOpen) {
                _webCommands.tryEmit(TabWebCommand.Reload(uiState.value.activeTab.id))
            }
        }
    }

    fun setSecureModeEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setSecureModeEnabled(enabled)
            if (uiState.value.isBrowserOpen) {
                _webCommands.tryEmit(TabWebCommand.Reload(uiState.value.activeTab.id))
            }
        }
    }

    fun selectVpnRegion(region: VpnRegion) {
        viewModelScope.launch {
            repository.setVpnRegion(region)
            if (uiState.value.vpnStatus.isConnected) {
                startVpnService(region)
            }
        }
    }

    fun startVpnService(region: VpnRegion = uiState.value.preferences.vpnRegion) {
        val app = getApplication<Application>()
        val intent = Intent(app, BrowserVpnService::class.java).apply {
            action = BrowserVpnService.ACTION_CONNECT
            putExtra(BrowserVpnService.EXTRA_REGION_ID, region.id)
        }
        app.startForegroundService(intent)
    }

    fun stopVpnService() {
        val app = getApplication<Application>()
        val intent = Intent(app, BrowserVpnService::class.java).apply {
            action = BrowserVpnService.ACTION_DISCONNECT
        }
        app.startService(intent)
    }

    // DownloadManager & PDF Reader
    fun enqueueDownload(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String
    ) {
        val app = getApplication<Application>()
        val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .ifBlank { "download_${System.currentTimeMillis()}" }
        val resolvedMime = mimeType.ifBlank {
            if (guessedName.endsWith(".pdf", true)) "application/pdf" else "application/octet-stream"
        }

        try {
            val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val request = DownloadManager.Request(Uri.parse(url)).apply {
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
        val dm = app.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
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
                        return true
                    }
                    DownloadManager.STATUS_FAILED -> {
                        repository.updateDownloadStatus(downloadId, "Failed", localUri)
                        return true
                    }
                }
            }
        }
        return false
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
        CookieManager.getInstance().removeAllCookies(null)
        CookieManager.getInstance().flush()
        _webCommands.tryEmit(TabWebCommand.WipeIncognitoData)
        showToast("Cache & cookies cleared")
    }

    // Dialog toggles
    fun setTabSwitcherOpen(open: Boolean) = _session.update { it.copy(isTabSwitcherOpen = open) }
    fun setSearchEnginePickerOpen(open: Boolean) = _session.update { it.copy(isSearchEnginePickerOpen = open) }
    fun setVpnDialogOpen(open: Boolean) = _session.update { it.copy(isVpnDialogOpen = open) }
    fun setSettingsOpen(open: Boolean) = _session.update { it.copy(isSettingsOpen = open) }
    fun setBookmarksDrawerOpen(open: Boolean) = _session.update { it.copy(isBookmarksDrawerOpen = open) }
    fun setAddQuicklinkOpen(open: Boolean) = _session.update { it.copy(isAddQuicklinkOpen = open) }

    fun showToast(message: String) {
        toastJob?.cancel()
        _session.update { it.copy(statusToast = message) }
        toastJob = viewModelScope.launch {
            delay(3200)
            _session.update { if (it.statusToast == message) it.copy(statusToast = null) else it }
        }
    }
}
