/*
Usage:

val vm = BrowserViewModel(application)

// Navigate
vm.go("https://google.com")

// WebView controls
vm.back()
vm.forward()
vm.stop()

// WebView callbacks
vm.onUrl(url)
vm.onTitle(title)
vm.onProgress(progress)

// Settings
vm.setHttps(mode)
vm.setToolbar(position)

// UI state
vm.url.collect { ... }
vm.title.collect { ... }
vm.progress.collect { ... }
*/

package com.example.browser

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope
import com.example.data.BrowserPreferences
import com.lazy.kotlin.*

class BrowserViewModel(app: Application) : AndroidViewModel(app) {

    private val prefs = BrowserPreferences(app)

    // Page
    private val _url = MutableStateFlow("")
    val url = _url.asStateFlow()

    private val _title = MutableStateFlow("")
    val title = _title.asStateFlow()

    private val _progress = MutableStateFlow(0)
    val progress = _progress.asStateFlow()

    private val _loading = MutableStateFlow(no)
    val loading = _loading.asStateFlow()

    // Navigation
    private val _canBack = MutableStateFlow(no)
    val canBack = _canBack.asStateFlow()

    private val _canForward = MutableStateFlow(no)
    val canForward = _canForward.asStateFlow()

    // UI
    private val _barsVisible = MutableStateFlow(yes)
    val barsVisible = _barsVisible.asStateFlow()

    private val _findActive = MutableStateFlow(no)
    val findActive = _findActive.asStateFlow()

    private val _findText = MutableStateFlow("")
    val findText = _findText.asStateFlow()

    // WebView actions
    private val _actions = MutableSharedFlow<WebViewAction>(extraBufferCapacity = 16)
    val actions = _actions.asSharedFlow()

    // Settings
    val searchEngine = MutableStateFlow(prefs.getSearchEngine())
    val themeMode = MutableStateFlow(prefs.getThemeMode())
    val useMaterialYou = MutableStateFlow(prefs.getUseMaterialYou())
    val newTabStyle = MutableStateFlow(prefs.getNewTabStyle())
    val httpsMode = MutableStateFlow(prefs.getHttpsMode())
    val enableBackgroundPlay = MutableStateFlow(prefs.isEnableBackgroundPlay())
    val downloadProvider = MutableStateFlow(prefs.getDownloadProvider())
    val isWeatherOnNewTab = MutableStateFlow(prefs.isWeatherOnNewTab())
    val isWeatherFahrenheit = MutableStateFlow(prefs.isWeatherFahrenheit())
    val toolbarPosition = MutableStateFlow(prefs.getToolbarPosition())
    val pageTextZoom = MutableStateFlow(prefs.getDefaultTextZoom())

    // Navigation
    fun go(input: Str) {
        val url = UrlUtils.parseInputToUrl(input, searchEngine.value)
        val safeUrl = UrlUtils.applyHttpsMode(url, httpsMode.value) ?: return

        if (safeUrl.isBlank()) return

        _url.value = safeUrl
        _title.value = safeUrl
        _progress.value = 0
        _loading.value = yes
        _canBack.value = no
        _canForward.value = no

        _actions.tryEmit(WebViewAction.LoadUrl(safeUrl))
        showBars()
    }

    fun back() {
        _actions.tryEmit(WebViewAction.GoBack())
        showBars()
    }

    fun forward() {
        _actions.tryEmit(WebViewAction.GoForward())
        showBars()
    }

    fun stop() {
        _actions.tryEmit(WebViewAction.StopLoading())
    }

    // WebView callbacks
    fun onUrl(url: String) {
        if (url.isBlank()) return
        _url.value = url
    }

    fun onTitle(title: String) {
        if (title.isBlank()) return
        _title.value = title
    }

    fun onProgress(progress: Int) {
        _progress.value = progress
        _loading.value = if (progress >= 100) no else yes
    }

    fun onNavigation(back: Bool, forward: Bool) {
        _canBack.value = back
        _canForward.value = forward
    }

    // UI
    fun showBars() {
        _barsVisible.value = yes
    }

    fun hideBars() {
        _barsVisible.value = no
    }

    fun find(text: Str) {
        _findText.value = text
        _findActive.value = text.isNotBlank()
    }

    fun closeFind() {
        _findText.value = ""
        _findActive.value = no
    }

    // Settings
    fun setHttps(mode: HttpsMode) {
        httpsMode.value = mode
        prefs.setHttpsMode(mode)
    }

    fun setToolbar(position: ToolbarPosition) {
        toolbarPosition.value = position
        prefs.setToolbarPosition(position)
    }
}
