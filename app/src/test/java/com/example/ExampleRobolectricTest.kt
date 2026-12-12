package com.example

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.os.Looper
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.adblock.AdBlockerEngine
import com.example.data.local.AppDatabase
import com.example.data.local.BrowserPreferences
import com.example.data.local.BrowserPreferencesState
import com.example.data.local.HistoryEntity
import com.example.data.local.PinSecurityManager
import com.example.data.model.KidsAllowlist
import com.example.data.model.NewsLanguage
import com.example.data.model.SearchEngine
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.VideoCategory
import com.example.data.repository.BrowserRepository
import com.example.data.repository.ContentFeedRepository
import com.example.ui.BrowserViewModel
import com.example.ui.PinPromptMode
import com.example.ui.browser.TabWebCommand
import com.example.ui.overlays.ComplianceTab
import com.example.ui.overlays.SUPPORT_EMAIL_ADDRESS
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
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
        assertEquals(
            "https://example.com/news",
            SmartOmniboxResolver.normalizeUrlForMatch("https://www.example.com/news/")
        )
        assertEquals(
            "dQw4w9WgXcQ",
            SmartOmniboxResolver.extractYouTubeVideoId("https://www.youtube.com/watch?v=dQw4w9WgXcQ&t=5s")
        )
        assertEquals(
            "M7lc1UVf-VE",
            SmartOmniboxResolver.extractYouTubeVideoId("https://youtu.be/M7lc1UVf-VE")
        )
        assertEquals(
            "abcDEF12345",
            SmartOmniboxResolver.extractYouTubeVideoId("https://m.youtube.com/shorts/abcDEF12345")
        )
        assertNull(SmartOmniboxResolver.extractYouTubeVideoId("https://wikipedia.org/wiki/Android"))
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
    fun `ad blocker engine blocks third party ads strips trackers and detects streaming hosts`() {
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

        val cleaned = engine.stripTrackingParams(
            rawUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ&utm_source=share&fbclid=12345&gclid=abc",
            stripEnabled = true
        )
        assertTrue(cleaned.contains("v=dQw4w9WgXcQ"))
        assertFalse(cleaned.contains("utm_source"))
        assertFalse(cleaned.contains("fbclid"))
        assertFalse(cleaned.contains("gclid"))

        assertTrue(AdBlockerEngine.isMediaStreamingHost("www.youtube.com"))
        assertTrue(AdBlockerEngine.isMediaStreamingHost("m.youtube.com"))
        assertTrue(AdBlockerEngine.isMediaStreamingHost("youtube-nocookie.com"))
        assertFalse(AdBlockerEngine.isMediaStreamingHost("tracker-ad-network.example"))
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
    fun `repository deduplicates history clears by time range and manages normalized bookmarks`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        try {
            val repo = BrowserRepository(
                dao = db.browserDao(),
                preferences = BrowserPreferences(context),
                pinSecurity = PinSecurityManager(context),
                feedRepository = ContentFeedRepository()
            )

            repo.recordHistory("Example Home", "https://example.org/")
            repo.recordHistory("Example Updated", "https://example.org")
            val hist = repo.historyFlow.first()
            assertEquals(1, hist.size)
            assertEquals("Example Updated", hist.first().title)

            val now = System.currentTimeMillis()
            db.browserDao().insertHistory(
                HistoryEntity(title = "Old Visit", url = "https://old.example.org", visitedAt = now - 3L * 60L * 60L * 1000L)
            )
            repo.clearHistorySince(now - 60L * 60L * 1000L)
            val remainingHist = repo.historyFlow.first()
            assertEquals(1, remainingHist.size)
            assertEquals("Old Visit", remainingHist.first().title)

            assertTrue(repo.toggleBookmark("Wikipedia", "https://www.wikipedia.org/"))
            val savedId = repo.bookmarksFlow.first().first().id
            repo.updateBookmark(savedId, "Wiki Home", "https://wikipedia.org")
            val updatedBm = repo.bookmarksFlow.first().first()
            assertEquals("Wiki Home", updatedBm.title)
            assertEquals("https://wikipedia.org", updatedBm.url)
            assertFalse(repo.toggleBookmark("Wiki", "https://www.wikipedia.org/"))
            assertTrue(repo.bookmarksFlow.first().isEmpty())
        } finally {
            db.close()
        }
    }

    @Test
    fun `view model handles tab reopen zoom find in page and optional guest sign in`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = BrowserViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()

        vm.openUrlInActiveTab("https://www.youtube.com/watch?v=dQw4w9WgXcQ")
        shadowOf(Looper.getMainLooper()).idle()
        val initialTabId = vm.uiState.value.activeTabId
        assertFalse(vm.uiState.value.pinPromptMode != null)

        vm.zoomInActiveTab()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(115, vm.uiState.value.activeTab.zoomPercent)
        vm.resetZoomActiveTab()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(100, vm.uiState.value.activeTab.zoomPercent)

        vm.openFindInPage()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isFindBarVisible)
        vm.updateFindQuery("video")
        vm.onFindResultsUpdated(initialTabId, 1, 4)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, vm.uiState.value.findCurrentMatch)
        assertEquals(4, vm.uiState.value.findTotalMatches)
        vm.closeFindInPage()
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(vm.uiState.value.isFindBarVisible)

        vm.openNewTab("https://wikipedia.org", incognito = false)
        shadowOf(Looper.getMainLooper()).idle()
        val wikiTabId = vm.uiState.value.activeTabId
        vm.closeTab(wikiTabId)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(1, vm.uiState.value.recentlyClosedTabs.size)
        vm.reopenLastClosedTab()
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, vm.uiState.value.recentlyClosedTabs.size)
        assertEquals("https://wikipedia.org", vm.uiState.value.activeTab.url)

        // YouTube sign-in gate triggers guest mode smoothly without requiring any sign-in
        vm.onYouTubeSignInGate(initialTabId, "dQw4w9WgXcQ")
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.statusToast?.contains("guest", ignoreCase = true) == true)

        // PIN prompt is only optional (not shown until user sets a Kids PIN)
        assertEquals(null, vm.uiState.value.pinPromptMode)
        vm.setSettingsOpen(true)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isSettingsOpen)
        vm.setSettingsOpen(false)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(PinPromptMode.AUTHORIZE_PARENT_ACCESS == vm.uiState.value.pinPromptMode)

        // History drawer opens cleanly on tab index 1 and supports tab switching
        vm.setBookmarksDrawerOpen(true, initialTab = 1)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isBookmarksDrawerOpen)
        assertEquals(1, vm.uiState.value.bookmarksDrawerInitialTab)
        vm.setBookmarksDrawerTab(0)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(0, vm.uiState.value.bookmarksDrawerInitialTab)
        vm.setBookmarksDrawerOpen(false)

        // Incognito sessions never record visited pages into History
        vm.openNewTab("https://private.example.org", incognito = true)
        shadowOf(Looper.getMainLooper()).idle()
        val incogId = vm.uiState.value.activeTabId
        assertTrue(vm.uiState.value.isIncognitoMode)
        vm.onWebPageFinished(incogId, "https://private.example.org/secret", "Private Page", canBack = false, canFwd = false)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.history.none { it.url.contains("private.example.org") })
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
                <author><name>Google &amp; Android Developers</name></author>
                <media:thumbnail url="https://i.ytimg.com/vi/M7lc1UVf-VE/hqdefault.jpg" />
              </entry>
            </feed>
        """.trimIndent()
        val atomVideos = repo.parseYouTubeAtomXml(sampleYtAtom, VideoCategory.TRENDING)
        assertEquals(1, atomVideos.size)
        assertEquals("M7lc1UVf-VE", atomVideos.first().youtubeVideoId)
        assertEquals("YouTube Developers Live", atomVideos.first().title)
        assertEquals("Google & Android Developers", atomVideos.first().channel)

        val multiEnclosureRss = """
            <rss version="2.0">
              <channel>
                <item>
                  <title>Classic Cartoon</title>
                  <description><![CDATA[<img src="https://archive.org/services/img/cartoon1" /><p>Fun episode</p>]]></description>
                  <enclosure url="https://archive.org/download/c1/clip.ogv" type="video/ogg" />
                  <enclosure url="https://archive.org/download/c1/clip.mp4" type="video/mp4" />
                </item>
              </channel>
            </rss>
        """.trimIndent()
        val rssVideos = repo.parseVideoRss(multiEnclosureRss, VideoCategory.KIDS)
        assertEquals(1, rssVideos.size)
        assertEquals("https://archive.org/download/c1/clip.mp4", rssVideos.first().streamUrl)
        assertEquals("https://archive.org/services/img/cartoon1", rssVideos.first().thumbnailUrl)

        val duplicateAtomXml = """
            <feed xmlns:yt="http://www.youtube.com/xml/schemas/2015" xmlns:media="http://search.yahoo.com/mrss/">
              <entry>
                <yt:videoId>dupVid123</yt:videoId>
                <title>First Copy</title>
                <author><name>Chan A</name></author>
              </entry>
              <entry>
                <yt:videoId>dupVid123</yt:videoId>
                <title>Duplicate Copy</title>
                <author><name>Chan A</name></author>
              </entry>
            </feed>
        """.trimIndent()
        val dedupedAtom = repo.parseYouTubeAtomXml(duplicateAtomXml, VideoCategory.TRENDING)
        assertEquals(1, dedupedAtom.size)

        val duplicateWpJson = """
            [
              { "id": 7, "date": "2026-12-10", "link": "https://news.yourview.in/a", "title": { "rendered": "Article A" }, "excerpt": { "rendered": "Desc A" } },
              { "id": 7, "date": "2026-12-10", "link": "https://news.yourview.in/b", "title": { "rendered": "Article B" }, "excerpt": { "rendered": "Desc B" } }
            ]
        """.trimIndent()
        val wpDupArticles = repo.parseWordPressPostsJson(duplicateWpJson, NewsLanguage.ENGLISH)
        assertEquals(2, wpDupArticles.size)
        assertEquals(2, wpDupArticles.map { it.id }.toSet().size)
    }

    @Test
    fun `offline video streams provide valid mp4 urls without retired 403 or html links`() {
        val repo = ContentFeedRepository()
        VideoCategory.entries.forEach { category ->
            val streams = repo.openPublicVideoStreams(category)
            assertTrue("Expected streams for $category", streams.isNotEmpty())
            streams.forEach { item ->
                assertTrue(item.streamUrl.endsWith(".mp4", ignoreCase = true))
                assertFalse(item.streamUrl.contains("commondatastorage.googleapis.com"))
                assertFalse(item.streamUrl.contains("youtube.com/watch"))
                assertTrue(item.thumbnailUrl.startsWith("https://"))
            }
        }
    }

    @Test
    fun `view model resets pip playback flags on hub return and emits incognito tab ids on exit`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = BrowserViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()

        vm.openUrlInActiveTab("https://wikipedia.org")
        vm.setFullscreenVideo(true)
        vm.setHtml5VideoPlaying(true)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isFullscreenVideo)
        assertTrue(vm.uiState.value.isHtml5VideoPlaying)

        vm.returnToContentHub()
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(vm.uiState.value.isBrowserOpen)
        assertFalse(vm.uiState.value.isFullscreenVideo)
        assertFalse(vm.uiState.value.isHtml5VideoPlaying)

        // Exiting incognito passes the exact incognito tabId(s) to WipeIncognitoData
        vm.openNewTab("https://private.example.org", incognito = true)
        shadowOf(Looper.getMainLooper()).idle()
        val incogTabId = vm.uiState.value.activeTabId
        val wipeDeferred = async(start = CoroutineStart.UNDISPATCHED) {
            withTimeout(5_000L) {
                vm.webCommands.first { it is TabWebCommand.WipeIncognitoData } as TabWebCommand.WipeIncognitoData
            }
        }
        vm.requestToggleIncognito()
        shadowOf(Looper.getMainLooper()).idle()
        val wipeCmd = wipeDeferred.await()
        assertTrue(wipeCmd.tabIds.contains(incogTabId))
        assertFalse(vm.uiState.value.isIncognitoMode)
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

    @Test
    @Config(qualifiers = "w360dp-h780dp-port")
    fun `main activity launches cleanly on compact phone screen`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        controller.create().start().resume()
        controller.pause().stop().destroy()
    }

    @Test
    @Config(qualifiers = "w680dp-h840dp-land")
    fun `main activity launches cleanly on medium foldable or tablet screen`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        controller.create().start().resume()
        controller.pause().stop().destroy()
    }

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-television")
    fun `main activity launches cleanly on expanded smart TV screen`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java)
        controller.create().start().resume()
        controller.pause().stop().destroy()
    }

    @Test
    fun `theme preference persists dark and light mode and compliance contact matches`() = runBlocking {
        assertEquals("yourview.in@gmail.com", SUPPORT_EMAIL_ADDRESS)
        assertTrue(BrowserPreferencesState().isDarkTheme)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = BrowserPreferences(context)
        prefs.setDarkTheme(false)
        assertFalse(prefs.preferencesFlow.first().isDarkTheme)
        prefs.setDarkTheme(true)
        assertTrue(prefs.preferencesFlow.first().isDarkTheme)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = BrowserViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isWelcomeVisible)
        vm.dismissWelcomeScreen()
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(vm.uiState.value.isWelcomeVisible)

        vm.openComplianceDialog(ComplianceTab.PRIVACY)
        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(ComplianceTab.PRIVACY, vm.uiState.value.activeComplianceTab)
        vm.closeComplianceDialog()
        shadowOf(Looper.getMainLooper()).idle()
        assertNull(vm.uiState.value.activeComplianceTab)
    }
}
