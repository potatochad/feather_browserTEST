/*
Usage:

BrowserScreen(viewModel)

BrowserScreen(
    viewModel = viewModel,
    modifier = Modifier.fillMaxSize()
)
*/

package com.example.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.*
import com.example.data.model.*
import com.lazy.kotlin.*

@Composable
fun BrowserScreen(
    viewModel: BrowserViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val focus = LocalFocusManager.current

    val url by viewModel.url.collectAsStateWithLifecycle()
    val title by viewModel.title.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val progress by viewModel.progress.collectAsStateWithLifecycle()
    val canBack by viewModel.canBack.collectAsStateWithLifecycle()
    val barsVisible by viewModel.barsVisible.collectAsStateWithLifecycle()
    val toolbarPosition by viewModel.toolbarPosition.collectAsStateWithLifecycle()
    val httpsMode by viewModel.httpsMode.collectAsStateWithLifecycle()

    var editing by remember { mutableStateOf(false) }

    val home = url.isBlank() || url == "about:blank"

    val showBars = barsVisible || home || editing

    fun closeAddress() {
        editing = false
        focus.clearFocus(force = true)
    }

    BackHandler {
        when {
            editing -> closeAddress()
            canBack -> viewModel.back()
            !home -> viewModel.go("")
            else -> (context as? android.app.Activity)?.finish()
        }
    }

    LazyScreen(
        top = {
            TopWebBar(
                activeTab = null,
                tabCount = 1,
                isEditingExternally = editing,
                onGoHome = { closeAddress(); viewModel.go("") },
                onOpenTabs = {},
                onNavigate = {
                    closeAddress()
                    viewModel.go(it)
                },
                onEditingChanged = { editing = it }
            )
        },
        backIcon = no,
        scroll = no,
        divider = yes,
        dividerP = no
    ) {
        Box(modifier.maxS()) {
            WebViewContainer(
                tabId = "main",
                initialUrl = url,
                isDesktopMode = false,
                isAdBlockEnabled = false,
                blockThirdPartyCookies = false,
                enableBackgroundPlay = false,
                httpsMode = httpsMode,
                viewModel = viewModel,
                actions = viewModel.actions,
                isActive = true,
                profileIdentityVersion = 0,
                hideCookieBanners = false,
                pageTextZoom = viewModel.pageTextZoom.value,
                isAddressBarEditing = editing,
                onDismissAddressBar = { closeAddress() }
            )
        }
    }
}
