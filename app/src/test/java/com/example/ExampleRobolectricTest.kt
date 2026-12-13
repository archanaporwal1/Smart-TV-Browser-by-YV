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
import com.example.data.model.AdBlockLevel
import com.example.data.model.KidsAllowlist
import com.example.data.model.NewsLanguage
import com.example.data.model.SearchEngine
import com.example.data.model.SmartOmniboxResolver
import com.example.data.model.SuggestionSource
import com.example.data.model.VideoCategory
import com.example.data.model.VpnRegion
import com.example.data.repository.BrowserRepository
import com.example.data.repository.ContentFeedRepository
import com.example.ui.BrowserViewModel
import com.example.ui.PinPromptMode
import com.example.ui.browser.TabWebCommand
import com.example.ui.overlays.ComplianceTab
import com.example.ui.overlays.SUPPORT_EMAIL_ADDRESS
import com.example.vpn.DnsPacketCodec
import com.example.vpn.VpnDohBootstrap
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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
            "http://192.168.1.1:8080/status",
            SmartOmniboxResolver.resolveInput("http://192.168.1.1:8080/status", SearchEngine.GOOGLE, forceHttps = true)
        )
        assertEquals(
            "http://localhost:3000/dashboard",
            SmartOmniboxResolver.resolveInput("http://localhost:3000/dashboard", SearchEngine.GOOGLE, forceHttps = true)
        )
        assertEquals(
            "http://10.0.0.5:8080",
            SmartOmniboxResolver.resolveInput("10.0.0.5:8080", SearchEngine.GOOGLE, forceHttps = true)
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
    fun `theme preference persists dark and light mode and compliance contact matches`() {
        assertEquals("yourview.in@gmail.com", SUPPORT_EMAIL_ADDRESS)
        assertTrue(BrowserPreferencesState().isDarkTheme)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = BrowserPreferences(context)
        runBlocking {
            prefs.setDarkTheme(false)
            assertFalse(prefs.preferencesFlow.first().isDarkTheme)
            prefs.setDarkTheme(true)
            assertTrue(prefs.preferencesFlow.first().isDarkTheme)
        }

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

    @Test
    @Config(qualifiers = "w1280dp-h720dp-land-television")
    fun `tv device auto-enables virtual cursor when browsing and persists full screen browsing preference`() {
        assertTrue(BrowserPreferencesState().fullscreenBrowsingEnabled)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val prefs = BrowserPreferences(context)
        runBlocking {
            prefs.setFullscreenBrowsingEnabled(false)
            assertFalse(prefs.preferencesFlow.first().fullscreenBrowsingEnabled)
            prefs.setFullscreenBrowsingEnabled(true)
            assertTrue(prefs.preferencesFlow.first().fullscreenBrowsingEnabled)
        }

        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = BrowserViewModel(app)
        shadowOf(Looper.getMainLooper()).idle()

        vm.openUrlInActiveTab("https://www.google.com/search?q=smart+tv")
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isBrowserOpen)
        assertFalse(vm.uiState.value.isTopBarVisible)
        assertTrue("TV browsing should auto-enable virtual cursor", vm.uiState.value.isCursorModeEnabled)

        // User can manually turn cursor mode off and subsequent navigations respect it
        vm.toggleCursorMode()
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(vm.uiState.value.isCursorModeEnabled)
        vm.openUrlInActiveTab("https://wikipedia.org")
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(vm.uiState.value.isCursorModeEnabled)

        // Toggle back on and verify full-screen toggle updates state and hides toolbar cleanly
        vm.toggleCursorMode()
        vm.setTopBarVisible(true)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isTopBarVisible)
        vm.setFullscreenBrowsingEnabled(true)
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(vm.uiState.value.isTopBarVisible)

        // Turning Full Screen Browsing OFF while browsing immediately reveals toolbar & keeps it visible on navigation
        vm.setFullscreenBrowsingEnabled(false)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isTopBarVisible)
        vm.openUrlInActiveTab("https://nasa.gov")
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isTopBarVisible)
        vm.openNewTab("https://khanacademy.org", incognito = false)
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.isTopBarVisible)

        // selectTab resets video/fullscreen state and applies fullscreen preference
        vm.setFullscreenVideo(true)
        vm.setHtml5VideoPlaying(true)
        val tabIds = vm.uiState.value.tabs.map { it.id }
        vm.selectTab(tabIds.first())
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(vm.uiState.value.isFullscreenVideo)
        assertFalse(vm.uiState.value.isHtml5VideoPlaying)
        assertTrue(vm.uiState.value.isTopBarVisible)

        // Reload clears YouTube guest fallback throttle so sign-in gate can trigger guest mode again
        val ytUrl = "https://www.youtube.com/watch?v=dQw4w9WgXcQ"
        vm.openUrlInActiveTab(ytUrl)
        shadowOf(Looper.getMainLooper()).idle()
        val ytTabId = vm.uiState.value.activeTabId
        vm.onYouTubeSignInGate(ytTabId, "dQw4w9WgXcQ")
        shadowOf(Looper.getMainLooper()).idle()
        vm.showToast("reset toast")
        vm.onWebPageFinished(ytTabId, ytUrl, "YouTube", canBack = false, canFwd = false)
        vm.reloadOrStop()
        shadowOf(Looper.getMainLooper()).idle()
        vm.onYouTubeSignInGate(ytTabId, "dQw4w9WgXcQ")
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(vm.uiState.value.statusToast?.contains("guest", ignoreCase = true) == true)

        // Restore default fullscreen preference for subsequent Robolectric tests sharing DataStore singleton
        runBlocking {
            prefs.setFullscreenBrowsingEnabled(true)
        }
    }

    @Test
    fun `dns packet codec parses ipv4 udp dns queries builds sinkhole answers and verifies round trip`() {
        val clientIp = byteArrayOf(10, 88, 0, 2)
        val dnsIp = byteArrayOf(10, 88, 0, 1)
        val queryPayload = DnsPacketCodec.buildDnsQueryPayload(
            txId = 0x4A1B,
            domain = "ads.doubleclick.net",
            qType = 1
        )
        val wrappedQuery = DnsPacketCodec.buildIpv4UdpResponse(
            srcIp = clientIp,
            dstIp = dnsIp,
            srcPort = 54321,
            dstPort = 53,
            dnsResponse = queryPayload
        )
        val parsed = DnsPacketCodec.parseIpv4UdpDns(wrappedQuery, wrappedQuery.size)
        assertNotNull(parsed)
        assertEquals("ads.doubleclick.net", parsed!!.queryDomain)
        assertEquals(1, parsed.qType)
        assertEquals(54321, parsed.srcPort)
        assertEquals(53, parsed.dstPort)
        assertArrayEquals(clientIp, parsed.srcIp)
        assertArrayEquals(dnsIp, parsed.dstIp)

        val sinkholeA = DnsPacketCodec.buildSinkholeDnsResponse(parsed.dnsPayload, qType = 1)
        assertEquals(0x4A.toByte(), sinkholeA[0])
        assertEquals(0x1B.toByte(), sinkholeA[1])
        assertEquals(1, sinkholeA[7].toInt() and 0xFF) // ANCOUNT = 1
        // Last 4 bytes must be 0.0.0.0
        assertArrayEquals(byteArrayOf(0, 0, 0, 0), sinkholeA.copyOfRange(sinkholeA.size - 4, sinkholeA.size))

        val sinkholeAaaa = DnsPacketCodec.buildSinkholeDnsResponse(
            DnsPacketCodec.buildDnsQueryPayload(txId = 0x1234, domain = "metrics.example.com", qType = 28),
            qType = 28
        )
        assertEquals(1, sinkholeAaaa[7].toInt() and 0xFF)
        assertArrayEquals(ByteArray(16), sinkholeAaaa.copyOfRange(sinkholeAaaa.size - 16, sinkholeAaaa.size))

        val sinkholeHttps = DnsPacketCodec.buildSinkholeDnsResponse(
            DnsPacketCodec.buildDnsQueryPayload(txId = 0x5678, domain = "metrics.example.com", qType = 65),
            qType = 65
        )
        assertEquals(0, sinkholeHttps[7].toInt() and 0xFF)

        val replyPacket = DnsPacketCodec.buildIpv4UdpResponse(
            srcIp = parsed.dstIp,
            dstIp = parsed.srcIp,
            srcPort = 53,
            dstPort = parsed.srcPort,
            dnsResponse = sinkholeA
        )
        val totalLen = ((replyPacket[2].toInt() and 0xFF) shl 8) or (replyPacket[3].toInt() and 0xFF)
        assertEquals(replyPacket.size, totalLen)
        assertEquals(17, replyPacket[9].toInt() and 0xFF)
        assertEquals(53, ((replyPacket[20].toInt() and 0xFF) shl 8) or (replyPacket[21].toInt() and 0xFF))
        assertEquals(54321, ((replyPacket[22].toInt() and 0xFF) shl 8) or (replyPacket[23].toInt() and 0xFF))

        // SERVFAIL response preserves transaction ID and sets RCODE=2 (0x02) with ANCOUNT=0
        val servfail = DnsPacketCodec.buildServfailDnsResponse(parsed.dnsPayload)
        assertEquals(0x4A.toByte(), servfail[0])
        assertEquals(0x1B.toByte(), servfail[1])
        assertEquals(2, servfail[3].toInt() and 0x0F)
        assertEquals(0, servfail[7].toInt() and 0xFF)

        // Extract A-record bytes from sinkhole A response (must yield 0.0.0.0)
        val extracted = DnsPacketCodec.extractARecordBytes(sinkholeA)
        assertEquals(1, extracted.size)
        assertArrayEquals(byteArrayOf(0, 0, 0, 0), extracted[0])

        // DoH bootstrap hosts resolve statically without querying TUN DNS
        assertTrue(VpnDohBootstrap.isDohBootstrapHost("dns.adguard-dns.com."))
        assertTrue(VpnDohBootstrap.isDohBootstrapHost("DNS.GOOGLE"))
        assertFalse(VpnDohBootstrap.isDohBootstrapHost("ads.doubleclick.net"))
        assertEquals(listOf("94.140.14.14", "94.140.15.15"), VpnDohBootstrap.lookupBootstrapIps("dns.adguard-dns.com"))
    }

    @Test
    fun `vpn region migrates legacy ids and adblocker enforces strict mode cookie rules and allowlist`() {
        assertEquals(VpnRegion.ADGUARD_DOH, VpnRegion.fromId("IN_BOM"))
        assertEquals(VpnRegion.CLOUDFLARE_SEC, VpnRegion.fromId("SG_SIN"))
        assertEquals(VpnRegion.CLOUDFLARE_SEC, VpnRegion.fromId("DE_FRA"))
        assertEquals(VpnRegion.QUAD9_THREAT, VpnRegion.fromId("UK_LON"))
        assertEquals(VpnRegion.GOOGLE_DOH, VpnRegion.fromId("US_SJC"))
        assertEquals(VpnRegion.ADGUARD_DOH, VpnRegion.fromId("UNKNOWN"))

        val context = ApplicationProvider.getApplicationContext<Context>()
        val engine = AdBlockerEngine(context)
        engine.ensureLoaded()

        // Standard mode leaves strict analytics script alone, Strict mode blocks it
        engine.updateConfig(
            level = AdBlockLevel.STANDARD,
            cookieBannerBlockEnabled = true,
            allowlistedHosts = emptySet()
        )
        assertNull(
            engine.findBlockedHost(
                requestUrl = "https://connect.facebook.net/en_US/fbevents.js",
                pageHost = "news.example.org",
                adBlockerEnabled = true
            )
        )
        assertEquals(
            "cdn.cookielaw.org",
            engine.findBlockedHost(
                requestUrl = "https://cdn.cookielaw.org/scripttemplates/otSDKStub.js",
                pageHost = "news.example.org",
                adBlockerEnabled = true
            )
        )
        assertTrue(engine.shouldBlockDnsDomain("ads.doubleclick.net"))
        assertTrue(engine.shouldBlockDnsDomain("cdn.cookielaw.org"))
        assertFalse(engine.shouldBlockDnsDomain("r3---sn-abcd.googlevideo.com"))

        engine.updateConfig(
            level = AdBlockLevel.STRICT,
            cookieBannerBlockEnabled = false,
            allowlistedHosts = emptySet()
        )
        assertEquals(
            "connect.facebook.net",
            engine.findBlockedHost(
                requestUrl = "https://connect.facebook.net/en_US/fbevents.js",
                pageHost = "news.example.org",
                adBlockerEnabled = true
            )
        )
        assertEquals(
            "news.example.org",
            engine.findBlockedHost(
                requestUrl = "https://news.example.org/cdn-cgi/rum?foo=1",
                pageHost = "news.example.org",
                adBlockerEnabled = true
            )
        )
        assertNull(
            engine.findBlockedHost(
                requestUrl = "https://cdn.cookielaw.org/scripttemplates/otSDKStub.js",
                pageHost = "news.example.org",
                adBlockerEnabled = true
            )
        )

        // Allowlisting a host bypasses both network blocking and cosmetic ad CSS JS
        engine.updateConfig(
            level = AdBlockLevel.STRICT,
            cookieBannerBlockEnabled = true,
            allowlistedHosts = setOf("news.example.org")
        )
        assertTrue(engine.isHostAllowlisted("www.news.example.org"))
        assertNull(
            engine.findBlockedHost(
                requestUrl = "https://ads.doubleclick.net/pagead.js",
                pageHost = "www.news.example.org",
                adBlockerEnabled = true
            )
        )
        assertEquals("", engine.buildCosmeticAdHideJs("news.example.org"))
        assertTrue(engine.buildCosmeticAdHideJs("youtube.com").contains("__yvAdObserver"))

        // Extended tracking param stripping
        val stripped = engine.stripTrackingParams(
            "https://example.org/article?id=99&gbraid=abc&mc_cid=xyz&si=share123",
            stripEnabled = true
        )
        assertTrue(stripped.contains("id=99"))
        assertFalse(stripped.contains("gbraid"))
        assertFalse(stripped.contains("mc_cid"))
        assertFalse(stripped.contains("si="))

        // Web Night Filter scripts keep expected style ID
        assertTrue(AdBlockerEngine.WEB_DARK_FILTER_JS.contains("__yv_web_dark_filter"))
        assertTrue(AdBlockerEngine.WEB_DARK_FILTER_REMOVE_JS.contains("__yv_web_dark_filter"))
    }

    @Test
    fun `view model handles omnibox suggestions duplicate close other tabs per site ad counters and web night filter`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = BrowserPreferences(app)
        val vm = BrowserViewModel(app)
        try {
            shadowOf(Looper.getMainLooper()).idle()

            fun waitUntilMain(condition: () -> Boolean) {
                var attempts = 0
                while (!condition() && attempts < 50) {
                    Thread.sleep(30)
                    shadowOf(Looper.getMainLooper()).idle()
                    attempts++
                }
            }

            // Seed bookmark so omnibox autocomplete has deterministic match
            vm.saveBookmark("Space Portal", "https://spaceplace.nasa.gov")
            waitUntilMain { vm.uiState.value.bookmarks.any { it.url.contains("spaceplace.nasa.gov") } }
            assertTrue(vm.uiState.value.bookmarks.any { it.url.contains("spaceplace.nasa.gov") })

            vm.updateOmniboxInput("space")
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(
                vm.uiState.value.omniboxSuggestions.any {
                    it.url.contains("spaceplace.nasa.gov") &&
                        (it.source == SuggestionSource.BOOKMARK || it.source == SuggestionSource.QUICKLINK)
                }
            )

            // Open suggestion and verify ad counters + host-change reset
            vm.openSuggestion(vm.uiState.value.omniboxSuggestions.first { it.url.contains("spaceplace.nasa.gov") })
            shadowOf(Looper.getMainLooper()).idle()
            val tab1 = vm.uiState.value.activeTabId
            vm.onAdBlocked(tab1, "ads.doubleclick.net")
            vm.onAdBlocked(tab1, "ads.doubleclick.net")
            vm.onAdBlocked(tab1, "analytics.example.net")
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(3, vm.uiState.value.activeTab.blockedCount)
            assertEquals(2, vm.uiState.value.activeTab.blockedDomainCounts["ads.doubleclick.net"])
            assertEquals(1, vm.uiState.value.activeTab.blockedDomainCounts["analytics.example.net"])

            // Same host navigation preserves counters; different host resets them
            vm.onWebPageStarted(tab1, "https://spaceplace.nasa.gov/solar-system")
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(3, vm.uiState.value.activeTab.blockedCount)
            vm.onWebPageStarted(tab1, "https://en.wikipedia.org/wiki/Moon")
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(0, vm.uiState.value.activeTab.blockedCount)
            assertTrue(vm.uiState.value.activeTab.blockedDomainCounts.isEmpty())

            // Couch Zoom presets
            vm.setZoomPercentActiveTab(125)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(125, vm.uiState.value.activeTab.zoomPercent)

            // Web Night Filter emits ApplyWebDarkFilter command immediately & updates preferences
            val darkCmd = runBlocking {
                val deferred = async(start = CoroutineStart.UNDISPATCHED) {
                    withTimeout(3_000L) {
                        vm.webCommands.first { it is TabWebCommand.ApplyWebDarkFilter } as TabWebCommand.ApplyWebDarkFilter
                    }
                }
                vm.setWebDarkFilterEnabled(true)
                deferred.await()
            }
            assertTrue(darkCmd.enabled)
            waitUntilMain { vm.uiState.value.preferences.webDarkFilterEnabled }
            assertTrue(vm.uiState.value.preferences.webDarkFilterEnabled)

            // AdBlock level & per-site whitelist toggle
            vm.setAdBlockLevel(AdBlockLevel.STRICT)
            waitUntilMain { vm.uiState.value.preferences.adBlockLevel == AdBlockLevel.STRICT }
            assertEquals(AdBlockLevel.STRICT, vm.uiState.value.preferences.adBlockLevel)

            vm.toggleSiteAdBlockAllowlist("en.wikipedia.org")
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(vm.adBlockerEngine.isHostAllowlisted("en.wikipedia.org"))
            vm.toggleSiteAdBlockAllowlist("en.wikipedia.org")
            shadowOf(Looper.getMainLooper()).idle()
            assertFalse(vm.adBlockerEngine.isHostAllowlisted("en.wikipedia.org"))

            // Duplicate tab and close other tabs
            val countBeforeDup = vm.uiState.value.tabs.size
            vm.duplicateTab(tab1)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(countBeforeDup + 1, vm.uiState.value.tabs.size)
            val duplicatedTabId = vm.uiState.value.activeTabId
            assertEquals(125, vm.uiState.value.activeTab.zoomPercent)

            vm.closeOtherTabs(duplicatedTabId)
            shadowOf(Looper.getMainLooper()).idle()
            assertEquals(1, vm.uiState.value.tabs.size)
            assertEquals(duplicatedTabId, vm.uiState.value.activeTabId)

            // Incognito hides history omnibox suggestions
            vm.openNewTab("https://example.org", incognito = true)
            vm.updateOmniboxInput("space")
            shadowOf(Looper.getMainLooper()).idle()
            assertTrue(vm.uiState.value.isIncognitoMode)
            assertTrue(vm.uiState.value.omniboxSuggestions.none { it.source == SuggestionSource.HISTORY })
        } finally {
            runBlocking {
                prefs.setAdBlockLevel(AdBlockLevel.STANDARD)
                prefs.setCookieBannerBlockEnabled(true)
                prefs.setWebDarkFilterEnabled(false)
                prefs.setAdBlockerEnabled(true)
                prefs.setHostAdAllowlisted("en.wikipedia.org", false)
                prefs.setVpnDnsFilterEnabled(true)
                prefs.setFullscreenBrowsingEnabled(true)
            }
        }
    }
}
