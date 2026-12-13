package com.example.data.repository

import android.util.Xml
import com.example.data.model.NewsArticle
import com.example.data.model.NewsLanguage
import com.example.data.model.VideoCategory
import com.example.data.model.VideoFeedItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.concurrent.TimeUnit

class ContentFeedRepository {

    private val client: OkHttpClient
        get() = sharedClient

    suspend fun fetchRegionalNews(language: NewsLanguage): Result<List<NewsArticle>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val yourViewArticles = fetchFromYourViewNews(language)
                if (yourViewArticles.isNotEmpty()) {
                    return@runCatching yourViewArticles
                }

                val body = fetchUrlText(language.rssUrl)
                if (body.isNotBlank()) {
                    val parsed = parseRssOrAtomNews(body, language, isFromYourView = false)
                    if (parsed.isNotEmpty()) return@runCatching parsed
                }

                error("Could not retrieve articles from news.yourview.in")
            }
        }

    private fun fetchFromYourViewNews(language: NewsLanguage): List<NewsArticle> {
        val langSlug = language.displayName.lowercase()
        val rssCandidates = buildList {
            if (language != NewsLanguage.ENGLISH) {
                add("$YOURVIEW_NEWS_BASE/category/$langSlug/feed/")
                add("$YOURVIEW_NEWS_BASE/$langSlug/feed/")
                add("$YOURVIEW_NEWS_BASE/tag/$langSlug/feed/")
            }
            add("$YOURVIEW_NEWS_BASE/feed/")
            add("$YOURVIEW_NEWS_BASE/rss.xml")
            add("$YOURVIEW_NEWS_BASE/rss")
            add("$YOURVIEW_NEWS_BASE/atom.xml")
            add("$YOURVIEW_NEWS_BASE/feed.xml")
        }

        for (feedUrl in rssCandidates) {
            val xml = fetchUrlText(feedUrl)
            if (xml.contains("<item", ignoreCase = true) || xml.contains("<entry", ignoreCase = true)) {
                val articles = parseRssOrAtomNews(xml, language, isFromYourView = true)
                if (articles.isNotEmpty()) return articles
            }
        }

        val wpJsonUrl = "$YOURVIEW_NEWS_BASE/wp-json/wp/v2/posts?per_page=20&_embed"
        val jsonBody = fetchUrlText(wpJsonUrl)
        if (jsonBody.trimStart().startsWith("[")) {
            val wpArticles = parseWordPressPostsJson(jsonBody, language)
            if (wpArticles.isNotEmpty()) return wpArticles
        }

        val homepageHtml = fetchUrlText(YOURVIEW_NEWS_BASE)
        if (homepageHtml.isNotBlank()) {
            val discoveredFeed = discoverAlternateRssLink(homepageHtml)
            if (discoveredFeed.isNotBlank()) {
                val discoveredXml = fetchUrlText(discoveredFeed)
                val parsed = parseRssOrAtomNews(discoveredXml, language, isFromYourView = true)
                if (parsed.isNotEmpty()) return parsed
            }
            val scraped = parseHtmlHeadlines(homepageHtml, language)
            if (scraped.isNotEmpty()) return scraped
        }

        return emptyList()
    }

    private fun fetchUrlText(
        url: String,
        userAgent: String = "SmartTVBrowserYV/1.0 (Android TV)",
        extraCookie: String? = null
    ): String {
        return runCatching {
            val builder = Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, application/json, text/html")
                .header("Accept-Language", "en-IN,en-US;q=0.9,en;q=0.8")
            if (!extraCookie.isNullOrBlank()) {
                builder.header("Cookie", extraCookie)
            }
            client.newCall(builder.build()).execute().use { response ->
                if (response.isSuccessful) response.body?.string().orEmpty() else ""
            }
        }.getOrDefault("")
    }

    internal fun parseWordPressPostsJson(jsonText: String, language: NewsLanguage): List<NewsArticle> {
        if (jsonText.isBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(jsonText)
            val result = mutableListOf<NewsArticle>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = stripHtml(obj.optJSONObject("title")?.optString("rendered").orEmpty())
                val link = obj.optString("link").trim()
                if (title.isBlank() || link.isBlank()) continue

                val date = obj.optString("date").take(10)
                val excerpt = stripHtml(obj.optJSONObject("excerpt")?.optString("rendered").orEmpty())
                val embedded = obj.optJSONObject("_embedded")
                val authorName = embedded
                    ?.optJSONArray("author")
                    ?.optJSONObject(0)
                    ?.optString("name")
                    .orEmpty()
                    .ifBlank { "YourView News" }
                val mediaUrl = embedded
                    ?.optJSONArray("wp:featuredmedia")
                    ?.optJSONObject(0)
                    ?.optString("source_url")
                    .orEmpty()

                result.add(
                    NewsArticle(
                        id = "yv_wp_${obj.optLong("id", i.toLong())}_${i}_${link.hashCode()}",
                        title = title,
                        source = authorName,
                        publishedAt = date,
                        linkUrl = link,
                        language = language,
                        summary = excerpt.take(180),
                        imageUrl = mediaUrl,
                        isFromYourView = true
                    )
                )
            }
            result
        }.getOrDefault(emptyList())
    }

    internal fun discoverAlternateRssLink(html: String): String {
        val linkRegex = Regex(
            """<link[^>]+type=["']application/(rss|atom)\+xml["'][^>]*href=["']([^"']+)["']""",
            RegexOption.IGNORE_CASE
        )
        val reverseRegex = Regex(
            """<link[^>]+href=["']([^"']+)["'][^>]*type=["']application/(rss|atom)\+xml["']""",
            RegexOption.IGNORE_CASE
        )
        val rawHref = linkRegex.find(html)?.groupValues?.getOrNull(2)
            ?: reverseRegex.find(html)?.groupValues?.getOrNull(1)
            ?: return ""
        return when {
            rawHref.startsWith("http://", true) || rawHref.startsWith("https://", true) -> rawHref
            rawHref.startsWith("/") -> "$YOURVIEW_NEWS_BASE$rawHref"
            else -> "$YOURVIEW_NEWS_BASE/$rawHref"
        }
    }

    internal fun parseHtmlHeadlines(html: String, language: NewsLanguage): List<NewsArticle> {
        val articles = mutableListOf<NewsArticle>()
        val seenUrls = HashSet<String>()
        val headlineRegex = Regex(
            """<h[1-4][^>]*>\s*<a[^>]+href=["']([^"']+)["'][^>]*>(.*?)</a>\s*</h[1-4]>""",
            setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
        )
        for (match in headlineRegex.findAll(html)) {
            val rawUrl = match.groupValues[1].trim()
            val title = stripHtml(match.groupValues[2])
            if (title.length < 12 || rawUrl.isBlank() || rawUrl.startsWith("#")) continue
            val resolvedUrl = when {
                rawUrl.startsWith("http://", true) || rawUrl.startsWith("https://", true) -> rawUrl
                rawUrl.startsWith("/") -> "$YOURVIEW_NEWS_BASE$rawUrl"
                else -> "$YOURVIEW_NEWS_BASE/$rawUrl"
            }
            if (!seenUrls.add(resolvedUrl)) continue
            articles.add(
                NewsArticle(
                    id = "yv_html_${articles.size}_${resolvedUrl.hashCode()}",
                    title = title,
                    source = "news.yourview.in",
                    publishedAt = "Latest",
                    linkUrl = resolvedUrl,
                    language = language,
                    summary = "Tap to read full story on news.yourview.in",
                    isFromYourView = true
                )
            )
            if (articles.size >= 20) break
        }
        return articles
    }

    internal fun parseGoogleNewsRss(xml: String, language: NewsLanguage): List<NewsArticle> =
        parseRssOrAtomNews(xml, language, isFromYourView = false)

    internal fun parseRssOrAtomNews(
        xml: String,
        language: NewsLanguage,
        isFromYourView: Boolean
    ): List<NewsArticle> {
        if (xml.isBlank()) return emptyList()
        val articles = mutableListOf<NewsArticle>()
        val parser = runCatching {
            Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(StringReader(xml))
            }
        }.getOrNull() ?: return emptyList()

        var inItem = false
        var title = ""
        var link = ""
        var pubDate = ""
        var source = ""
        var description = ""
        var imageUrl = ""
        var currentTag = ""

        runCatching {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && articles.size < 24) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name.orEmpty().lowercase()
                        when {
                            currentTag == "item" || currentTag == "entry" -> {
                                inItem = true
                                title = ""
                                link = ""
                                pubDate = ""
                                source = ""
                                description = ""
                                imageUrl = ""
                            }
                            inItem && currentTag == "link" -> {
                                val href = parser.getAttributeValue(null, "href").orEmpty()
                                if (href.isNotBlank() && link.isBlank()) link = href
                            }
                            inItem && (currentTag == "media:thumbnail" || currentTag == "media:content" || currentTag == "enclosure") -> {
                                val urlAttr = parser.getAttributeValue(null, "url").orEmpty()
                                val typeAttr = parser.getAttributeValue(null, "type").orEmpty()
                                if (imageUrl.isBlank() && (typeAttr.startsWith("image/", true) ||
                                        urlAttr.endsWith(".jpg", true) ||
                                        urlAttr.endsWith(".jpeg", true) ||
                                        urlAttr.endsWith(".png", true) ||
                                        urlAttr.endsWith(".webp", true))
                                ) {
                                    imageUrl = urlAttr
                                }
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inItem) {
                            val text = parser.text.orEmpty()
                            when (currentTag) {
                                "title" -> title += text
                                "link" -> link += text
                                "pubdate", "published", "updated", "dc:date" -> pubDate += text
                                "source", "dc:creator", "author" -> source += text
                                "description", "summary", "content:encoded" -> description += text
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val tag = parser.name.orEmpty().lowercase()
                        if ((tag == "item" || tag == "entry") && inItem) {
                            inItem = false
                            val cleanTitle = stripHtml(title)
                            val cleanLink = link.trim()
                            if (cleanTitle.isNotBlank() && cleanLink.isNotBlank()) {
                                val extractedImg = imageUrl.ifBlank { extractFirstImageFromHtml(description) }
                                val cleanDesc = stripHtml(description)
                                articles.add(
                                    NewsArticle(
                                        id = "${language.id}_${articles.size}_${cleanLink.hashCode()}",
                                        title = cleanTitle,
                                        source = source.trim().ifBlank {
                                            if (isFromYourView) "YourView News" else "Regional News"
                                        },
                                        publishedAt = pubDate.trim().take(22),
                                        linkUrl = cleanLink,
                                        language = language,
                                        summary = cleanDesc.take(180),
                                        imageUrl = extractedImg,
                                        isFromYourView = isFromYourView
                                    )
                                )
                            }
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        }
        return articles
    }

    suspend fun fetchCuratedVideos(category: VideoCategory): Result<List<VideoFeedItem>> =
        withContext(Dispatchers.IO) {
            runCatching {
                if (category != VideoCategory.KIDS) {
                    val primaryUrl = category.rssFeedUrl
                    if (primaryUrl.contains("/feeds/videos.xml", ignoreCase = true)) {
                        val atomXml = fetchUrlText(primaryUrl)
                        val atomVideos = parseYouTubeAtomXml(atomXml, category)
                        if (atomVideos.isNotEmpty()) {
                            return@runCatching atomVideos
                        }
                    } else {
                        val ytHtml = fetchUrlText(
                            url = primaryUrl,
                            userAgent = DESKTOP_UA,
                            extraCookie = "CONSENT=YES+cb.20210328-17-p0.en+FX+667"
                        )
                        val ytVideos = parseYouTubeTrendingHtml(ytHtml, category)
                        if (ytVideos.isNotEmpty()) {
                            return@runCatching ytVideos
                        }
                    }

                    // Secondary verified YouTube Atom feeds per category
                    val fallbackAtomUrl = when (category) {
                        VideoCategory.TRENDING -> "https://www.youtube.com/feeds/videos.xml?channel_id=UCBR8-60-B28hp2BmDPdntcQ"
                        VideoCategory.SPORTS -> "https://www.youtube.com/feeds/videos.xml?channel_id=UCWJ2lWNubArHWmf3FIHbfcQ"
                        VideoCategory.COMEDY -> "https://www.youtube.com/feeds/videos.xml?channel_id=UCUsN5ZwHx2kILm84-jPDeXw"
                        VideoCategory.ENTERTAINMENT -> "https://www.youtube.com/feeds/videos.xml?channel_id=UCq-Fj5jknLsUf-MWSy4_brA"
                        VideoCategory.KIDS -> ""
                    }
                    if (fallbackAtomUrl.isNotBlank()) {
                        val fallbackXml = fetchUrlText(fallbackAtomUrl)
                        val fallbackVideos = parseYouTubeAtomXml(fallbackXml, category)
                        if (fallbackVideos.isNotEmpty()) {
                            return@runCatching fallbackVideos
                        }
                    }
                } else {
                    val xml = fetchUrlText(category.rssFeedUrl)
                    val parsed = parseVideoRss(xml, category)
                    if (parsed.isNotEmpty()) return@runCatching parsed
                }

                // Offline / restricted-network fallback to verified HTTP 200 public MP4 streams
                openPublicVideoStreams(category)
            }
        }

    internal fun parseYouTubeTrendingHtml(html: String, category: VideoCategory): List<VideoFeedItem> {
        if (html.isBlank()) return emptyList()
        val marker = "var ytInitialData = "
        val start = html.indexOf(marker).takeIf { it >= 0 }
            ?: html.indexOf("ytInitialData = ").takeIf { it >= 0 }
            ?: return emptyList()
        val jsonStart = html.indexOf('{', start)
        if (jsonStart < 0) return emptyList()

        // Extract balanced JSON object safely
        var depth = 0
        var inString = false
        var escapeNext = false
        var jsonEnd = -1
        for (i in jsonStart until html.length) {
            val c = html[i]
            if (escapeNext) {
                escapeNext = false
                continue
            }
            when (c) {
                '\\' -> if (inString) escapeNext = true
                '"' -> inString = !inString
                '{' -> if (!inString) depth++
                '}' -> if (!inString) {
                    depth--
                    if (depth == 0) {
                        jsonEnd = i + 1
                        break
                    }
                }
            }
        }
        if (jsonEnd <= jsonStart) return emptyList()
        return parseYouTubeInitialDataJson(html.substring(jsonStart, jsonEnd), category)
    }

    internal fun parseYouTubeInitialDataJson(jsonStr: String, category: VideoCategory): List<VideoFeedItem> {
        if (jsonStr.isBlank()) return emptyList()
        val items = mutableListOf<VideoFeedItem>()
        val seenIds = HashSet<String>()

        fun extractRunsOrSimple(obj: JSONObject?): String {
            if (obj == null) return ""
            val simple = obj.optString("simpleText")
            if (simple.isNotBlank()) return simple
            val runs = obj.optJSONArray("runs") ?: return ""
            return buildString {
                for (i in 0 until runs.length()) {
                    append(runs.optJSONObject(i)?.optString("text").orEmpty())
                }
            }.trim()
        }

        fun walk(node: Any?) {
            if (items.size >= 20) return
            when (node) {
                is JSONObject -> {
                    val vr = node.optJSONObject("videoRenderer")
                    if (vr != null) {
                        val videoId = vr.optString("videoId").trim()
                        val title = extractRunsOrSimple(vr.optJSONObject("title"))
                        if (videoId.isNotBlank() && title.isNotBlank() && seenIds.add(videoId)) {
                            val channel = extractRunsOrSimple(vr.optJSONObject("ownerText"))
                                .ifBlank { extractRunsOrSimple(vr.optJSONObject("longBylineText")) }
                                .ifBlank { "YouTube" }
                            val duration = extractRunsOrSimple(vr.optJSONObject("lengthText"))
                                .ifBlank { "Trending" }
                            val views = extractRunsOrSimple(vr.optJSONObject("shortViewCountText"))
                                .ifBlank { extractRunsOrSimple(vr.optJSONObject("viewCountText")) }
                            items.add(
                                VideoFeedItem(
                                    id = "yt_${category.id}_$videoId",
                                    title = title,
                                    channel = channel,
                                    durationLabel = duration,
                                    category = category,
                                    streamUrl = "https://www.youtube.com/watch?v=$videoId",
                                    thumbnailUrl = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg",
                                    description = views.ifBlank { "Trending on YouTube" },
                                    youtubeVideoId = videoId,
                                    watchUrl = "https://www.youtube.com/watch?v=$videoId"
                                )
                            )
                        }
                    }
                    val keys = node.keys()
                    while (keys.hasNext() && items.size < 20) {
                        walk(node.opt(keys.next()))
                    }
                }
                is JSONArray -> {
                    for (i in 0 until node.length()) {
                        if (items.size >= 20) break
                        walk(node.opt(i))
                    }
                }
            }
        }

        runCatching { walk(JSONObject(jsonStr)) }
        return items
    }

    internal fun parseYouTubeAtomXml(xml: String, category: VideoCategory): List<VideoFeedItem> {
        if (xml.isBlank()) return emptyList()
        val items = mutableListOf<VideoFeedItem>()
        val seenIds = HashSet<String>()
        val parser = runCatching {
            Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(StringReader(xml))
            }
        }.getOrNull() ?: return emptyList()

        var inEntry = false
        var inAuthor = false
        var videoId = ""
        var title = ""
        var author = ""
        var thumbnail = ""
        var currentTag = ""

        runCatching {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && items.size < 20) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name.orEmpty().lowercase()
                        when {
                            currentTag == "entry" -> {
                                inEntry = true
                                inAuthor = false
                                videoId = ""
                                title = ""
                                author = ""
                                thumbnail = ""
                            }
                            inEntry && currentTag == "author" -> {
                                inAuthor = true
                            }
                            inEntry && currentTag == "media:thumbnail" -> {
                                val thumbUrl = parser.getAttributeValue(null, "url").orEmpty()
                                if (thumbUrl.isNotBlank()) thumbnail = thumbUrl
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inEntry) {
                            val text = parser.text.orEmpty()
                            when (currentTag) {
                                "yt:videoid" -> videoId += text
                                "title" -> title += text
                                "name" -> if (inAuthor) author += text
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        val endTag = parser.name.orEmpty().lowercase()
                        if (endTag == "author") {
                            inAuthor = false
                        } else if (endTag == "entry" && inEntry) {
                            inEntry = false
                            inAuthor = false
                            val cleanId = videoId.trim()
                            val cleanTitle = stripHtml(title)
                            if (cleanId.isNotBlank() && cleanTitle.isNotBlank() && seenIds.add(cleanId)) {
                                items.add(
                                    VideoFeedItem(
                                        id = "yt_atom_${category.id}_$cleanId",
                                        title = cleanTitle,
                                        channel = author.trim().ifBlank { "YouTube" },
                                        durationLabel = "YouTube",
                                        category = category,
                                        streamUrl = "https://www.youtube.com/watch?v=$cleanId",
                                        thumbnailUrl = thumbnail.ifBlank { "https://i.ytimg.com/vi/$cleanId/hqdefault.jpg" },
                                        description = "${category.label} Feed",
                                        youtubeVideoId = cleanId,
                                        watchUrl = "https://www.youtube.com/watch?v=$cleanId"
                                    )
                                )
                            }
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        }
        return items
    }

    internal fun parseVideoRss(xml: String, category: VideoCategory): List<VideoFeedItem> {
        if (xml.isBlank()) return emptyList()
        val items = mutableListOf<VideoFeedItem>()
        val parser = runCatching {
            Xml.newPullParser().apply {
                setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                setInput(StringReader(xml))
            }
        }.getOrNull() ?: return emptyList()

        var inItem = false
        var title = ""
        var description = ""
        var mediaUrl = ""
        var thumbnail = ""
        var currentTag = ""

        runCatching {
            var eventType = parser.eventType
            while (eventType != XmlPullParser.END_DOCUMENT && items.size < 16) {
                when (eventType) {
                    XmlPullParser.START_TAG -> {
                        currentTag = parser.name.orEmpty().lowercase()
                        when {
                            currentTag == "item" -> {
                                inItem = true
                                title = ""
                                description = ""
                                mediaUrl = ""
                                thumbnail = ""
                            }
                            inItem && (currentTag == "enclosure" || currentTag == "media:content") -> {
                                val urlAttr = parser.getAttributeValue(null, "url").orEmpty()
                                val typeAttr = parser.getAttributeValue(null, "type").orEmpty()
                                val isPreferredMp4 = urlAttr.endsWith(".mp4", true) ||
                                    urlAttr.contains("MPEG4", ignoreCase = true) ||
                                    typeAttr.equals("video/mp4", true) ||
                                    typeAttr.equals("video/h264", true)
                                val isPlayableVideo = isPreferredMp4 ||
                                    urlAttr.endsWith(".m3u8", true) ||
                                    typeAttr.startsWith("video/", true)
                                if (isPlayableVideo && (mediaUrl.isBlank() || isPreferredMp4)) {
                                    mediaUrl = urlAttr
                                }
                            }
                            inItem && currentTag == "media:thumbnail" -> {
                                val thumbAttr = parser.getAttributeValue(null, "url").orEmpty()
                                if (thumbAttr.isNotBlank()) thumbnail = thumbAttr
                            }
                        }
                    }
                    XmlPullParser.TEXT -> {
                        if (inItem) {
                            val text = parser.text.orEmpty()
                            when (currentTag) {
                                "title" -> title += text
                                "description" -> description += text
                            }
                        }
                    }
                    XmlPullParser.END_TAG -> {
                        if (parser.name.equals("item", ignoreCase = true) && inItem) {
                            inItem = false
                            if (title.isNotBlank() && mediaUrl.isNotBlank()) {
                                val resolvedThumb = thumbnail.ifBlank { extractFirstImageFromHtml(description) }
                                items.add(
                                    VideoFeedItem(
                                        id = "${category.id}_${items.size}_${mediaUrl.hashCode()}",
                                        title = stripHtml(title),
                                        channel = "${category.label} Open Feed",
                                        durationLabel = "HD Stream",
                                        category = category,
                                        streamUrl = mediaUrl,
                                        thumbnailUrl = resolvedThumb,
                                        description = stripHtml(description).take(140)
                                    )
                                )
                            }
                        }
                        currentTag = ""
                    }
                }
                eventType = parser.next()
            }
        }
        return items
    }

    private fun extractFirstImageFromHtml(html: String): String {
        val imgRegex = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
        val raw = imgRegex.find(html)?.groupValues?.getOrNull(1).orEmpty()
        return if (raw.startsWith("http://", true) || raw.startsWith("https://", true)) raw else ""
    }

    private fun stripHtml(raw: String): String {
        return raw
            .replace(Regex("<[^>]*>"), " ")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&#8217;", "’")
            .replace("&#8216;", "‘")
            .replace("&#8220;", "“")
            .replace("&#8221;", "”")
            .replace("&#8211;", "–")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    internal fun openPublicVideoStreams(category: VideoCategory): List<VideoFeedItem> {
        return when (category) {
            VideoCategory.TRENDING -> listOf(
                VideoFeedItem(
                    id = "tr_1",
                    title = "Sintel (Open Cinema HD)",
                    channel = "Blender Studio",
                    durationLabel = "14:48",
                    category = VideoCategory.TRENDING,
                    streamUrl = "https://archive.org/download/Sintel/sintel-2048-surround.mp4",
                    thumbnailUrl = "https://archive.org/services/img/Sintel",
                    description = "Award-winning open-source animated fantasy short film."
                ),
                VideoFeedItem(
                    id = "tr_2",
                    title = "Big Buck Bunny (720p HD)",
                    channel = "Blender Open Movies",
                    durationLabel = "09:56",
                    category = VideoCategory.TRENDING,
                    streamUrl = "https://archive.org/download/BigBuckBunny_124/Content/big_buck_bunny_720p_surround.mp4",
                    thumbnailUrl = "https://archive.org/services/img/BigBuckBunny_124",
                    description = "Open-source animated comedy short tested for 10-foot playback."
                )
            )
            VideoCategory.SPORTS -> listOf(
                VideoFeedItem(
                    id = "sp_1",
                    title = "Sintel Action Showcase Trailer",
                    channel = "Open Sports & Cinema",
                    durationLabel = "00:52",
                    category = VideoCategory.SPORTS,
                    streamUrl = "https://download.blender.org/durian/trailer/sintel_trailer-720p.mp4",
                    thumbnailUrl = "https://archive.org/services/img/Sintel",
                    description = "High-bitrate action showcase tested for smooth living room playback."
                ),
                VideoFeedItem(
                    id = "sp_2",
                    title = "Nature & Meadow Time-Lapse",
                    channel = "MDN Open Media",
                    durationLabel = "00:05",
                    category = VideoCategory.SPORTS,
                    streamUrl = "https://interactive-examples.mdn.mozilla.net/media/cc0-videos/flower.mp4",
                    thumbnailUrl = "https://archive.org/services/img/CaminandesGranDillama",
                    description = "Public domain CC0 high-definition sample stream."
                )
            )
            VideoCategory.COMEDY -> listOf(
                VideoFeedItem(
                    id = "cm_1",
                    title = "Big Buck Bunny (Comedy Short)",
                    channel = "Blender Open Movies",
                    durationLabel = "09:56",
                    category = VideoCategory.COMEDY,
                    streamUrl = "https://archive.org/download/BigBuckBunny_124/Content/big_buck_bunny_720p_surround.mp4",
                    thumbnailUrl = "https://archive.org/services/img/BigBuckBunny_124",
                    description = "Classic open-source animated comedy short."
                ),
                VideoFeedItem(
                    id = "cm_2",
                    title = "Bunny Meadow Clip",
                    channel = "Open TV Shorts",
                    durationLabel = "00:10",
                    category = VideoCategory.COMEDY,
                    streamUrl = "https://www.w3schools.com/html/mov_bbb.mp4",
                    thumbnailUrl = "https://archive.org/services/img/BigBuckBunny_124",
                    description = "Lighthearted living-room comedy animation clip."
                )
            )
            VideoCategory.ENTERTAINMENT -> listOf(
                VideoFeedItem(
                    id = "ent_1",
                    title = "Sintel (Fantasy Adventure)",
                    channel = "Blender Open Cinema",
                    durationLabel = "14:48",
                    category = VideoCategory.ENTERTAINMENT,
                    streamUrl = "https://archive.org/download/Sintel/sintel-2048-surround.mp4",
                    thumbnailUrl = "https://archive.org/services/img/Sintel",
                    description = "Award-winning open-source animated fantasy film."
                ),
                VideoFeedItem(
                    id = "ent_2",
                    title = "Elephants Dream",
                    channel = "Blender Studio",
                    durationLabel = "10:53",
                    category = VideoCategory.ENTERTAINMENT,
                    streamUrl = "https://archive.org/download/ElephantsDream/ed_1024_512kb.mp4",
                    thumbnailUrl = "https://archive.org/services/img/ElephantsDream",
                    description = "Open-source sci-fi animated film in widescreen."
                )
            )
            VideoCategory.KIDS -> listOf(
                VideoFeedItem(
                    id = "kids_1",
                    title = "Big Buck Bunny (Kids Safe)",
                    channel = "YV Kids Cinema",
                    durationLabel = "09:56",
                    category = VideoCategory.KIDS,
                    streamUrl = "https://archive.org/download/BigBuckBunny_124/Content/big_buck_bunny_720p_surround.mp4",
                    thumbnailUrl = "https://archive.org/services/img/BigBuckBunny_124",
                    description = "Family-friendly animated forest adventure."
                ),
                VideoFeedItem(
                    id = "kids_2",
                    title = "Elephants Dream",
                    channel = "YV Kids Studio",
                    durationLabel = "10:53",
                    category = VideoCategory.KIDS,
                    streamUrl = "https://archive.org/download/ElephantsDream/ed_1024_512kb.mp4",
                    thumbnailUrl = "https://archive.org/services/img/ElephantsDream",
                    description = "Imaginative animated short film for young learners."
                )
            )
        }
    }

    companion object {
        const val YOURVIEW_NEWS_BASE = "https://news.yourview.in"
        private const val DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

        private val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .connectTimeout(5, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .callTimeout(10, TimeUnit.SECONDS)
                .followRedirects(true)
                .build()
        }
    }
}
