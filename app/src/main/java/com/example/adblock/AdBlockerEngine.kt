package com.example.adblock

import android.content.Context
import android.net.Uri
import android.webkit.WebResourceResponse
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.ByteArrayInputStream
import java.io.InputStreamReader
import java.util.concurrent.atomic.AtomicReference

class AdBlockerEngine(private val context: Context) {

    private val blocklistRef = AtomicReference<Set<String>>(emptySet())

    suspend fun preload() {
        if (blocklistRef.get().isNotEmpty()) return
        withContext(Dispatchers.IO) {
            ensureLoaded()
        }
    }

    fun ensureLoaded() {
        if (blocklistRef.get().isNotEmpty()) return
        val loaded = HashSet<String>(512)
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
    ): Boolean {
        if (!adBlockerEnabled || requestUrl.isNullOrBlank()) return false
        val normalizedPageHost = pageHost.lowercase().removePrefix("www.")
        val requestHost = try {
            Uri.parse(requestUrl).host?.lowercase()?.removePrefix("www.") ?: return false
        } catch (_: Exception) {
            return false
        }
        if (requestHost == normalizedPageHost) return false

        ensureLoaded()
        return isDomainInSet(requestHost, blocklistRef.get())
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
            "dclid",
            "msclkid",
            "yclid",
            "mc_cid",
            "mc_eid",
            "igshid",
            "_hsenc",
            "_hsmi",
            "ref_src",
            "spm"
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
