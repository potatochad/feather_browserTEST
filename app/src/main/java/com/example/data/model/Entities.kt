package com.example.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.string.*
import com.lazy.kotlin.utils.save.*


@Entity(tableName = "browser_profiles")
data class BrowserProfile(
    @PrimaryKey val id: Str,
    val displayName: Str,
    val iconName: Str = "person",
    val colorHex: Str = "#3B82F6",
    val createdAt: Long = System.currentTimeMillis(),
    val isPrivate: Bool = no,
    val fingerprintPreset: Str = "DEFAULT",
    val customUserAgent: Str = "",
    // Per-profile privacy defaults. These seed the profile's WebViews and the settings
    // screen shows/updates the active profile's values.
    @ColumnInfo(defaultValue = "1")
    val adBlockEnabled: Bool = true,
    @ColumnInfo(defaultValue = "1")
    val blockThirdPartyCookies: Bool = true,
    @ColumnInfo(defaultValue = "1")
    val backgroundPlayEnabled: Bool = true,
    // Per-profile isolation & anti-fingerprinting extensions (schema v6)
    @ColumnInfo(defaultValue = "0")
    val fingerprintSeed: Long = 0L,
    @ColumnInfo(defaultValue = "1")
    val webRtcProtectionEnabled: Bool = true,
    @ColumnInfo(defaultValue = "")
    val proxyUrl: String = "",
    @ColumnInfo(defaultValue = "0")
    val requireDeviceAuth: Bool = false
)

@Entity(tableName = "browser_tabs")
data class BrowserTab(
    @PrimaryKey val id: Str,
    val profileId: Str,
    val url: Str = "",
    val title: Str = "New Tab",
    val faviconUrl: Str? = null,
    val lastAccessedAt: Long = System.currentTimeMillis(),
    val isPrivate: Bool = false,
    val isDesktopMode: Bool = false
)

@Entity(tableName = "bookmarks")
data class Bookmark(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Str,
    val folderName: Str = "Mobile Bookmarks",
    val title: Str,
    val url: Str,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history_entries")
data class HistoryItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Str,
    val url: Str,
    val title: Str,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "downloads")
data class DownloadItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val profileId: Str,
    val url: Str,
    val filename: Str,
    val mimeType: Str,
    val status: Str = "COMPLETED", // DOWNLOADING, COMPLETED, FAILED
    val fileUri: Str? = null,
    val fileSizeBytes: Long = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "site_adblock_exceptions")
data class SiteException(
    @PrimaryKey val domain: Str,
    val isAdBlockDisabled: Bool = true,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_shortcuts")
data class CustomShortcut(
    @PrimaryKey val id: Str,
    val profileId: Str,
    val title: Str,
    val url: Str,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "dismissed_shortcuts")
data class DismissedShortcut(
    @PrimaryKey val id: Str,
    val profileId: Str,
    val url: Str,
    val dismissedAt: Long = System.currentTimeMillis()
)

data class TopSiteDto(
    val url: Str,
    val title: Str,
    val visitCount: Int
)
