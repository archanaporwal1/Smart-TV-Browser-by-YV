package com.example

import android.Manifest
import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.app.UiModeManager
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.drawable.Icon as AndroidIcon
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.HubSection
import com.example.data.model.SmartOmniboxResolver
import com.example.ui.BrowserUiState
import com.example.ui.BrowserViewModel
import com.example.ui.browser.AutoHidingTopBrowserBar
import com.example.ui.browser.MultiTabWebViewStage
import com.example.ui.components.RevealPlacement
import com.example.ui.components.TvClickButton
import com.example.ui.components.TvClickIconButton
import com.example.ui.hub.ContentHubStage
import com.example.ui.hub.MobileBottomNavigationBar
import com.example.ui.hub.TvCompactNavigationRail
import com.example.ui.hub.TvNavigationRail
import com.example.ui.media.ExoPlayerTheaterScreen
import com.example.ui.media.NativePdfViewerScreen
import com.example.ui.overlays.AddQuicklinkDialog
import com.example.ui.overlays.BookmarksAndHistoryDrawer
import com.example.ui.overlays.ComplianceInfoDialog
import com.example.ui.overlays.ComplianceTab
import com.example.ui.overlays.LinkContextDialog
import com.example.ui.overlays.PageInfoDialog
import com.example.ui.overlays.PinEntryDialog
import com.example.ui.overlays.SUPPORT_EMAIL_ADDRESS
import com.example.ui.overlays.SearchEnginePickerDialog
import com.example.ui.overlays.SettingsDialog
import com.example.ui.overlays.TabSwitcherDialog
import com.example.ui.overlays.VpnControlDialog
import com.example.ui.overlays.WebLoadErrorOverlay
import com.example.ui.overlays.WebSafetyAlertScreen
import com.example.ui.overlays.WelcomeSplashScreen
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SmartTvBrowserTheme
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurfaceGlass
import com.example.ui.theme.TheaterVoid
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: BrowserViewModel by viewModels()
    private var pipSourceRect: Rect? = null
    private var pipPlayPauseSignal by mutableIntStateOf(0)

    private val pipMediaReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_PIP_PLAY_PAUSE) {
                if (viewModel.uiState.value.activePlayerVideo != null) {
                    pipPlayPauseSignal += 1
                } else {
                    viewModel.toggleActiveWebVideoPlayPause()
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        val isTvDeviceInitial = runCatching {
            val uiModeManager = getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
            val configUiMode = resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK
            val isTvUi = uiModeManager?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
                configUiMode == Configuration.UI_MODE_TYPE_TELEVISION
            val isLeanback = packageManager.hasSystemFeature(PackageManager.FEATURE_LEANBACK)
            val hasTouch = packageManager.hasSystemFeature(PackageManager.FEATURE_TOUCHSCREEN)
            isTvUi || isLeanback || !hasTouch
        }.getOrDefault(false)
        viewModel.registerTvEnvironment(isTvDeviceInitial)

        runCatching {
            WindowCompat.setDecorFitsSystemWindows(window, false)
            if (isTvDeviceInitial) {
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    hide(WindowInsetsCompat.Type.statusBars())
                    systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                }
            }
        }

        runCatching {
            ContextCompat.registerReceiver(
                this,
                pipMediaReceiver,
                IntentFilter(ACTION_PIP_PLAY_PAUSE),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }

        handleDeepLinkIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val isDarkTheme = uiState.preferences.isDarkTheme
            val isPipSupported = remember { isPictureInPictureSupported() }
            val shouldHideSystemBars = (uiState.isBrowserOpen &&
                (uiState.preferences.fullscreenBrowsingEnabled || uiState.isFullscreenVideo || !uiState.isTopBarVisible)) ||
                uiState.activePlayerVideo != null

            LaunchedEffect(isDarkTheme, shouldHideSystemBars, isTvDeviceInitial) {
                runCatching {
                    WindowInsetsControllerCompat(window, window.decorView).apply {
                        isAppearanceLightStatusBars = !isDarkTheme
                        isAppearanceLightNavigationBars = !isDarkTheme
                        systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                        if (shouldHideSystemBars) {
                            hide(WindowInsetsCompat.Type.systemBars())
                        } else {
                            show(WindowInsetsCompat.Type.navigationBars())
                            if (isTvDeviceInitial) {
                                hide(WindowInsetsCompat.Type.statusBars())
                            } else {
                                show(WindowInsetsCompat.Type.statusBars())
                            }
                        }
                    }
                }
            }

            SmartTvBrowserTheme(darkTheme = isDarkTheme) {
                LaunchedEffect(
                    uiState.isBrowserOpen,
                    uiState.isFullscreenVideo,
                    uiState.isHtml5VideoPlaying,
                    uiState.activePlayerVideo,
                    uiState.activeTab.title
                ) {
                    updatePictureInPictureParams(uiState)
                }

                SmartTvBrowserApp(
                    uiState = uiState,
                    viewModel = viewModel,
                    isPipSupported = isPipSupported,
                    pipPlayPauseSignal = pipPlayPauseSignal,
                    onVideoBoundsChanged = { rect ->
                        if (pipSourceRect != rect) {
                            pipSourceRect = rect
                            updatePictureInPictureParams(uiState)
                        }
                    },
                    onRequestEnterPip = { enterBrowserPip(uiState) }
                )
            }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipMediaReceiver) }
        super.onDestroy()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleDeepLinkIntent(intent)
    }

    private fun handleDeepLinkIntent(intent: Intent?) {
        val data = intent?.dataString.orEmpty()
        if (intent?.action == Intent.ACTION_VIEW &&
            (data.startsWith("http://", true) || data.startsWith("https://", true))
        ) {
            viewModel.openUrlInActiveTab(data)
        }
    }

    private fun isPictureInPictureSupported(): Boolean {
        return packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
    }

    private fun shouldAutoEnterPip(uiState: BrowserUiState): Boolean {
        return uiState.isFullscreenVideo ||
            uiState.isHtml5VideoPlaying ||
            uiState.activePlayerVideo != null
    }

    private fun buildPipParams(uiState: BrowserUiState): PictureInPictureParams? {
        return runCatching {
            val shouldAutoEnter = shouldAutoEnterPip(uiState)
            val builder = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .setActions(listOf(buildPlayPausePipAction()))

            pipSourceRect?.let { rect ->
                if (!rect.isEmpty) {
                    builder.setSourceRectHint(rect)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                builder.setAutoEnterEnabled(shouldAutoEnter)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                builder.setTitle(getString(R.string.app_name))
                val subtitle = uiState.activePlayerVideo?.title ?: uiState.activeTab.title
                if (subtitle.isNotBlank()) {
                    builder.setSubtitle(subtitle)
                }
            }
            builder.build()
        }.getOrNull()
    }

    private fun buildPlayPausePipAction(): RemoteAction {
        val intent = Intent(ACTION_PIP_PLAY_PAUSE).setPackage(packageName)
        val pendingIntent = PendingIntent.getBroadcast(
            this,
            101,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val icon = AndroidIcon.createWithResource(this, android.R.drawable.ic_media_play)
        return RemoteAction(icon, "Play/Pause", "Toggle Video Playback", pendingIntent)
    }

    private fun updatePictureInPictureParams(uiState: BrowserUiState) {
        if (!isPictureInPictureSupported()) return
        val params = buildPipParams(uiState) ?: return
        runCatching { setPictureInPictureParams(params) }
    }

    private fun enterBrowserPip(uiState: BrowserUiState) {
        if (!isPictureInPictureSupported()) {
            viewModel.showToast("Picture-in-Picture is not supported on this device")
            return
        }
        val params = buildPipParams(uiState) ?: return
        runCatching { enterPictureInPictureMode(params) }
            .onFailure { viewModel.showToast("Could not enter Picture-in-Picture") }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        val state = viewModel.uiState.value
        if (shouldAutoEnterPip(state) && !isInPictureInPictureMode) {
            enterBrowserPip(state)
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        viewModel.setInPictureInPictureMode(isInPictureInPictureMode)
    }

    companion object {
        const val ACTION_PIP_PLAY_PAUSE = "in.stb.yourview.ACTION_PIP_PLAY_PAUSE"
    }
}

@Composable
private fun SmartTvBrowserApp(
    uiState: BrowserUiState,
    viewModel: BrowserViewModel,
    isPipSupported: Boolean,
    pipPlayPauseSignal: Int,
    onVideoBoundsChanged: (Rect) -> Unit,
    onRequestEnterPip: () -> Unit
) {
    val context = LocalContext.current
    var activeRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activeRecognizer?.destroy() }
            activeRecognizer = null
        }
    }

    val voiceIntentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.setVoiceListening(false)
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                .orEmpty()
                .trim()
            if (spoken.isNotEmpty()) {
                viewModel.updateOmniboxInput(spoken)
                viewModel.submitOmnibox(spoken)
            }
        }
    }

    fun launchSpeechRecognition() {
        if (uiState.isVoiceListening) {
            runCatching { activeRecognizer?.stopListening() }
            viewModel.setVoiceListening(false)
            return
        }

        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            runCatching {
                activeRecognizer?.destroy()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
                activeRecognizer = recognizer
                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        viewModel.setVoiceListening(true)
                    }

                    override fun onBeginningOfSpeech() = Unit
                    override fun onRmsChanged(rmsdB: Float) = Unit
                    override fun onBufferReceived(buffer: ByteArray?) = Unit
                    override fun onEndOfSpeech() {
                        viewModel.setVoiceListening(false)
                    }

                    override fun onError(error: Int) {
                        viewModel.setVoiceListening(false)
                        viewModel.showToast("Voice search did not capture speech. Try again.")
                    }

                    override fun onResults(results: Bundle?) {
                        viewModel.setVoiceListening(false)
                        val spoken = results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                            .trim()
                        if (spoken.isNotEmpty()) {
                            viewModel.updateOmniboxInput(spoken)
                            viewModel.submitOmnibox(spoken)
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            .orEmpty()
                        if (partial.isNotBlank()) {
                            viewModel.updateOmniboxInput(partial)
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault().toString())
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
                }
                viewModel.setVoiceListening(true)
                recognizer.startListening(intent)
            }.onFailure {
                viewModel.setVoiceListening(false)
                viewModel.showToast("Voice recognizer unavailable on this TV")
            }
        } else {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak search query or website")
            }
            runCatching {
                viewModel.setVoiceListening(true)
                voiceIntentLauncher.launch(intent)
            }.onFailure {
                viewModel.setVoiceListening(false)
                viewModel.showToast("No speech recognition service installed on this device")
            }
        }
    }

    val recordAudioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            launchSpeechRecognition()
        } else {
            viewModel.showToast("Microphone permission is needed for Voice Search")
        }
    }

    fun requestVoiceSearch() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            launchSpeechRecognition()
        } else {
            runCatching {
                recordAudioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }.onFailure {
                viewModel.showToast("Microphone permission prompt is unavailable")
            }
        }
    }

    fun copyUrlToClipboard(url: String) {
        if (url.isBlank()) return
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("URL", url))
            viewModel.showToast("Link copied to clipboard")
        }.onFailure {
            viewModel.showToast("Could not copy link")
        }
    }

    fun shareUrlWithChooser(url: String, title: String) {
        if (url.isBlank()) return
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Shared Link" })
            putExtra(Intent.EXTRA_TEXT, url)
        }
        runCatching {
            context.startActivity(Intent.createChooser(shareIntent, "Share Link"))
        }.onFailure {
            copyUrlToClipboard(url)
        }
    }

    fun copySupportEmail() {
        runCatching {
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("Support Email", SUPPORT_EMAIL_ADDRESS))
            viewModel.showToast("Copied $SUPPORT_EMAIL_ADDRESS")
        }.onFailure {
            viewModel.showToast("Support: $SUPPORT_EMAIL_ADDRESS")
        }
    }

    fun openSupportEmailClient() {
        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$SUPPORT_EMAIL_ADDRESS")
            putExtra(Intent.EXTRA_SUBJECT, "Smart TV Browser by YV (v${BuildConfig.VERSION_NAME}) Support")
        }
        runCatching {
            context.startActivity(Intent.createChooser(mailIntent, "Contact YV Support"))
        }.onFailure {
            copySupportEmail()
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.startVpnService()
    }

    fun startVpnWithNotificationCheck() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }.onFailure {
                viewModel.startVpnService()
            }
        } else {
            viewModel.startVpnService()
        }
    }

    val vpnPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            startVpnWithNotificationCheck()
        } else {
            viewModel.showToast("VPN permission was declined")
        }
    }

    fun toggleVpnConnection() {
        if (uiState.vpnStatus.isConnected) {
            viewModel.stopVpnService()
            return
        }
        val prepareIntent = runCatching { VpnService.prepare(context) }.getOrNull()
        if (prepareIntent == null) {
            startVpnWithNotificationCheck()
        } else {
            runCatching {
                vpnPermissionLauncher.launch(prepareIntent)
            }.onFailure {
                viewModel.showToast("VPN permission dialog is unavailable on this TV")
            }
        }
    }

    val hasModalOpen = uiState.isWelcomeVisible ||
        uiState.isTabSwitcherOpen ||
        uiState.isSearchEnginePickerOpen ||
        uiState.isVpnDialogOpen ||
        uiState.isSettingsOpen ||
        uiState.activeComplianceTab != null ||
        uiState.isBookmarksDrawerOpen ||
        uiState.isAddQuicklinkOpen ||
        uiState.isPageInfoOpen ||
        uiState.pendingLinkContext != null ||
        uiState.webSafetyAlert != null ||
        uiState.pinPromptMode != null ||
        uiState.activePlayerVideo != null ||
        uiState.activePdfDownload != null

    BackHandler(
        enabled = !uiState.isBrowserOpen &&
            !hasModalOpen &&
            !uiState.isInPictureInPictureMode &&
            uiState.activeHubSection != HubSection.HOME
    ) {
        viewModel.selectHubSection(HubSection.HOME)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(TheaterVoid)
    ) {
        val isCompactWidth = maxWidth < 600.dp
        val isMediumWidth = maxWidth >= 600.dp && maxWidth < 840.dp

        if (uiState.isBrowserOpen) {
            Box(modifier = Modifier.fillMaxSize()) {
                MultiTabWebViewStage(
                    tabs = uiState.tabs,
                    activeTabId = uiState.activeTabId,
                    adBlockerEngine = viewModel.adBlockerEngine,
                    adBlockerEnabled = uiState.preferences.adBlockerEnabled,
                    adBlockLevel = uiState.preferences.adBlockLevel,
                    cookieBannerBlockEnabled = uiState.preferences.cookieBannerBlockEnabled,
                    webDarkFilterEnabled = uiState.preferences.webDarkFilterEnabled,
                    secureModeEnabled = uiState.preferences.secureModeEnabled,
                    kidsModeEnabled = uiState.preferences.kidsModeEnabled,
                    userAgentMode = uiState.preferences.userAgentMode,
                    isCursorModeEnabled = uiState.isCursorModeEnabled,
                    isTopBarVisible = uiState.isTopBarVisible,
                    isInPictureInPictureMode = uiState.isInPictureInPictureMode,
                    hasModalOpen = hasModalOpen,
                    webCommands = viewModel.webCommands,
                    onShowTopBar = { viewModel.setTopBarVisible(true) },
                    onHideTopBar = { viewModel.setTopBarVisible(false) },
                    onToggleCursorMode = { viewModel.toggleCursorMode() },
                    onFullscreenVideoChanged = { viewModel.setFullscreenVideo(it) },
                    onHtml5VideoPlayingChanged = { viewModel.setHtml5VideoPlaying(it) },
                    onVideoBoundsChanged = onVideoBoundsChanged,
                    onExitBrowserToHub = { viewModel.returnToContentHub() },
                    onPageStarted = { tabId, url -> viewModel.onWebPageStarted(tabId, url) },
                    onPageProgress = { tabId, progress -> viewModel.onWebPageProgress(tabId, progress) },
                    onPageFinished = { tabId, url, title, canBack, canFwd ->
                        viewModel.onWebPageFinished(tabId, url, title, canBack, canFwd)
                    },
                    onAdBlocked = { tabId, host -> viewModel.onAdBlocked(tabId, host) },
                    onPopupBlocked = { url -> viewModel.onPopupBlocked(url) },
                    onKidsBlockedUrl = {
                        viewModel.showToast("Blocked by Kids Safe Mode • Educational allowlist active")
                    },
                    onFindResultsUpdated = { tabId, ordinal, total ->
                        viewModel.onFindResultsUpdated(tabId, ordinal, total)
                    },
                    onWebSafetyAlert = { alert -> viewModel.onWebSafetyAlert(alert) },
                    onWebLoadFailure = { failure -> viewModel.onWebLoadFailure(failure) },
                    onRendererRecovered = { tabId, lastUrl -> viewModel.onRendererRecovered(tabId, lastUrl) },
                    onLinkLongPressed = { url, label -> viewModel.onLinkLongPressed(url, label) },
                    onYouTubeSignInGate = { tabId, videoId -> viewModel.onYouTubeSignInGate(tabId, videoId) },
                    onDownloadRequested = { url, ua, disposition, mime ->
                        viewModel.enqueueDownload(url, ua, disposition, mime)
                    }
                )

                val activeFailure = uiState.webLoadFailure
                if (activeFailure != null && activeFailure.tabId == uiState.activeTabId && !uiState.isInPictureInPictureMode) {
                    WebLoadErrorOverlay(
                        failure = activeFailure,
                        canGoBack = uiState.activeTab.canGoBack,
                        onRetry = { viewModel.retryFailedPage() },
                        onGoBack = { viewModel.goBack() },
                        onReturnToHub = { viewModel.returnToContentHub() }
                    )
                }

                if (!uiState.isInPictureInPictureMode) {
                    AutoHidingTopBrowserBar(
                        uiState = uiState,
                        isVisible = uiState.isTopBarVisible && !uiState.isFullscreenVideo,
                        isPipSupported = isPipSupported,
                        onReturnToHub = { viewModel.returnToContentHub() },
                        onBack = { viewModel.goBack() },
                        onForward = { viewModel.goForward() },
                        onReloadOrStop = { viewModel.reloadOrStop() },
                        onOmniboxChange = { viewModel.updateOmniboxInput(it) },
                        onSubmitOmnibox = { viewModel.submitOmnibox() },
                        onVoiceSearch = { requestVoiceSearch() },
                        onOpenEnginePicker = { viewModel.setSearchEnginePickerOpen(true) },
                        onOpenTabSwitcher = { viewModel.setTabSwitcherOpen(true) },
                        onCycleUserAgent = { viewModel.cycleUserAgentMode() },
                        onToggleBookmark = { viewModel.toggleBookmarkCurrentPage() },
                        onOpenBookmarksDrawer = { viewModel.setBookmarksDrawerOpen(true, 0) },
                        onOpenHistoryDrawer = { viewModel.setBookmarksDrawerOpen(true, 1) },
                        onCloseActiveTab = { viewModel.closeTab(uiState.activeTabId) },
                        onOpenPageInfo = { viewModel.setPageInfoOpen(true) },
                        onOpenFindInPage = { viewModel.openFindInPage() },
                        onFindQueryChange = { viewModel.updateFindQuery(it) },
                        onFindNext = { forward -> viewModel.findNextMatch(forward) },
                        onCloseFindInPage = { viewModel.closeFindInPage() },
                        onScrollToTop = { viewModel.scrollToTopActiveTab() },
                        onToggleCursorMode = { viewModel.toggleCursorMode() },
                        onZoomOut = { viewModel.zoomOutActiveTab() },
                        onZoomIn = { viewModel.zoomInActiveTab() },
                        onResetZoom = { viewModel.resetZoomActiveTab() },
                        onPlayYouTubeAsGuest = { viewModel.playCurrentYouTubeAsGuest() },
                        onToggleIncognito = { viewModel.requestToggleIncognito() },
                        onToggleAdBlocker = { viewModel.toggleAdBlocker() },
                        onOpenVpnDialog = { viewModel.setVpnDialogOpen(true) },
                        onToggleWebDarkFilter = { viewModel.toggleWebDarkFilter() },
                        onSelectSuggestion = { viewModel.openSuggestion(it) },
                        onEnterPip = onRequestEnterPip,
                        onToggleFullscreenBrowsing = { viewModel.toggleFullscreenBrowsing() },
                        onOpenDownloads = { viewModel.selectHubSection(HubSection.DOWNLOADS) },
                        onOpenSettings = { viewModel.setSettingsOpen(true) },
                        onHideBar = { viewModel.setTopBarVisible(false) },
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    )

                    if (!uiState.isTopBarVisible && !uiState.isFullscreenVideo && !hasModalOpen) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top))
                                .padding(top = 4.dp)
                                .size(width = 72.dp, height = 48.dp)
                                .focusProperties { canFocus = false }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                    onClick = { viewModel.setTopBarVisible(true) }
                                )
                                .semantics { contentDescription = "Show Toolbar" }
                                .testTag("show_top_bar_button"),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(100))
                                    .background(TheaterSurfaceGlass.copy(alpha = 0.72f))
                                    .border(1.dp, SubtleBorder.copy(alpha = 0.65f), RoundedCornerShape(100))
                                    .padding(horizontal = 12.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 24.dp, height = 3.dp)
                                        .background(ElectricCyan.copy(alpha = 0.85f), RoundedCornerShape(2.dp))
                                )
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = null,
                                    tint = CrispWhite.copy(alpha = 0.88f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        } else if (isCompactWidth) {
            Column(modifier = Modifier.fillMaxSize()) {
                ContentHubStage(
                    uiState = uiState,
                    isCompactWidth = true,
                    onOmniboxChange = { viewModel.updateOmniboxInput(it) },
                    onSubmitOmnibox = { viewModel.submitOmnibox() },
                    onStartVoiceSearch = { requestVoiceSearch() },
                    onOpenEnginePicker = { viewModel.setSearchEnginePickerOpen(true) },
                    onOpenTabSwitcher = { viewModel.setTabSwitcherOpen(true) },
                    onToggleAdBlocker = { viewModel.toggleAdBlocker() },
                    onToggleKidsMode = { viewModel.requestToggleKidsMode() },
                    onToggleIncognito = { viewModel.requestToggleIncognito() },
                    onOpenVpn = { viewModel.setVpnDialogOpen(true) },
                    onToggleTheme = { viewModel.toggleDarkTheme() },
                    onOpenHelp = { viewModel.openComplianceDialog(ComplianceTab.HELP) },
                    onOpenSettings = { viewModel.setSettingsOpen(true) },
                    onOpenBookmarks = { viewModel.setBookmarksDrawerOpen(true, 0) },
                    onOpenHistory = { viewModel.setBookmarksDrawerOpen(true, 1) },
                    onOpenUrl = { viewModel.openUrlInActiveTab(it) },
                    onSelectVideoCategory = { viewModel.selectVideoCategory(it) },
                    onPlayVideo = { viewModel.openVideoPlayer(it) },
                    onSelectNewsLanguage = { viewModel.selectNewsLanguage(it) },
                    onRetryNews = { viewModel.loadRegionalNews() },
                    onOpenAddQuicklink = { viewModel.setAddQuicklinkOpen(true) },
                    onDeleteQuicklink = { viewModel.deleteQuicklink(it) },
                    onOpenPdf = { viewModel.openPdfViewer(it) },
                    onDeleteDownload = { viewModel.deleteDownloadRecord(it) },
                    onRefreshDownloads = { viewModel.refreshDownloadsStatus() },
                    modifier = Modifier
                        .weight(1f)
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                )

                MobileBottomNavigationBar(
                    uiState = uiState,
                    onSelectSection = { viewModel.selectHubSection(it) }
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                if (isMediumWidth) {
                    TvCompactNavigationRail(
                        uiState = uiState,
                        onSelectSection = { viewModel.selectHubSection(it) },
                        onOpenBookmarks = { viewModel.setBookmarksDrawerOpen(true, 0) },
                        onOpenHistory = { viewModel.setBookmarksDrawerOpen(true, 1) },
                        onToggleAdBlocker = { viewModel.toggleAdBlocker() },
                        onToggleKidsMode = { viewModel.requestToggleKidsMode() },
                        onToggleIncognito = { viewModel.requestToggleIncognito() },
                        onOpenVpn = { viewModel.setVpnDialogOpen(true) },
                        onToggleTheme = { viewModel.toggleDarkTheme() },
                        onOpenHelp = { viewModel.openComplianceDialog(ComplianceTab.HELP) },
                        onOpenSettings = { viewModel.setSettingsOpen(true) }
                    )
                } else {
                    TvNavigationRail(
                        uiState = uiState,
                        onSelectSection = { viewModel.selectHubSection(it) },
                        onOpenBookmarks = { viewModel.setBookmarksDrawerOpen(true, 0) },
                        onOpenHistory = { viewModel.setBookmarksDrawerOpen(true, 1) },
                        onToggleAdBlocker = { viewModel.toggleAdBlocker() },
                        onToggleKidsMode = { viewModel.requestToggleKidsMode() },
                        onToggleIncognito = { viewModel.requestToggleIncognito() },
                        onOpenVpn = { viewModel.setVpnDialogOpen(true) },
                        onToggleTheme = { viewModel.toggleDarkTheme() },
                        onOpenHelp = { viewModel.openComplianceDialog(ComplianceTab.HELP) },
                        onOpenSettings = { viewModel.setSettingsOpen(true) }
                    )
                }

                ContentHubStage(
                    uiState = uiState,
                    isCompactWidth = false,
                    onOmniboxChange = { viewModel.updateOmniboxInput(it) },
                    onSubmitOmnibox = { viewModel.submitOmnibox() },
                    onStartVoiceSearch = { requestVoiceSearch() },
                    onOpenEnginePicker = { viewModel.setSearchEnginePickerOpen(true) },
                    onOpenTabSwitcher = { viewModel.setTabSwitcherOpen(true) },
                    onToggleAdBlocker = { viewModel.toggleAdBlocker() },
                    onToggleKidsMode = { viewModel.requestToggleKidsMode() },
                    onToggleIncognito = { viewModel.requestToggleIncognito() },
                    onOpenVpn = { viewModel.setVpnDialogOpen(true) },
                    onToggleTheme = { viewModel.toggleDarkTheme() },
                    onOpenHelp = { viewModel.openComplianceDialog(ComplianceTab.HELP) },
                    onOpenSettings = { viewModel.setSettingsOpen(true) },
                    onOpenBookmarks = { viewModel.setBookmarksDrawerOpen(true, 0) },
                    onOpenHistory = { viewModel.setBookmarksDrawerOpen(true, 1) },
                    onOpenUrl = { viewModel.openUrlInActiveTab(it) },
                    onSelectVideoCategory = { viewModel.selectVideoCategory(it) },
                    onPlayVideo = { viewModel.openVideoPlayer(it) },
                    onSelectNewsLanguage = { viewModel.selectNewsLanguage(it) },
                    onRetryNews = { viewModel.loadRegionalNews() },
                    onOpenAddQuicklink = { viewModel.setAddQuicklinkOpen(true) },
                    onDeleteQuicklink = { viewModel.deleteQuicklink(it) },
                    onOpenPdf = { viewModel.openPdfViewer(it) },
                    onDeleteDownload = { viewModel.deleteDownloadRecord(it) },
                    onRefreshDownloads = { viewModel.refreshDownloadsStatus() },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Keep ExoPlayer mounted during Picture-in-Picture so video keeps playing seamlessly
        uiState.activePlayerVideo?.let { video ->
            ExoPlayerTheaterScreen(
                video = video,
                isInPictureInPictureMode = uiState.isInPictureInPictureMode,
                pipPlayPauseSignal = pipPlayPauseSignal,
                onClose = { viewModel.closeVideoPlayer() }
            )
        }

        if (!uiState.isInPictureInPictureMode) {
            uiState.activePdfDownload?.let { record ->
                NativePdfViewerScreen(
                    downloadRecord = record,
                    onClose = { viewModel.closePdfViewer() }
                )
            }

            if (uiState.isTabSwitcherOpen) {
                TabSwitcherDialog(
                    tabs = uiState.tabs,
                    activeTabId = uiState.activeTabId,
                    recentlyClosedCount = uiState.recentlyClosedTabs.size,
                    onSelectTab = { viewModel.selectTab(it) },
                    onCloseTab = { viewModel.closeTab(it) },
                    onNewTab = { incognito -> viewModel.openNewTab(incognito = incognito) },
                    onDuplicateTab = { viewModel.duplicateTab(it) },
                    onCloseOtherTabs = { viewModel.closeOtherTabs(it) },
                    onReopenClosedTab = { viewModel.reopenLastClosedTab() },
                    onDismiss = { viewModel.setTabSwitcherOpen(false) }
                )
            }

            if (uiState.isSearchEnginePickerOpen) {
                SearchEnginePickerDialog(
                    activeEngine = uiState.preferences.searchEngine,
                    onSelectEngine = { viewModel.setSearchEngine(it) },
                    onDismiss = { viewModel.setSearchEnginePickerOpen(false) }
                )
            }

            if (uiState.isVpnDialogOpen) {
                VpnControlDialog(
                    vpnStatus = uiState.vpnStatus,
                    selectedRegion = uiState.preferences.vpnRegion,
                    dnsAdFilterEnabled = uiState.preferences.vpnDnsFilterEnabled,
                    onToggleVpn = { toggleVpnConnection() },
                    onSelectRegion = { viewModel.selectVpnRegion(it) },
                    onToggleDnsAdFilter = { viewModel.setVpnDnsFilterEnabled(it) },
                    onDismiss = { viewModel.setVpnDialogOpen(false) }
                )
            }

            if (uiState.isSettingsOpen) {
                SettingsDialog(
                    preferences = uiState.preferences,
                    hasIncognitoPin = uiState.hasIncognitoPin,
                    onSelectUserAgent = { viewModel.setUserAgentMode(it) },
                    onToggleAdBlocker = { viewModel.setAdBlockerEnabled(it) },
                    onSelectAdBlockLevel = { viewModel.setAdBlockLevel(it) },
                    onToggleCookieBannerBlock = { viewModel.setCookieBannerBlockEnabled(it) },
                    onToggleSecureMode = { viewModel.setSecureModeEnabled(it) },
                    onToggleDarkTheme = { viewModel.setDarkTheme(it) },
                    onToggleWebDarkFilter = { viewModel.setWebDarkFilterEnabled(it) },
                    onToggleFullscreenBrowsing = { viewModel.setFullscreenBrowsingEnabled(it) },
                    onOpenCompliance = { tab -> viewModel.openComplianceDialog(tab) },
                    onOpenSetIncognitoPin = { viewModel.openSetIncognitoPin() },
                    onClearIncognitoPin = { viewModel.clearIncognitoPin() },
                    onClearHistory = { viewModel.clearHistory() },
                    onClearCacheAndCookies = { viewModel.clearWebViewCacheAndCookies() },
                    onDismiss = { viewModel.setSettingsOpen(false) }
                )
            }

            uiState.activeComplianceTab?.let { tab ->
                ComplianceInfoDialog(
                    activeTab = tab,
                    onSelectTab = { viewModel.openComplianceDialog(it) },
                    onEmailSupport = { openSupportEmailClient() },
                    onCopySupportEmail = { copySupportEmail() },
                    onDismiss = { viewModel.closeComplianceDialog() }
                )
            }

            if (uiState.isBookmarksDrawerOpen) {
                BookmarksAndHistoryDrawer(
                    bookmarks = uiState.bookmarks,
                    history = uiState.history,
                    initialTab = uiState.bookmarksDrawerInitialTab,
                    onTabChanged = { viewModel.setBookmarksDrawerTab(it) },
                    onOpenUrl = { viewModel.openUrlInActiveTab(it) },
                    onOpenInNewTab = { viewModel.openUrlInNewTab(it) },
                    onPinQuicklink = { title, url -> viewModel.pinLinkToQuicklinks(title, url) },
                    onBookmarkFromHistory = { title, url -> viewModel.saveBookmark(title, url) },
                    onEditBookmark = { id, title, url -> viewModel.editBookmark(id, title, url) },
                    onDeleteBookmark = { viewModel.deleteBookmark(it) },
                    onDeleteHistory = { viewModel.deleteHistory(it) },
                    onClearHistoryLastHour = { viewModel.clearHistoryLastHour() },
                    onClearHistoryToday = { viewModel.clearHistoryToday() },
                    onClearHistory = { viewModel.clearHistory() },
                    onDismiss = { viewModel.setBookmarksDrawerOpen(false) }
                )
            }

            if (uiState.isAddQuicklinkOpen) {
                AddQuicklinkDialog(
                    onAddQuicklink = { title, url -> viewModel.addQuicklink(title, url) },
                    onDismiss = { viewModel.setAddQuicklinkOpen(false) }
                )
            }

            if (uiState.isPageInfoOpen) {
                val activeHost = SmartOmniboxResolver.extractHost(uiState.activeTab.url)
                val siteAllowlisted = viewModel.adBlockerEngine.isHostAllowlisted(activeHost)
                PageInfoDialog(
                    tab = uiState.activeTab,
                    isBookmarked = uiState.isCurrentUrlBookmarked,
                    preferences = uiState.preferences,
                    vpnConnected = uiState.vpnStatus.isConnected,
                    isSiteAdAllowlisted = siteAllowlisted,
                    onToggleSiteAdBlock = { host -> viewModel.toggleSiteAdBlockAllowlist(host) },
                    onSetZoomPercent = { pct -> viewModel.setZoomPercentActiveTab(pct) },
                    onToggleBookmark = { viewModel.toggleBookmarkCurrentPage() },
                    onOpenBookmarks = { viewModel.setBookmarksDrawerOpen(true, 0) },
                    onOpenHistory = { viewModel.setBookmarksDrawerOpen(true, 1) },
                    onPinQuicklink = { viewModel.pinCurrentPageToQuicklinks() },
                    onCopyUrl = { copyUrlToClipboard(it) },
                    onShareUrl = { url, title -> shareUrlWithChooser(url, title) },
                    onScrollToTop = { viewModel.scrollToTopActiveTab() },
                    onReload = { viewModel.reloadOrStop() },
                    onPlayYouTubeAsGuest = { viewModel.playCurrentYouTubeAsGuest() },
                    onDismiss = { viewModel.setPageInfoOpen(false) }
                )
            }

            uiState.pendingLinkContext?.let { linkInfo ->
                LinkContextDialog(
                    linkInfo = linkInfo,
                    onOpenInCurrentTab = { viewModel.openUrlInActiveTab(linkInfo.url) },
                    onOpenInNewTab = { viewModel.openUrlInNewTab(linkInfo.url) },
                    onBookmarkLink = {
                        viewModel.saveBookmark(linkInfo.label, linkInfo.url)
                        viewModel.dismissLinkContext()
                    },
                    onPinQuicklink = {
                        viewModel.pinLinkToQuicklinks(linkInfo.label, linkInfo.url)
                        viewModel.dismissLinkContext()
                    },
                    onCopyLink = {
                        copyUrlToClipboard(linkInfo.url)
                        viewModel.dismissLinkContext()
                    },
                    onDismiss = { viewModel.dismissLinkContext() }
                )
            }

            uiState.webSafetyAlert?.let { alert ->
                WebSafetyAlertScreen(
                    alert = alert,
                    onGoBackToSafety = { viewModel.dismissWebSafetyAlertAndGoBack() },
                    onProceedAnyway = { viewModel.proceedUnsafeSslOnce() }
                )
            }

            uiState.pinPromptMode?.let { mode ->
                PinEntryDialog(
                    mode = mode,
                    error = uiState.pinError,
                    onSubmitPin = { viewModel.submitPin(it) },
                    onDismiss = { viewModel.dismissPinPrompt() }
                )
            }

            uiState.pendingPopup?.let { popup ->
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp)
                        .widthIn(max = 520.dp)
                        .background(TheaterSurfaceGlass, RoundedCornerShape(14.dp))
                        .border(1.dp, GoldAccent, RoundedCornerShape(14.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("popup_blocked_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Popup blocked",
                        color = CrispWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (popup.targetUrl.isNotBlank()) {
                        TvClickButton(
                            onClick = { viewModel.allowPendingPopup() },
                            containerColor = ElectricCyan,
                            contentColor = TheaterVoid,
                            focusedContainerColor = CrispWhite,
                            focusedContentColor = TheaterVoid,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Allow", fontWeight = FontWeight.Bold)
                        }
                    }
                    TvClickIconButton(
                        onClick = { viewModel.dismissPendingPopup() },
                        containerColor = TheaterVoid,
                        contentColor = MutedSlate,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid,
                        revealLabel = "Close Popup Alert",
                        revealPlacement = RevealPlacement.Above,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("popup_close_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss popup alert")
                    }
                }
            }

            AnimatedVisibility(
                visible = uiState.statusToast != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .widthIn(max = 560.dp)
                        .background(TheaterSurfaceGlass, RoundedCornerShape(14.dp))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(14.dp))
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                        .testTag("status_toast")
                ) {
                    Text(
                        text = uiState.statusToast.orEmpty(),
                        color = CrispWhite,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = uiState.isWelcomeVisible && !uiState.isInPictureInPictureMode,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            WelcomeSplashScreen(
                isAppReady = uiState.isInitialReady,
                onContinue = { viewModel.dismissWelcomeScreen() }
            )
        }
    }
}
