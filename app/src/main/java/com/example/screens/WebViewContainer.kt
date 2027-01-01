package com.example.screens

import android.app.Activity
import android.content.ContextWrapper
import android.view.ContextThemeWrapper
import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.webkit.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.webkit.ScriptHandler
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature
import com.example.R
import com.example.browser.BrowserViewModel
import com.example.browser.FingerprintPreset
import com.example.browser.WebViewAction
import com.example.data.model.BrowserProfile
import com.example.privacy.ContentBlocker
import com.example.privacy.FingerprintScriptGenerator
import com.example.privacy.UrlSanitizer
import com.example.privacy.YouTubeAdBlocker
import com.example.media.MediaControlAction
import com.example.media.MediaSessionManager
import com.example.media.BrowserPlaybackState
import kotlinx.coroutines.flow.SharedFlow
import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.HapticFeedbackConstants
import androidx.webkit.WebViewCompat
import com.example.browser.ContextMenuData
import com.example.browser.ContextMenuType
import com.example.browser.HttpsMode
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.utils.string.*


@SuppressLint("SetJavaScriptEnabled", "ClickableViewAccessibility")
@Composable
fun WebViewContainer(
    tabId: Str,
    initialUrl: Str,
    isDesktopMode: Bool,
    isAdBlockEnabled: Bool,
    blockThirdPartyCookies: Bool,
    enableBackgroundPlay: Bool,
    httpsMode: HttpsMode,
    viewModel: BrowserViewModel,
    actions: SharedFlow<WebViewAction>,
    isActive: Bool = yes,
    profileIdentityVersion: Int = 0,
    stripTrackingParams: Bool = yes,
    sendPrivacySignals: Bool = yes,
    hideCookieBanners: Bool = yes,
    pageTextZoom: Int = 100,
    isAddressBarEditing: Bool = no,
    onDismissAddressBar: (() -> Unit)? = null,
    modifier: Mod = Mod
) {
    val context = LocalContext.current
    var webViewRef by r<WebView?>(null)
    var defaultUserAgent by r<String?>(null)
    var customVideoView by r<View?>(null)
    var customVideoCallback by r<WebChromeClient.CustomViewCallback?>(null)
    var uploadMessageCallback by r<ValueCallback<Array<Uri>>?>(null)


    val activePreset = if (isPrivate) FingerprintPreset.DEFAULT else profilePreset
    val effectiveCustomUserAgent = if (isPrivate) "" else currentProfile?.customUserAgent
    
    val effectiveWebRtcProtection = if (isPrivate) {
        yes
    } else {
        currentProfile?.webRtcProtectionEnabled ?: true
    }

    val activeSearchEngine = viewModel.searchEngine.collectAsState().value
    val currentHttpsMode by rememberUpdatedState(httpsMode)
    // WebViewClient instances outlive recomposition. Always read the latest values instead
    // of the ones captured when the WebView was first constructed.
    val currentPresetState by rememberUpdatedState(activePreset)
    val currentCustomUserAgentState by rememberUpdatedState(effectiveCustomUserAgent)
    val currentWebRtcProtection by rememberUpdatedState(effectiveWebRtcProtection)

    var renderCrashCount by remember(tabId) { mutableStateOf(0) }

    // Handle incoming actions from ViewModel
    RunOnce(tabId, webViewRef) {
        val webView = webViewRef ?: return@LaunchedEffect
        actions.collect { action ->
            if (action.targetTabId != null && action.targetTabId != tabId) {
                return@collect
            }
            when (action) {
                is WebViewAction.LoadUrl -> {
                    val headers = if (currentSendPrivacySignals &&
                        (action.url.startsWith("http://", ignoreCase = true) ||
                            action.url.startsWith("https://", ignoreCase = true))
                    ) {
                        mapOf("Sec-GPC" to "1", "DNT" to "1")
                    } else {
                        emptyMap()
                    }
                    if (headers.isNotEmpty()) {
                        webView.loadUrl(action.url, headers)
                    } else {
                        webView.loadUrl(action.url)
                    }
                }
                is WebViewAction.Reload -> {
                    webView.reload()
                }
                is WebViewAction.StopLoading -> {
                    webView.stopLoading()
                }
                is WebViewAction.GoBack -> {
                    if (webView.canGoBack()) webView.goBack()
                }
                is WebViewAction.GoForward -> {
                    if (webView.canGoForward()) webView.goForward()
                }
                is WebViewAction.SetDesktopMode -> {
                    val ua = when {
                        action.enabled -> DESKTOP_USER_AGENT
                        !currentCustomUserAgentState.isNullOrBlank() -> currentCustomUserAgentState
                        currentPresetState.userAgent.isNotBlank() -> currentPresetState.userAgent
                        else -> defaultUserAgent
                    }
                    if (!ua.isNullOrBlank()) {
                        webView.settings.userAgentString = ua
                    }
                    webView.reload()
                }
            }
        }
    }




    Box(
            modifier
                .maxS()
                .background(MaterialTheme.colorScheme.background)
        ) {
            AndroidView<PersistentWebView>(
                factory = { ctx ->
                    

                    PersistentWebView(webThemeContext).apply {
                        // Must happen before the first navigation / JavaScript evaluation.
                        this.isAddressBarEditing = isAddressBarEditing
                        this.onDismissAddressBar = onDismissAddressBar
                        allowBackgroundPlayback = enableBackgroundPlay
                        visibility = if (isActive) View.VISIBLE else View.GONE
                        isFocusable = yes
                        isFocusableInTouchMode = yes
                        onScrollChangedListener = { deltaY, scrollY ->
                            viewModel.onWebScroll(deltaY, scrollY)
                        }
                        addJavascriptInterface(FeatherMediaBridge(ctx.applicationContext, tabId), "FeatherMediaBridge")
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT
                        )

                        // Set opaque background matching current theme to avoid transparent surface compositor overhead
                        val initialBgColor = if (effectiveDark) android.graphics.Color.parseColor("#121212") else android.graphics.Color.WHITE
                        setBackgroundColor(initialBgColor)

                        // High refresh rate (90Hz/120Hz) nested scrolling optimization
                        isNestedScrollingEnabled = yes
                        overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
                        isVerticalScrollBarEnabled = yes
                        isHorizontalScrollBarEnabled = no

                        // Touch listener to gain focus away from address bar on tap
                        setOnTouchListener { v, event ->
                            if (event.action == MotionEvent.ACTION_DOWN) {
                                v.requestFocus()
                            }
                            no
                        }


                        // Configure Settings
                        settings.apply {
                            javaScriptEnabled = yes
                            javaScriptCanOpenWindowsAutomatically = true
                            domStorageEnabled = yes
                            databaseEnabled = yes
                            useWideViewPort = yes
                            loadWithOverviewMode = yes
                            setSupportZoom(yes)
                            builtInZoomControls = yes
                            displayZoomControls = no
                            textZoom = pageTextZoom.coerceIn(50, 200)
                            val safeOfflineRoot = "file://${context.filesDir.absolutePath}/offline_pages/"
                            val safeProfileOffline = "${safeOfflineRoot}${effectiveProfileId}/"
                            allowFileAccess = initialUrl.startsWith(safeProfileOffline) ||
                                (initialUrl.startsWith(safeOfflineRoot) && !initialUrl.removePrefix(safeOfflineRoot).contains('/'))
                            allowContentAccess = no
                            setSupportMultipleWindows(yes)
                            mediaPlaybackRequiresUserGesture = no
                            cacheMode = WebSettings.LOAD_DEFAULT

                            // Profile Fingerprint & User-Agent Configuration
                            userAgentString = when {
                                isDesktopMode -> DESKTOP_USER_AGENT
                                !effectiveCustomUserAgent.isNullOrBlank() -> effectiveCustomUserAgent
                                activePreset.userAgent.isNotBlank() -> activePreset.userAgent
                                else -> defaultUserAgent ?: settings.userAgentString
                            }

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                safeBrowsingEnabled = yes
                            }

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                            mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                            }
                        }



                        // Custom WebViewClient with Render Process Crash Protection and Custom Error Page
                        webViewClient = object : WebViewClient() {
                            

                            override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                                super.onPageStarted(view, url, favicon)
                                url?.let {
                                    viewModel.onPageStarted(tabId, it)
                                }
                                viewModel.onNavigationStateChanged(
                                    tabId = tabId,
                                    canGoBack = view?.canGoBack() ?: false,
                                    canGoForward = view?.canGoForward() ?: false
                                )
                            }

                            override fun onPageCommitVisible(view: WebView?, url: Str?) {
                                super.onPageCommitVisible(view, url)
                                val committedUrl = url ?: view?.url
                                if (isMediaSite(committedUrl)) {
                                    try {
                                        val themeScript = FingerprintScriptGenerator.generateThemeScript(effectiveDark)
                                        view?.evaluateJavascript(themeScript, null)
                                    } catch (e: Exception) { }
                                }

                                // Document-start handlers already run before page scripts on
                                // modern WebView. Only fall back to post-load injection when
                                // that API is unavailable.
                                if (!supportsDocumentStart) {
                                    try {
                                        
                                        
                                        if (currentHideCookieBanners) {
                                            view?.evaluateJavascript(
                                                FingerprintScriptGenerator.generateCookieBannerHiderScript(),
                                                null
                                            )
                                        }
                                        val shouldSpoofNavigator = !isPrivate &&
                                            (currentPresetState != FingerprintPreset.DEFAULT ||
                                                !currentCustomUserAgentState.isNullOrBlank())
                                        
                                    } catch (e: Exception) { }
                                }
                            }


                            override fun onPageFinished(view: WebView?, url: String?) {
                                super.onPageFinished(view, url)
                                url?.let {
                                    viewModel.onPageFinished(tabId, it)
                                }
                                view?.title?.let {
                                    viewModel.onTitleChanged(tabId, it)
                                }
                                viewModel.onNavigationStateChanged(
                                    tabId = tabId,
                                    canGoBack = view?.canGoBack() ?: false,
                                    canGoForward = view?.canGoForward() ?: false
                                )

                                // Legacy WebView fallback: this is the old post-load path and is
                                // only used when DOCUMENT_START_SCRIPT is unavailable.
                                
                            }

                            override fun onReceivedError(
                                view: WebView?,
                                request: WebResourceRequest?,
                                error: WebResourceError?
                            ) {
                                super.onReceivedError(view, request, error)
                                if (request?.isForMainFrame == true) {
                                    val failingUrl = request.url.toString()
                                    val errCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        error?.errorCode ?: -1
                                    } else {
                                        -1
                                    }
                                    val description = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        error?.description?.toString() ?: "ERR_CONNECTION_FAILED"
                                    } else {
                                        "ERR_CONNECTION_FAILED"
                                    }

                                    val fallbackUrl = viewModel.getHttpsFallbackUrl(
                                        tabId = tabId,
                                        failingUrl = failingUrl,
                                        errorCode = errCode,
                                        description = description
                                    )
                                    if (!fallbackUrl.isNullOrBlank()) {
                                        view?.loadUrl(fallbackUrl)
                                        return
                                    }

                                    val customHtml = ErrorPageHtml.buildErrorPage(
                                        failingUrl = failingUrl,
                                        errorCode = errCode,
                                        description = description,
                                        isDarkTheme = effectiveDark,
                                        searchQueryUrl = activeSearchEngine.searchUrl
                                    )

                                    view?.loadDataWithBaseURL(
                                        failingUrl,
                                        customHtml,
                                        "text/html",
                                        "UTF-8",
                                        null
                                    )
                                    viewModel.onPageLoadError(tabId, failingUrl)
                                }
                            }

                            override fun onRenderProcessGone(
                                view: WebView?,
                                detail: RenderProcessGoneDetail?
                            ): Boolean {
                                // Diagnostics for real-device triage of heavy-site crashes
                                // (e.g. github.com). Log renderer/process state, then recreate.
                                try {
                                    val crashedRenderer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        detail?.didCrash() ?: no
                                    } else {
                                        no
                                    }
                                    val rendererPriority = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                        detail?.rendererPriorityAtExit()
                                    } else {
                                        null
                                    }
                                    val pkgVersion = androidx.webkit.WebViewCompat
                                        .getCurrentWebViewPackage(context.applicationContext)?.versionName ?: "unknown"
                                    val memClassMb = (context.applicationContext
                                        .getSystemService(android.app.ActivityManager::class.java))
                                        ?.memoryClass ?: -1
                                    val activityManager = context.applicationContext
                                        .getSystemService(android.app.ActivityManager::class.java)
                                    val memInfo = android.app.ActivityManager.MemoryInfo().also {
                                        activityManager?.getMemoryInfo(it)
                                    }
                                    log(
                                        "onRenderProcessGone tab=$tabId didCrash=$crashedRenderer " +
                                            "rendererOutdated=$rendererPriority " +
                                            "webViewPkg=$pkgVersion " +
                                            "deviceMemoryClassMb=$memClassMb " +
                                            "availMemMb=${memInfo.availMem / (1024 * 1024)} " +
                                            "lowMemory=${memInfo.lowMemory} " +
                                            "alive=${view != null && view.javaClass.name.isNotEmpty()}",
                                    )
                                } catch (e: Throwable) {
                                    log("onRenderProcessGone diagnostics failed")
                                }
                                try {
                                    (view?.parent as? ViewGroup)?.removeView(view)
                                    view?.destroy()
                                } catch (e: Exception) { }
                                webViewRef = null
                                renderCrashCount++
                                return true
                            }
                        }

                        // Custom WebChromeClient
                        webChromeClient = object : WebChromeClient() {
                            override fun onCreateWindow(
                                view: WebView?,
                                isDialog: Bool,
                                isUserGesture: Bool,
                                resultMsg: Message?
                            ): Boolean {
                                if (!isUserGesture || resultMsg == null) return false
                                val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
                                val popup = WebView(ctx)
                                
                                WebViewProfileManager.applyToWebView(popup, effectiveProfileId)
                                WebViewProfileManager.configureCookies(popup, effectiveProfileId, currentBlockThirdPartyCookies)
                                popup.settings.javaScriptEnabled = no
                                popup.settings.domStorageEnabled = no
                                popup.settings.allowFileAccess = no
                                popup.settings.allowContentAccess = no
                                view?.settings?.userAgentString?.let { popup.settings.userAgentString = it }
                                var opened = false

                                fun routePopupUrl(url: String) {
                                    if (opened || url.isBlank() || url == "about:blank") return
                                    if (!url.startsWith("http://", ignoreCase = true) &&
                                        !url.startsWith("https://", ignoreCase = true)
                                    ) return
                                    opened = true
                                    viewModel.openLinkInNewTab(url, openInBackground = false, isPrivate = isPrivate)
                                    try {
                                        popup.stopLoading()
                                        popup.destroy()
                                    } catch (_: Throwable) { }
                                }

                                popup.webViewClient = object : WebViewClient() {
                                    override fun onPageStarted(v: WebView?, url: String?, favicon: Bitmap?) {
                                        super.onPageStarted(v, url, favicon)
                                        url?.let(::routePopupUrl)
                                    }
                                }
                                transport.webView = popup
                                resultMsg.sendToTarget()
                                return yes
                            }
                            

                            override fun onJsBeforeUnload(
                                view: WebView?,
                                url: Str?,
                                message: Str?,
                                result: JsResult?
                            ): Bool {
                                val activity = ctx.findActivity()
                                if (activity == null || activity.isFinishing || activity.isDestroyed) {
                                    result?.confirm()
                                    return yes
                                }
                                try {
                                    android.app.AlertDialog.Builder(activity)
                                        .setTitle("Leave site?")
                                        .setMessage(
                                            if (!message.isNullOrBlank()) message
                                            else "Changes you made may not be saved."
                                        )
                                        .setPositiveButton("Leave") { _, _ ->
                                            result?.confirm()
                                        }
                                        .setNegativeButton("Cancel") { _, _ ->
                                            result?.cancel()
                                            view?.url?.let { currentActualUrl ->
                                                viewModel.onUrlChanged(tabId, currentActualUrl)
                                            }
                                        }
                                        .setOnCancelListener {
                                            result?.cancel()
                                            view?.url?.let { currentActualUrl ->
                                                viewModel.onUrlChanged(tabId, currentActualUrl)
                                            }
                                        }
                                        .show()
                                } catch (e: Exception) {
                                    result?.confirm()
                                }
                                return yes
                            }

                            override fun onJsAlert(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                try {
                                    android.app.AlertDialog.Builder(ctx)
                                        .setMessage(message ?: "")
                                        .setPositiveButton(android.R.string.ok) { _, _ -> result?.confirm() }
                                        .setOnCancelListener { result?.cancel() }
                                        .show()
                                } catch (e: Exception) {
                                    result?.confirm()
                                }
                                return yes
                            }

                            override fun onJsConfirm(view: WebView?, url: String?, message: String?, result: JsResult?): Boolean {
                                try {
                                    android.app.AlertDialog.Builder(ctx)
                                        .setMessage(message ?: "")
                                        .setPositiveButton(android.R.string.ok) { _, _ -> result?.confirm() }
                                        .setNegativeButton(android.R.string.cancel) { _, _ -> result?.cancel() }
                                        .setOnCancelListener { result?.cancel() }
                                        .show()
                                } catch (e: Exception) {
                                    result?.cancel()
                                }
                                return yes
                            }

                            override fun onJsPrompt(view: WebView?, url: String?, message: String?, defaultValue: String?, result: JsPromptResult?): Boolean {
                                try {
                                    val input = android.widget.EditText(ctx).apply {
                                        setText(defaultValue ?: "")
                                    }
                                    android.app.AlertDialog.Builder(ctx)
                                        .setTitle(message ?: "")
                                        .setView(input)
                                        .setPositiveButton(android.R.string.ok) { _, _ -> result?.confirm(input.text.toString()) }
                                        .setNegativeButton(android.R.string.cancel) { _, _ -> result?.cancel() }
                                        .setOnCancelListener { result?.cancel() }
                                        .show()
                                } catch (e: Exception) {
                                    result?.cancel()
                                }
                                return true
                            }

                            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                                super.onProgressChanged(view, newProgress)
                                viewModel.onProgressChanged(tabId, newProgress)
                            }

                            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                                customVideoView = view
                                customVideoCallback = callback
                            }

                            override fun onHideCustomView() {
                                customVideoView = null
                                customVideoCallback?.onCustomViewHidden()
                                customVideoCallback = null
                            }

                        }

                        // Install before the first navigation so ad-blocking, the media
                        // bridge, and the fingerprint are active from document start.
                        installDocumentStartScripts(
                            webView = this,
                            profileId = effectiveProfileId,
                            adBlockEnabled = isAdBlockEnabled,
                            backgroundPlayEnabled = enableBackgroundPlay,
                            sendPrivacySignals = sendPrivacySignals,
                            hideCookieBanners = hideCookieBanners,
                            preset = activePreset,
                            customUserAgent = effectiveCustomUserAgent,
                            fingerprintSeed = effectiveFingerprintSeed,
                            webRtcProtectionEnabled = effectiveWebRtcProtection,
                            isPrivate = isPrivate
                        )

                        webViewRef = this
                        MediaSessionManager.registerWebView(tabId, this)
                        if (initialUrl.isNotBlank() && initialUrl != "about:blank") {
                            if (sendPrivacySignals &&
                                (initialUrl.startsWith("http://", ignoreCase = true) ||
                                    initialUrl.startsWith("https://", ignoreCase = true))
                            ) {
                                loadUrl(initialUrl, mapOf("Sec-GPC" to "1", "DNT" to "1"))
                            } else {
                                loadUrl(initialUrl)
                            }
                        }
                    }
                },
                update = { webView ->
                    webViewRef = webView
                    webView.visibility = if (isActive) View.VISIBLE else View.GONE
                    MediaSessionManager.registerWebView(tabId, webView)
                    if (webView is PersistentWebView) {
                        webView.allowBackgroundPlayback = enableBackgroundPlay
                        webView.isAddressBarEditing = isAddressBarEditing
                        webView.onDismissAddressBar = onDismissAddressBar
                    }

                    val desiredUserAgent = when {
                        isDesktopMode -> DESKTOP_USER_AGENT
                        !effectiveCustomUserAgent.isNullOrBlank() -> effectiveCustomUserAgent
                        activePreset.userAgent.isNotBlank() -> activePreset.userAgent
                        else -> defaultUserAgent
                    }
                    if (!desiredUserAgent.isNullOrBlank() &&
                        webView.settings.userAgentString != desiredUserAgent
                    ) {
                        webView.settings.userAgentString = desiredUserAgent
                    }

                    val targetBg = if (effectiveDark) android.graphics.Color.parseColor("#121212") else android.graphics.Color.WHITE
                    webView.setBackgroundColor(targetBg)

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        webView.settings.isAlgorithmicDarkeningAllowed = effectiveDark
                    } else if (WebViewFeature.isFeatureSupported(WebViewFeature.ALGORITHMIC_DARKENING)) {
                        WebSettingsCompat.setAlgorithmicDarkeningAllowed(webView.settings, effectiveDark)
                    }
                },
                onRelease = { oldWebView ->
                    removeDocumentStartScripts(oldWebView)
                    (oldWebView as? PersistentWebView)?.destroySafely()
                },
                modifier = Modifier.fillMaxSize()
            )

            // Fullscreen Video overlay
            if (customVideoView != null) {
                AndroidView(
                    factory = {
                        customVideoView!!
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .background(androidx.compose.ui.graphics.Color.Black)
                )
            }
        }
    }
}
