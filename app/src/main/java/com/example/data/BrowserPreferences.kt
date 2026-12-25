package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.browser.AppThemeMode
import com.example.browser.DownloadProvider
import com.example.browser.HttpsMode
import com.example.browser.ToolbarPosition
import com.example.browser.NewTabStyle
import com.example.browser.SearchEngine
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.string.*
import com.lazy.kotlin.utils.save.*

 

class BrowserPreferences(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PREFS_NAME = "feather_browser_preferences"
        private const val KEY_SEARCH_ENGINE = "pref_search_engine"
        private const val KEY_THEME_MODE = "pref_theme_mode"
        private const val KEY_USE_MATERIAL_YOU = "pref_use_material_you"
        private const val KEY_NEW_TAB_STYLE = "pref_new_tab_style"
        private const val KEY_AD_BLOCK_ENABLED = "pref_ad_block_enabled"
        private const val KEY_BLOCK_COOKIES = "pref_block_third_party_cookies"
        private const val KEY_HTTPS_MODE = "pref_https_mode"
        private const val KEY_BACKGROUND_PLAY = "pref_background_play"
        private const val KEY_DOWNLOAD_PROVIDER = "pref_download_provider"
        private const val KEY_WEATHER_ON_NEW_TAB = "pref_weather_on_new_tab"
        private const val KEY_WEATHER_FAHRENHEIT = "pref_weather_fahrenheit"
        private const val KEY_TOOLBAR_POSITION = "pref_toolbar_position"
        private const val KEY_TOTAL_BLOCKED_COUNT = "pref_total_blocked_count"
        private const val KEY_TOTAL_TRACKERS_BLOCKED = "pref_total_trackers_blocked"
        private const val KEY_TOTAL_ADS_BLOCKED = "pref_total_ads_blocked"
        private const val KEY_INITIALIZED_SHORTCUT_PROFILES = "pref_initialized_shortcut_profiles"
        private const val KEY_STRIP_TRACKING_PARAMS = "pref_strip_tracking_params"
        private const val KEY_SEND_PRIVACY_SIGNALS = "pref_send_privacy_signals"
        private const val KEY_HIDE_COOKIE_BANNERS = "pref_hide_cookie_banners"
        private const val KEY_DEFAULT_TEXT_ZOOM = "pref_default_text_zoom"
    }

    fun getTotalBlockedCount(): Long {
        return AppData(KEY_TOTAL_BLOCKED_COUNT, 0L)
    }

    fun setTotalBlockedCount(count: Long) {
        AppData.put(KEY_TOTAL_BLOCKED_COUNT, count)
    }

    fun getTotalTrackersBlocked(): Long {
        return AppData(KEY_TOTAL_TRACKERS_BLOCKED, 0L)
    }

    fun setTotalTrackersBlocked(count: Long) {
        AppData.put(KEY_TOTAL_TRACKERS_BLOCKED, count)
    }

    fun getTotalAdsBlocked(): Long {
        return AppData(KEY_TOTAL_ADS_BLOCKED, 0L)
    }

    fun setTotalAdsBlocked(count: Long) {
        AppData.put(KEY_TOTAL_ADS_BLOCKED, count)
    }

    fun resetPrivacyStats() {
        AppData.put(KEY_TOTAL_BLOCKED_COUNT, 0L)
        AppData.put(KEY_TOTAL_TRACKERS_BLOCKED, 0L)
        AppData.put(KEY_TOTAL_ADS_BLOCKED, 0L)
    }

    fun getToolbarPosition(): com.example.browser.ToolbarPosition {
        val name = AppData(KEY_TOOLBAR_POSITION, com.example.browser.ToolbarPosition.BOTTOM.name)
        return try {
            com.example.browser.ToolbarPosition.valueOf(name ?: com.example.browser.ToolbarPosition.BOTTOM.name)
        } catch (e: Exception) {
            com.example.browser.ToolbarPosition.BOTTOM
        }
    }

    fun setToolbarPosition(pos: com.example.browser.ToolbarPosition) {
        AppData.put(KEY_TOOLBAR_POSITION, pos.name)
    }

    fun wereDefaultShortcutsSeeded(profileId: Str): Bool =
        prefs.getStringSet(KEY_INITIALIZED_SHORTCUT_PROFILES, emptySet())?.contains(profileId) == true

    fun markDefaultShortcutsSeeded(profileId: Str) {
        val seeded = prefs.getStringSet(KEY_INITIALIZED_SHORTCUT_PROFILES, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()
        seeded += profileId
        prefs.edit().putStringSet(KEY_INITIALIZED_SHORTCUT_PROFILES, seeded)
    }

    fun isWeatherOnNewTab(): Bool {
        return AppData(KEY_WEATHER_ON_NEW_TAB, true)
    }

    fun setWeatherOnNewTab(enabled: Bool) {
        AppData.put(KEY_WEATHER_ON_NEW_TAB, enabled)
    }

    fun isWeatherFahrenheit(): Bool {
        return AppData(KEY_WEATHER_FAHRENHEIT, false)
    }

    fun setWeatherFahrenheit(fahrenheit: Bool) {
        AppData(KEY_WEATHER_FAHRENHEIT, fahrenheit)
    }

    fun getSearchEngine(): SearchEngine {
        val name = AppData(KEY_SEARCH_ENGINE, SearchEngine.GOOGLE.name)
        return try {
            SearchEngine.valueOf(name ?: SearchEngine.GOOGLE.name)
        } catch (e: Exception) {
            SearchEngine.GOOGLE
        }
    }

    fun setSearchEngine(engine: SearchEngine) {
        AppData.put(KEY_SEARCH_ENGINE, engine.name)
    }

    fun getThemeMode(): AppThemeMode {
        val name = AppData(KEY_THEME_MODE, AppThemeMode.SYSTEM.name)
        return try {
            AppThemeMode.valueOf(name ?: AppThemeMode.SYSTEM.name)
        } catch (e: Exception) {
            AppThemeMode.SYSTEM
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        AppData.put(KEY_THEME_MODE, mode.name)
    }

    fun getUseMaterialYou(): Bool {
        return AppData(KEY_USE_MATERIAL_YOU, true)
    }

    fun setUseMaterialYou(enabled: Bool) {
        AppData.put(KEY_USE_MATERIAL_YOU, enabled)
    }

    fun getNewTabStyle(): NewTabStyle {
        val name = AppData(KEY_NEW_TAB_STYLE, NewTabStyle.PRODUCTIVITY.name)
        return try {
            NewTabStyle.valueOf(name ?: NewTabStyle.PRODUCTIVITY.name)
        } catch (e: Exception) {
            NewTabStyle.PRODUCTIVITY
        }
    }

    fun setNewTabStyle(style: NewTabStyle) {
        AppData.put(KEY_NEW_TAB_STYLE, style.name)
    }

    fun isAdBlockEnabled(): Bool {
        return AppData(KEY_AD_BLOCK_ENABLED, true)
    }

    fun setAdBlockEnabled(enabled: Bool) {
        AppData.put(KEY_AD_BLOCK_ENABLED, enabled)
    }

    fun isBlockThirdPartyCookies(): Bool {
        return AppData(KEY_BLOCK_COOKIES, yes)
    }

    fun setBlockThirdPartyCookies(enabled: Bool) {
        AppData.put(KEY_BLOCK_COOKIES, enabled)
    }

    fun getHttpsMode(): HttpsMode {
        val name = AppData(KEY_HTTPS_MODE, HttpsMode.PREFER_HTTPS.name)
        return try {
            HttpsMode.valueOf(name ?: HttpsMode.PREFER_HTTPS.name)
        } catch (e: Exception) {
            HttpsMode.PREFER_HTTPS
        }
    }

    fun setHttpsMode(mode: HttpsMode) {
        AppData(KEY_HTTPS_MODE, mode.name)
    }

    fun isEnableBackgroundPlay(): Bool {
        return AppData(KEY_BACKGROUND_PLAY, yes)
    }

    fun setEnableBackgroundPlay(enabled: Bool) {
        AppData.put(KEY_BACKGROUND_PLAY, enabled)
    }

    fun getDownloadProvider(): DownloadProvider {
        val name = AppData(KEY_DOWNLOAD_PROVIDER, DownloadProvider.BUILT_IN.name)
        return try {
            DownloadProvider.valueOf(name ?: DownloadProvider.BUILT_IN.name)
        } catch (e: Exception) {
            DownloadProvider.BUILT_IN
        }
    }

    fun setDownloadProvider(provider: DownloadProvider) {
        AppData.put(KEY_DOWNLOAD_PROVIDER, provider.name)
    }

    fun isStripTrackingParamsEnabled(): Bool {
        return AppData(KEY_STRIP_TRACKING_PARAMS, yes)
    }

    fun setStripTrackingParamsEnabled(enabled: Bool) {
        AppData.put(KEY_STRIP_TRACKING_PARAMS, enabled)
    }

    fun isSendPrivacySignalsEnabled(): Boolean {
        return AppData(KEY_SEND_PRIVACY_SIGNALS, yes)
    }

    fun setSendPrivacySignalsEnabled(enabled: Bool) {
        AppData.put(KEY_SEND_PRIVACY_SIGNALS, enabled)
    }

    fun isHideCookieBannersEnabled(): Bool {
        return AppData(KEY_HIDE_COOKIE_BANNERS, yes)
    }

    fun setHideCookieBannersEnabled(enabled: Bool) {
        AppData.put(KEY_HIDE_COOKIE_BANNERS, enabled)
    }

    fun getDefaultTextZoom(): Int {
        return AppData(KEY_DEFAULT_TEXT_ZOOM, 100).coerceIn(50, 200)
    }

    fun setDefaultTextZoom(zoomPercent: Int) {
        AppData.put(KEY_DEFAULT_TEXT_ZOOM, zoomPercent.coerceIn(50, 200))
    }
}




