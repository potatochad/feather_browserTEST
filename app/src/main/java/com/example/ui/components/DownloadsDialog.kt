package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.DownloadItem
import java.text.SimpleDateFormat
import java.util.*
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    downloads: List<DownloadItem>,
    onOpenFile: (DownloadItem) -> Unit,
    onDeleteDownload: (Long) -> Unit,
    onDismiss: Do,
    modifier: Mod = Mod
) {
    val timeFormatter = r { SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                tonalElevation = 4.dp,
                modifier = Mod.maxW()
            ) {
                Column(
                    Mod
                        .maxW()
                        .windowInsetsPadding(WindowInsets.statusBars)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Mod.maxW().space(8, 10)
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                icon = Icons.AutoMirrored.Filled.ArrowBack,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        move(6)
                        
                        Column(Mod.weight(1f)) {
                            Text(
                                text = "Downloads",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${downloads.size} files recorded",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)
                    )
                }
            }
        },
        containerColor = MaterialTheme.colorScheme.background,
        modifier = modifier.maxS()
    ) { innerPadding ->
        if (downloads.isEmpty()) {
            Box(
                Mod
                    .maxS()
                    .space(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        icon = Icons.Outlined.FileDownloadOff,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                        size = 56
                    )
                    move(12)
                    
                    Text(
                        text = "No downloaded files yet",
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 12.dp,
                    bottom = innerPadding.calculateBottomPadding() + 24.dp
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Mod.maxS()
            ) {
                items(downloads, key = { it.id }) { item ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = androidx.compose.foundation.BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.25f)
                        ),
                        modifier = Mod
                            .maxW()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenFile(item) }
                            .testTag("download_item_${item.id}")
                    ) {
                        Row(
                            Mod.maxW().space(14, 12),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Mod.s(38)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    icon = Icons.Default.InsertDriveFile,
                                    color = MaterialTheme.colorScheme.primary,
                                    size = 20
                                )
                            }

                            move(12)
                            
                            Column(Mod.weight(1f)) {
                                Text(
                                    text = item.filename,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                move(2)
                                
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (item.fileSizeBytes > 0) {
                                        Text(
                                            text = formatFileSize(item.fileSizeBytes),
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = " • ",
                                            fontSize = 11.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = when (item.status) {
                                            "DOWNLOADING" -> "Downloading…"
                                            "FAILED" -> "Download failed"
                                            else -> timeFormatter.format(Date(item.createdAt))
                                        },
                                        fontSize = 11.5.sp,
                                        color = if (item.status == "FAILED") {
                                            MaterialTheme.colorScheme.error
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onDeleteDownload(item.id) },
                                modifier = Mod.s(32)
                            ) {
                                Icon(
                                    icon = Icons.Outlined.Delete,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    size = 18
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatFileSize(bytes: Long): Str {
    if (bytes < 1024) return "$bytes B"
    val kb = bytes / 1024.0
    if (kb < 1024) return String.format(Locale.US, "%.1f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024) return String.format(Locale.US, "%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format(Locale.US, "%.1f GB", gb)
}

