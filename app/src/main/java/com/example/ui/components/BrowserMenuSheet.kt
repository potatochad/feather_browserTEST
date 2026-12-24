package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowserMenuSheet(
    isDesktopMode: Bool,
    isBookmarked: Bool,
    isPrivateMode: Bool,
    hasActiveUrl: Bool,
    canReopenClosedTab: Bool = no,
    onNewTab: Do,
    onNewPrivateTab: Do,
    onReopenClosedTab: (() -> Unit)? = null,
    onOpenProfiles: Do,
    onToggleBookmark: Do,
    onOpenBookmarks: Do,
    onOpenHistory: Do,
    onOpenDownloads: Do,
    onStartFindInPage: Do,
    onToggleDesktopMode: Do,
    onSharePage: (() -> Unit)? = null,
    onSaveOfflinePage: (() -> Unit)? = null,
    onAddToHomeScreen: (() -> Unit)? = null,
    pageTextZoom: Int = 100,
    onPageTextZoomChange: ((Int) -> Unit)? = null,
    onOpenPrivacyShield: Do,
    onOpenClearData: Do,
    onOpenSettings: Do,
    onExitBrowser: Do,
    onDismiss: Do,
    onOpenReaderMode: (() -> Unit)? = null,
    modifier: Mod = Mod
) {
    val modalBottomSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scrollState = rememberScrollState()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = modalBottomSheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Mod
                .maxW()
                .verticalScroll(scrollState)
                .space(16, 8)
        ) {
            // Quick Top Action Row (New Tab, New Private Tab, Bookmark, Desktop Site)
            Row(
                modifier = Mod
                    .maxW()
                    .space(bottom = 12),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                QuickMenuActionButton(
                    icon = Icons.Default.Add,
                    label = "New Tab",
                    onClick = {
                        onDismiss()
                        onNewTab()
                    }
                )
                QuickMenuActionButton(
                    icon = Icons.Default.VpnKey,
                    label = if (isPrivateMode) "Leave Private" else "Private Tab",
                    tint = if (isPrivateMode) Color(0xFF9333EA) else MaterialTheme.colorScheme.onSurface,
                    onClick = {
                        onDismiss()
                        onNewPrivateTab()
                    }
                )
                if (hasActiveUrl) {
                    QuickMenuActionButton(
                        icon = if (isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                        label = if (isBookmarked) "Saved" else "Bookmark",
                        tint = if (isBookmarked) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onDismiss()
                            onToggleBookmark()
                        }
                    )
                }
                if (hasActiveUrl) {
                    QuickMenuActionButton(
                        icon = Icons.Default.DesktopWindows,
                        label = if (isDesktopMode) "Mobile Site" else "Desktop Site",
                        tint = if (isDesktopMode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        onClick = {
                            onDismiss()
                            onToggleDesktopMode()
                        }
                    )
                }
            }

            if (hasActiveUrl && onPageTextZoomChange != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Mod
                        .maxW()
                        .space(y = 4)
                ) {
                    Row(
                        Mod
                            .maxW()
                            .space(12, 6),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                icon = Icons.Default.FormatSize,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                size = 18
                            )
                            move(10)
                            
                            Text(
                                text = "Text Size",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onPageTextZoomChange((pageTextZoom - 10).coerceAtLeast(50)) },
                                enabled = pageTextZoom > 50,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("menu_zoom_decrease")
                            ) {
                                Text("A-", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            TextButton(
                                onClick = { onPageTextZoomChange(100) },
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("menu_zoom_reset")
                            ) {
                                Text(
                                    text = "$pageTextZoom%",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (pageTextZoom != 100) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            OutlinedButton(
                                onClick = { onPageTextZoomChange((pageTextZoom + 10).coerceAtMost(200)) },
                                enabled = pageTextZoom < 200,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("menu_zoom_increase")
                            ) {
                                Text("A+", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            HorizontalDivider(
                modifier = Mod.space(y = 4),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
            )

            if (canReopenClosedTab && onReopenClosedTab != null) {
                MenuItemRow(
                    icon = Icons.Default.Restore,
                    title = "Reopen Closed Tab",
                    tint = MaterialTheme.colorScheme.primary,
                    onClick = {
                        onDismiss()
                        onReopenClosedTab()
                    },
                    modifier = Mod.testTag("menu_reopen_closed_tab")
                )
            }

            // List Items
            MenuItemRow(
                icon = Icons.Default.AccountCircle,
                title = "Switch Profile",
                onClick = {
                    onDismiss()
                    onOpenProfiles()
                }
            )

            MenuItemRow(
                icon = Icons.Default.Shield,
                title = "Privacy Shield",
                tint = MaterialTheme.colorScheme.primary,
                onClick = {
                    onDismiss()
                    onOpenPrivacyShield()
                }
            )

            MenuItemRow(
                icon = Icons.Default.Bookmarks,
                title = "Bookmarks",
                onClick = {
                    onDismiss()
                    onOpenBookmarks()
                }
            )

            MenuItemRow(
                icon = Icons.Default.History,
                title = "History",
                onClick = {
                    onDismiss()
                    onOpenHistory()
                }
            )

            MenuItemRow(
                icon = Icons.Default.Download,
                title = "Downloads",
                onClick = {
                    onDismiss()
                    onOpenDownloads()
                }
            )

            if (hasActiveUrl) {
                HorizontalDivider(
                    modifier = Mod.space(y = 4),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )

                if (onOpenReaderMode != null) {
                    MenuItemRow(
                        icon = Icons.Outlined.ChromeReaderMode,
                        title = "Reader Mode",
                        tint = MaterialTheme.colorScheme.primary,
                        onClick = {
                            onDismiss()
                            onOpenReaderMode()
                        }
                    )
                }

                MenuItemRow(
                    icon = Icons.Default.Search,
                    title = "Find in Page",
                    onClick = {
                        onDismiss()
                        onStartFindInPage()
                    }
                )

                if (onSharePage != null) {
                    MenuItemRow(
                        icon = Icons.Outlined.Share,
                        title = "Share Page",
                        onClick = {
                            onDismiss()
                            onSharePage()
                        },
                        modifier = Mod.testTag("menu_share_page")
                    )
                }

                if (onSaveOfflinePage != null) {
                    MenuItemRow(
                        icon = Icons.Outlined.DownloadForOffline,
                        title = "Save Page Offline (.mht)",
                        onClick = {
                            onDismiss()
                            onSaveOfflinePage()
                        },
                        modifier = Modifier.testTag("menu_save_offline_mht")
                    )
                }

                if (onAddToHomeScreen != null) {
                    MenuItemRow(
                        icon = Icons.Outlined.AddToHomeScreen,
                        title = "Add to Home Screen",
                        onClick = {
                            onDismiss()
                            onAddToHomeScreen()
                        },
                        modifier = Modifier.testTag("menu_add_home_screen")
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                )
            }

            MenuItemRow(
                icon = Icons.Default.DeleteOutline,
                title = "Clear Browsing Data",
                onClick = {
                    onDismiss()
                    onOpenClearData()
                }
            )

            MenuItemRow(
                icon = Icons.Default.Settings,
                title = "Settings",
                onClick = {
                    onDismiss()
                    onOpenSettings()
                }
            )

            HorizontalDivider(
                modifier = Mod.space(y = 4),
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            )

            MenuItemRow(
                icon = Icons.Default.ExitToApp,
                title = "Exit Browser",
                tint = MaterialTheme.colorScheme.error,
                onClick = {
                    onDismiss()
                    onExitBrowser()
                }
            )

            move(20)
        }
    }
}

@Composable
fun QuickMenuActionButton(
    icon: ImageVector,
    label: Str,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: Do
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        modifier = Mod
            .clickable { onClick() }
            .space(2)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Icon(
                icon = icon,
                color = tint,
                size = 22,
            )
            move(4)
            
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun MenuItemRow(
    icon: ImageVector,
    title: Str,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: Do,
    modifier: Mod = Mod
) {
    Surface(
        color = Color.Transparent,
        modifier = modifier
            .maxW()
            .clickable { onClick() }
            .space(10, 8)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Mod.maxW()
        ) {
            Icon(
                icon = icon,
                color = tint,
                size = 22
            )
            move(16)
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
