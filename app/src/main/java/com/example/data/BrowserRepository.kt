package com.example.data

import android.app.DownloadManager
import android.content.ContentUris
import android.content.Context
import android.net.Uri
import com.example.data.model.*
import java.security.SecureRandom
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.string.*


class BrowserRepository(
    private val database: AppDatabase,
    private val context: Context? = null
) {
    private val preferences = context?.let(::BrowserPreferences)
    private val secureRandom = SecureRandom()

    fun generateFingerprintSeed(): Long {
        var seed = secureRandom.nextLong()
        while (seed == 0L) {
            seed = secureRandom.nextLong()
        }
        return seed
    }

    private fun removeOwnedDownloadFile(item: DownloadItem) {
        val uri = item.fileUri?.let { runCatching { Uri.parse(it) }.getOrNull() } ?: return
        if (uri.scheme == "file") {
            val path = uri.path
            if (!path.isNullOrBlank()) {
                runCatching { java.io.File(path).delete() }
            }
            return
        }
        if (uri.scheme != "content") return
        val downloadId = runCatching { ContentUris.parseId(uri) }.getOrNull() ?: return
        val manager = context?.getSystemService(Context.DOWNLOAD_SERVICE) as? DownloadManager ?: return
        runCatching { manager.remove(downloadId) }
    }

    val profiles: Flow<List<BrowserProfile>> = database.profileDao().getAllProfiles()

    fun getTabsForProfile(profileId: Str): Flow<List<BrowserTab>> =
        database.tabDao().getTabsForProfile(profileId)

    val privateTabs: Flow<List<BrowserTab>> = database.tabDao().getPrivateTabs()

    fun getBookmarks(profileId: Str): Flow<List<Bookmark>> =
        database.bookmarkDao().getBookmarksForProfile(profileId)

    fun searchBookmarks(profileId: Str, query: Str): Flow<List<Bookmark>> =
        database.bookmarkDao().searchBookmarks(profileId, query)

    fun getHistory(profileId: Str): Flow<List<HistoryItem>> =
        database.historyDao().getHistoryForProfile(profileId)

    fun searchHistory(profileId: Str, query: Str): Flow<List<HistoryItem>> =
        database.historyDao().searchHistory(profileId, query)

    fun getDownloads(profileId: Str): Flow<List<DownloadItem>> =
        database.downloadDao().getDownloadsForProfile(profileId)

    fun getTopVisitedSites(profileId: Str): Flow<List<TopSiteDto>> =
        database.historyDao().getTopVisitedHistory(profileId)

    fun getCustomShortcuts(profileId: Str): Flow<List<CustomShortcut>> =
        database.shortcutDao().getShortcutsForProfile(profileId)

    val exceptions: Flow<List<SiteException>> = database.privacyDao().getAllExceptions()
    
}
