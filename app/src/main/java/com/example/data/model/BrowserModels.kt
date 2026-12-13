package com.example.data.model

import android.net.Uri
import android.util.Patterns
import java.util.UUID

enum class SearchEngine(
    val id: String,
    val displayName: String,
    val shortLabel: String,
    val queryTemplate: String
) {
    GOOGLE("GOOGLE", "Google", "G", "https://www.google.com/search?q="),
    BING("BING", "Bing", "B", "https://www.bing.com/search?q="),
    YAHOO("YAHOO", "Yahoo", "Y!", "https://search.yahoo.com/search?p=");

    fun buildSearchUrl(query: String): String {
        val encoded = Uri.encode(query.trim())
        return "$queryTemplate$encoded"
    }

    companion object {
        fun fromId(id: String?): SearchEngine = entries.firstOrNull { it.id == id } ?: GOOGLE
    }
}

enum class UserAgentMode(
    val id: String,
    val displayName: String,
    val userAgentString: String
) {
    TV(
        id = "TV",
        displayName = "TV",
        userAgentString = "Mozilla/5.0 (Linux; Android 13; Android TV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    ),
    DESKTOP(
        id = "DESKTOP",
        displayName = "Desktop",
        userAgentString = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
    ),
    MOBILE(
        id = "MOBILE",
        displayName = "Mobile",
        userAgentString = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
    );

    fun next(): UserAgentMode = when (this) {
        TV -> DESKTOP
        DESKTOP -> MOBILE
        MOBILE -> TV
    }

    companion object {
        fun fromId(id: String?): UserAgentMode = entries.firstOrNull { it.id == id } ?: TV
    }
}

enum class HubSection(val label: String) {
    HOME("Home"),
    VIDEOS("Videos"),
    NEWS("News"),
    QUICKLINKS("Quicklinks"),
    DOWNLOADS("Downloads")
}

enum class VideoCategory(val id: String, val label: String, val rssFeedUrl: String) {
    TRENDING(
        id = "TRENDING",
        label = "YT Trending",
        rssFeedUrl = "https://www.youtube.com/feeds/videos.xml?playlist_id=PLrEnWoR732-BHrPp_Pm8_VleD68f9s14-"
    ),
    SPORTS(
        id = "SPORTS",
        label = "Sports",
        rssFeedUrl = "https://www.youtube.com/feeds/videos.xml?channel_id=UCiWLfSweyRNmLpgEHekhoAg"
    ),
    COMEDY(
        id = "COMEDY",
        label = "Comedy",
        rssFeedUrl = "https://www.youtube.com/feeds/videos.xml?channel_id=UCqFzWxSCi39LnW1JKFR3efg"
    ),
    ENTERTAINMENT(
        id = "ENTERTAINMENT",
        label = "Entertainment",
        rssFeedUrl = "https://www.youtube.com/feeds/videos.xml?channel_id=UCZSNzBgFub_WWil6TOTYwAg"
    ),
    KIDS(
        id = "KIDS",
        label = "Kids",
        rssFeedUrl = "https://archive.org/services/collection-rss.php?collection=classic_cartoons"
    )
}

enum class NewsLanguage(
    val id: String,
    val displayName: String,
    val nativeLabel: String,
    val rssUrl: String
) {
    ENGLISH(
        id = "ENGLISH",
        displayName = "English",
        nativeLabel = "English",
        rssUrl = "https://news.google.com/rss?hl=en-IN&gl=IN&ceid=IN:en"
    ),
    HINDI(
        id = "HINDI",
        displayName = "Hindi",
        nativeLabel = "हिन्दी",
        rssUrl = "https://news.google.com/rss?hl=hi&gl=IN&ceid=IN:hi"
    ),
    TAMIL(
        id = "TAMIL",
        displayName = "Tamil",
        nativeLabel = "தமிழ்",
        rssUrl = "https://news.google.com/rss?hl=ta&gl=IN&ceid=IN:ta"
    ),
    TELUGU(
        id = "TELUGU",
        displayName = "Telugu",
        nativeLabel = "తెలుగు",
        rssUrl = "https://news.google.com/rss?hl=te&gl=IN&ceid=IN:te"
    ),
    MARATHI(
        id = "MARATHI",
        displayName = "Marathi",
        nativeLabel = "मराठी",
        rssUrl = "https://news.google.com/rss?hl=mr&gl=IN&ceid=IN:mr"
    ),
    BENGALI(
        id = "BENGALI",
        displayName = "Bengali",
        nativeLabel = "বাংলা",
        rssUrl = "https://news.google.com/rss?hl=bn&gl=IN&ceid=IN:bn"
    );

    companion object {
        fun fromId(id: String?): NewsLanguage = entries.firstOrNull { it.id == id } ?: ENGLISH
    }
}

enum class AdBlockLevel(
    val id: String,
    val label: String,
    val description: String
) {
    STANDARD(
        id = "STANDARD",
        label = "Standard",
        description = "Blocks ad networks, popups & tracking params without breaking sites"
    ),
    STRICT(
        id = "STRICT",
        label = "Strict",
        description = "Also blocks analytics scripts, beacons, pixels & social trackers"
    );

    companion object {
        fun fromId(id: String?): AdBlockLevel = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}

enum class VpnRegion(
    val id: String,
    val label: String,
    val dohHost: String,
    val dohUrl: String,
    val fallbackDnsIp: String,
    val pingHint: String
) {
    ADGUARD_DOH(
        id = "ADGUARD_DOH",
        label = "AdGuard Ad-Block DoH",
        dohHost = "dns.adguard-dns.com",
        dohUrl = "https://dns.adguard-dns.com/dns-query",
        fallbackDnsIp = "94.140.14.14",
        pingHint = "Encrypted DoH + Ad Filter"
    ),
    CLOUDFLARE_SEC(
        id = "CLOUDFLARE_SEC",
        label = "Cloudflare Malware Shield",
        dohHost = "security.cloudflare-dns.com",
        dohUrl = "https://security.cloudflare-dns.com/dns-query",
        fallbackDnsIp = "1.1.1.2",
        pingHint = "1.1.1.2 • Malware Block"
    ),
    QUAD9_THREAT(
        id = "QUAD9_THREAT",
        label = "Quad9 Threat Shield",
        dohHost = "dns.quad9.net",
        dohUrl = "https://dns.quad9.net/dns-query",
        fallbackDnsIp = "9.9.9.9",
        pingHint = "9.9.9.9 • Threat Intel"
    ),
    GOOGLE_DOH(
        id = "GOOGLE_DOH",
        label = "Google Public DoH",
        dohHost = "dns.google",
        dohUrl = "https://dns.google/dns-query",
        fallbackDnsIp = "8.8.8.8",
        pingHint = "8.8.8.8 • Fast Anycast"
    );

    companion object {
        fun fromId(id: String?): VpnRegion = when (id) {
            "IN_BOM", "ADGUARD_DOH" -> ADGUARD_DOH
            "SG_SIN", "DE_FRA", "CLOUDFLARE_SEC" -> CLOUDFLARE_SEC
            "UK_LON", "QUAD9_THREAT" -> QUAD9_THREAT
            "US_SJC", "GOOGLE_DOH" -> GOOGLE_DOH
            else -> entries.firstOrNull { it.id == id } ?: ADGUARD_DOH
        }
    }
}

enum class SuggestionSource(val label: String) {
    QUICKLINK("Quicklink"),
    BOOKMARK("Bookmark"),
    HISTORY("History")
}

data class OmniboxSuggestion(
    val title: String,
    val url: String,
    val source: SuggestionSource
)

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "",
    val isIncognito: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isLoading: Boolean = false,
    val loadProgress: Int = 0,
    val blockedCount: Int = 0,
    val blockedDomainCounts: Map<String, Int> = emptyMap(),
    val zoomPercent: Int = 100
)

data class WebSafetyAlert(
    val tabId: String,
    val url: String,
    val reason: String,
    val isSslWarning: Boolean = false,
    val allowUnsafeProceed: Boolean = false
)

data class WebLoadFailure(
    val tabId: String,
    val url: String,
    val description: String
)

data class LinkContextInfo(
    val url: String,
    val label: String = ""
)

data class VideoFeedItem(
    val id: String,
    val title: String,
    val channel: String,
    val durationLabel: String,
    val category: VideoCategory,
    val streamUrl: String,
    val thumbnailUrl: String,
    val description: String,
    val youtubeVideoId: String = "",
    val watchUrl: String = ""
)

data class NewsArticle(
    val id: String,
    val title: String,
    val source: String,
    val publishedAt: String,
    val linkUrl: String,
    val language: NewsLanguage,
    val summary: String,
    val imageUrl: String = "",
    val isFromYourView: Boolean = false
)

object KidsAllowlist {
    val allowedDomains = setOf(
        "wikipedia.org",
        "en.wikipedia.org",
        "simple.wikipedia.org",
        "khanacademy.org",
        "nasa.gov",
        "spaceplace.nasa.gov",
        "natgeokids.com",
        "kids.nationalgeographic.com",
        "pbskids.org",
        "ncert.nic.in",
        "diksha.gov.in",
        "vedantu.com",
        "byjus.com",
        "duolingo.com",
        "code.org",
        "scratch.mit.edu",
        "britannica.com",
        "bbc.co.uk"
    )

    fun isUrlAllowed(url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        if (url.startsWith("about:")) return true
        val host = SmartOmniboxResolver.extractHost(url)
        if (host.isEmpty()) return false
        return allowedDomains.any { allowed ->
            host == allowed || host.endsWith(".$allowed")
        }
    }
}

object SmartOmniboxResolver {
    private val domainRegex = Regex(
        "^(localhost(:\\d+)?|\\d{1,3}(\\.\\d{1,3}){3}(:\\d+)?|([a-zA-Z0-9-]+\\.)+[a-zA-Z]{2,}(:\\d+)?)(/.*)?$"
    )

    fun isLocalOrPrivateHost(rawHost: String): Boolean {
        val host = rawHost.lowercase().trim().trim('[', ']')
        if (host.isEmpty()) return false
        if (host == "localhost" || host == "::1" || host == "0.0.0.0" || host.endsWith(".local")) {
            return true
        }
        val octets = host.split('.')
        if (octets.size == 4 && octets.all { part -> part.toIntOrNull()?.let { it in 0..255 } == true }) {
            val first = octets[0].toInt()
            val second = octets[1].toInt()
            return first == 127 ||
                first == 10 ||
                (first == 192 && second == 168) ||
                (first == 172 && second in 16..31)
        }
        return false
    }

    fun resolveInput(
        rawInput: String,
        searchEngine: SearchEngine,
        forceHttps: Boolean
    ): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""

        if (trimmed.startsWith("http://", ignoreCase = true)) {
            val host = extractHost(trimmed)
            return if (forceHttps && !isLocalOrPrivateHost(host)) {
                "https://" + trimmed.substring(7)
            } else {
                trimmed
            }
        }
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("about:", ignoreCase = true)
        ) {
            return trimmed
        }

        if (!trimmed.contains(' ') &&
            (domainRegex.matches(trimmed) || Patterns.WEB_URL.matcher(trimmed).matches())
        ) {
            val host = extractHost("http://$trimmed")
            return if (isLocalOrPrivateHost(host)) "http://$trimmed" else "https://$trimmed"
        }

        return searchEngine.buildSearchUrl(trimmed)
    }

    fun upgradeToHttpsIfNeeded(url: String, secureMode: Boolean): String {
        if (!secureMode) return url
        return if (url.startsWith("http://", ignoreCase = true) && !isLocalOrPrivateHost(extractHost(url))) {
            "https://" + url.substring(7)
        } else {
            url
        }
    }

    fun normalizeUrlForMatch(url: String?): String {
        if (url.isNullOrBlank()) return ""
        val trimmed = url.trim()
        return try {
            val parsed = Uri.parse(trimmed)
            val scheme = (parsed.scheme ?: "https").lowercase()
            val host = (parsed.host ?: "").lowercase().removePrefix("www.")
            if (host.isEmpty()) return trimmed.lowercase().trimEnd('/')
            val port = if (parsed.port != -1) ":${parsed.port}" else ""
            val path = (parsed.encodedPath ?: "").trimEnd('/')
            val query = parsed.encodedQuery?.takeIf { it.isNotBlank() }?.let { "?$it" } ?: ""
            "$scheme://$host$port$path$query"
        } catch (_: Exception) {
            trimmed.lowercase().trimEnd('/')
        }
    }

    fun extractHost(url: String?): String {
        if (url.isNullOrBlank()) return ""
        return try {
            Uri.parse(url).host.orEmpty().lowercase().removePrefix("www.")
        } catch (_: Exception) {
            ""
        }
    }

    fun extractYouTubeVideoId(url: String?): String? {
        if (url.isNullOrBlank()) return null
        return try {
            val uri = Uri.parse(url.trim())
            val host = uri.host.orEmpty().lowercase().removePrefix("www.").removePrefix("m.")
            val candidate = when {
                host == "youtu.be" -> uri.pathSegments.firstOrNull()
                host.endsWith("youtube.com") || host.endsWith("youtube-nocookie.com") -> {
                    val vParam = uri.getQueryParameter("v")
                    if (!vParam.isNullOrBlank()) {
                        vParam
                    } else {
                        val segments = uri.pathSegments
                        when {
                            segments.size >= 2 && segments[0] in listOf("embed", "shorts", "live", "v") -> segments[1]
                            else -> null
                        }
                    }
                }
                else -> null
            }?.trim()
            candidate?.takeIf { it.matches(Regex("[A-Za-z0-9_-]{6,20}")) }
        } catch (_: Exception) {
            null
        }
    }
}
