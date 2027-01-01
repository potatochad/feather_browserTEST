/*
Usage:

WebViewContainer(
    initialUrl = "https://google.com",
    onUrlChanged = { url -> },
    onTitleChanged = { title -> },
    onProgressChanged = { progress -> }
)
*/

package com.example.screens

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.webkit.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebViewContainer(
    initialUrl: String,
    onUrlChanged: (String) -> Unit = {},
    onTitleChanged: (String) -> Unit = {},
    onProgressChanged: (Int) -> Unit = {},
    modifier: Modifier = Modifier
) {
    var root by remember { mutableStateOf<FrameLayout?>(null) }
    var webView by remember { mutableStateOf<WebView?>(null) }
    var loadedUrl by remember { mutableStateOf("") }

    val urlChanged by rememberUpdatedState(onUrlChanged)
    val titleChanged by rememberUpdatedState(onTitleChanged)
    val progressChanged by rememberUpdatedState(onProgressChanged)

    AndroidView(
        factory = { context ->
            FrameLayout(context).apply {
                root = this

                webView = WebView(context).apply {
                    settings.apply {
                        javaScriptEnabled = true
                        javaScriptCanOpenWindowsAutomatically = true
                        domStorageEnabled = true
                        databaseEnabled = true
                        useWideViewPort = true
                        loadWithOverviewMode = true
                        setSupportMultipleWindows(true)
                        mediaPlaybackRequiresUserGesture = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                    }

                    webViewClient = object : WebViewClient() {
                        override fun onPageStarted(
                            view: WebView?,
                            url: String?,
                            favicon: Bitmap?
                        ) {
                            url?.let(urlChanged)
                        }

                        override fun onPageFinished(
                            view: WebView?,
                            url: String?
                        ) {
                            url?.let(urlChanged)
                            view?.title?.let(titleChanged)
                        }
                    }

                    webChromeClient = object : WebChromeClient() {

                        override fun onProgressChanged(
                            view: WebView?,
                            progress: Int
                        ) {
                            progressChanged(progress)
                        }

                        override fun onReceivedTitle(
                            view: WebView?,
                            title: String?
                        ) {
                            title?.let(titleChanged)
                        }

                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: android.os.Message?
                        ): Boolean {
                            val parent = root ?: return false
                            val message = resultMsg ?: return false

                            val popup = WebView(context).apply {
                                settings.apply {
                                    javaScriptEnabled = true
                                    javaScriptCanOpenWindowsAutomatically = true
                                    domStorageEnabled = true
                                    databaseEnabled = true
                                    setSupportMultipleWindows(true)
                                    mediaPlaybackRequiresUserGesture = false
                                    userAgentString = view?.settings?.userAgentString
                                }

                                webViewClient = WebViewClient()

                                webChromeClient = object : WebChromeClient() {
                                    override fun onCloseWindow(window: WebView?) {
                                        parent.removeView(window)
                                        window?.destroy()
                                    }
                                }
                            }

                            parent.addView(
                                popup,
                                FrameLayout.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT
                                )
                            )

                            val transport =
                                message.obj as? WebView.WebViewTransport ?: return false

                            transport.webView = popup
                            message.sendToTarget()

                            return true
                        }
                    }
                }

                addView(
                    webView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
        },
        modifier = modifier
    )

    LaunchedEffect(initialUrl, webView) {
        val page = webView ?: return@LaunchedEffect

        if (initialUrl.isNotBlank() && initialUrl != loadedUrl) {
            loadedUrl = initialUrl
            page.loadUrl(initialUrl)
        }
    }

    DisposableEffect(root) {
        onDispose {
            root?.let { parent ->
                for (i in parent.childCount - 1 downTo 0) {
                    (parent.getChildAt(i) as? WebView)?.apply {
                        stopLoading()
                        removeAllViews()
                        destroy()
                    }
                }
                parent.removeAllViews()
            }

            root = null
            webView = null
        }
    }
}
