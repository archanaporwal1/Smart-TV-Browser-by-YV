package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AdBlockLevel
import com.example.data.model.NewsLanguage
import com.example.data.model.SearchEngine
import com.example.data.model.UserAgentMode
import com.example.data.model.VpnRegion
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.browserPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "yv_tv_browser_preferences",
    corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() }
)

data class BrowserPreferencesState(
    val searchEngine: SearchEngine = SearchEngine.GOOGLE,
    val userAgentMode: UserAgentMode = UserAgentMode.TV,
    val adBlockerEnabled: Boolean = true,
    val adBlockLevel: AdBlockLevel = AdBlockLevel.STANDARD,
    val cookieBannerBlockEnabled: Boolean = true,
    val secureModeEnabled: Boolean = true,
    val kidsModeEnabled: Boolean = false,
    val isDarkTheme: Boolean = true,
    val webDarkFilterEnabled: Boolean = false,
    val fullscreenBrowsingEnabled: Boolean = true,
    val newsLanguage: NewsLanguage = NewsLanguage.ENGLISH,
    val vpnRegion: VpnRegion = VpnRegion.ADGUARD_DOH,
    val vpnDnsFilterEnabled: Boolean = true,
    val allowlistedAdHosts: Set<String> = emptySet(),
    val hasSeededQuicklinks: Boolean = false
)

class BrowserPreferences(private val context: Context) {

    private object Keys {
        val SEARCH_ENGINE = stringPreferencesKey("search_engine")
        val USER_AGENT_MODE = stringPreferencesKey("user_agent_mode")
        val AD_BLOCKER_ENABLED = booleanPreferencesKey("ad_blocker_enabled")
        val AD_BLOCK_LEVEL = stringPreferencesKey("ad_block_level")
        val COOKIE_BANNER_BLOCK_ENABLED = booleanPreferencesKey("cookie_banner_block_enabled")
        val SECURE_MODE_ENABLED = booleanPreferencesKey("secure_mode_enabled")
        val KIDS_MODE_ENABLED = booleanPreferencesKey("kids_mode_enabled")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val WEB_DARK_FILTER_ENABLED = booleanPreferencesKey("web_dark_filter_enabled")
        val FULLSCREEN_BROWSING = booleanPreferencesKey("fullscreen_browsing")
        val NEWS_LANGUAGE = stringPreferencesKey("news_language")
        val VPN_REGION = stringPreferencesKey("vpn_region")
        val VPN_DNS_FILTER_ENABLED = booleanPreferencesKey("vpn_dns_filter_enabled")
        val ALLOWLISTED_AD_HOSTS = stringSetPreferencesKey("allowlisted_ad_hosts")
        val HAS_SEEDED_QUICKLINKS = booleanPreferencesKey("has_seeded_quicklinks")
    }

    val preferencesFlow: Flow<BrowserPreferencesState> = context.browserPrefsDataStore.data
        .catch { emit(emptyPreferences()) }
        .map { p ->
            BrowserPreferencesState(
                searchEngine = SearchEngine.fromId(p[Keys.SEARCH_ENGINE]),
                userAgentMode = UserAgentMode.fromId(p[Keys.USER_AGENT_MODE]),
                adBlockerEnabled = p[Keys.AD_BLOCKER_ENABLED] ?: true,
                adBlockLevel = AdBlockLevel.fromId(p[Keys.AD_BLOCK_LEVEL]),
                cookieBannerBlockEnabled = p[Keys.COOKIE_BANNER_BLOCK_ENABLED] ?: true,
                secureModeEnabled = p[Keys.SECURE_MODE_ENABLED] ?: true,
                kidsModeEnabled = p[Keys.KIDS_MODE_ENABLED] ?: false,
                isDarkTheme = p[Keys.IS_DARK_THEME] ?: true,
                webDarkFilterEnabled = p[Keys.WEB_DARK_FILTER_ENABLED] ?: false,
                fullscreenBrowsingEnabled = p[Keys.FULLSCREEN_BROWSING] ?: true,
                newsLanguage = NewsLanguage.fromId(p[Keys.NEWS_LANGUAGE]),
                vpnRegion = VpnRegion.fromId(p[Keys.VPN_REGION]),
                vpnDnsFilterEnabled = p[Keys.VPN_DNS_FILTER_ENABLED] ?: true,
                allowlistedAdHosts = p[Keys.ALLOWLISTED_AD_HOSTS]?.map {
                    it.trim().lowercase().removePrefix("www.")
                }?.filter { it.isNotBlank() }?.toSet() ?: emptySet(),
                hasSeededQuicklinks = p[Keys.HAS_SEEDED_QUICKLINKS] ?: false
            )
        }

    suspend fun setSearchEngine(engine: SearchEngine) {
        context.browserPrefsDataStore.edit { it[Keys.SEARCH_ENGINE] = engine.id }
    }

    suspend fun setUserAgentMode(mode: UserAgentMode) {
        context.browserPrefsDataStore.edit { it[Keys.USER_AGENT_MODE] = mode.id }
    }

    suspend fun setAdBlockerEnabled(enabled: Boolean) {
        context.browserPrefsDataStore.edit { it[Keys.AD_BLOCKER_ENABLED] = enabled }
    }

    suspend fun setAdBlockLevel(level: AdBlockLevel) {
        context.browserPrefsDataStore.edit { it[Keys.AD_BLOCK_LEVEL] = level.id }
    }

    suspend fun setCookieBannerBlockEnabled(enabled: Boolean) {
        context.browserPrefsDataStore.edit { it[Keys.COOKIE_BANNER_BLOCK_ENABLED] = enabled }
    }

    suspend fun setSecureModeEnabled(enabled: Boolean) {
        context.browserPrefsDataStore.edit { it[Keys.SECURE_MODE_ENABLED] = enabled }
    }

    suspend fun setKidsModeEnabled(enabled: Boolean) {
        context.browserPrefsDataStore.edit { it[Keys.KIDS_MODE_ENABLED] = enabled }
    }

    suspend fun setDarkTheme(isDark: Boolean) {
        context.browserPrefsDataStore.edit { it[Keys.IS_DARK_THEME] = isDark }
    }

    suspend fun setWebDarkFilterEnabled(enabled: Boolean) {
        context.browserPrefsDataStore.edit { it[Keys.WEB_DARK_FILTER_ENABLED] = enabled }
    }

    suspend fun setFullscreenBrowsingEnabled(enabled: Boolean) {
        context.browserPrefsDataStore.edit { it[Keys.FULLSCREEN_BROWSING] = enabled }
    }

    suspend fun setNewsLanguage(language: NewsLanguage) {
        context.browserPrefsDataStore.edit { it[Keys.NEWS_LANGUAGE] = language.id }
    }

    suspend fun setVpnRegion(region: VpnRegion) {
        context.browserPrefsDataStore.edit { it[Keys.VPN_REGION] = region.id }
    }

    suspend fun setVpnDnsFilterEnabled(enabled: Boolean) {
        context.browserPrefsDataStore.edit { it[Keys.VPN_DNS_FILTER_ENABLED] = enabled }
    }

    suspend fun setHostAdAllowlisted(rawHost: String, allowlisted: Boolean) {
        val clean = rawHost.trim().lowercase().removePrefix("www.")
        if (clean.isBlank()) return
        context.browserPrefsDataStore.edit { prefs ->
            val current = prefs[Keys.ALLOWLISTED_AD_HOSTS]?.toMutableSet() ?: mutableSetOf()
            if (allowlisted) current.add(clean) else current.remove(clean)
            prefs[Keys.ALLOWLISTED_AD_HOSTS] = current
        }
    }

    suspend fun markQuicklinksSeeded() {
        context.browserPrefsDataStore.edit { it[Keys.HAS_SEEDED_QUICKLINKS] = true }
    }
}
