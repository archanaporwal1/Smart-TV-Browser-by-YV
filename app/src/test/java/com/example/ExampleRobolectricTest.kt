package com.example

import android.content.Context
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import com.example.adblock.AdBlockerEngine
import com.example.data.local.PinSecurityManager
import com.example.data.model.KidsAllowlist
import com.example.data.model.NewsLanguage
import com.example.data.model.SearchEngine
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.VideoCategory
import com.example.data.repository.ContentFeedRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ExampleRobolectricTest {

    @Test
    fun `app name matches Smart TV Browser by YV`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Smart TV Browser by YV", appName)
    }

    @Test
    fun `smart omnibox resolves domains search engines and https upgrades`() {
        assertEquals(
            "https://wikipedia.org",
            SmartOmniboxResolver.resolveInput("wikipedia.org", SearchEngine.GOOGLE, forceHttps = true)
        )
        assertEquals(
            "https://example.org/test",
            SmartOmniboxResolver.resolveInput("http://example.org/test", SearchEngine.GOOGLE, forceHttps = true)
        )
        assertEquals(
            "http://192.168.1.1:8080/status",
            SmartOmniboxResolver.resolveInput("http://192.168.1.1:8080/status", SearchEngine.GOOGLE, forceHttps = false)
        )
        assertEquals(
            "https://www.bing.com/search?q=android%20tv%20browser",
            SmartOmniboxResolver.resolveInput("android tv browser", SearchEngine.BING, forceHttps = true)
        )
        assertEquals(
            "https://search.yahoo.com/search?p=kotlin%20compose",
            SmartOmniboxResolver.resolveInput("kotlin compose", SearchEngine.YAHOO, forceHttps = true)
        )
    }

    @Test
    fun `kids allowlist permits educational sites and blocks general domains`() {
        assertTrue(KidsAllowlist.isUrlAllowed("https://en.wikipedia.org/wiki/Solar_System"))
        assertTrue(KidsAllowlist.isUrlAllowed("https://www.khanacademy.org/math"))
        assertTrue(KidsAllowlist.isUrlAllowed("https://spaceplace.nasa.gov/"))
        assertFalse(KidsAllowlist.isUrlAllowed("https://example-social-media.com/feed"))
        assertFalse(KidsAllowlist.isUrlAllowed(""))
    }

    @Test
    fun `ad blocker engine blocks third party ad domains`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = AdBlockerEngine(context)
        engine.ensureLoaded()

        assertTrue(
            engine.isAdRequest(
                requestUrl = "https://ads.sub.doubleclick.net/pixel.js",
                pageHost = "example.com",
                adBlockerEnabled = true
            )
        )
        assertFalse(
            engine.isAdRequest(
                requestUrl = "https://ads.sub.doubleclick.net/pixel.js",
                pageHost = "example.com",
                adBlockerEnabled = false
            )
        )
        assertFalse(
            engine.isAdRequest(
                requestUrl = "https://en.wikipedia.org/wiki/Android_TV",
                pageHost = "en.wikipedia.org",
                adBlockerEnabled = true
            )
        )
    }

    @Test
    fun `pin security manager sets verifies and clears 4 digit pins`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pinManager = PinSecurityManager(context)

        pinManager.setKidsPin("1234")
        assertTrue(pinManager.hasKidsPin())
        assertTrue(pinManager.verifyKidsPin("1234"))
        assertFalse(pinManager.verifyKidsPin("9999"))

        pinManager.setIncognitoPin("5678")
        assertTrue(pinManager.hasIncognitoPin())
        assertTrue(pinManager.verifyIncognitoPin("5678"))
        assertFalse(pinManager.verifyIncognitoPin("0000"))

        pinManager.clearIncognitoPin()
        assertFalse(pinManager.hasIncognitoPin())
    }

    @Test
    fun `content feed repository parses regional news and video rss feeds`() {
        val repo = ContentFeedRepository()
        val sampleNewsRss = """
            <rss version="2.0">
              <channel>
                <item>
                  <title>India Space Mission Update</title>
                  <link>https://news.example.in/space</link>
                  <pubDate>Thu, 10 Dec 2026 10:00:00 GMT</pubDate>
                  <source>Science Daily</source>
                  <description><![CDATA[<p>New orbital launch update.</p>]]></description>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val articles = repo.parseGoogleNewsRss(sampleNewsRss, NewsLanguage.HINDI)
        assertEquals(1, articles.size)
        assertEquals("India Space Mission Update", articles.first().title)
        assertEquals(NewsLanguage.HINDI, articles.first().language)

        val sampleVideoRss = """
            <rss version="2.0">
              <channel>
                <item>
                  <title>Open Space Flight</title>
                  <description>High-res clip</description>
                  <enclosure url="https://cdn.example.org/clip.mp4" type="video/mp4" />
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val videos = repo.parseVideoRss(sampleVideoRss, VideoCategory.SPORTS)
        assertEquals(1, videos.size)
        assertEquals("https://cdn.example.org/clip.mp4", videos.first().streamUrl)

        val wpJson = """
            [
              {
                "id": 42,
                "date": "2026-12-10T09:30:00",
                "link": "https://news.yourview.in/smart-tv-update/",
                "title": { "rendered": "YourView Launches Smart TV News Hub" },
                "excerpt": { "rendered": "<p>Fast 10-foot living room news experience.</p>" }
              }
            ]
        """.trimIndent()
        val wpArticles = repo.parseWordPressPostsJson(wpJson, NewsLanguage.ENGLISH)
        assertEquals(1, wpArticles.size)
        assertTrue(wpArticles.first().isFromYourView)
        assertEquals("YourView Launches Smart TV News Hub", wpArticles.first().title)

        val htmlSample = """
            <html>
              <head>
                <link rel="alternate" type="application/rss+xml" href="/feed/" />
              </head>
              <body>
                <h2><a href="/top-tech-story/">Next-Gen Smart TV Browsing Arrives</a></h2>
              </body>
            </html>
        """.trimIndent()
        assertEquals("https://news.yourview.in/feed/", repo.discoverAlternateRssLink(htmlSample))
        val htmlArticles = repo.parseHtmlHeadlines(htmlSample, NewsLanguage.ENGLISH)
        assertEquals(1, htmlArticles.size)
        assertEquals("https://news.yourview.in/top-tech-story/", htmlArticles.first().linkUrl)
    }

    @Test
    fun `content feed repository parses youtube trending html json and atom xml`() {
        val repo = ContentFeedRepository()
        val sampleYtHtml = """
            <html><body>
            <script>var ytInitialData = {"contents":{"twoColumnBrowseResultsRenderer":{"tabs":[{"tabRenderer":{"content":{"sectionListRenderer":{"contents":[{"itemSectionRenderer":{"contents":[{"videoRenderer":{"videoId":"dQw4w9WgXcQ","title":{"runs":[{"text":"Trending Live Highlight"}]},"ownerText":{"runs":[{"text":"YourView Sports"}]},"lengthText":{"simpleText":"04:12"},"shortViewCountText":{"simpleText":"1.2M views"}}}]}}]}}}}]}}};</script>
            </body></html>
        """.trimIndent()

        val ytVideos = repo.parseYouTubeTrendingHtml(sampleYtHtml, VideoCategory.TRENDING)
        assertEquals(1, ytVideos.size)
        assertEquals("dQw4w9WgXcQ", ytVideos.first().youtubeVideoId)
        assertEquals("Trending Live Highlight", ytVideos.first().title)
        assertEquals("YourView Sports", ytVideos.first().channel)
        assertEquals("04:12", ytVideos.first().durationLabel)
        assertEquals("https://www.youtube.com/watch?v=dQw4w9WgXcQ", ytVideos.first().watchUrl)

        val sampleYtAtom = """
            <feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns:media="http://search.yahoo.com/mrss/">
              <entry>
                <yt:videoId>M7lc1UVf-VE</yt:videoId>
                <title>YouTube Developers Live</title>
                <author><name>Google Developers</name></author>
                <media:thumbnail url="https://i.ytimg.com/vi/M7lc1UVf-VE/hqdefault.jpg" />
              </entry>
            </feed>
        """.trimIndent()
        val atomVideos = repo.parseYouTubeAtomXml(sampleYtAtom, VideoCategory.TRENDING)
        assertEquals(1, atomVideos.size)
        assertEquals("M7lc1UVf-VE", atomVideos.first().youtubeVideoId)
        assertEquals("YouTube Developers Live", atomVideos.first().title)
        assertEquals("Google Developers", atomVideos.first().channel)
    }

    @Test
    fun `main activity handles PiP lifecycle callbacks without crashing`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        val activity = controller.create().start().resume().get()
        controller.userLeaving()
        activity.onPictureInPictureModeChanged(true, Configuration())
        activity.onPictureInPictureModeChanged(false, Configuration())
        controller.pause().stop().destroy()
    }
}
