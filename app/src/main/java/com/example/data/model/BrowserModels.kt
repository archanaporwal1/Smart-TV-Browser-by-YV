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
        rssFeedUrl = "https://www.youtube.com/feed/trending?gl=IN"
    ),
    SPORTS(
        id = "SPORTS",
        label = "Sports",
        rssFeedUrl = "https://www.youtube.com/feed/trending?bp=4gIcGhpnYW1pbmdfY29ycHVzX21vc3RfcG9wdWxhcg%3D%3D&gl=IN"
    ),
    COMEDY(
        id = "COMEDY",
        label = "Comedy",
        rssFeedUrl = "https://www.youtube.com/feed/trending?bp=4gINGgt5dG1hX2NoYXJ0cw%3D%3D&gl=IN"
    ),
    ENTERTAINMENT(
        id = "ENTERTAINMENT",
        label = "Entertainment",
        rssFeedUrl = "https://www.youtube.com/feed/trending?bp=4gIKGgh0cmVuZGluZw%3D%3D&gl=IN"
    ),
    KIDS(
        id = "KIDS",
        label = "Kids",
        rssFeedUrl = "https://archive.org/services/collection-rss.php?collection=animationandcartoons"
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

enum class VpnRegion(
    val id: String,
    val label: String,
    val endpointIp: String,
    val pingHint: String
) {
    INDIA_MUMBAI("IN_BOM", "India • Mumbai", "10.88.10.2", "18 ms"),
    SINGAPORE("SG_SIN", "Singapore", "10.88.20.2", "44 ms"),
    UK_LONDON("UK_LON", "United Kingdom", "10.88.30.2", "124 ms"),
    GERMANY_FRA("DE_FRA", "Germany • Frankfurt", "10.88.40.2", "132 ms"),
    US_WEST("US_SJC", "United States • West", "10.88.50.2", "185 ms");

    companion object {
        fun fromId(id: String?): VpnRegion = entries.firstOrNull { it.id == id } ?: INDIA_MUMBAI
    }
}

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "New Tab",
    val url: String = "",
    val isIncognito: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isLoading: Boolean = false,
    val loadProgress: Int = 0,
    val blockedCount: Int = 0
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

    fun resolveInput(
        rawInput: String,
        searchEngine: SearchEngine,
        forceHttps: Boolean
    ): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""

        if (trimmed.startsWith("http://", ignoreCase = true)) {
            return if (forceHttps) "https://" + trimmed.substring(7) else trimmed
        }
        if (trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("about:", ignoreCase = true)
        ) {
            return trimmed
        }

        if (!trimmed.contains(' ') &&
            (domainRegex.matches(trimmed) || Patterns.WEB_URL.matcher(trimmed).matches())
        ) {
            return "https://$trimmed"
        }

        return searchEngine.buildSearchUrl(trimmed)
    }

    fun upgradeToHttpsIfNeeded(url: String, secureMode: Boolean): String {
        if (!secureMode) return url
        return if (url.startsWith("http://", ignoreCase = true)) {
            "https://" + url.substring(7)
        } else {
            url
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
}
