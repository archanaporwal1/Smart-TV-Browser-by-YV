package com.example.ui.browser

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Rect
import android.os.Message
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.tv.material3.ExperimentalTvMaterial3Api
import androidx.tv.material3.Text
import com.example.adblock.AdBlockerEngine
import com.example.data.model.BrowserTab
import com.example.data.model.KidsAllowlist
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.UserAgentMode
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurfaceGlass
import com.example.ui.theme.TheaterVoid
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

sealed interface TabWebCommand {
    data class LoadUrl(val tabId: String, val url: String) : TabWebCommand
    data class GoBack(val tabId: String) : TabWebCommand
    data class GoForward(val tabId: String) : TabWebCommand
    data class Reload(val tabId: String) : TabWebCommand
    data class Stop(val tabId: String) : TabWebCommand
    data class ZoomIn(val tabId: String) : TabWebCommand
    data class ZoomOut(val tabId: String) : TabWebCommand
    data class ResetZoom(val tabId: String) : TabWebCommand
    data class ToggleVideoPlayPause(val tabId: String) : TabWebCommand
    data class CloseTab(val tabId: String) : TabWebCommand
    data object WipeIncognitoData : TabWebCommand
}

private class YvMediaBridge(
    private val onVideoPlayingChanged: (Boolean) -> Unit,
    private val onDomFullscreenChanged: (Boolean) -> Unit
) {
    @JavascriptInterface
    fun notifyVideoState(isPlaying: Boolean) {
        onVideoPlayingChanged(isPlaying)
    }

    @JavascriptInterface
    fun notifyFullscreen(isFullscreen: Boolean) {
        onDomFullscreenChanged(isFullscreen)
    }
}

private const val HTML5_VIDEO_OBSERVER_JS = """
(function() {
  if (window.__yvVideoBridgeAttached) return;
  window.__yvVideoBridgeAttached = true;
  function checkPlaying() {
    try {
      var vids = document.querySelectorAll('video');
      var active = false;
      for (var i = 0; i < vids.length; i++) {
        if (!vids[i].paused && !vids[i].ended && vids[i].readyState > 1) {
          active = true;
          break;
        }
      }
      if (window.YvMedia) window.YvMedia.notifyVideoState(active);
    } catch (e) {}
  }
  function checkFullscreen() {
    try {
      var fs = !!(document.fullscreenElement || document.webkitFullscreenElement);
      if (window.YvMedia) window.YvMedia.notifyFullscreen(fs);
    } catch (e) {}
  }
  document.addEventListener('play', checkPlaying, true);
  document.addEventListener('pause', checkPlaying, true);
  document.addEventListener('ended', checkPlaying, true);
  document.addEventListener('fullscreenchange', checkFullscreen, true);
  document.addEventListener('webkitfullscreenchange', checkFullscreen, true);
})();
"""

@OptIn(ExperimentalTvMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun MultiTabWebViewStage(
    tabs: List<BrowserTab>,
    activeTabId: String,
    adBlockerEngine: AdBlockerEngine,
    adBlockerEnabled: Boolean,
    secureModeEnabled: Boolean,
    kidsModeEnabled: Boolean,
    userAgentMode: UserAgentMode,
    isCursorModeEnabled: Boolean,
    isTopBarVisible: Boolean,
    isInPictureInPictureMode: Boolean,
    hasModalOpen: Boolean,
    webCommands: SharedFlow<TabWebCommand>,
    onShowTopBar: () -> Unit,
    onHideTopBar: () -> Unit,
    onToggleCursorMode: () -> Unit,
    onFullscreenVideoChanged: (Boolean) -> Unit,
    onHtml5VideoPlayingChanged: (Boolean) -> Unit,
    onVideoBoundsChanged: (Rect) -> Unit,
    onExitBrowserToHub: () -> Unit,
    onPageStarted: (tabId: String, url: String) -> Unit,
    onPageProgress: (tabId: String, progress: Int) -> Unit,
    onPageFinished: (tabId: String, url: String, title: String, canBack: Boolean, canFwd: Boolean) -> Unit,
    onAdBlocked: (tabId: String) -> Unit,
    onPopupBlocked: (String) -> Unit,
    onKidsBlockedUrl: (String) -> Unit,
    onDownloadRequested: (url: String, userAgent: String, contentDisposition: String, mimeType: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val currentAdBlock by rememberUpdatedState(adBlockerEnabled)
    val currentSecure by rememberUpdatedState(secureModeEnabled)
    val currentKidsMode by rememberUpdatedState(kidsModeEnabled)
    val currentUa by rememberUpdatedState(userAgentMode)

    val webViewPool = remember { mutableStateMapOf<String, WebView>() }
    val pageHosts = remember { mutableStateMapOf<String, String>() }

    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customFullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var isNativeCustomFullscreen by remember { mutableStateOf(false) }

    var containerWidthPx by remember { mutableIntStateOf(1920) }
    var containerHeightPx by remember { mutableIntStateOf(1080) }
    var cursorX by remember { mutableFloatStateOf(960f) }
    var cursorY by remember { mutableFloatStateOf(540f) }
    var cursorInitialized by remember { mutableStateOf(false) }
    var lastClickTime by remember { mutableLongStateOf(0L) }

    val cursorFocusRequester = remember { FocusRequester() }
    val webFocusRequester = remember { FocusRequester() }

    fun createWebViewForTab(tab: BrowserTab): WebView {
        return WebView(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isFocusable = true
            isFocusableInTouchMode = true

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = !tab.isIncognito
                databaseEnabled = !tab.isIncognito
                useWideViewPort = true
                loadWithOverviewMode = true
                builtInZoomControls = true
                displayZoomControls = false
                setSupportZoom(true)
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(true)
                mediaPlaybackRequiresUserGesture = false
                mixedContentMode = if (currentSecure) {
                    WebSettings.MIXED_CONTENT_NEVER_ALLOW
                } else {
                    WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                userAgentString = currentUa.userAgentString
                if (tab.isIncognito) {
                    cacheMode = WebSettings.LOAD_NO_CACHE
                }
            }

            CookieManager.getInstance().setAcceptThirdPartyCookies(this, !currentSecure)

            addJavascriptInterface(
                YvMediaBridge(
                    onVideoPlayingChanged = { playing ->
                        post { onHtml5VideoPlayingChanged(playing) }
                    },
                    onDomFullscreenChanged = { domFs ->
                        post {
                            if (!isNativeCustomFullscreen) {
                                onFullscreenVideoChanged(domFs)
                            }
                        }
                    }
                ),
                "YvMedia"
            )

            setDownloadListener { url, ua, disposition, mimeType, _ ->
                if (!url.isNullOrBlank()) {
                    onDownloadRequested(url, ua.orEmpty(), disposition.orEmpty(), mimeType.orEmpty())
                }
            }

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    val safeUrl = url.orEmpty()
                    pageHosts[tab.id] = SmartOmniboxResolver.extractHost(safeUrl)
                    onPageStarted(tab.id, safeUrl)
                    onHtml5VideoPlayingChanged(false)
                    if (currentSecure) {
                        view?.evaluateJavascript(AdBlockerEngine.ANTI_FINGERPRINTING_JS, null)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    val safeUrl = url.orEmpty()
                    pageHosts[tab.id] = SmartOmniboxResolver.extractHost(safeUrl)
                    if (currentSecure) {
                        view?.evaluateJavascript(AdBlockerEngine.ANTI_FINGERPRINTING_JS, null)
                    }
                    view?.evaluateJavascript(HTML5_VIDEO_OBSERVER_JS, null)
                    onPageFinished(
                        tab.id,
                        safeUrl,
                        view?.title.orEmpty(),
                        view?.canGoBack() == true,
                        view?.canGoForward() == true
                    )
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?
                ): Boolean {
                    val rawUrl = request?.url?.toString().orEmpty()
                    if (!rawUrl.startsWith("http://") && !rawUrl.startsWith("https://")) {
                        return true
                    }
                    if (currentKidsMode && !KidsAllowlist.isUrlAllowed(rawUrl)) {
                        onKidsBlockedUrl(rawUrl)
                        return true
                    }
                    if (currentSecure && rawUrl.startsWith("http://", ignoreCase = true)) {
                        val upgraded = SmartOmniboxResolver.upgradeToHttpsIfNeeded(rawUrl, true)
                        view?.loadUrl(upgraded)
                        return true
                    }
                    return false
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val reqUrl = request?.url?.toString()
                    val host = pageHosts[tab.id].orEmpty()
                    if (adBlockerEngine.isAdRequest(reqUrl, host, currentAdBlock)) {
                        post { onAdBlocked(tab.id) }
                        return adBlockerEngine.createEmptyResponse()
                    }
                    return super.shouldInterceptRequest(view, request)
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    onPageProgress(tab.id, newProgress)
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (customFullscreenView != null) {
                        callback?.onCustomViewHidden()
                        return
                    }
                    isNativeCustomFullscreen = true
                    customFullscreenView = view
                    customFullscreenCallback = callback
                    onFullscreenVideoChanged(true)
                    onHtml5VideoPlayingChanged(true)
                }

                override fun onHideCustomView() {
                    isNativeCustomFullscreen = false
                    customFullscreenView = null
                    customFullscreenCallback?.onCustomViewHidden()
                    customFullscreenCallback = null
                    onFullscreenVideoChanged(false)
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?
                ): Boolean {
                    val hitUrl = view?.hitTestResult?.extra.orEmpty()
                    if (currentAdBlock) {
                        onPopupBlocked(hitUrl)
                        return false
                    }
                    if (hitUrl.startsWith("http")) {
                        val safe = SmartOmniboxResolver.upgradeToHttpsIfNeeded(hitUrl, currentSecure)
                        if (currentKidsMode && !KidsAllowlist.isUrlAllowed(safe)) {
                            onKidsBlockedUrl(safe)
                        } else {
                            view?.loadUrl(safe)
                        }
                    }
                    return false
                }
            }

            if (tab.url.isNotBlank()) {
                loadUrl(SmartOmniboxResolver.upgradeToHttpsIfNeeded(tab.url, currentSecure))
            }
        }
    }

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    val activeWebView = activeTab?.let { tab ->
        webViewPool.getOrPut(tab.id) { createWebViewForTab(tab) }
    }

    LaunchedEffect(userAgentMode, secureModeEnabled) {
        webViewPool.values.forEach { wv ->
            if (wv.settings.userAgentString != userAgentMode.userAgentString) {
                wv.settings.userAgentString = userAgentMode.userAgentString
            }
            wv.settings.mixedContentMode = if (secureModeEnabled) {
                WebSettings.MIXED_CONTENT_NEVER_ALLOW
            } else {
                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }
            CookieManager.getInstance().setAcceptThirdPartyCookies(wv, !secureModeEnabled)
        }
    }

    LaunchedEffect(webCommands) {
        webCommands.collect { cmd ->
            when (cmd) {
                is TabWebCommand.LoadUrl -> {
                    val tab = tabs.firstOrNull { it.id == cmd.tabId } ?: return@collect
                    val wv = webViewPool.getOrPut(cmd.tabId) { createWebViewForTab(tab) }
                    val safeUrl = SmartOmniboxResolver.upgradeToHttpsIfNeeded(cmd.url, currentSecure)
                    if (currentKidsMode && !KidsAllowlist.isUrlAllowed(safeUrl)) {
                        onKidsBlockedUrl(safeUrl)
                    } else {
                        wv.loadUrl(safeUrl)
                    }
                }
                is TabWebCommand.GoBack -> {
                    val wv = webViewPool[cmd.tabId]
                    if (wv?.canGoBack() == true) {
                        wv.goBack()
                    } else {
                        onExitBrowserToHub()
                    }
                }
                is TabWebCommand.GoForward -> {
                    val wv = webViewPool[cmd.tabId]
                    if (wv?.canGoForward() == true) wv.goForward()
                }
                is TabWebCommand.Reload -> webViewPool[cmd.tabId]?.reload()
                is TabWebCommand.Stop -> webViewPool[cmd.tabId]?.stopLoading()
                is TabWebCommand.ZoomIn -> {
                    webViewPool[cmd.tabId]?.let { wv ->
                        wv.settings.textZoom = (wv.settings.textZoom + 15).coerceAtMost(200)
                    }
                }
                is TabWebCommand.ZoomOut -> {
                    webViewPool[cmd.tabId]?.let { wv ->
                        wv.settings.textZoom = (wv.settings.textZoom - 15).coerceAtLeast(60)
                    }
                }
                is TabWebCommand.ResetZoom -> {
                    webViewPool[cmd.tabId]?.let { wv ->
                        wv.settings.textZoom = 100
                    }
                }
                is TabWebCommand.ToggleVideoPlayPause -> {
                    webViewPool[cmd.tabId]?.evaluateJavascript(
                        """
                        (function() {
                          var v = document.querySelector('video');
                          if (v) { if (v.paused) v.play(); else v.pause(); }
                        })();
                        """.trimIndent(),
                        null
                    )
                }
                is TabWebCommand.CloseTab -> {
                    webViewPool.remove(cmd.tabId)?.let { wv ->
                        wv.stopLoading()
                        wv.destroy()
                    }
                    pageHosts.remove(cmd.tabId)
                }
                TabWebCommand.WipeIncognitoData -> {
                    val incognitoIds = tabs.filter { it.isIncognito }.map { it.id }
                    incognitoIds.forEach { id ->
                        webViewPool.remove(id)?.let { wv ->
                            wv.clearCache(true)
                            wv.clearFormData()
                            wv.clearHistory()
                            wv.destroy()
                        }
                        pageHosts.remove(id)
                    }
                    CookieManager.getInstance().removeAllCookies(null)
                    CookieManager.getInstance().flush()
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            customFullscreenCallback?.onCustomViewHidden()
            onFullscreenVideoChanged(false)
            onHtml5VideoPlayingChanged(false)
            webViewPool.values.forEach { wv ->
                wv.stopLoading()
                wv.destroy()
            }
            webViewPool.clear()
        }
    }

    LaunchedEffect(isCursorModeEnabled, isTopBarVisible, hasModalOpen, activeTabId, isInPictureInPictureMode) {
        if (isInPictureInPictureMode) return@LaunchedEffect
        if (isCursorModeEnabled && !isTopBarVisible && !hasModalOpen) {
            runCatching { cursorFocusRequester.requestFocus() }
        } else if (!isCursorModeEnabled && !isTopBarVisible && !hasModalOpen) {
            runCatching { webFocusRequester.requestFocus() }
        }
    }

    BackHandler(enabled = !hasModalOpen && !isInPictureInPictureMode) {
        when {
            customFullscreenView != null -> {
                isNativeCustomFullscreen = false
                customFullscreenCallback?.onCustomViewHidden()
                customFullscreenView = null
                customFullscreenCallback = null
                onFullscreenVideoChanged(false)
            }
            isTopBarVisible -> onHideTopBar()
            activeWebView?.canGoBack() == true -> activeWebView.goBack()
            else -> onExitBrowserToHub()
        }
    }

    var activeDirectionKey by remember { mutableStateOf<Key?>(null) }
    var repeatJob by remember { mutableStateOf<Job?>(null) }
    val edgeThresholdPx = with(density) { 48.dp.toPx() }

    fun stepCursor(key: Key, speedPx: Float) {
        val wv = activeWebView ?: return
        when (key) {
            Key.DirectionLeft -> {
                val nextX = cursorX - speedPx
                if (nextX < edgeThresholdPx && wv.canScrollHorizontally(-1)) {
                    wv.scrollBy((-speedPx * 1.4f).roundToInt(), 0)
                }
                cursorX = nextX.coerceIn(8f, (containerWidthPx - 8f).coerceAtLeast(8f))
            }
            Key.DirectionRight -> {
                val nextX = cursorX + speedPx
                if (nextX > containerWidthPx - edgeThresholdPx && wv.canScrollHorizontally(1)) {
                    wv.scrollBy((speedPx * 1.4f).roundToInt(), 0)
                }
                cursorX = nextX.coerceIn(8f, (containerWidthPx - 8f).coerceAtLeast(8f))
            }
            Key.DirectionUp -> {
                val nextY = cursorY - speedPx
                if (nextY < edgeThresholdPx) {
                    if (wv.scrollY > 0) {
                        wv.scrollBy(0, (-speedPx * 1.6f).roundToInt())
                    } else if (cursorY <= 24f) {
                        onShowTopBar()
                    }
                }
                cursorY = nextY.coerceIn(8f, (containerHeightPx - 8f).coerceAtLeast(8f))
            }
            Key.DirectionDown -> {
                val nextY = cursorY + speedPx
                if (nextY > containerHeightPx - edgeThresholdPx) {
                    wv.scrollBy(0, (speedPx * 1.6f).roundToInt())
                }
                cursorY = nextY.coerceIn(8f, (containerHeightPx - 8f).coerceAtLeast(8f))
            }
            else -> Unit
        }
    }

    fun startHold(key: Key) {
        if (activeDirectionKey == key && repeatJob?.isActive == true) return
        repeatJob?.cancel()
        activeDirectionKey = key
        stepCursor(key, 16f)
        repeatJob = scope.launch {
            delay(150)
            var speed = 18f
            while (isActive && activeDirectionKey == key) {
                stepCursor(key, speed)
                speed = (speed + 3.5f).coerceAtMost(42f)
                delay(16)
            }
        }
    }

    fun stopHold(key: Key) {
        if (activeDirectionKey == key) {
            activeDirectionKey = null
            repeatJob?.cancel()
            repeatJob = null
        }
    }

    fun dispatchClick(x: Float, y: Float) {
        val wv = activeWebView ?: return
        lastClickTime = System.currentTimeMillis()
        val now = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(now, now + 45L, MotionEvent.ACTION_UP, x, y, 0)
        wv.dispatchTouchEvent(down)
        wv.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(TheaterVoid)
            .onSizeChanged { size ->
                containerWidthPx = size.width
                containerHeightPx = size.height
                if (!cursorInitialized && size.width > 0 && size.height > 0) {
                    cursorX = size.width / 2f
                    cursorY = size.height / 2f
                    cursorInitialized = true
                }
            }
            .onGloballyPositioned { coords ->
                val bounds = coords.boundsInWindow()
                if (bounds.width > 0f && bounds.height > 0f) {
                    onVideoBoundsChanged(
                        Rect(
                            bounds.left.roundToInt(),
                            bounds.top.roundToInt(),
                            bounds.right.roundToInt(),
                            bounds.bottom.roundToInt()
                        )
                    )
                }
            }
    ) {
        if (activeWebView != null) {
            AndroidView(
                factory = { containerContext ->
                    FrameLayout(containerContext).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )
                    }
                },
                update = { container ->
                    if (container.childCount != 1 || container.getChildAt(0) !== activeWebView) {
                        container.removeAllViews()
                        (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
                        container.addView(activeWebView)
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("browser_webview_stage")
                    .focusRequester(webFocusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown) {
                            when (event.key) {
                                Key.Menu, Key.Bookmark, Key.F1 -> {
                                    onShowTopBar()
                                    true
                                }
                                Key.DirectionUp -> {
                                    if (!isCursorModeEnabled && activeWebView.scrollY <= 2) {
                                        onShowTopBar()
                                        true
                                    } else {
                                        false
                                    }
                                }
                                else -> false
                            }
                        } else {
                            false
                        }
                    }
            )
        }

        customFullscreenView?.let { fsView ->
            AndroidView(
                factory = { fsView },
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
                    .testTag("fullscreen_html5_video")
            )
        }

        if (isCursorModeEnabled && !isTopBarVisible && !hasModalOpen && !isInPictureInPictureMode && customFullscreenView == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("virtual_cursor_overlay")
                    .focusRequester(cursorFocusRequester)
                    .focusable()
                    .onPreviewKeyEvent { event ->
                        when (event.key) {
                            Key.DirectionUp, Key.DirectionDown, Key.DirectionLeft, Key.DirectionRight -> {
                                if (event.type == KeyEventType.KeyDown) startHold(event.key)
                                else if (event.type == KeyEventType.KeyUp) stopHold(event.key)
                                true
                            }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                if (event.type == KeyEventType.KeyDown) dispatchClick(cursorX, cursorY)
                                true
                            }
                            Key.Menu, Key.Bookmark, Key.F1 -> {
                                if (event.type == KeyEventType.KeyDown) onShowTopBar()
                                true
                            }
                            Key.Back, Key.Escape -> {
                                if (event.type == KeyEventType.KeyDown) onToggleCursorMode()
                                true
                            }
                            else -> false
                        }
                    }
            ) {
                var clicking by remember(lastClickTime) { mutableStateOf(false) }
                LaunchedEffect(lastClickTime) {
                    if (lastClickTime > 0L) {
                        clicking = true
                        delay(180)
                        clicking = false
                    }
                }
                val scale by animateFloatAsState(if (clicking) 0.82f else 1f, label = "cursorClick")

                Canvas(
                    modifier = Modifier
                        .offset { IntOffset(cursorX.roundToInt(), cursorY.roundToInt()) }
                        .size(34.dp)
                ) {
                    if (clicking) {
                        drawCircle(
                            color = ElectricCyan.copy(alpha = 0.45f),
                            radius = 16.dp.toPx(),
                            center = Offset(2.dp.toPx(), 2.dp.toPx()),
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                    }
                    val arrow = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(0f, 24.dp.toPx() * scale)
                        lineTo(7.dp.toPx() * scale, 18.dp.toPx() * scale)
                        lineTo(12.dp.toPx() * scale, 27.dp.toPx() * scale)
                        lineTo(15.5.dp.toPx() * scale, 25.dp.toPx() * scale)
                        lineTo(10.5.dp.toPx() * scale, 16.dp.toPx() * scale)
                        lineTo(19.dp.toPx() * scale, 15.5.dp.toPx() * scale)
                        close()
                    }
                    drawPath(arrow, color = TheaterVoid, style = Stroke(width = 4.dp.toPx()))
                    drawPath(arrow, color = ElectricCyan)
                }

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(20.dp)
                        .background(TheaterSurfaceGlass, RoundedCornerShape(12.dp))
                        .border(1.dp, SubtleBorder, RoundedCornerShape(12.dp))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(ElectricCyan, RoundedCornerShape(5.dp))
                    )
                    Text(
                        text = "Cursor Mode • D-Pad Move • OK Click • Back Exit",
                        color = CrispWhite
                    )
                }
            }
        }
    }
}
