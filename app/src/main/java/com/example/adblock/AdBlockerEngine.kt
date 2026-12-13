package com.example.adblock

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.R
import com.example.data.model.AdBlockLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

class AdBlockerEngine(private val context: Context) {

    private val blocklistRef = AtomicReference<Set<String>>(emptySet())
    private val allowlistedHostsRef = AtomicReference<Set<String>>(emptySet())
    private val adBlockLevelRef = AtomicReference(AdBlockLevel.STANDARD)
    private val cookieBannerBlockRef = AtomicBoolean(true)

    fun updateConfig(
        level: AdBlockLevel,
        cookieBannerBlockEnabled: Boolean,
        allowlistedHosts: Set<String>
    ) {
        adBlockLevelRef.set(level)
        cookieBannerBlockRef.set(cookieBannerBlockEnabled)
        allowlistedHostsRef.set(
            allowlistedHosts.map { it.trim().lowercase().removePrefix("www.") }
                .filter { it.isNotBlank() }
                .toSet()
        )
    }

    fun isHostAllowlisted(pageHost: String?): Boolean {
        if (pageHost.isNullOrBlank()) return false
        val normalized = pageHost.trim().lowercase().removePrefix("www.")
        return isDomainInSet(normalized, allowlistedHostsRef.get())
    }

    suspend fun preload() {
        if (blocklistRef.get().isNotEmpty()) return
        withContext(Dispatchers.IO) {
            ensureLoaded()
        }
    }

    fun ensureLoaded() {
        if (blocklistRef.get().isNotEmpty()) return
        val loaded = HashSet<String>(768)
        try {
            context.resources.openRawResource(R.raw.ad_blocklist).use { inputStream ->
                BufferedReader(InputStreamReader(inputStream)).useLines { lines ->
                    lines.forEach { raw ->
                        val clean = raw.trim().lowercase()
                        if (clean.isNotEmpty() && !clean.startsWith("#")) {
                            loaded.add(clean)
                        }
                    }
                }
            }
        } catch (_: Exception) {
        }
        blocklistRef.compareAndSet(emptySet(), loaded)
    }

    fun isAdRequest(
        requestUrl: String?,
        pageHost: String,
        adBlockerEnabled: Boolean
    ): Boolean = findBlockedHost(requestUrl, pageHost, adBlockerEnabled) != null

    /**
     * Evaluates whether [requestUrl] should be blocked and returns the matched host/signature
     * for live per-tab telemetry, or null if permitted.
     */
    fun findBlockedHost(
        requestUrl: String?,
        pageHost: String,
        adBlockerEnabled: Boolean
    ): String? {
        if (!adBlockerEnabled || requestUrl.isNullOrBlank()) return null
        val normalizedPageHost = pageHost.trim().lowercase().removePrefix("www.")
        if (normalizedPageHost.isNotEmpty() && isHostAllowlisted(normalizedPageHost)) {
            return null
        }

        val parsed = try {
            Uri.parse(requestUrl)
        } catch (_: Exception) {
            return null
        }
        val requestHost = parsed.host?.lowercase()?.removePrefix("www.") ?: return null
        if (requestHost.isEmpty()) return null

        // Preserve streaming media CDN chunks (YouTube, Vimeo, etc.)
        if (requestHost == "googlevideo.com" ||
            requestHost.endsWith(".googlevideo.com") ||
            requestHost == "ytimg.com" ||
            requestHost.endsWith(".ytimg.com")
        ) {
            return null
        }

        val pathAndQuery = ((parsed.encodedPath ?: "") + "?" + (parsed.encodedQuery ?: "")).lowercase()
        val level = adBlockLevelRef.get()

        if (requestHost == normalizedPageHost) {
            if (level == AdBlockLevel.STRICT &&
                FIRST_PARTY_STRICT_TRACKER_PATHS.any { pathAndQuery.contains(it) }
            ) {
                return requestHost
            }
            return null
        }

        ensureLoaded()
        if (isDomainInSet(requestHost, blocklistRef.get())) {
            return requestHost
        }

        if (cookieBannerBlockRef.get() && isDomainInSet(requestHost, COOKIE_CONSENT_HOSTS)) {
            return requestHost
        }

        if (!isMediaStreamingHost(requestHost)) {
            if (STANDARD_AD_URL_PATTERNS.any { pathAndQuery.contains(it) }) {
                return requestHost
            }
            if (level == AdBlockLevel.STRICT &&
                (STRICT_TRACKER_HOSTS.any { requestHost == it || requestHost.endsWith(".$it") } ||
                    STRICT_AD_URL_PATTERNS.any { pathAndQuery.contains(it) })
            ) {
                return requestHost
            }
        }

        return null
    }

    /**
     * Used by the on-device VpnService DNS firewall to decide whether to sinkhole a DNS query.
     */
    fun shouldBlockDnsDomain(rawDomain: String): Boolean {
        val clean = rawDomain.trim().trimEnd('.').lowercase().removePrefix("www.")
        if (clean.isEmpty() || isMediaStreamingHost(clean) || isHostAllowlisted(clean)) return false
        ensureLoaded()
        if (isDomainInSet(clean, blocklistRef.get())) return true
        if (cookieBannerBlockRef.get() && isDomainInSet(clean, COOKIE_CONSENT_HOSTS)) return true
        if (adBlockLevelRef.get() == AdBlockLevel.STRICT && isDomainInSet(clean, STRICT_TRACKER_HOSTS)) {
            return true
        }
        return false
    }

    private fun isDomainInSet(host: String, domains: Set<String>): Boolean {
        if (domains.isEmpty() || host.isEmpty()) return false
        if (host in domains) return true
        var idx = host.indexOf('.')
        while (idx != -1 && idx < host.length - 1) {
            val parent = host.substring(idx + 1)
            if (parent in domains) return true
            idx = host.indexOf('.', idx + 1)
        }
        return false
    }

    fun createEmptyResponse(): WebResourceResponse {
        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
    }

    fun stripTrackingParams(rawUrl: String, stripEnabled: Boolean): String {
        if (!stripEnabled || rawUrl.isBlank() || !rawUrl.contains("?")) return rawUrl
        return try {
            val uri = Uri.parse(rawUrl)
            val queryNames = uri.queryParameterNames
            if (queryNames.isEmpty() || queryNames.none { it.lowercase() in TRACKING_QUERY_PARAMS }) {
                return rawUrl
            }
            val builder = uri.buildUpon().clearQuery()
            for (name in queryNames) {
                if (name.lowercase() !in TRACKING_QUERY_PARAMS) {
                    uri.getQueryParameters(name).forEach { value ->
                        builder.appendQueryParameter(name, value)
                    }
                }
            }
            builder.build().toString()
        } catch (_: Exception) {
            rawUrl
        }
    }

    fun buildCosmeticAdHideJs(
        pageHost: String,
        blockCookieBanners: Boolean = cookieBannerBlockRef.get(),
        strictMode: Boolean = adBlockLevelRef.get() == AdBlockLevel.STRICT
    ): String {
        val cleanHost = pageHost.trim().lowercase().removePrefix("www.")
        if (isHostAllowlisted(cleanHost)) return ""
        val isYouTube = cleanHost == "youtube.com" ||
            cleanHost.endsWith(".youtube.com") ||
            cleanHost == "youtu.be"

        val cookieCssSelectors = if (blockCookieBanners) {
            """
            '#onetrust-banner-sdk',
            '.onetrust-pc-dark-filter',
            '#CybotCookiebotDialog',
            '#CybotCookiebotDialogBodyUnderlay',
            '.cc-window.cc-banner',
            '.fc-consent-root',
            '[id^="sp_message_container"]',
            '.qc-cmp2-container',
            '#didomi-host',
            '.evidon-banner',
            """.trimIndent()
        } else {
            ""
        }

        val strictCssSelectors = if (strictMode) {
            """
            '[class*="sponsored-content"]',
            '[class*="native-ad"]',
            '[data-testid*="ad-slot"]',
            '[aria-label="Sponsored"]',
            """.trimIndent()
        } else {
            ""
        }

        val ytSkipper = if (isYouTube) {
            """
            try {
              var skipBtns = document.querySelectorAll('.ytp-skip-ad-button, .ytp-ad-skip-button-modern, .ytp-ad-overlay-close-button, .ytp-ad-skip-button');
              skipBtns.forEach(function(b) { try { b.click(); } catch(e) {} });
              var player = document.querySelector('.html5-video-player');
              var vid = player ? player.querySelector('video') : null;
              if (player && vid) {
                var adShowing = player.classList.contains('ad-showing') || player.classList.contains('ad-interrupting');
                if (adShowing) {
                  if (!vid.dataset.yvAdMuted) {
                    vid.dataset.yvAdMuted = vid.muted ? 'already' : 'forced';
                    vid.muted = true;
                  }
                  if (isFinite(vid.duration) && vid.duration > 1 && vid.currentTime < vid.duration - 0.5) {
                    vid.currentTime = vid.duration - 0.25;
                  }
                } else if (vid.dataset.yvAdMuted) {
                  if (vid.dataset.yvAdMuted === 'forced') vid.muted = false;
                  delete vid.dataset.yvAdMuted;
                }
              }
            } catch(e) {}
            """.trimIndent()
        } else {
            ""
        }

        val unlockScrollJs = if (blockCookieBanners) {
            """
            try {
              if (document.querySelector('#onetrust-banner-sdk, #CybotCookiebotDialog, .fc-consent-root, #didomi-host, .qc-cmp2-container')) {
                if (document.documentElement) document.documentElement.style.setProperty('overflow', 'auto', 'important');
                if (document.body) document.body.style.setProperty('overflow', 'auto', 'important');
              }
            } catch(e) {}
            """.trimIndent()
        } else {
            ""
        }

        return """
            (function() {
              try {
                var styleId = '__yv_ad_cosmetic_css';
                var existing = document.getElementById(styleId);
                var selectors = [
                  'ins.adsbygoogle',
                  '[id^="div-gpt-ad"]',
                  '[id^="google_ads_iframe"]',
                  '.taboola-widget',
                  '#taboola-below-article-thumbnails',
                  '.trc_rbox_outer',
                  '.OUTBRAIN',
                  '[data-ad-slot]',
                  '[data-ad-client]',
                  'amp-ad',
                  'amp-embed',
                  'amp-sticky-ad',
                  'iframe[src*="doubleclick.net"]',
                  'iframe[src*="googlesyndication.com"]',
                  'iframe[src*="taboola.com"]',
                  'iframe[src*="outbrain.com"]',
                  'iframe[src*="adnxs.com"]',
                  'iframe[src*="criteo.com"]',
                  'iframe[src*="mgid.com"]',
                  '.ad-banner-top',
                  '.sponsored-ad-slot',
                  '[aria-label="Advertisement"]',
                  '.adsbygoogle-noablate',
                  'ytd-ad-slot-renderer',
                  'ytd-promoted-sparkles-web-renderer',
                  'ytd-in-feed-ad-layout-renderer',
                  '.ytp-ad-module',
                  $cookieCssSelectors
                  $strictCssSelectors
                  '.yv-ad-placeholder-noop'
                ];
                var css = selectors.join(',') + ' { display: none !important; visibility: hidden !important; height: 0 !important; min-height: 0 !important; opacity: 0 !important; pointer-events: none !important; }';
                if (!existing) {
                  existing = document.createElement('style');
                  existing.id = styleId;
                  (document.head || document.documentElement).appendChild(existing);
                }
                existing.textContent = css;

                function sweepDynamicAds() {
                  $unlockScrollJs
                  $ytSkipper
                }
                sweepDynamicAds();

                if (!window.__yvAdObserver && document.documentElement && window.MutationObserver) {
                  var timer = null;
                  window.__yvAdObserver = new MutationObserver(function() {
                    if (timer) return;
                    timer = setTimeout(function() {
                      timer = null;
                      sweepDynamicAds();
                    }, 350);
                  });
                  window.__yvAdObserver.observe(document.documentElement, { childList: true, subtree: true });
                }
              } catch(e) {}
            })();
        """.trimIndent()
    }

    companion object {
        private val TRACKING_QUERY_PARAMS = setOf(
            "utm_source",
            "utm_medium",
            "utm_campaign",
            "utm_term",
            "utm_content",
            "utm_id",
            "fbclid",
            "gclid",
            "gbraid",
            "wbraid",
            "dclid",
            "msclkid",
            "yclid",
            "twclid",
            "ttclid",
            "mc_cid",
            "mc_eid",
            "igshid",
            "_hsenc",
            "_hsmi",
            "oly_enc_id",
            "oly_anon_id",
            "vero_id",
            "_openstat",
            "wickedid",
            "s_cid",
            "ref_src",
            "spm",
            "si"
        )

        private val COOKIE_CONSENT_HOSTS = setOf(
            "cookielaw.org",
            "cdn.cookielaw.org",
            "onetrust.com",
            "cookiebot.com",
            "consent.cookiebot.com",
            "consentcdn.cookiebot.com",
            "trustarc.com",
            "consent.trustarc.com",
            "osano.com",
            "cmp.osano.com",
            "didomi.io",
            "privacy-mgmt.com",
            "consensu.org"
        )

        private val STRICT_TRACKER_HOSTS = setOf(
            "connect.facebook.net",
            "platform.twitter.com",
            "static.cloudflareinsights.com",
            "cdn.segment.io"
        )

        private val STANDARD_AD_URL_PATTERNS = listOf(
            "/pagead/",
            "/ads/prebid",
            "/prebid/",
            "/adserver/",
            "/popunder",
            "/onclickads",
            "/vast.xml",
            "/vmap.xml",
            "/adunit/",
            "/ad_banner",
            "/sponsored_ad",
            "doubleclick.net",
            "googlesyndication.com"
        )

        private val STRICT_AD_URL_PATTERNS = listOf(
            "/gtag/js",
            "/analytics.js",
            "/fbevents.js",
            "/tr/?id=",
            "/pixel.gif",
            "/beacon.js",
            "/telemetry/",
            "/collect?tid=",
            "widgets.js"
        )

        private val FIRST_PARTY_STRICT_TRACKER_PATHS = listOf(
            "/cdn-cgi/rum",
            "/pagead/js/adsbygoogle.js",
            "/gtag/js",
            "/fbevents.js"
        )

        const val COSMETIC_AD_HIDE_JS = """
            (function() {
              try {
                if (document.getElementById('__yv_ad_cosmetic_css')) return;
                var style = document.createElement('style');
                style.id = '__yv_ad_cosmetic_css';
                style.textContent = [
                  'ins.adsbygoogle',
                  '[id^="div-gpt-ad"]',
                  '.taboola-widget',
                  '#taboola-below-article-thumbnails',
                  '.OUTBRAIN',
                  '[data-ad-slot]',
                  'iframe[src*="doubleclick.net"]',
                  'iframe[src*="googlesyndication.com"]',
                  'iframe[src*="taboola.com"]',
                  'iframe[src*="outbrain.com"]',
                  '.ad-banner-top',
                  '.sponsored-ad-slot'
                ].join(',') + ' { display: none !important; visibility: hidden !important; height: 0 !important; }';
                (document.head || document.documentElement).appendChild(style);
              } catch(e) {}
            })();
        """

        const val COSMETIC_AD_HIDE_REMOVE_JS = """
            (function() {
              try {
                var el = document.getElementById('__yv_ad_cosmetic_css');
                if (el && el.parentNode) el.parentNode.removeChild(el);
              } catch(e) {}
            })();
        """

        const val WEB_DARK_FILTER_JS = """
            (function() {
              try {
                var id = '__yv_web_dark_filter';
                if (document.getElementById(id)) return;
                var style = document.createElement('style');
                style.id = id;
                style.textContent = [
                  'html { filter: invert(0.9) hue-rotate(180deg) !important; background: #11161F !important; }',
                  'img, video, picture, canvas, iframe, [style*="background-image"] { filter: invert(1) hue-rotate(180deg) !important; }'
                ].join(' ');
                (document.head || document.documentElement).appendChild(style);
              } catch(e) {}
            })();
        """

        const val WEB_DARK_FILTER_REMOVE_JS = """
            (function() {
              try {
                var el = document.getElementById('__yv_web_dark_filter');
                if (el && el.parentNode) el.parentNode.removeChild(el);
              } catch(e) {}
            })();
        """

        const val ANTI_FINGERPRINTING_JS = """
            (function() {
              try {
                Object.defineProperty(navigator, 'webdriver', { get: () => false });
                Object.defineProperty(navigator, 'doNotTrack', { get: () => '1' });
                Object.defineProperty(navigator, 'hardwareConcurrency', { get: () => 4 });
                Object.defineProperty(navigator, 'deviceMemory', { get: () => 4 });
                if (window.HTMLCanvasElement && !window.__yvFpPatched) {
                  window.__yvFpPatched = true;
                  const origToDataURL = HTMLCanvasElement.prototype.toDataURL;
                  HTMLCanvasElement.prototype.toDataURL = function() {
                    try {
                      const ctx = this.getContext('2d');
                      if (ctx && this.width > 0 && this.height > 0) {
                        const img = ctx.getImageData(0, 0, 1, 1);
                        img.data[0] = (img.data[0] ^ 1) & 255;
                        ctx.putImageData(img, 0, 0);
                      }
                    } catch(e) {}
                    return origToDataURL.apply(this, arguments);
                  };
                }
              } catch(e) {}
            })();
        """

        private val MEDIA_STREAMING_HOSTS = setOf(
            "youtube.com",
            "m.youtube.com",
            "music.youtube.com",
            "youtu.be",
            "youtube-nocookie.com",
            "googlevideo.com",
            "ytimg.com",
            "vimeo.com",
            "player.vimeo.com",
            "dailymotion.com",
            "twitch.tv",
            "archive.org"
        )

        fun isMediaStreamingHost(host: String?): Boolean {
            if (host.isNullOrBlank()) return false
            val clean = host.trim().lowercase().removePrefix("www.")
            return MEDIA_STREAMING_HOSTS.any { clean == it || clean.endsWith(".$it") }
        }
    }
}
