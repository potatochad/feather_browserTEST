package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.*
import com.example.data.model.Bookmark
import com.example.data.model.BrowserProfile
import com.example.data.model.HistoryItem
import com.example.ui.theme.PrivateModePurple
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.string.*



@Composable
fun BottomWebBar(
    activeTab: ActiveTabState?,
    currentProfile: BrowserProfile?,
    isPrivateMode: Bool,
    tabCount: Int,
    canGoBack: Bool,
    canGoForward: Bool,
    isBookmarked: Bool,
    searchEngine: SearchEngine = SearchEngine.GOOGLE,
    isEditingExternally: Bool? = null,
    onGoHome: Do,
    onOpenTabs: Do,
    onOpenPrivacyShield: Do,
    onOpenProfiles: Do,
    onNavigate: (Str) -> Unit,
    onReload: Do,
    onStop: Do,
    onToggleBookmark: Do,
    modifier: Mod = Mod,
    onEditingChanged: ((Bool) -> Unit)? = null,
    onOpenReaderMode: (() -> Unit)? = null,
    onSwipeTab: ((Bool) -> Unit)? = null,
    stripTrackingParams: Bool = yes,
    localBookmarks: List<Bookmark> = emptyList(),
    localHistory: List<HistoryItem> = emptyList()
) {
    val context = LocalContext.current
    var isEditing by r(no)
    var inputText by remember(activeTab?.url) { mutableStateOf(TextFieldValue(activeTab?.url ?: "")) }
    
    val focusRequester = r { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentView = LocalView.current
    
    LaunchedEffect(isEditingExternally) {
        if (isEditingExternally == no && isEditing) {
            isEditing = no
            suggestions = emptyList()
            keyboardController?.hide()
            focusManager.clearFocus(force = yes)
            inputText = TextFieldValue(activeTab?.url ?: "")
        }
    }

    val profileColor = gray
    
    // Intercept back button while editing search/address
    BackHandler(enabled = isEditing) {
        isEditing = no
        onEditingChanged?.invoke(no)
        keyboardController?.hide()
        focusManager.clearFocus(force = yes)
    }

    fun submitNavigation(query: Str) {
        val textToSubmit = query.trim()
        if (textToSubmit.isNotBlank()) {
            isEditing = no
            onEditingChanged?.invoke(no)
            suggestions = emptyList()
            keyboardController?.hide()
            focusManager.clearFocus(force = yes)
            try {
                val imm = currentView.context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
                imm?.hideSoftInputFromWindow(currentView.windowToken, 0)
            } catch (e: Exception) { }
            onNavigate(textToSubmit)
        }
    }

    val hasValidUrl = !activeTab?.url.isNullOrBlank() && activeTab?.url != "about:blank"
    val isPageLoading = hasValidUrl && activeTab?.isLoading == true && (activeTab.progress in 1..99)
    val currentProgressRatio = ((activeTab?.progress ?: 0) / 100f).coerceIn(0.08f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = currentProgressRatio,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "urlLoadingProgress"
    )

    val density = LocalDensity.current
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
    val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }

    // Use IME height ONLY when actively editing the address/search bar so the bar and suggestions float above the keyboard.
    // When typing into a web page (e.g. Google search box, forms, chat), the bottom bar stays in place at the bottom.
    val effectiveBottomInset = if (isEditing) {
        maxOf(imeBottomDp, navBarBottomDp)
    } else {
        navBarBottomDp
    }

    Surface(
        color = black,
        modifier = modifier.maxW()
    ) {
        Column(Mod.maxW().space(10, 6)) {
            
        Surface(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(
                width = 1.dp,
                color = lightGray
            ),
            modifier = Mod.maxW().h(56).space(5)
        ) {
            Column(Mod.maxS()) {
                move(h=3)

                Row(
                    Mod.maxW().weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isEditing) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = gray,
                            modifier = Mod.weight(1f).h(40)
                        ) {
                            Row(
                                Mod.maxS().space(x = 10),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                BasicTextField(
                                    value = inputText,
                                    onValueChange = { inputText = it },
                                    singleLine = yes,
                                    textStyle = TextStyle(
                                        color = white,
                                        fontSize = 14.sp
                                    ),
                                    keyboardOptions = KeyboardOptions(
                                        imeAction = ImeAction.Search,
                                        keyboardType = KeyboardType.Uri
                                    ),
                                    keyboardActions = KeyboardActions(
                                        onSearch = { submitNavigation(inputText.text) },
                                        onGo = { submitNavigation(inputText.text) }
                                    ),
                                    decorationBox = { innerTextField ->
                                        if (inputText.text.empty) {
                                            Text("Search or type URL")
                                        }
                                        innerTextField()
                                    },
                                    modifier = Mod.weight(1f)
                                        .focusRequester(focusRequester)
                                        .onFocusChanged { focusState ->
                                            if (focusState.isFocused && !isEditing) {
                                                isEditing = yes
                                                onEditingChanged?.invoke(yes)
                                            } else if (!focusState.isFocused && isEditing) {
                                                isEditing = no
                                                suggestions = emptyList()
                                                onEditingChanged?.invoke(no)
                                            }
                                        }
                                )

                                if (inputText.text.isNotEmpty()) {
                                        Icon(
                                            icon = Icons.Default.Clear,
                                            color = white,
                                            size = 16
                                        ){
                                            inputText = TextFieldValue("")
                                            suggestions = emptyList()
                                        }
                                }

                                if (inputText.text.isNotBlank()) {
                                        Icon(
                                            icon = Icons.AutoMirrored.Filled.ArrowForward,
                                            color = white,
                                            size = 18
                                        ){
                                            submitNavigation(inputText.text) 
                                        }
                                    
                                }

                                
                            }
                        }

                        LaunchedEffect(Unit) {
                            focusRequester.requestFocus()
                            keyboardController?.show()
                        }
                    } else {
                        // Home Button (Shortened URL bar enables always-accessible Home)
                        val isAtHome = activeTab?.url.isNullOrBlank() || activeTab?.url == "about:blank"
                        Icon(
                            icon = Icons.Default.Home,
                            color = white,
                            size = 20
                        ){
                            onGoHome()
                        }

                        
                        val swipeThresholdPx = with(density) { 56.dp.toPx() }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.75f),
                            modifier = Mod.weight(1f).h(40)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    isEditing = yes
                                    onEditingChanged?.invoke(yes)
                                    inputText = if (activeTab?.url == "about:blank") TextFieldValue("") else TextFieldValue(activeTab?.url ?: "", TextRange(0, activeTab?.url?.length ?: 0))
                                }
                        ) {
                            Row(
                                Mod.maxS().space(x = 8),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // Security Lock or Privacy Shield Indicator
                                if (hasValidUrl) {
                                    Box(
                                        Mod.clip(RoundedCornerShape(8.dp))
                                            .clickable { onOpenPrivacyShield() }
                                            .space(2)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                icon = if (activeTab?.isSecure == yes) Icons.Default.Lock else Icons.Default.LockOpen,
                                                color = if (activeTab?.isSecure == yes) Color(0xFF10B981) else Color(0xFFEF4444),
                                                size = 14
                                            )
                                        }
                                    }
                                    move(4)
                                }

                                // Domain / URL / Title display
                                val displayText = remember(activeTab?.url, activeTab?.title) {
                                    val url = activeTab?.url ?: ""
                                    if (url.isBlank() || url == "about:blank") {
                                        "Search or type URL"
                                    } else {
                                        try {
                                            val uri = android.net.Uri.parse(url)
                                            uri.host ?: activeTab?.title?.takeIf { it.isNotBlank() } ?: url
                                        } catch (e: Exception) {
                                            activeTab?.title?.takeIf { it.isNotBlank() } ?: url
                                        }
                                    }
                                }

                                Text(
                                    text = displayText,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (hasValidUrl) FontWeight.Medium else FontWeight.Normal,
                                    color = if (hasValidUrl) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Mod.weight(1f)
                                )
                            }
                        }

                        // Tab Switcher Button with Badge
                        Box(
                            Mod.s(36).transparent()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    onOpenTabs()
                                }.space(7),
                            contentAlignment = Alignment.Center
                        ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Mod.space(5, 2)
                                ) {
                                    Text("$tabCount".size(12).bold())
                                }
                            
                        }
                    }
                }
            }
        }
    }
}
}
