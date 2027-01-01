package com.example.browser

import android.app.Application
import android.app.DownloadManager
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.webkit.URLUtil
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.BrowserPreferences
import com.example.data.BrowserRepository
import com.example.data.model.*
import com.example.privacy.ContentBlocker
import com.example.privacy.UrlSanitizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*



@OptIn(ExperimentalCoroutinesApi::class)
class BrowserViewModel(application: Application) : AndroidViewModel(application) {

    private val context: Context get() = getApplication()
    private val database = AppDatabase.getDatabase(context)
    val repository = BrowserRepository(database, context)

    // Current Active Profile
    private val _currentProfileId = MutableStateFlow("default_personal")
    val currentProfileId: StateFlow<String> = _currentProfileId.asStateFlow()

    // Session-unlocked profile IDs (for profiles protected with requireDeviceAuth)
    private val unlockedProfileIds = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val _pendingUnlockProfile = MutableStateFlow<BrowserProfile?>(null)
    val pendingUnlockProfile: StateFlow<BrowserProfile?> = _pendingUnlockProfile.asStateFlow()

    // Is in Temporary Private / Incognito Mode
    private val _isPrivateMode = MutableStateFlow(false)
    val isPrivateMode: StateFlow<Boolean> = _isPrivateMode.asStateFlow()

    // Profiles Flow from DB
    val profiles: StateFlow<List<BrowserProfile>> = repository.profiles
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Active Profile Object
    val currentProfile: StateFlow<BrowserProfile?> = combine(profiles, currentProfileId) { list, id ->
        list.find { it.id == id } ?: list.firstOrNull()
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    // Current Normal Tabs for Active Profile
    private val _normalTabs = MutableStateFlow<List<BrowserTab>>(emptyList())
    val normalTabs: StateFlow<List<BrowserTab>> = _normalTabs.asStateFlow()

    // Private Tabs Flow
    val privateTabs: StateFlow<List<BrowserTab>> = repository.privateTabs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Displayed Tabs depending on mode (Normal or Private)
    val currentTabs: StateFlow<List<BrowserTab>> = combine(_normalTabs, privateTabs, isPrivateMode) { normal, priv, isPriv ->
        if (isPriv) priv else normal
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    // Active Tab ID
    private val _activeTabId = MutableStateFlow<String>("")
    val activeTabId: StateFlow<String> = _activeTabId.asStateFlow()

    // Active Tab Runtime State (url, title, progress, etc.)
    private val _activeTabState = MutableStateFlow<ActiveTabState?>(null)
    val activeTabState: StateFlow<ActiveTabState?> = _activeTabState.asStateFlow()

    // WebView callbacks can arrive while a tab is not selected. Keep the latest
    // navigation affordances so switching tabs does not temporarily disable Back
    // and Forward until the page happens to emit another callback.
    private val navigationStates = java.util.concurrent.ConcurrentHashMap<String, Pair<Boolean, Boolean>>()

    // A title can be reported several times for one navigation (especially on SPAs).
    // Guard history writes by tab + URL so History remains useful instead of filling
    // with duplicate entries.
    private val recordedHistoryUrls = java.util.concurrent.ConcurrentHashMap<String, String>()

    // Used by Prefer HTTPS to retry the original HTTP address when HTTPS is not
    // available. This is intentionally per-tab so one failed navigation cannot
    // affect another tab.
    private val httpsFallbackUrls = java.util.concurrent.ConcurrentHashMap<String, String>()
    private val failedMainFrameUrls = java.util.concurrent.ConcurrentHashMap<String, String>()

    // Navigation / Action Events for WebView (buffered to prevent dropped navigation events)
    private val _webViewActionEvent = MutableSharedFlow<WebViewAction>(
        extraBufferCapacity = 64,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST
    )
    val webViewActionEvent: SharedFlow<WebViewAction> = _webViewActionEvent.asSharedFlow()

    // Reactive Persistent Privacy Blocked Items Flows
    val totalBlockedCount: StateFlow<Int> = ContentBlocker.totalBlockedCount
    val totalTrackersCount: StateFlow<Int> = ContentBlocker.totalTrackersCount
    val totalAdsCount: StateFlow<Int> = ContentBlocker.totalAdsCount

    fun resetPrivacyStats() {
        ContentBlocker.resetStats()
    }

    // Sheets & Dialogs
    private val _activeSheet = MutableStateFlow(ActiveSheet.NONE)
    val activeSheet: StateFlow<ActiveSheet> = _activeSheet.asStateFlow()

    // Immersive Auto-Hiding Controls state (bars hide when scrolling down, reappear when scrolling up)
    private val _isBarsVisible = MutableStateFlow(true)
    val isBarsVisible: StateFlow<Boolean> = _isBarsVisible.asStateFlow()
    private var accumulatedScrollY = 0
    private var lastVisibilityToggleTime = 0L

    fun setBarsVisible(visible: Bool) {
        if (_isBarsVisible.value != visible) {
            _isBarsVisible.value = visible
            lastVisibilityToggleTime = System.currentTimeMillis()
        }
        accumulatedScrollY = 0
    }


    // Find in Page state
    private val _isFindInPageActive = MutableStateFlow(no)
    val isFindInPageActive: StateFlow<Boolean> = _isFindInPageActive.asStateFlow()
    private val _findQuery = MutableStateFlow("")
    val findQuery: StateFlow<Str> = _findQuery.asStateFlow()

    // Settings Preferences
    val preferences = BrowserPreferences(application)

    // Settings State
    val searchEngine = MutableStateFlow(preferences.getSearchEngine())
    val themeMode = MutableStateFlow(preferences.getThemeMode())
    val useMaterialYou = MutableStateFlow(preferences.getUseMaterialYou())
    val newTabStyle = MutableStateFlow(preferences.getNewTabStyle())
    val isAdBlockEnabled = MutableStateFlow(preferences.isAdBlockEnabled())
    val blockThirdPartyCookies = MutableStateFlow(preferences.isBlockThirdPartyCookies())
    val httpsMode = MutableStateFlow(preferences.getHttpsMode())
    val enableBackgroundPlay = MutableStateFlow(preferences.isEnableBackgroundPlay())
    val downloadProvider = MutableStateFlow(preferences.getDownloadProvider())
    val isWeatherOnNewTab = MutableStateFlow(preferences.isWeatherOnNewTab())
    val isWeatherFahrenheit = MutableStateFlow(preferences.isWeatherFahrenheit())
    val toolbarPosition = MutableStateFlow(preferences.getToolbarPosition())
    val stripTrackingParams = MutableStateFlow(preferences.isStripTrackingParamsEnabled())
    val sendPrivacySignals = MutableStateFlow(preferences.isSendPrivacySignalsEnabled())
    val hideCookieBanners = MutableStateFlow(preferences.isHideCookieBannersEnabled())
    val pageTextZoom = MutableStateFlow(preferences.getDefaultTextZoom())

    
    
    fun setToolbarPosition(position: ToolbarPosition) {
        toolbarPosition.value = position
        preferences.setToolbarPosition(position)
    }


    fun setHttpsMode(mode: HttpsMode) {
        httpsMode.value = mode
        preferences.setHttpsMode(mode)
    }



    fun navigateTo(input: Str) {
        setBarsVisible(yes)
        val rawParsedUrl = UrlUtils.parseInputToUrl(input, searchEngine.value)
        val parsedUrl = UrlSanitizer.sanitize(rawParsedUrl, stripTrackingParams.value)
        val secureUrl = UrlUtils.applyHttpsMode(parsedUrl, httpsMode.value)
        if (secureUrl == null) {
            Toast.makeText(context, "HTTPS-only mode blocked this insecure address", Toast.LENGTH_SHORT).show()
            return
        }
        if (secureUrl.isNotBlank()) {
            var tabId = _activeTabId.value
            if (tabId.isBlank()) {
                tabId = UUID.randomUUID().toString()
                _activeTabId.value = tabId
            }

            // A new explicit navigation is a fresh visit even when its URL
            // matches the previous page (for example after returning home).
            recordedHistoryUrls.remove(tabId)
            val originalHttpUrl = parsedUrl.takeIf {
                httpsMode.value == HttpsMode.PREFER_HTTPS &&
                    it.startsWith("http://", ignoreCase = true)
            }
            if (originalHttpUrl != null && originalHttpUrl != secureUrl) {
                httpsFallbackUrls[tabId] = originalHttpUrl
            } else {
                httpsFallbackUrls.remove(tabId)
            }
            failedMainFrameUrls.remove(tabId)

            val curState = _activeTabState.value
            if (curState == null || curState.id != tabId) {
                _activeTabState.value = ActiveTabState(
                    id = tabId,
                    profileId = if (_isPrivateMode.value) "private_session" else _currentProfileId.value,
                    url = secureUrl,
                    title = secureUrl,
                    isSecure = UrlUtils.isHttps(secureUrl),
                    blockedCount = 0,
                    isPrivate = _isPrivateMode.value,
                    isLoading = yes,
                    progress = 10,
                    canGoBack = no,
                    canGoForward = no
                )
            } else {
                _activeTabState.update {
                    it?.copy(
                        url = secureUrl,
                        title = secureUrl,
                        isSecure = UrlUtils.isHttps(secureUrl),
                        blockedCount = 0,
                        progress = 10,
                        isLoading = yes,
                        canGoBack = no,
                        canGoForward = no,
                        searchMatchCurrent = 0,
                        searchMatchCount = 0
                    )




                

    fun stopLoading() {
        val tabId = _activeTabId.value
        if (tabId.isNotBlank()) {
            viewModelScope.launch { _webViewActionEvent.emit(WebViewAction.StopLoading(targetTabId = tabId)) }
        }
    }

    fun goBack() {
        setBarsVisible(yes)
        val tabId = _activeTabId.value
        if (tabId.isNotBlank()) {
            viewModelScope.launch { _webViewActionEvent.emit(WebViewAction.GoBack(targetTabId = tabId)) }
        }
    }

    fun goForward() {
        setBarsVisible(yes)
        val tabId = _activeTabId.value
        if (tabId.isNotBlank()) {
            viewModelScope.launch { _webViewActionEvent.emit(WebViewAction.GoForward(targetTabId = tabId)) }
        }
    }




    /**
     * Prefer HTTPS is an upgrade attempt, not a hard HTTPS-only policy. If the
     * upgraded request fails for a transport/TLS reason, retry the original HTTP
     * address once. The caller performs the actual WebView load.
     */
    fun getHttpsFallbackUrl(
        tabId: String,
        failingUrl: String,
        errorCode: Int,
        description: String
    ): String? {
        if (!failingUrl.startsWith("https://", ignoreCase = true)) return null
        val isRetryable = errorCode in setOf(-1, -6, -7, -8, -11) ||
            description.contains("SSL", ignoreCase = true) ||
            description.contains("CONNECTION", ignoreCase = true) ||
            description.contains("TIMED_OUT", ignoreCase = true)
        if (!isRetryable) return null
        return httpsFallbackUrls.remove(tabId)
    }

    fun onPageLoadError(tabId: String, failingUrl: String? = null) {
        failingUrl?.takeIf { it.isNotBlank() }?.let { failedMainFrameUrls[tabId] = it }
        if (tabId == _activeTabId.value) {
            _activeTabState.update {
                it?.copy(
                    isLoading = false,
                    progress = 100
                )
            }
        }
    }

    fun onUrlChanged(tabId: String, url: String) {
        if (url.isBlank() || url == "about:blank") return
        val isSec = UrlUtils.isHttps(url)
        val blocked = ContentBlocker.getBlockCountForTab(tabId)

        if (tabId == _activeTabId.value) {
            val curState = _activeTabState.value
            if (curState?.url != url || curState.isSecure != isSec || curState.blockedCount != blocked) {
                _activeTabState.update {
                    it?.copy(url = url, isSecure = isSec, blockedCount = blocked)
                }
            }
        }
        viewModelScope.launch {
            val cur = currentTabs.value.find { it.id == tabId } ?: repository.getTab(tabId)
            if (cur != null && cur.url != url) {
                repository.saveTab(cur.copy(url = url, lastAccessedAt = System.currentTimeMillis()))
            }
        }
    }

    fun onTitleChanged(tabId: String, title: String) {
        if (title.isBlank() || title == "about:blank") return
        if (tabId == _activeTabId.value) {
            val curState = _activeTabState.value
            if (curState?.title != title) {
                _activeTabState.update { it?.copy(title = title) }
            }
        }
        viewModelScope.launch {
            val cur = currentTabs.value.find { it.id == tabId } ?: repository.getTab(tabId)
            if (cur != null) {
                if (cur.title != title) {
                    repository.saveTab(cur.copy(title = title))
                }

                // WebView may report the title more than once during a single
                // navigation. Record one history visit for the URL, not one
                // row for every title mutation.
                val url = if (tabId == _activeTabId.value) {
                    _activeTabState.value?.url ?: cur.url
                } else {
                    cur.url
                }
                if (url.isNotBlank() && url != "about:blank" && !cur.isPrivate) {
                    val previousUrl = recordedHistoryUrls.put(tabId, url)
                    if (previousUrl != url) {
                        repository.recordHistory(
                            profileId = cur.profileId,
                            title = title,
                            url = url,
                            isPrivate = false
                        )
                    }
                }
            }
        }
    }

    fun onProgressChanged(tabId: String, progress: Int) {
        if (tabId != _activeTabId.value) return
        val curState = _activeTabState.value ?: return
        // If on Home or about:blank, keep loading disabled
        if (curState.url.isBlank() || curState.url == "about:blank") {
            if (curState.isLoading || curState.progress != 0) {
                _activeTabState.update { it?.copy(isLoading = false, progress = 0) }
            }
            return
        }

        if (progress >= 100) {
            if (curState.isLoading || curState.progress != 100) {
                _activeTabState.update { it?.copy(isLoading = false, progress = 100) }
            }
        } else if (curState.isLoading) {
            // Only update progress increment while a real page load is active
            if (curState.progress != progress) {
                _activeTabState.update { it?.copy(progress = progress) }
            }
        }
    }

    fun onNavigationStateChanged(tabId: String, canGoBack: Boolean, canGoForward: Boolean) {
        navigationStates[tabId] = canGoBack to canGoForward
        if (tabId != _activeTabId.value) return
        val curState = _activeTabState.value ?: return
        if (curState.canGoBack == canGoBack && curState.canGoForward == canGoForward) {
            return
        }
        _activeTabState.update {
            it?.copy(canGoBack = canGoBack, canGoForward = canGoForward)
        }
    }

    fun onBlockerHit(tabId: String) {
        val count = ContentBlocker.getBlockCountForTab(tabId)
        if (_activeTabId.value == tabId) {
            _activeTabState.update { it?.copy(blockedCount = count) }
        }
    }

}

