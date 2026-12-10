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
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.concurrent.TimeUnit

class ContentFeedRepository {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    suspend fun fetchRegionalNews(language: NewsLanguage): Result<List<NewsArticle>> =
        withContext(Dispatchers.IO) {
            runCatching {
                // 1. Primary source: news.yourview.in
                val yourViewArticles = fetchFromYourViewNews(language)
                if (yourViewArticles.isNotEmpty()) {
                    return@runCatching yourViewArticles
                }

                // 2. Fallback to regional Indian RSS feed if language feed on yourview.in isn't available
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

        // Try RSS / Atom endpoints first
        for (feedUrl in rssCandidates) {
            val xml = fetchUrlText(feedUrl)
            if (xml.contains("<item", ignoreCase = true) || xml.contains("<entry", ignoreCase = true)) {
                val articles = parseRssOrAtomNews(xml, language, isFromYourView = true)
                if (articles.isNotEmpty()) return articles
            }
        }

        // Try WordPress REST JSON endpoint
        val wpJsonUrl = "$YOURVIEW_NEWS_BASE/wp-json/wp/v2/posts?per_page=20&_embed"
        val jsonBody = fetchUrlText(wpJsonUrl)
        if (jsonBody.trimStart().startsWith("[")) {
            val wpArticles = parseWordPressPostsJson(jsonBody, language)
            if (wpArticles.isNotEmpty()) return wpArticles
        }

        // Try discovering alternate <link type="application/rss+xml"> or HTML headlines from homepage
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

    private fun fetchUrlText(url: String): String {
        return runCatching {
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SmartTVBrowserYV/1.0 (Android TV)")
                .header("Accept", "application/rss+xml, application/atom+xml, application/xml, application/json, text/html")
                .build()
            client.newCall(request).execute().use { response ->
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
                        id = "yv_wp_${obj.optLong("id", i.toLong())}_${link.hashCode()}",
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
                val parsedFromRss = runCatching {
                    val xml = fetchUrlText(category.rssFeedUrl)
                    if (xml.isBlank()) emptyList() else parseVideoRss(xml, category)
                }.getOrDefault(emptyList())

                if (parsedFromRss.isNotEmpty()) {
                    parsedFromRss
                } else {
                    openPublicVideoStreams(category)
                }
            }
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
                                if (urlAttr.endsWith(".mp4", true) ||
                                    urlAttr.endsWith(".m3u8", true) ||
                                    typeAttr.startsWith("video/", true)
                                ) {
                                    mediaUrl = urlAttr
                                }
                            }
                            inItem && currentTag == "media:thumbnail" -> {
                                thumbnail = parser.getAttributeValue(null, "url").orEmpty()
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
                                items.add(
                                    VideoFeedItem(
                                        id = "${category.id}_${items.size}_${mediaUrl.hashCode()}",
                                        title = stripHtml(title),
                                        channel = "${category.label} Open Feed",
                                        durationLabel = "HD Stream",
                                        category = category,
                                        streamUrl = mediaUrl,
                                        thumbnailUrl = thumbnail,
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

    private fun openPublicVideoStreams(category: VideoCategory): List<VideoFeedItem> {
        return when (category) {
            VideoCategory.SPORTS -> listOf(
                VideoFeedItem(
                    id = "sp_1",
                    title = "Subaru Rally Action Highlights",
                    channel = "Open Sports TV",
                    durationLabel = "04:12",
                    category = VideoCategory.SPORTS,
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/SubaruOutbackOnStreetAndDirt.jpg",
                    description = "All-terrain motorsport action stream tested for 10-foot playback."
                ),
                VideoFeedItem(
                    id = "sp_2",
                    title = "Touring Track GT Showcase",
                    channel = "Motorsport Public Feed",
                    durationLabel = "02:30",
                    category = VideoCategory.SPORTS,
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/WeAreGoingOnBullrun.mp4",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/WeAreGoingOnBullrun.jpg",
                    description = "High-speed road rally featurette in HD."
                )
            )
            VideoCategory.COMEDY -> listOf(
                VideoFeedItem(
                    id = "cm_1",
                    title = "Big Buck Bunny (Comedy Short)",
                    channel = "Blender Open Movies",
                    durationLabel = "09:56",
                    category = VideoCategory.COMEDY,
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
                    description = "Classic open-source animated comedy short."
                ),
                VideoFeedItem(
                    id = "cm_2",
                    title = "For Bigger Fun",
                    channel = "TV Comedy Shorts",
                    durationLabel = "01:00",
                    category = VideoCategory.COMEDY,
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ForBiggerFun.jpg",
                    description = "Lighthearted living-room TV comedy clip."
                )
            )
            VideoCategory.ENTERTAINMENT -> listOf(
                VideoFeedItem(
                    id = "ent_1",
                    title = "Tears of Steel (Sci-Fi Film)",
                    channel = "Blender Studio",
                    durationLabel = "12:14",
                    category = VideoCategory.ENTERTAINMENT,
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/TearsOfSteel.mp4",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/TearsOfSteel.jpg",
                    description = "Open-source sci-fi short film in cinema widescreen."
                ),
                VideoFeedItem(
                    id = "ent_2",
                    title = "Sintel (Fantasy Adventure)",
                    channel = "Blender Open Cinema",
                    durationLabel = "14:48",
                    category = VideoCategory.ENTERTAINMENT,
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/Sintel.mp4",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/Sintel.jpg",
                    description = "Award-winning open-source animated fantasy film."
                )
            )
            VideoCategory.KIDS -> listOf(
                VideoFeedItem(
                    id = "kids_1",
                    title = "Big Buck Bunny (Kids Safe)",
                    channel = "YV Kids Cinema",
                    durationLabel = "09:56",
                    category = VideoCategory.KIDS,
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/BigBuckBunny.mp4",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/BigBuckBunny.jpg",
                    description = "Family-friendly animated forest adventure."
                ),
                VideoFeedItem(
                    id = "kids_2",
                    title = "Elephants Dream",
                    channel = "YV Kids Studio",
                    durationLabel = "10:53",
                    category = VideoCategory.KIDS,
                    streamUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ElephantsDream.mp4",
                    thumbnailUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/images/ElephantsDream.jpg",
                    description = "Imaginative animated short film for young learners."
                )
            )
        }
    }

    companion object {
        const val YOURVIEW_NEWS_BASE = "https://news.yourview.in"
    }
}
