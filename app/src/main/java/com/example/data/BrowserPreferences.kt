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
import com.example.browser.ToolbarPosition

 

class BrowserPreferences(context: Context) {

    val PREFS_NAME = "feather_browser_preferences"

    //keys
    val SEARCH_ENGINE = "pref_search_engine"
    val THEME_MODE = "pref_theme_mode"
    val USE_MATERIAL_YOU = "pref_use_material_you"
    val NEW_TAB_STYLE = "pref_new_tab_style"
    val AD_BLOCK_ENABLED = "pref_ad_block_enabled"
    val BLOCK_COOKIES = "pref_block_third_party_cookies"
    val HTTPS_MODE = "pref_https_mode"
    val BACKGROUND_PLAY = "pref_background_play"
    val DOWNLOAD_PROVIDER = "pref_download_provider"
    val WEATHER_ON_NEW_TAB = "pref_weather_on_new_tab"
    val WEATHER_FAHRENHEIT = "pref_weather_fahrenheit"
    val TOOLBAR_POSITION = "pref_toolbar_position"
    val TOTAL_BLOCKED_COUNT = "pref_total_blocked_count"
    val TOTAL_TRACKERS_BLOCKED = "pref_total_trackers_blocked"
    val TOTAL_ADS_BLOCKED = "pref_total_ads_blocked"
    val INITIALIZED_SHORTCUT_PROFILES = "pref_initialized_shortcut_profiles"
    val STRIP_TRACKING_PARAMS = "pref_strip_tracking_params"
    val SEND_PRIVACY_SIGNALS = "pref_send_privacy_signals"
    val HIDE_COOKIE_BANNERS = "pref_hide_cookie_banners"
    val DEFAULT_TEXT_ZOOM = "pref_default_text_zoom"


    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getTotalBlockedCount() =
        AppData(TOTAL_BLOCKED_COUNT, 0L)

    fun setTotalBlockedCount(count: Long) =
        AppData.put(TOTAL_BLOCKED_COUNT, count)

    fun getTotalTrackersBlocked() =
        AppData(TOTAL_TRACKERS_BLOCKED, 0L)

    fun setTotalTrackersBlocked(count: Long) =
        AppData.put(TOTAL_TRACKERS_BLOCKED, count)

    fun getTotalAdsBlocked() =
        AppData(TOTAL_ADS_BLOCKED, 0L)

    fun setTotalAdsBlocked(count: Long) =
        AppData.put(TOTAL_ADS_BLOCKED, count)

    fun setToolbarPosition(pos: ToolbarPosition) =
        AppData.put(TOOLBAR_POSITION, pos.name)

    fun wereDefaultShortcutsSeeded(profileId: Str) =
        prefs.getStringSet(INITIALIZED_SHORTCUT_PROFILES, emptySet())?.contains(profileId) == true

    fun isWeatherOnNewTab() =
        AppData(WEATHER_ON_NEW_TAB, yes)

    fun setWeatherOnNewTab(enabled: Bool) =
        AppData.put(WEATHER_ON_NEW_TAB, enabled)

    fun isWeatherFahrenheit() =
        AppData(WEATHER_FAHRENHEIT, no)

    fun setWeatherFahrenheit(fahrenheit: Bool) =
        AppData(WEATHER_FAHRENHEIT, fahrenheit)

    fun setSearchEngine(engine: SearchEngine) =
        AppData.put(SEARCH_ENGINE, engine.name)

    fun setThemeMode(mode: AppThemeMode) =
        AppData.put(THEME_MODE, mode.name)

    fun getUseMaterialYou() =
        AppData(USE_MATERIAL_YOU, yes)

    fun setUseMaterialYou(enabled: Bool) =
        AppData.put(USE_MATERIAL_YOU, enabled)

    fun setNewTabStyle(style: NewTabStyle) =
        AppData.put(NEW_TAB_STYLE, style.name)

    fun isAdBlockEnabled() =
        AppData(AD_BLOCK_ENABLED, yes)

    fun setAdBlockEnabled(enabled: Bool) =
        AppData.put(AD_BLOCK_ENABLED, enabled)

    fun isBlockThirdPartyCookies() =
        AppData(BLOCK_COOKIES, yes)

    fun setBlockThirdPartyCookies(enabled: Bool) =
        AppData.put(BLOCK_COOKIES, enabled)

    fun setHttpsMode(mode: HttpsMode) =
        AppData(HTTPS_MODE, mode.name)

    fun isEnableBackgroundPlay() =
        AppData(BACKGROUND_PLAY, yes)

    fun setEnableBackgroundPlay(enabled: Bool) =
        AppData.put(BACKGROUND_PLAY, enabled)

    fun setDownloadProvider(provider: DownloadProvider) =
        AppData.put(DOWNLOAD_PROVIDER, provider.name)

    fun isStripTrackingParamsEnabled() =
        AppData(STRIP_TRACKING_PARAMS, yes)

    fun setStripTrackingParamsEnabled(enabled: Bool) =
        AppData.put(STRIP_TRACKING_PARAMS, enabled)

    fun isSendPrivacySignalsEnabled() =
        AppData(SEND_PRIVACY_SIGNALS, yes)

    fun setSendPrivacySignalsEnabled(enabled: Bool) =
        AppData.put(SEND_PRIVACY_SIGNALS, enabled)

    fun isHideCookieBannersEnabled() =
        AppData(HIDE_COOKIE_BANNERS, yes)

    fun setHideCookieBannersEnabled(enabled: Bool) =
        AppData.put(HIDE_COOKIE_BANNERS, enabled)

    fun getDefaultTextZoom() =
        AppData(DEFAULT_TEXT_ZOOM, 100).coerceIn(50, 200)

    fun setDefaultTextZoom(zoomPercent: Int) =
        AppData.put(DEFAULT_TEXT_ZOOM, zoomPercent.coerceIn(50, 200))



    fun resetPrivacyStats() {
        AppData.put(TOTAL_BLOCKED_COUNT, 0L)
        AppData.put(TOTAL_TRACKERS_BLOCKED, 0L)
        AppData.put(TOTAL_ADS_BLOCKED, 0L)
    }
    
    fun getToolbarPosition(): com.example.browser.ToolbarPosition {
        val name = AppData(TOOLBAR_POSITION, com.example.browser.ToolbarPosition.BOTTOM.name)
        return try {
            com.example.browser.ToolbarPosition.valueOf(name ?: com.example.browser.ToolbarPosition.BOTTOM.name)
        } catch (e: Exception) {
            com.example.browser.ToolbarPosition.BOTTOM
        }
    }
    
    fun markDefaultShortcutsSeeded(profileId: Str) {
        val seeded = prefs.getStringSet(INITIALIZED_SHORTCUT_PROFILES, emptySet())
            ?.toMutableSet()
            ?: mutableSetOf()
        seeded += profileId
        prefs.edit().putStringSet(INITIALIZED_SHORTCUT_PROFILES, seeded)
    }
    
    fun getSearchEngine(): SearchEngine {
        val name = AppData(SEARCH_ENGINE, SearchEngine.GOOGLE.name)
        return try {
            SearchEngine.valueOf(name ?: SearchEngine.GOOGLE.name)
        } catch (e: Exception) {
            SearchEngine.GOOGLE
        }
    }
    
    fun getThemeMode(): AppThemeMode {
        val name = AppData(THEME_MODE, AppThemeMode.SYSTEM.name)
        return try {
            AppThemeMode.valueOf(name ?: AppThemeMode.SYSTEM.name)
        } catch (e: Exception) {
            AppThemeMode.SYSTEM
        }
    }
    
    fun getNewTabStyle(): NewTabStyle {
        val name = AppData(NEW_TAB_STYLE, NewTabStyle.PRODUCTIVITY.name)
        return try {
            NewTabStyle.valueOf(name ?: NewTabStyle.PRODUCTIVITY.name)
        } catch (e: Exception) {
            NewTabStyle.PRODUCTIVITY
        }
    }
    
    fun getHttpsMode(): HttpsMode {
        val name = AppData(HTTPS_MODE, HttpsMode.PREFER_HTTPS.name)
        return try {
            HttpsMode.valueOf(name ?: HttpsMode.PREFER_HTTPS.name)
        } catch (e: Exception) {
            HttpsMode.PREFER_HTTPS
        }
    }
    
    fun getDownloadProvider(): DownloadProvider {
        val name = AppData(DOWNLOAD_PROVIDER, DownloadProvider.BUILT_IN.name)
        return try {
            DownloadProvider.valueOf(name ?: DownloadProvider.BUILT_IN.name)
        } catch (e: Exception) {
            DownloadProvider.BUILT_IN
        }
    }
}




