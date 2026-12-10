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

    companion object {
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
    }
}
