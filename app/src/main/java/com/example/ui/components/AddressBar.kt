package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*



@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddressBar(
    activeTab: ActiveTabState?,
    currentProfile: BrowserProfile?,
    isPrivateMode: Bool,
    tabCount: Int,
    isBookmarked: Bool,
    searchEngine: SearchEngine = SearchEngine.GOOGLE,
    isEditingExternally: Bool? = null,
    onNavigate: (String) -> Unit,
    onReload: Do,
    onStop: Do,
    onToggleBookmark: Do,
    onOpenTabs: Do,
    onOpenProfiles: Do,
    onOpenPrivacyShield: Do,
    onOpenMenu: Do,
    onEditingChanged: ((Bool) -> Unit)? = null,
    isBottomPosition: Bool = false,
    onOpenReaderMode: (() -> Unit)? = null,
    onGoHome: (() -> Unit)? = null,
    onSwipeTab: ((Bool) -> Unit)? = null,
    stripTrackingParams: Bool = true,
    localBookmarks: List<Bookmark> = emptyList(),
    localHistory: List<HistoryItem> = emptyList(),
    modifier: Mod = Mod
) {
    val context = LocalContext.current
    var isEditing by r(false)
    var inputText by remember(activeTab?.url) { mutableStateOf(TextFieldValue(activeTab?.url ?: "")) }
    var suggestions by r<List<Str>>(emptyList())
    var isLoadingSuggestions by r(false)
    var clipboardCandidate by r<Str?>(null)
    val focusRequester = r { FocusRequester() }
    val focusManager = LocalFocusManager.current

    LaunchedEffect(isEditing) {
        if (isEditing) {
            clipboardCandidate = try {
                val cm = context.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                val raw = cm?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
                raw?.takeIf { it.isNotBlank() && it.length <= 2048 }?.let {
                    com.example.privacy.UrlSanitizer.sanitize(it, stripTrackingParams)
                }
            } catch (_: Throwable) {
                null
            }
        } else {
            clipboardCandidate = null
        }
    }

    LaunchedEffect(isEditingExternally) {
        if (isEditingExternally == no && isEditing) {
            isEditing = no
            suggestions = emptyList()
            focusManager.clearFocus(force = true)
            inputText = TextFieldValue(activeTab?.url ?: "")
        }
    }

    // Real-time search suggestions: Fetch query predictions from the selected search engine as the user types
    LaunchedEffect(inputText, isEditing, searchEngine, isPrivateMode) {
        val trimmed = inputText.text.trim()
        val currentUrl = activeTab?.url?.trim() ?: ""
        if (!isEditing || isPrivateMode || trimmed.isBlank() || trimmed == currentUrl) {
            suggestions = emptyList()
            isLoadingSuggestions = no
            return@LaunchedEffect
        }

        isLoadingSuggestions = true
        delay(150) // Debounce rapid keystrokes
        val results = try {
            SearchSuggestionService.getSuggestions(trimmed, searchEngine, maxResults = 8, isPrivateMode = isPrivateMode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        suggestions = results
        isLoadingSuggestions = no
    }

    // Dismiss keyboard and address bar focus on back button/gesture
    BackHandler(enabled = isEditing) {
        isEditing = no
        onEditingChanged?.invoke(no)
        suggestions = emptyList()
        focusManager.clearFocus(force = true)
        inputText = TextFieldValue(activeTab?.url ?: "")
    }

    LaunchedEffect(activeTab?.url) {
        if (!isEditing) {
            inputText = TextFieldValue(activeTab?.url ?: "")
        }
    }

    val profileColor = if (isPrivateMode) Color(0xFF9333EA) else {
        try {
            Color(android.graphics.Color.parseColor(currentProfile?.colorHex ?: "#3B82F6"))
        } catch (e: Exception) {
            MaterialTheme.colorScheme.primary
        }
    }
    val keyboardController = LocalSoftwareKeyboardController.current
    val currentView = LocalView.current

    val submitNavigation: (Str) -> Unit = { queryOrUrl ->
        val textToSubmit = queryOrUrl.trim()
        if (textToSubmit.isNotBlank()) {
            isEditing = no
            onEditingChanged?.invoke(no)
            suggestions = emptyList()
            keyboardController?.hide()
            focusManager.clearFocus(force = true)
            try {
                val imm = currentView.context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as? android.view.inputmethod.InputMethodManager
                imm?.hideSoftInputFromWindow(currentView.windowToken, 0)
                imm?.hideSoftInputFromWindow(currentView.applicationWindowToken, 0)
                imm?.hideSoftInputFromWindow(currentView.rootView.windowToken, 0)
                (currentView.context as? android.app.Activity)?.let { act ->
                    act.currentFocus?.clearFocus()
                    act.window?.decorView?.let { decor ->
                        imm?.hideSoftInputFromWindow(decor.windowToken, 0)
                    }
                }
            } catch (e: Exception) { }
            onNavigate(textToSubmit)
        }
    }

    Box(modifier.maxW()) {
        Column(Mod.maxW()) {
            Row(
                Mod.maxW().space(8, 6),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Profile Avatar / Private Badge Icon (isolated click box, unfocusable via keyboard)
                Box(
                    Mod.s(36)
                        .clip(CircleShape)
                        .background(profileColor.copy(alpha = 0.2f))
                        .focusProperties { canFocus = false }
                        .clickable(
                            interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                            indication = ripple(bounded = true, radius = 18.dp)
                        ) { onOpenProfiles() }
                        .testTag("profile_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        icon = if (isPrivateMode) Icons.Default.VpnKey else getProfileIcon(currentProfile?.iconName),
                        color = profileColor,
                        size = 20
                    )
                }

                if (onGoHome != null) {
                    move(4)
                    IconButton(
                        onClick = onGoHome,
                        modifier = Mod
                            .s(36)
                            .focusProperties { canFocus = false }
                            .testTag("top_home_button")
                    ) {
                        val isAtHome = activeTab?.url.isNullOrBlank() || activeTab?.url == "about:blank"
                        Icon(
                            icon = Icons.Default.Home,
                            color = if (isAtHome) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            size = 20
                        )
                    }
                }

                move(4)
                
                // Address / Search Bar Input Field with depth + horizontal swipe to switch tabs
                val swipeThresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp,
                    modifier = Mod.weight(1f).h(46)
                        .then(
                            if (!isEditing && onSwipeTab != null && tabCount > 1) {
                                Modifier.pointerInput(tabCount) {
                                    var totalDragX = 0f
                                    var triggered = no
                                    detectHorizontalDragGestures(
                                        onDragStart = {
                                            totalDragX = 0f
                                            triggered = no
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            totalDragX += dragAmount
                                            if (!triggered && kotlin.math.abs(totalDragX) >= swipeThresholdPx) {
                                                triggered = yes
                                                change.consume()
                                                onSwipeTab(totalDragX < 0f)
                                            }
                                        }
                                    )
                                }
                            } else {
                                Mod
                            }
                        )
                ) {
                    Row(
                        Mod.maxS().space(x = 10),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Security Indicator or Privacy Shield Badge
                        if (!isEditing && (activeTab?.url?.isNotBlank() == true)) {
                            Box(
                                Mod
                                    .clip(RoundedCornerShape(12.dp))
                                    .focusProperties { canFocus = no }
                                    .clickable { onOpenPrivacyShield() }
                                    .space(4, 2)
                                    .testTag("privacy_shield_indicator"),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        icon = if (activeTab.isSecure) Icons.Default.Lock else Icons.Default.LockOpen,
                                        color = if (activeTab.isSecure) Color(0xFF10B981) else Color(0xFFEF4444),
                                        size = 15
                                    )
                                    if (activeTab.blockedCount > 0) {
                                        move(3)
                                        Icon(
                                            icon = Icons.Default.Shield,
                                            color = MaterialTheme.colorScheme.primary,
                                            size = 13
                                        )
                                        Text(
                                            text = "${activeTab.blockedCount}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Mod.space(start = 1)
                                        )
                                    }
                                }
                            }
                            move(4)
                        } else {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                modifier = Mod.s(18)
                            )
                            move(6)
                        }

                        BasicTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            singleLine = yes,
                            textStyle = TextStyle(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 14.sp
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(
                                imeAction = ImeAction.Search,
                                keyboardType = KeyboardType.Uri
                            ),
                            keyboardActions = KeyboardActions(
                                onSearch = { submitNavigation(inputText.text) },
                                onGo = { submitNavigation(inputText.text) },
                                onDone = { submitNavigation(inputText.text) },
                                onSend = { submitNavigation(inputText.text) }
                            ),
                            decorationBox = { innerTextField ->
                                if (inputText.text.isEmpty() && !isEditing) {
                                    Text(
                                        text = "Search or enter URL",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                innerTextField()
                            },
                            modifier = Mod.weight(1f)
                                .focusRequester(focusRequester)
                                .onKeyEvent { keyEvent ->
                                    if (keyEvent.key == Key.Enter || keyEvent.key == Key.NumPadEnter) {
                                        if (keyEvent.type == KeyEventType.KeyUp || keyEvent.nativeKeyEvent.action == android.view.KeyEvent.ACTION_UP) {
                                            submitNavigation(inputText.text)
                                        }
                                        yes
                                    } else {
                                        no
                                    }
                                }
                                .onFocusChanged { focusState ->
                                    val newlyFocused = focusState.isFocused
                                    if (newlyFocused != isEditing) {
                                        isEditing = newlyFocused
                                        onEditingChanged?.invoke(newlyFocused)
                                        if (newlyFocused && inputText.text.isBlank() && activeTab?.url?.isNotBlank() == true) {
                                            inputText = TextFieldValue(activeTab.url, TextRange(0, activeTab.url.length))
                                        } else if (newlyFocused) {
                                            inputText = inputText.copy(selection = TextRange(0, inputText.text.length))
                                        }
                                        if (!newlyFocused) {
                                            suggestions = emptyList()
                                        }
                                    }
                                }
                                .testTag("address_input")
                        )

                        // Clear Button and Navigate/Go Action
                        val hasValidUrl = !activeTab?.url.isNullOrBlank() && activeTab?.url != "about:blank"
                        if (isEditing) {
                            if (inputText.text.isNotEmpty()) {
                                IconButton(
                                    onClick = {
                                        inputText = TextFieldValue("")
                                        suggestions = emptyList()
                                    },
                                    modifier = Mod.s(28)
                                        .focusProperties { canFocus = false }
                                ) {
                                    Icon(
                                        icon = Icons.Default.Clear,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 18
                                    )
                                }
                            }
                            if (inputText.text.trim().isNotEmpty()) {
                                IconButton(
                                    onClick = { submitNavigation(inputText.text) },
                                    modifier = Mod.s(28)
                                        .focusProperties { canFocus = false }
                                ) {
                                    Icon(
                                        icon = Icons.AutoMirrored.Filled.ArrowForward,
                                        color = MaterialTheme.colorScheme.primary,
                                        size = 16
                                    )
                                }
                            }
                        } else if (hasValidUrl && activeTab?.isLoading == yes) {
                            IconButton(
                                onClick = onStop,
                                modifier = Mod.s(28)
                                    .focusProperties { canFocus = no }
                            ) {
                                Icon(
                                    icon = Icons.Default.Close,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    size = 18
                                )
                            }
                        } else if (hasValidUrl) {
                            IconButton(
                                onClick = onReload,
                                modifier = Mod.s(28)
                                    .focusProperties { canFocus = no }
                            ) {
                                Icon(
                                    icon = Icons.Default.Refresh,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    size = 18
                                )
                            }
                        }
                    }
                }

                val hasValidUrl = !activeTab?.url.isNullOrBlank() && activeTab?.url != "about:blank"
                if (!isEditing) {
                    move(4)
                    
                    // Reader Mode action icon button on web pages
                    if (hasValidUrl && onOpenReaderMode != null) {
                        IconButton(
                            onClick = onOpenReaderMode,
                            modifier = Mod.s(36)
                                .focusProperties { canFocus = false }
                                .testTag("reader_mode_top_button")
                        ) {
                            Icon(
                                icon = Icons.Outlined.ChromeReaderMode,
                                color = MaterialTheme.colorScheme.primary,
                                size = 19
                            )
                        }
                    }

                    // Quick Reload or Bookmark on Top Bar
                    if (hasValidUrl) {
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Mod.s(36)
                                .focusProperties { canFocus = no }
                        ) {
                            Icon(
                                icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                                color = if (isBookmarked) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 20
                            )
                        }
                    }
                }
            }

            // Smooth Linear Progress Bar on Address Bar
            val hasValidUrl = !activeTab?.url.isNullOrBlank() && activeTab?.url != "about:blank"
            val isPageLoading = hasValidUrl && activeTab?.isLoading == yes && (activeTab.progress in 1..99)
            val currentProgressRatio = ((activeTab?.progress ?: 0) / 100f).coerceIn(0.08f, 1f)
            val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
                targetValue = currentProgressRatio,
                animationSpec = androidx.compose.animation.core.tween(
                    durationMillis = 180,
                    easing = androidx.compose.animation.core.FastOutSlowInEasing
                ),
                label = "urlLoadingProgress"
            )

            
            Box(Mod.maxW().h(3)) {
                if (isPageLoading) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Mod.maxS(),
                        color = profileColor,
                        trackColor = profileColor.copy(alpha = 0.12f)
                    )
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                thickness = 1.dp
            )

            // Real-Time Search, Bangs, Clipboard & Local Omnibox Suggestions Dropdown
            val trimmedQuery = inputText.text.trim()
            val bangMatch = remember(trimmedQuery) { OmniboxBangs.resolve(trimmedQuery) }
            val localMatches = remember(trimmedQuery, localBookmarks, localHistory, isPrivateMode) {
                OmniboxMatcher.matchLocalSuggestions(
                    query = trimmedQuery,
                    bookmarks = localBookmarks,
                    history = localHistory,
                    isPrivateMode = isPrivateMode,
                    maxResults = 3
                )
            }
            val effectiveClip = clipboardCandidate?.takeIf { it != trimmedQuery && it != activeTab?.url }
            val shouldShowSuggestions = isEditing && (
                effectiveClip != null ||
                    (trimmedQuery.isNotBlank() &&
                        (bangMatch != null || localMatches.isNotEmpty() || suggestions.isNotEmpty() || isLoadingSuggestions || trimmedQuery.isNotEmpty()))
                )

            val density = LocalDensity.current
            val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
            val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
            val statusBarTopDp = with(density) { WindowInsets.statusBars.getTop(density).toDp() }
            val navBarBottomDp = with(density) { WindowInsets.navigationBars.getBottom(density).toDp() }
            val bottomInsetDp = maxOf(imeBottomDp, navBarBottomDp)
            val availableDropdownHeight = (screenHeightDp - bottomInsetDp - statusBarTopDp - 72.dp)
                .coerceIn(120.dp, 360.dp)

            AnimatedVisibility(
                visible = shouldShowSuggestions,
                enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(120)),
                exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(60))
            ) {
                Surface(
                    shape = if (isBottomPosition) RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp) else RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp),
                    color = MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp),
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Mod.maxW().space(8, 2)
                ) {
                    Column(Mod.maxW()) {
                        Row(
                            Mod.maxW().space(14, 7),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "${searchEngine.displayName} Suggestions",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (isLoadingSuggestions) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(12.dp),
                                    strokeWidth = 1.5.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        HorizontalDivider(
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f),
                            thickness = 0.5.dp
                        )

                        val looksLikeUrl = remember(trimmedQuery) {
                            (trimmedQuery.contains(".") && !trimmedQuery.contains(" ") &&
                                (trimmedQuery.startsWith("http://") || trimmedQuery.startsWith("https://") ||
                                    trimmedQuery.matches(Regex("^[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(:[0-9]+)?([/?#].*)?$"))))
                        }

                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = availableDropdownHeight)
                        ) {
                            // Clipboard Paste & Go / Paste & Search action
                            if (effectiveClip != null) {
                                val clipIsUrl = effectiveClip.startsWith("http://", ignoreCase = true) ||
                                    effectiveClip.startsWith("https://", ignoreCase = true) ||
                                    (!effectiveClip.contains(" ") && effectiveClip.contains("."))
                                item(key = "clipboard_paste_go_item") {
                                    SuggestionRow(
                                        icon = Icons.Outlined.ContentPasteGo,
                                        iconTint = MaterialTheme.colorScheme.primary,
                                        text = buildAnnotatedString {
                                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                                            append(if (clipIsUrl) "Paste & Go: " else "Paste & Search: ")
                                            pop()
                                            append(effectiveClip.take(72))
                                        },
                                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                        onTrailingClick = null,
                                        onClick = { submitNavigation(effectiveClip) },
                                        modifier = Modifier.testTag("suggestion_paste_and_go")
                                    )
                                }
                            }

                            // Instant !bang shortcut indicator
                            if (bangMatch != null) {
                                item(key = "bang_shortcut_item") {
                                    SuggestionRow(
                                        icon = Icons.Default.FlashOn,
                                        iconTint = MaterialTheme.colorScheme.primary,
                                        text = buildAnnotatedString {
                                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                                            append("${bangMatch.trigger} ")
                                            pop()
                                            if (bangMatch.queryText.isBlank()) {
                                                append("Open ${bangMatch.providerName}")
                                            } else {
                                                append("Search ${bangMatch.providerName} for \"${bangMatch.queryText}\"")
                                            }
                                        },
                                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                        onTrailingClick = null,
                                        onClick = { submitNavigation(trimmedQuery) },
                                        modifier = Modifier.testTag("suggestion_bang_shortcut")
                                    )
                                }
                            }

                            // If user typed a direct URL, provide direct navigation option
                            if (trimmedQuery.isNotBlank() && looksLikeUrl) {
                                item(key = "direct_url_item") {
                                    SuggestionRow(
                                        icon = Icons.Default.Public,
                                        iconTint = MaterialTheme.colorScheme.primary,
                                        text = buildAnnotatedString {
                                            append("Open ")
                                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary))
                                            append(trimmedQuery)
                                            pop()
                                        },
                                        trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                        onTrailingClick = null,
                                        onClick = { submitNavigation(trimmedQuery) },
                                        modifier = Modifier.testTag("suggestion_direct_url")
                                    )
                                }
                            }

                            // Direct search query item
                            if (trimmedQuery.isNotBlank() && bangMatch == null) {
                                item(key = "direct_search_item") {
                                    SuggestionRow(
                                        icon = Icons.Default.Search,
                                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        text = buildAnnotatedString {
                                            append("Search ")
                                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                                            append("\"$trimmedQuery\"")
                                            pop()
                                        },
                                        trailingIcon = Icons.Default.NorthWest,
                                        onTrailingClick = {
                                            inputText = TextFieldValue(trimmedQuery, TextRange(trimmedQuery.length))
                                        },
                                        onClick = { submitNavigation(trimmedQuery) },
                                        modifier = Modifier.testTag("suggestion_query_direct")
                                    )
                                }
                            }

                            // Instant Local Bookmarks & History matches (zero network latency)
                            itemsIndexed(
                                items = localMatches,
                                key = { index, match -> "local_${match.kind}_$index-${match.url}" }
                            ) { index, match ->
                                val isBm = match.kind == OmniboxMatchKind.BOOKMARK
                                val domainLabel = remember(match.url) { UrlUtils.extractDomain(match.url) }
                                SuggestionRow(
                                    icon = if (isBm) Icons.Default.Bookmark else Icons.Default.History,
                                    iconTint = if (isBm) Color(0xFFF59E0B) else MaterialTheme.colorScheme.primary,
                                    text = buildAnnotatedString {
                                        pushStyle(SpanStyle(fontWeight = FontWeight.SemiBold))
                                        append(match.title)
                                        pop()
                                        if (domainLabel.isNotBlank() && !match.title.equals(domainLabel, ignoreCase = true)) {
                                            pushStyle(
                                                SpanStyle(
                                                    fontSize = 12.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            )
                                            append("  ·  $domainLabel")
                                            pop()
                                        }
                                    },
                                    trailingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                                    onTrailingClick = null,
                                    onClick = { submitNavigation(match.url) },
                                    modifier = Modifier.testTag("local_omnibox_suggestion_$index")
                                )
                            }

                            // Real-time Google query predictions
                            val filteredSuggestions = suggestions.filter {
                                !it.equals(trimmedQuery, ignoreCase = true)
                            }

                            itemsIndexed(
                                items = filteredSuggestions,
                                key = { index, suggestion -> "$index-$suggestion" }
                            ) { index, suggestion ->
                                val annotatedSuggestion = remember(trimmedQuery, suggestion) {
                                    buildAnnotatedString {
                                        val lowerTrimmed = trimmedQuery.lowercase()
                                        val lowerSug = suggestion.lowercase()
                                        if (lowerSug.startsWith(lowerTrimmed)) {
                                            append(suggestion.substring(0, lowerTrimmed.length))
                                            pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                                            append(suggestion.substring(lowerTrimmed.length))
                                            pop()
                                        } else {
                                            append(suggestion)
                                        }
                                    }
                                }

                                SuggestionRow(
                                    icon = Icons.Default.TrendingUp,
                                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    text = annotatedSuggestion,
                                    trailingIcon = Icons.Default.NorthWest,
                                    onTrailingClick = {
                                        inputText = TextFieldValue(suggestion, TextRange(suggestion.length))
                                    },
                                    onClick = { submitNavigation(suggestion) },
                                    modifier = Modifier.testTag("search_suggestion_$index")
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    icon: ImageVector,
    iconTint: Color,
    text: AnnotatedString,
    trailingIcon: ImageVector?,
    onTrailingClick: (() -> Unit)?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailingIcon != null && onTrailingClick != null) {
            IconButton(
                onClick = onTrailingClick,
                modifier = Modifier
                    .size(36.dp)
                    .focusProperties { canFocus = false }
                    .testTag("suggestion_insert_action")
            ) {
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = "Insert into search bar",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
            }
        } else if (trailingIcon != null) {
            Icon(
                imageVector = trailingIcon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

fun getProfileIcon(iconName: String?): ImageVector {
    return when (iconName?.lowercase()) {
        "work", "business" -> Icons.Default.Work
        "school", "university" -> Icons.Default.School
        "science", "testing" -> Icons.Default.Science
        "shopping", "cart" -> Icons.Default.ShoppingCart
        "public", "globe" -> Icons.Default.Public
        "star", "favorite" -> Icons.Default.Star
        "code", "dev" -> Icons.Default.Code
        else -> Icons.Default.Person
    }
}
