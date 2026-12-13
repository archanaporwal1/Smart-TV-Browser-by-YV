package com.example.ui.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.net.http.SslError
import android.os.Build
import android.os.Message
import android.os.SystemClock
import android.view.InputDevice
import android.view.KeyEvent as AndroidKeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.RenderProcessGoneDetail
import android.webkit.SafeBrowsingResponse
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean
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
import com.example.data.model.AdBlockLevel
import com.example.data.model.BrowserTab
import com.example.data.model.KidsAllowlist
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.UserAgentMode
import com.example.data.model.WebLoadFailure
import com.example.data.model.WebSafetyAlert
import java.util.concurrent.atomic.AtomicReference
import com.example.ui.components.TvClickButton
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.TheaterSurface
import com.example.ui.theme.TheaterSurfaceElevated
import com.example.ui.theme.TheaterSurfaceGlass
import com.example.ui.theme.TheaterVoid
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

sealed interface TabWebCommand {
    data class LoadUrl(val tabId: String, val url: String) : TabWebCommand
    data class GoBack(val tabId: String) : TabWebCommand
    data class GoForward(val tabId: String) : TabWebCommand
    data class Reload(val tabId: String) : TabWebCommand
    data class Stop(val tabId: String) : TabWebCommand
    data class ZoomTo(val tabId: String, val percent: Int) : TabWebCommand
    data class ScrollToTop(val tabId: String) : TabWebCommand
    data class FindInPage(val tabId: String, val query: String) : TabWebCommand
    data class FindNext(val tabId: String, val forward: Boolean) : TabWebCommand
    data class ClearFind(val tabId: String) : TabWebCommand
    data class ProceedPendingSsl(val tabId: String) : TabWebCommand
    data class CancelPendingSsl(val tabId: String) : TabWebCommand
    data class PlayYouTubeGuest(val tabId: String, val videoId: String) : TabWebCommand
    data class ToggleVideoPlayPause(val tabId: String) : TabWebCommand
    data class SyncSettingsAndReload(
        val tabId: String,
        val userAgentMode: UserAgentMode,
        val secureModeEnabled: Boolean,
        val adBlockerEnabled: Boolean
    ) : TabWebCommand
    data class ApplyWebDarkFilter(val tabId: String, val enabled: Boolean) : TabWebCommand
    data class CloseTab(val tabId: String) : TabWebCommand
    data class WipeIncognitoData(val tabIds: List<String>) : TabWebCommand
    data object ClearAllWebCache : TabWebCommand
}

/**
 * WebView subclass that cooperates with TV D-pad and virtual cursor navigation
 * so HTML search inputs never trap directional keys.
 */
private class TvAwareWebView(context: android.content.Context) : WebView(context) {
    var cursorActive: Boolean = false
    var keyEventInterceptor: ((AndroidKeyEvent) -> Boolean)? = null
    var onDpadDownInPage: ((WebView) -> Unit)? = null

    override fun dispatchKeyEvent(event: AndroidKeyEvent): Boolean {
        if (keyEventInterceptor?.invoke(event) == true) {
            return true
        }
        val handled = super.dispatchKeyEvent(event)
        if (!cursorActive &&
            event.action == AndroidKeyEvent.ACTION_DOWN &&
            event.keyCode == AndroidKeyEvent.KEYCODE_DPAD_DOWN
        ) {
            onDpadDownInPage?.invoke(this)
        }
        return handled
    }
}

private class YvMediaBridge(
    private val onVideoPlayingChanged: (Boolean) -> Unit,
    private val onDomFullscreenChanged: (Boolean) -> Unit,
    private val onYouTubeSignInGate: (String) -> Unit
) {
    @JavascriptInterface
    fun notifyVideoState(isPlaying: Boolean) {
        onVideoPlayingChanged(isPlaying)
    }

    @JavascriptInterface
    fun notifyFullscreen(isFullscreen: Boolean) {
        onDomFullscreenChanged(isFullscreen)
    }

    @JavascriptInterface
    fun notifyYouTubeSignInGate(videoId: String) {
        onYouTubeSignInGate(videoId)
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

private const val YOUTUBE_GUEST_PLAYBACK_JS = """
(function() {
  try {
    var host = (location.hostname || '').toLowerCase();
    if (host.indexOf('youtube.com') === -1 && host.indexOf('youtu.be') === -1) return;
    if (host.indexOf('youtube-nocookie.com') !== -1) return;

    function getVideoId() {
      try {
        var u = new URL(location.href);
        var v = u.searchParams.get('v');
        if (v) return v;
        var parts = (u.pathname || '').split('/').filter(Boolean);
        if (parts.length >= 2 && (parts[0] === 'shorts' || parts[0] === 'live' || parts[0] === 'embed' || parts[0] === 'v')) {
          return parts[1];
        }
      } catch(e) {}
      return '';
    }

    function dismissOptionalPromos() {
      try {
        var promos = document.querySelectorAll('ytd-mealbar-promo-renderer, ytm-mealbar-promo-renderer');
        promos.forEach(function(p) {
          var dismiss = p.querySelector('#dismiss-button button, button[aria-label*="No thanks" i], button[aria-label*="Dismiss" i], button[aria-label*="Not now" i]');
          if (dismiss) dismiss.click();
          else p.style.display = 'none';
        });
        var dialogs = document.querySelectorAll('tp-yt-paper-dialog, ytd-popup-container tp-yt-iron-overlay-backdrop');
        dialogs.forEach(function(d) {
          var txt = (d.innerText || '').toLowerCase();
          if (txt.indexOf('sign in') !== -1 && (txt.indexOf('no thanks') !== -1 || txt.indexOf('not now') !== -1 || txt.indexOf('skip') !== -1)) {
            var btn = d.querySelector('#dismiss-button button, button[aria-label*="No thanks" i], button[aria-label*="Not now" i], button[aria-label*="Cancel" i]');
            if (btn) btn.click();
            else d.style.display = 'none';
          }
        });
      } catch(e) {}
    }

    function checkSignInPlaybackBlock() {
      try {
        var vid = getVideoId();
        if (!vid) return;
        if (window.__yvGuestGateSignaledFor === vid) return;
        var playingVideo = document.querySelector('video');
        if (playingVideo && !playingVideo.paused && playingVideo.readyState >= 2) return;

        var selectors = [
          '#player-error-message-container',
          'yt-player-error-message-renderer',
          'ytd-enforcement-message-view-model',
          '.ytp-error-content',
          '.ytp-error',
          'ytm-player-error-message-renderer'
        ];
        for (var i = 0; i < selectors.length; i++) {
          var nodes = document.querySelectorAll(selectors[i]);
          for (var j = 0; j < nodes.length; j++) {
            var el = nodes[j];
            if (!el || el.offsetParent === null) continue;
            var msg = (el.innerText || '').toLowerCase();
            if (msg.indexOf('sign in') !== -1 ||
                msg.indexOf('not a bot') !== -1 ||
                msg.indexOf('confirm your age') !== -1) {
              window.__yvGuestGateSignaledFor = vid;
              if (window.YvMedia && window.YvMedia.notifyYouTubeSignInGate) {
                window.YvMedia.notifyYouTubeSignInGate(vid);
              }
              return;
            }
          }
        }
      } catch(e) {}
    }

    dismissOptionalPromos();
    checkSignInPlaybackBlock();
    if (!window.__yvYtGuestTimer) {
      window.__yvYtGuestTimer = setInterval(function() {
        dismissOptionalPromos();
        checkSignInPlaybackBlock();
      }, 900);
    }
  } catch (e) {}
})();
"""

private fun buildYouTubeGuestHtml(videoId: String): String {
    val safeId = videoId.replace(Regex("[^A-Za-z0-9_-]"), "")
    return """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no">
          <title>YouTube Guest Player</title>
          <style>
            html, body {
              margin: 0;
              padding: 0;
              width: 100%;
              height: 100%;
              background: #06090F;
              overflow: hidden;
              font-family: sans-serif;
            }
            iframe {
              position: absolute;
              top: 0;
              left: 0;
              width: 100%;
              height: 100%;
              border: 0;
            }
          </style>
        </head>
        <body>
          <iframe
            src="https://www.youtube-nocookie.com/embed/$safeId?autoplay=1&playsinline=1&rel=0&modestbranding=1&origin=https://www.youtube-nocookie.com"
            allow="autoplay; fullscreen; encrypted-media; picture-in-picture"
            allowfullscreen
            referrerpolicy="strict-origin-when-cross-origin">
          </iframe>
        </body>
        </html>
    """.trimIndent()
}

@OptIn(ExperimentalTvMaterial3Api::class)
@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun MultiTabWebViewStage(
    tabs: List<BrowserTab>,
    activeTabId: String,
    adBlockerEngine: AdBlockerEngine,
    adBlockerEnabled: Boolean,
    adBlockLevel: AdBlockLevel,
    cookieBannerBlockEnabled: Boolean,
    webDarkFilterEnabled: Boolean,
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
    onAdBlocked: (tabId: String, blockedHost: String) -> Unit,
    onPopupBlocked: (String) -> Unit,
    onKidsBlockedUrl: (String) -> Unit,
    onFindResultsUpdated: (tabId: String, activeOrdinal: Int, totalMatches: Int) -> Unit,
    onWebSafetyAlert: (WebSafetyAlert) -> Unit,
    onWebLoadFailure: (WebLoadFailure) -> Unit,
    onRendererRecovered: (tabId: String, url: String) -> Unit,
    onLinkLongPressed: (url: String, label: String) -> Unit,
    onYouTubeSignInGate: (tabId: String, videoId: String) -> Unit,
    onDownloadRequested: (url: String, userAgent: String, contentDisposition: String, mimeType: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val adBlockAtomic = remember { AtomicBoolean(adBlockerEnabled) }
    val adBlockLevelAtomic = remember { AtomicReference(adBlockLevel) }
    val cookieBannerAtomic = remember { AtomicBoolean(cookieBannerBlockEnabled) }
    val webDarkAtomic = remember { AtomicBoolean(webDarkFilterEnabled) }
    val secureAtomic = remember { AtomicBoolean(secureModeEnabled) }
    val kidsAtomic = remember { AtomicBoolean(kidsModeEnabled) }
    SideEffect {
        adBlockAtomic.set(adBlockerEnabled)
        adBlockLevelAtomic.set(adBlockLevel)
        cookieBannerAtomic.set(cookieBannerBlockEnabled)
        webDarkAtomic.set(webDarkFilterEnabled)
        secureAtomic.set(secureModeEnabled)
        kidsAtomic.set(kidsModeEnabled)
    }

    val currentUa by rememberUpdatedState(userAgentMode)
    val currentTabs by rememberUpdatedState(tabs)

    val webViewPool = remember { mutableStateMapOf<String, WebView>() }
    val pageHosts = remember { ConcurrentHashMap<String, String>() }
    val guestVideoUrls = remember { mutableStateMapOf<String, String>() }
    val pendingSslHandlers = remember { mutableMapOf<String, SslErrorHandler>() }

    var customFullscreenView by remember { mutableStateOf<View?>(null) }
    var customFullscreenCallback by remember { mutableStateOf<WebChromeClient.CustomViewCallback?>(null) }
    var isNativeCustomFullscreen by remember { mutableStateOf(false) }
    var webViewInitError by remember { mutableStateOf<String?>(null) }

    var containerWidthPx by remember { mutableIntStateOf(1920) }
    var containerHeightPx by remember { mutableIntStateOf(1080) }
    var cursorX by remember { mutableFloatStateOf(960f) }
    var cursorY by remember { mutableFloatStateOf(540f) }
    var cursorInitialized by remember { mutableStateOf(false) }
    var lastClickTime by remember { mutableLongStateOf(0L) }

    val cursorFocusRequester = remember { FocusRequester() }
    val webFocusRequester = remember { FocusRequester() }

    fun prepareSafeUrl(rawUrl: String): String {
        val secure = secureAtomic.get()
        val upgraded = SmartOmniboxResolver.upgradeToHttpsIfNeeded(rawUrl, secure)
        return adBlockerEngine.stripTrackingParams(upgraded, secure)
    }

    fun sslErrorLabel(error: SslError?): String {
        return when (error?.primaryError) {
            SslError.SSL_EXPIRED -> "The website's security certificate has expired."
            SslError.SSL_IDMISMATCH -> "The security certificate does not match this website's address."
            SslError.SSL_NOTYETVALID -> "The website's security certificate is not yet valid."
            SslError.SSL_UNTRUSTED -> "The certificate authority is not trusted by this device."
            SslError.SSL_DATE_INVALID -> "The certificate date is invalid."
            else -> "The website presented an invalid SSL/TLS security certificate."
        }
    }

    fun createWebViewForTab(tab: BrowserTab): WebView? {
        return runCatching {
            TvAwareWebView(context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
                )
                setLayerType(View.LAYER_TYPE_HARDWARE, null)
                isFocusable = true
                isFocusableInTouchMode = true

                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    useWideViewPort = true
                    loadWithOverviewMode = true
                    builtInZoomControls = true
                    displayZoomControls = false
                    setSupportZoom(true)
                    textZoom = tab.zoomPercent.coerceIn(60, 200)
                    javaScriptCanOpenWindowsAutomatically = false
                    setSupportMultipleWindows(true)
                    mediaPlaybackRequiresUserGesture = false
                    allowFileAccess = false
                    allowContentAccess = false
                    safeBrowsingEnabled = true
                    mixedContentMode = if (secureAtomic.get()) {
                        WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    } else {
                        WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                    }
                    userAgentString = currentUa.userAgentString
                    if (tab.isIncognito) {
                        cacheMode = WebSettings.LOAD_NO_CACHE
                    }
                }

                runCatching {
                    val cookieManager = CookieManager.getInstance()
                    cookieManager.setAcceptCookie(true)
                    val initialHost = SmartOmniboxResolver.extractHost(tab.url)
                    cookieManager.setAcceptThirdPartyCookies(
                        this,
                        !secureAtomic.get() || AdBlockerEngine.isMediaStreamingHost(initialHost)
                    )
                    if (initialHost == "youtube.com" || initialHost.endsWith(".youtube.com")) {
                        val existing = cookieManager.getCookie("https://www.youtube.com").orEmpty()
                        if (!existing.contains("CONSENT=")) {
                            cookieManager.setCookie(
                                "https://www.youtube.com",
                                "CONSENT=YES+cb.20210328-17-p0.en+FX+667; Path=/; Secure"
                            )
                        }
                    }
                }

            setFindListener { activeMatchOrdinal, numberOfMatches, isDoneCounting ->
                if (isDoneCounting) {
                    val currentDisplay = if (numberOfMatches > 0) activeMatchOrdinal + 1 else 0
                    post { onFindResultsUpdated(tab.id, currentDisplay, numberOfMatches) }
                }
            }

            setOnLongClickListener { view ->
                val wv = view as? WebView ?: return@setOnLongClickListener false
                val hit = wv.hitTestResult
                val extra = hit.extra.orEmpty()
                if ((hit.type == WebView.HitTestResult.SRC_ANCHOR_TYPE ||
                        hit.type == WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) &&
                    (extra.startsWith("http://", true) || extra.startsWith("https://", true))
                ) {
                    post { onLinkLongPressed(extra, "") }
                    true
                } else {
                    false
                }
            }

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
                    },
                    onYouTubeSignInGate = { videoId ->
                        if (videoId.isNotBlank()) {
                            post { onYouTubeSignInGate(tab.id, videoId) }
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

            fun resolveEffectiveTabUrl(tabId: String, rawUrl: String?): String {
                val trimmed = rawUrl.orEmpty().trim()
                val guestWatchUrl = guestVideoUrls[tabId]
                if (!guestWatchUrl.isNullOrBlank() &&
                    (trimmed.isBlank() ||
                        trimmed.startsWith("about:", ignoreCase = true) ||
                        trimmed.startsWith("https://www.youtube-nocookie.com", ignoreCase = true))
                ) {
                    return guestWatchUrl
                }
                return trimmed
            }

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    val raw = url.orEmpty().trim()
                    if (raw.isNotBlank() &&
                        !raw.startsWith("about:", ignoreCase = true) &&
                        !raw.startsWith("https://www.youtube-nocookie.com", ignoreCase = true)
                    ) {
                        guestVideoUrls.remove(tab.id)
                    }
                    val safeUrl = resolveEffectiveTabUrl(tab.id, raw)
                    if (kidsAtomic.get() &&
                        safeUrl.isNotBlank() &&
                        !safeUrl.startsWith("about:", ignoreCase = true) &&
                        !KidsAllowlist.isUrlAllowed(safeUrl)
                    ) {
                        view?.stopLoading()
                        view?.loadUrl("about:blank")
                        post { onKidsBlockedUrl(safeUrl) }
                        return
                    }
                    val host = SmartOmniboxResolver.extractHost(safeUrl)
                    pageHosts[tab.id] = host
                    val isStreaming = AdBlockerEngine.isMediaStreamingHost(host)
                    val isSecure = secureAtomic.get()
                    view?.let {
                        runCatching {
                            CookieManager.getInstance().setAcceptThirdPartyCookies(it, !isSecure || isStreaming)
                        }
                    }
                    onPageStarted(tab.id, safeUrl)
                    onHtml5VideoPlayingChanged(false)
                    if (isSecure && !isStreaming) {
                        view?.evaluateJavascript(AdBlockerEngine.ANTI_FINGERPRINTING_JS, null)
                    }
                    if (adBlockAtomic.get()) {
                        val cosmeticJs = adBlockerEngine.buildCosmeticAdHideJs(
                            pageHost = host,
                            blockCookieBanners = cookieBannerAtomic.get(),
                            strictMode = adBlockLevelAtomic.get() == AdBlockLevel.STRICT
                        )
                        if (cosmeticJs.isNotBlank()) {
                            view?.evaluateJavascript(cosmeticJs, null)
                        }
                    }
                    if (webDarkAtomic.get()) {
                        view?.evaluateJavascript(AdBlockerEngine.WEB_DARK_FILTER_JS, null)
                    }
                    val isYouTubeHost = host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"
                    if (isYouTubeHost) {
                        view?.evaluateJavascript(YOUTUBE_GUEST_PLAYBACK_JS, null)
                    }
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    val safeUrl = resolveEffectiveTabUrl(tab.id, url)
                    if (kidsAtomic.get() &&
                        safeUrl.isNotBlank() &&
                        !safeUrl.startsWith("about:", ignoreCase = true) &&
                        !KidsAllowlist.isUrlAllowed(safeUrl)
                    ) {
                        view?.stopLoading()
                        view?.loadUrl("about:blank")
                        post { onKidsBlockedUrl(safeUrl) }
                        return
                    }
                    val host = SmartOmniboxResolver.extractHost(safeUrl)
                    pageHosts[tab.id] = host
                    val isStreaming = AdBlockerEngine.isMediaStreamingHost(host)
                    if (secureAtomic.get() && !isStreaming) {
                        view?.evaluateJavascript(AdBlockerEngine.ANTI_FINGERPRINTING_JS, null)
                    }
                    if (adBlockAtomic.get()) {
                        val cosmeticJs = adBlockerEngine.buildCosmeticAdHideJs(
                            pageHost = host,
                            blockCookieBanners = cookieBannerAtomic.get(),
                            strictMode = adBlockLevelAtomic.get() == AdBlockLevel.STRICT
                        )
                        if (cosmeticJs.isNotBlank()) {
                            view?.evaluateJavascript(cosmeticJs, null)
                        }
                    }
                    if (webDarkAtomic.get()) {
                        view?.evaluateJavascript(AdBlockerEngine.WEB_DARK_FILTER_JS, null)
                    } else {
                        view?.evaluateJavascript(AdBlockerEngine.WEB_DARK_FILTER_REMOVE_JS, null)
                    }
                    view?.evaluateJavascript(HTML5_VIDEO_OBSERVER_JS, null)
                    val isYouTubeHost = host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"
                    if (isYouTubeHost) {
                        view?.evaluateJavascript(YOUTUBE_GUEST_PLAYBACK_JS, null)
                    }
                    onPageFinished(
                        tab.id,
                        safeUrl,
                        view?.title.orEmpty(),
                        view?.canGoBack() == true,
                        view?.canGoForward() == true
                    )
                }

                override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
                    super.doUpdateVisitedHistory(view, url, isReload)
                    val safeUrl = resolveEffectiveTabUrl(tab.id, url)
                    if (safeUrl.isBlank() || safeUrl.startsWith("about:", ignoreCase = true)) return
                    if (kidsAtomic.get() && !KidsAllowlist.isUrlAllowed(safeUrl)) {
                        view?.stopLoading()
                        view?.loadUrl("about:blank")
                        post { onKidsBlockedUrl(safeUrl) }
                        return
                    }
                    val host = SmartOmniboxResolver.extractHost(safeUrl)
                    pageHosts[tab.id] = host
                    val isYouTubeHost = host == "youtube.com" || host.endsWith(".youtube.com") || host == "youtu.be"
                    if (isYouTubeHost) {
                        view?.evaluateJavascript(YOUTUBE_GUEST_PLAYBACK_JS, null)
                    }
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
                    if (!rawUrl.startsWith("http://", ignoreCase = true) && !rawUrl.startsWith("https://", ignoreCase = true)) {
                        return true
                    }
                    val targetHost = SmartOmniboxResolver.extractHost(rawUrl)
                    val isForcedLoginRedirect = (targetHost == "accounts.google.com" || targetHost == "accounts.youtube.com") &&
                        request != null && (request.isRedirect || !request.hasGesture())
                    if (isForcedLoginRedirect) {
                        val currentVid = SmartOmniboxResolver.extractYouTubeVideoId(view?.url ?: tab.url)
                        if (!currentVid.isNullOrBlank()) {
                            post { onYouTubeSignInGate(tab.id, currentVid) }
                            return true
                        }
                    }
                    if (kidsAtomic.get() && !KidsAllowlist.isUrlAllowed(rawUrl)) {
                        if (request?.isForMainFrame == true) {
                            post { onKidsBlockedUrl(rawUrl) }
                        }
                        return true
                    }
                    if (request?.isForMainFrame == true) {
                        val sanitized = prepareSafeUrl(rawUrl)
                        if (sanitized != rawUrl) {
                            view?.loadUrl(sanitized)
                            return true
                        }
                    }
                    return false
                }

                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?
                ): WebResourceResponse? {
                    val reqUrl = request?.url?.toString()
                    val host = pageHosts[tab.id].orEmpty()
                    val matchedBlockedHost = adBlockerEngine.findBlockedHost(reqUrl, host, adBlockAtomic.get())
                    if (matchedBlockedHost != null) {
                        post { onAdBlocked(tab.id, matchedBlockedHost) }
                        return adBlockerEngine.createEmptyResponse()
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?
                ) {
                    if (handler == null) return
                    pendingSslHandlers.remove(tab.id)?.cancel()
                    pendingSslHandlers[tab.id] = handler
                    val failingUrl = error?.url?.ifBlank { view?.url.orEmpty() } ?: view?.url.orEmpty()
                    post {
                        onWebSafetyAlert(
                            WebSafetyAlert(
                                tabId = tab.id,
                                url = failingUrl,
                                reason = sslErrorLabel(error),
                                isSslWarning = true,
                                allowUnsafeProceed = !secureAtomic.get()
                            )
                        )
                    }
                }

                override fun onSafeBrowsingHit(
                    view: WebView?,
                    request: WebResourceRequest?,
                    threatType: Int,
                    callback: SafeBrowsingResponse?
                ) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        callback?.backToSafety(true)
                    }
                    val target = request?.url?.toString().orEmpty()
                    post {
                        onWebSafetyAlert(
                            WebSafetyAlert(
                                tabId = tab.id,
                                url = target,
                                reason = "Blocked by Safe Browsing protection (threat code $threatType).",
                                isSslWarning = false,
                                allowUnsafeProceed = false
                            )
                        )
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?
                ) {
                    if (request?.isForMainFrame == true) {
                        val desc = error?.description?.toString().orEmpty()
                        if (!desc.contains("ERR_ABORTED", ignoreCase = true)) {
                            val failingUrl = request.url?.toString().orEmpty()
                            val cleanDesc = desc.ifBlank { "Unable to reach website" }
                            post {
                                onWebLoadFailure(
                                    WebLoadFailure(
                                        tabId = tab.id,
                                        url = failingUrl,
                                        description = cleanDesc
                                    )
                                )
                            }
                        }
                    }
                }

                override fun onRenderProcessGone(
                    view: WebView?,
                    detail: RenderProcessGoneDetail?
                ): Boolean {
                    val lastUrl = view?.url ?: tab.url
                    webViewPool.remove(tab.id)?.let { dead ->
                        (dead.parent as? ViewGroup)?.removeView(dead)
                        runCatching { dead.destroy() }
                    }
                    pendingSslHandlers.remove(tab.id)?.cancel()
                    post { onRendererRecovered(tab.id, lastUrl) }
                    return true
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
                    if (adBlockAtomic.get()) {
                        onPopupBlocked(hitUrl)
                        return false
                    }
                    if (hitUrl.startsWith("http")) {
                        val safe = prepareSafeUrl(hitUrl)
                        if (kidsAtomic.get() && !KidsAllowlist.isUrlAllowed(safe)) {
                            onKidsBlockedUrl(safe)
                        } else {
                            view?.loadUrl(safe)
                        }
                    }
                    return false
                }
            }

            if (tab.url.isNotBlank()) {
                loadUrl(prepareSafeUrl(tab.url))
            }
        }
        }.onFailure { err ->
            webViewInitError = err.localizedMessage ?: "Android System WebView is unavailable or updating."
        }.getOrNull()
    }

    val activeTab = tabs.firstOrNull { it.id == activeTabId } ?: tabs.firstOrNull()
    val activeWebView = activeTab?.let { tab ->
        webViewPool[tab.id] ?: if (webViewInitError == null) {
            createWebViewForTab(tab)?.also { webViewPool[tab.id] = it }
        } else {
            null
        }
    }

    LaunchedEffect(
        userAgentMode,
        secureModeEnabled,
        webDarkFilterEnabled,
        adBlockerEnabled,
        adBlockLevel,
        cookieBannerBlockEnabled
    ) {
        val filterJs = if (webDarkFilterEnabled) {
            AdBlockerEngine.WEB_DARK_FILTER_JS
        } else {
            AdBlockerEngine.WEB_DARK_FILTER_REMOVE_JS
        }
        webViewPool.values.forEach { wv ->
            runCatching {
                if (wv.settings.userAgentString != userAgentMode.userAgentString) {
                    wv.settings.userAgentString = userAgentMode.userAgentString
                }
                wv.settings.mixedContentMode = if (secureModeEnabled) {
                    WebSettings.MIXED_CONTENT_NEVER_ALLOW
                } else {
                    WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                }
                val host = SmartOmniboxResolver.extractHost(wv.url)
                val isStreaming = AdBlockerEngine.isMediaStreamingHost(host)
                CookieManager.getInstance().setAcceptThirdPartyCookies(wv, !secureModeEnabled || isStreaming)
                wv.evaluateJavascript(filterJs, null)
                val cosmeticJs = if (adBlockerEnabled) {
                    adBlockerEngine.buildCosmeticAdHideJs(
                        pageHost = host,
                        blockCookieBanners = cookieBannerBlockEnabled,
                        strictMode = adBlockLevel == AdBlockLevel.STRICT
                    ).ifBlank { AdBlockerEngine.COSMETIC_AD_HIDE_REMOVE_JS }
                } else {
                    AdBlockerEngine.COSMETIC_AD_HIDE_REMOVE_JS
                }
                wv.evaluateJavascript(cosmeticJs, null)
            }
        }
    }

    LaunchedEffect(webCommands) {
        webCommands.collect { cmd ->
            when (cmd) {
                is TabWebCommand.LoadUrl -> {
                    guestVideoUrls.remove(cmd.tabId)
                    val tab = currentTabs.firstOrNull { it.id == cmd.tabId } ?: BrowserTab(id = cmd.tabId, url = cmd.url)
                    val wv = webViewPool[cmd.tabId] ?: createWebViewForTab(tab)?.also {
                        webViewInitError = null
                        webViewPool[cmd.tabId] = it
                    }
                    val safeUrl = prepareSafeUrl(cmd.url)
                    if (kidsAtomic.get() && !KidsAllowlist.isUrlAllowed(safeUrl)) {
                        onKidsBlockedUrl(safeUrl)
                    } else {
                        wv?.loadUrl(safeUrl)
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
                is TabWebCommand.ZoomTo -> {
                    webViewPool[cmd.tabId]?.let { wv ->
                        wv.settings.textZoom = cmd.percent.coerceIn(60, 200)
                    }
                }
                is TabWebCommand.ScrollToTop -> {
                    webViewPool[cmd.tabId]?.scrollTo(0, 0)
                }
                is TabWebCommand.FindInPage -> {
                    val wv = webViewPool[cmd.tabId]
                    if (cmd.query.isBlank()) {
                        wv?.clearMatches()
                    } else {
                        wv?.findAllAsync(cmd.query)
                    }
                }
                is TabWebCommand.FindNext -> {
                    webViewPool[cmd.tabId]?.findNext(cmd.forward)
                }
                is TabWebCommand.ClearFind -> {
                    webViewPool[cmd.tabId]?.clearMatches()
                }
                is TabWebCommand.ProceedPendingSsl -> {
                    pendingSslHandlers.remove(cmd.tabId)?.proceed()
                }
                is TabWebCommand.CancelPendingSsl -> {
                    pendingSslHandlers.remove(cmd.tabId)?.cancel()
                }
                is TabWebCommand.PlayYouTubeGuest -> {
                    val wv = webViewPool[cmd.tabId]
                    if (wv != null) {
                        val watchUrl = "https://www.youtube.com/watch?v=${cmd.videoId}"
                        guestVideoUrls[cmd.tabId] = watchUrl
                        runCatching { CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true) }
                        wv.loadDataWithBaseURL(
                            "https://www.youtube-nocookie.com/",
                            buildYouTubeGuestHtml(cmd.videoId),
                            "text/html",
                            "utf-8",
                            watchUrl
                        )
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
                is TabWebCommand.SyncSettingsAndReload -> {
                    adBlockAtomic.set(cmd.adBlockerEnabled)
                    secureAtomic.set(cmd.secureModeEnabled)
                    webViewPool[cmd.tabId]?.let { wv ->
                        runCatching {
                            if (wv.settings.userAgentString != cmd.userAgentMode.userAgentString) {
                                wv.settings.userAgentString = cmd.userAgentMode.userAgentString
                            }
                            wv.settings.mixedContentMode = if (cmd.secureModeEnabled) {
                                WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            } else {
                                WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            }
                            val isStreaming = AdBlockerEngine.isMediaStreamingHost(
                                SmartOmniboxResolver.extractHost(wv.url)
                            )
                            CookieManager.getInstance().setAcceptThirdPartyCookies(
                                wv,
                                !cmd.secureModeEnabled || isStreaming
                            )
                        }
                        wv.reload()
                    }
                }
                is TabWebCommand.ApplyWebDarkFilter -> {
                    webDarkAtomic.set(cmd.enabled)
                    val js = if (cmd.enabled) {
                        AdBlockerEngine.WEB_DARK_FILTER_JS
                    } else {
                        AdBlockerEngine.WEB_DARK_FILTER_REMOVE_JS
                    }
                    webViewPool[cmd.tabId]?.evaluateJavascript(js, null)
                }
                is TabWebCommand.CloseTab -> {
                    val wasIncognito = currentTabs.firstOrNull { it.id == cmd.tabId }?.isIncognito == true
                    pendingSslHandlers.remove(cmd.tabId)?.cancel()
                    webViewPool.remove(cmd.tabId)?.let { wv ->
                        runCatching {
                            (wv.parent as? ViewGroup)?.removeView(wv)
                            wv.stopLoading()
                            if (wasIncognito) {
                                wv.clearCache(true)
                                wv.clearFormData()
                                wv.clearHistory()
                            }
                            wv.destroy()
                        }
                    }
                    pageHosts.remove(cmd.tabId)
                    guestVideoUrls.remove(cmd.tabId)
                }
                is TabWebCommand.WipeIncognitoData -> {
                    val incognitoIds = (cmd.tabIds + currentTabs.filter { it.isIncognito }.map { it.id }).distinct()
                    incognitoIds.forEach { id ->
                        pendingSslHandlers.remove(id)?.cancel()
                        webViewPool.remove(id)?.let { wv ->
                            runCatching {
                                (wv.parent as? ViewGroup)?.removeView(wv)
                                wv.stopLoading()
                                wv.clearCache(true)
                                wv.clearFormData()
                                wv.clearHistory()
                                wv.destroy()
                            }
                        }
                        pageHosts.remove(id)
                        guestVideoUrls.remove(id)
                    }
                    runCatching {
                        CookieManager.getInstance().removeSessionCookies(null)
                        CookieManager.getInstance().flush()
                    }
                    runCatching { WebStorage.getInstance().deleteAllData() }
                }
                TabWebCommand.ClearAllWebCache -> {
                    webViewPool.values.forEach { wv ->
                        runCatching {
                            wv.clearCache(true)
                            wv.clearFormData()
                        }
                    }
                    runCatching {
                        CookieManager.getInstance().removeAllCookies(null)
                        CookieManager.getInstance().flush()
                    }
                    runCatching { WebStorage.getInstance().deleteAllData() }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            pendingSslHandlers.values.forEach { runCatching { it.cancel() } }
            pendingSslHandlers.clear()
            runCatching { customFullscreenCallback?.onCustomViewHidden() }
            onFullscreenVideoChanged(false)
            onHtml5VideoPlayingChanged(false)
            webViewPool.values.forEach { wv ->
                runCatching {
                    (wv.parent as? ViewGroup)?.removeView(wv)
                    wv.stopLoading()
                    wv.destroy()
                }
            }
            webViewPool.clear()
            pageHosts.clear()
            guestVideoUrls.clear()
        }
    }

    LaunchedEffect(isCursorModeEnabled, isTopBarVisible, hasModalOpen, activeTabId, isInPictureInPictureMode, activeWebView) {
        if (isInPictureInPictureMode) return@LaunchedEffect
        if (isCursorModeEnabled && !isTopBarVisible && !hasModalOpen) {
            runCatching { cursorFocusRequester.requestFocus() }
        } else if (!isCursorModeEnabled && !isTopBarVisible && !hasModalOpen) {
            runCatching { webFocusRequester.requestFocus() }
            activeWebView?.post { runCatching { activeWebView.requestFocus() } }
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
            isCursorModeEnabled -> onToggleCursorMode()
            activeWebView?.canGoBack() == true -> activeWebView.goBack()
            else -> onExitBrowserToHub()
        }
    }

    var activeDirectionKey by remember { mutableStateOf<Key?>(null) }
    var repeatJob by remember { mutableStateOf<Job?>(null) }
    var centerLongPressFired by remember { mutableStateOf(false) }
    var showCursorHint by remember { mutableStateOf(false) }
    val edgeThresholdPx = with(density) { 48.dp.toPx() }

    val currentCursorEnabled by rememberUpdatedState(isCursorModeEnabled)
    val currentTopBarVisible by rememberUpdatedState(isTopBarVisible)
    val currentModalOpen by rememberUpdatedState(hasModalOpen)
    val currentFullscreenView by rememberUpdatedState(customFullscreenView)

    LaunchedEffect(isCursorModeEnabled, isTopBarVisible, hasModalOpen) {
        if (isCursorModeEnabled && !isTopBarVisible && !hasModalOpen) {
            showCursorHint = true
            delay(3500)
            showCursorHint = false
        } else {
            showCursorHint = false
            activeDirectionKey = null
            repeatJob?.cancel()
            repeatJob = null
        }
    }

    fun dispatchHover(x: Float, y: Float) {
        val wv = activeWebView ?: return
        runCatching {
            val now = SystemClock.uptimeMillis()
            val hover = MotionEvent.obtain(now, now, MotionEvent.ACTION_HOVER_MOVE, x, y, 0).apply {
                source = InputDevice.SOURCE_MOUSE
            }
            try {
                wv.dispatchGenericMotionEvent(hover)
            } finally {
                hover.recycle()
            }
        }
    }

    fun stopHold(key: Key? = null) {
        if (key == null || activeDirectionKey == key) {
            activeDirectionKey = null
            repeatJob?.cancel()
            repeatJob = null
        }
    }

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
                    if (wv.canScrollVertically(-1) || wv.scrollY > 0) {
                        wv.scrollBy(0, (-speedPx * 1.6f).roundToInt())
                    } else if (cursorY <= 14f && nextY <= 8f) {
                        stopHold(Key.DirectionUp)
                        onShowTopBar()
                        return
                    }
                }
                cursorY = nextY.coerceIn(8f, (containerHeightPx - 8f).coerceAtLeast(8f))
            }
            Key.DirectionDown -> {
                val nextY = cursorY + speedPx
                if (nextY > containerHeightPx - edgeThresholdPx && wv.canScrollVertically(1)) {
                    wv.scrollBy(0, (speedPx * 1.6f).roundToInt())
                }
                cursorY = nextY.coerceIn(8f, (containerHeightPx - 8f).coerceAtLeast(8f))
            }
            else -> Unit
        }
        dispatchHover(cursorX, cursorY)
    }

    fun startHold(key: Key) {
        if (activeDirectionKey == key && repeatJob?.isActive == true) return
        repeatJob?.cancel()
        activeDirectionKey = key
        stepCursor(key, 16f)
        repeatJob = scope.launch {
            delay(150)
            var speed = 18f
            while (isActive && activeDirectionKey == key && currentCursorEnabled && !currentTopBarVisible && !currentModalOpen) {
                stepCursor(key, speed)
                speed = (speed + 3.5f).coerceAtMost(42f)
                delay(16)
            }
        }
    }

    fun dispatchClick(x: Float, y: Float) {
        val wv = activeWebView ?: return
        lastClickTime = System.currentTimeMillis()
        runCatching {
            val now = SystemClock.uptimeMillis()
            val down = MotionEvent.obtain(now, now, MotionEvent.ACTION_DOWN, x, y, 0)
            val up = MotionEvent.obtain(now, now + 45L, MotionEvent.ACTION_UP, x, y, 0)
            try {
                wv.dispatchTouchEvent(down)
                wv.dispatchTouchEvent(up)
            } finally {
                down.recycle()
                up.recycle()
            }
        }
        // Keep virtual cursor overlay focused if the tapped element is not an editable field
        wv.postDelayed({
            if (!isCursorModeEnabled || isTopBarVisible || hasModalOpen) return@postDelayed
            wv.evaluateJavascript(
                "(function(){var a=document.activeElement;if(!a)return '0';var t=(a.tagName||'').toUpperCase();return (t==='INPUT'||t==='TEXTAREA'||t==='SELECT'||a.isContentEditable)?'1':'0';})();"
            ) { result ->
                if (result != "\"1\"" && isCursorModeEnabled && !isTopBarVisible && !hasModalOpen) {
                    runCatching { cursorFocusRequester.requestFocus() }
                }
            }
        }, 120L)
    }

    fun inspectLinkAtCursor(x: Float, y: Float) {
        val wv = activeWebView ?: return
        val dpr = density.density.coerceAtLeast(1f)
        val cssX = (x / dpr).roundToInt()
        val cssY = (y / dpr).roundToInt()
        val script = """
            (function() {
              try {
                var el = document.elementFromPoint($cssX, $cssY);
                var link = el && el.closest ? el.closest('a[href]') : null;
                if (!link) return '';
                return JSON.stringify({ url: link.href || '', text: (link.innerText || link.title || '').trim().slice(0, 80) });
              } catch(e) { return ''; }
            })();
        """.trimIndent()
        wv.evaluateJavascript(script) { raw ->
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.length > 4 && cleaned != "null" && cleaned != "\"\"") {
                runCatching {
                    val unquoted = if (cleaned.startsWith("\"") && cleaned.endsWith("\"")) {
                        org.json.JSONTokener(cleaned).nextValue() as? String ?: ""
                    } else {
                        cleaned
                    }
                    if (unquoted.isNotBlank()) {
                        val obj = org.json.JSONObject(unquoted)
                        val linkUrl = obj.optString("url").trim()
                        val label = obj.optString("text").trim()
                        if (linkUrl.startsWith("http://", true) || linkUrl.startsWith("https://", true)) {
                            onLinkLongPressed(linkUrl, label)
                        }
                    }
                }
            }
        }
    }

    fun handleCursorKey(
        keyCode: Int,
        action: Int,
        repeatCount: Int,
        fromWebView: Boolean,
        isCanceled: Boolean = false
    ): Boolean {
        val isDown = action == AndroidKeyEvent.ACTION_DOWN
        val isUp = action == AndroidKeyEvent.ACTION_UP
        if (!isDown && !isUp) return false

        val composeKey = when (keyCode) {
            AndroidKeyEvent.KEYCODE_DPAD_UP -> Key.DirectionUp
            AndroidKeyEvent.KEYCODE_DPAD_DOWN -> Key.DirectionDown
            AndroidKeyEvent.KEYCODE_DPAD_LEFT -> Key.DirectionLeft
            AndroidKeyEvent.KEYCODE_DPAD_RIGHT -> Key.DirectionRight
            else -> null
        }
        if (composeKey != null) {
            if (fromWebView && isDown) {
                // Reclaim focus from HTML input/combobox and hide soft keyboard so cursor never sticks on search boxes
                activeWebView?.let { wv ->
                    wv.evaluateJavascript(
                        "(function(){var a=document.activeElement;if(!a)return;var t=(a.tagName||'').toUpperCase();var r=(a.getAttribute&&a.getAttribute('role'))||'';if(t==='INPUT'||t==='TEXTAREA'||t==='SELECT'||a.isContentEditable||r==='combobox'||r==='searchbox'){a.blur();}})();",
                        null
                    )
                    runCatching {
                        val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.hideSoftInputFromWindow(wv.windowToken, 0)
                    }
                }
                runCatching { cursorFocusRequester.requestFocus() }
            }
            if (isDown) startHold(composeKey) else stopHold(composeKey)
            return true
        }

        return when (keyCode) {
            AndroidKeyEvent.KEYCODE_DPAD_CENTER,
            AndroidKeyEvent.KEYCODE_ENTER,
            AndroidKeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (isDown) {
                    if (repeatCount == 0) {
                        centerLongPressFired = false
                    } else if (!centerLongPressFired && repeatCount >= 4) {
                        centerLongPressFired = true
                        inspectLinkAtCursor(cursorX, cursorY)
                    }
                } else if (!centerLongPressFired && !isCanceled) {
                    dispatchClick(cursorX, cursorY)
                }
                true
            }
            AndroidKeyEvent.KEYCODE_I -> {
                if (isDown) inspectLinkAtCursor(cursorX, cursorY)
                true
            }
            AndroidKeyEvent.KEYCODE_MENU,
            AndroidKeyEvent.KEYCODE_BOOKMARK,
            AndroidKeyEvent.KEYCODE_F1 -> {
                if (isDown) {
                    stopHold()
                    onShowTopBar()
                }
                true
            }
            AndroidKeyEvent.KEYCODE_BACK,
            AndroidKeyEvent.KEYCODE_ESCAPE -> {
                if (isDown) {
                    stopHold()
                } else if (isUp && !isCanceled) {
                    onToggleCursorMode()
                }
                true
            }
            else -> false
        }
    }

    LaunchedEffect(activeWebView, isCursorModeEnabled, isTopBarVisible, hasModalOpen, customFullscreenView) {
        (activeWebView as? TvAwareWebView)?.apply {
            cursorActive = isCursorModeEnabled && !isTopBarVisible && !hasModalOpen && customFullscreenView == null
            keyEventInterceptor = { ev ->
                when {
                    currentCursorEnabled && !currentTopBarVisible && !currentModalOpen && currentFullscreenView == null ->
                        handleCursorKey(
                            ev.keyCode,
                            ev.action,
                            ev.repeatCount,
                            fromWebView = true,
                            isCanceled = (ev.flags and AndroidKeyEvent.FLAG_CANCELED) != 0
                        )
                    !currentCursorEnabled && !currentTopBarVisible && !currentModalOpen && ev.action == AndroidKeyEvent.ACTION_DOWN -> {
                        when (ev.keyCode) {
                            AndroidKeyEvent.KEYCODE_MENU,
                            AndroidKeyEvent.KEYCODE_BOOKMARK,
                            AndroidKeyEvent.KEYCODE_F1 -> {
                                onShowTopBar()
                                true
                            }
                            AndroidKeyEvent.KEYCODE_DPAD_UP -> {
                                if (scrollY <= 2) {
                                    onShowTopBar()
                                    true
                                } else {
                                    false
                                }
                            }
                            else -> false
                        }
                    }
                    else -> false
                }
            }
            onDpadDownInPage = { wv ->
                wv.evaluateJavascript(
                    """
                    (function(){
                      try{
                        var ae=document.activeElement;
                        if(!ae)return;
                        var t=(ae.tagName||'').toUpperCase();
                        if(t==='INPUT'||t==='TEXTAREA'||ae.getAttribute('role')==='combobox'){
                          var r=ae.getBoundingClientRect();
                          var els=document.querySelectorAll('a[href],button,[role="link"],[role="button"],[tabindex]');
                          for(var i=0;i<els.length;i++){
                            var el=els[i],lr=el.getBoundingClientRect();
                            if(lr.width>10&&lr.height>10&&lr.top>r.bottom+4){
                              ae.blur();
                              el.focus();
                              return;
                            }
                          }
                        }
                      }catch(e){}
                    })();
                    """.trimIndent(),
                    null
                )
            }
        }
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
                    runCatching {
                        if (container.childCount != 1 || container.getChildAt(0) !== activeWebView) {
                            container.removeAllViews()
                            (activeWebView.parent as? ViewGroup)?.removeView(activeWebView)
                            container.addView(activeWebView)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("browser_webview_stage")
                    .focusRequester(webFocusRequester)
                    .onPreviewKeyEvent { event ->
                        val native = event.nativeKeyEvent
                        when {
                            isCursorModeEnabled && !isTopBarVisible && !hasModalOpen && customFullscreenView == null ->
                                handleCursorKey(
                                    native.keyCode,
                                    native.action,
                                    native.repeatCount,
                                    fromWebView = true,
                                    isCanceled = (native.flags and AndroidKeyEvent.FLAG_CANCELED) != 0
                                )
                            event.type == KeyEventType.KeyDown -> {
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
                            }
                            else -> false
                        }
                    }
            )
        } else if (webViewInitError != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 480.dp)
                    .padding(24.dp)
                    .background(TheaterSurface, RoundedCornerShape(16.dp))
                    .border(1.5.dp, CoralDanger, RoundedCornerShape(16.dp))
                    .padding(22.dp)
                    .testTag("webview_init_error_card"),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = CoralDanger, modifier = Modifier.size(32.dp))
                Text("Web Engine Unavailable", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CrispWhite)
                Text(webViewInitError.orEmpty(), fontSize = 14.sp, color = MutedSlate)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    TvClickButton(
                        onClick = {
                            webViewInitError = null
                            activeTab?.let { createWebViewForTab(it)?.also { wv -> webViewPool[it.id] = wv } }
                        },
                        containerColor = ElectricCyan,
                        contentColor = TheaterVoid,
                        focusedContainerColor = CrispWhite,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Retry", fontWeight = FontWeight.Bold)
                    }
                    TvClickButton(
                        onClick = onExitBrowserToHub,
                        containerColor = TheaterSurfaceElevated,
                        contentColor = CrispWhite,
                        focusedContainerColor = ElectricCyan,
                        focusedContentColor = TheaterVoid,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Back to Hub", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        customFullscreenView?.let { fsView ->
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
                    runCatching {
                        if (container.childCount != 1 || container.getChildAt(0) !== fsView) {
                            container.removeAllViews()
                            (fsView.parent as? ViewGroup)?.removeView(fsView)
                            container.addView(fsView)
                        }
                    }
                },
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
                        val native = event.nativeKeyEvent
                        handleCursorKey(
                            native.keyCode,
                            native.action,
                            native.repeatCount,
                            fromWebView = false,
                            isCanceled = (native.flags and AndroidKeyEvent.FLAG_CANCELED) != 0
                        )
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
                val cursorColor = ElectricCyan
                val cursorOutline = TheaterVoid
                Canvas(
                    modifier = Modifier
                        .offset { IntOffset(cursorX.roundToInt(), cursorY.roundToInt()) }
                        .size(34.dp)
                ) {
                    if (clicking) {
                        drawCircle(
                            color = cursorColor.copy(alpha = 0.45f),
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
                    drawPath(arrow, color = cursorOutline, style = Stroke(width = 4.dp.toPx()))
                    drawPath(arrow, color = cursorColor)
                }

                AnimatedVisibility(
                    visible = showCursorHint,
                    enter = fadeIn(),
                    exit = fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(16.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 520.dp)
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
                            text = "Cursor Mode • OK Tap • Push Up at top for Menu • Back Exit",
                            color = CrispWhite,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
