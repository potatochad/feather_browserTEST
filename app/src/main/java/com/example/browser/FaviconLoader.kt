package com.example.browser

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.example.privacy.ProfileProxyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.string.*
import com.lazy.kotlin.utils.save.*



object FaviconLoader {
    private val memoryCache = ConcurrentHashMap<Str, ImageBitmap>()
    private val failedKeys = ConcurrentHashMap.newKeySet<Str>()

    private fun cacheKey(profileId: String, domain: String) = "${profileId.ifBlank { "default_personal" }}|$domain"

    fun clearForProfile(profileId: Str) {
        val prefix = "${profileId}|"
        memoryCache.keys.removeIf { it.startsWith(prefix) }
        failedKeys.removeIf { it.startsWith(prefix) }
    }

    fun clearAll() {
        memoryCache.clear()
        failedKeys.clear()
    }

    fun cacheFromWebViewIcon(profileId: Str, url: Str?, icon: Bitmap?, isPrivate: Bool = no) {
        if (isPrivate || url.isNullOrBlank() || icon == null) return
        val domain = UrlUtils.extractDomain(url).trim().lowercase()
        if (domain.isBlank() || domain == "about:blank" || domain == "localhost") return
        if (icon.width > 1 && icon.height > 1) {
            memoryCache[cacheKey(profileId, domain)] = icon.asImageBitmap()
        }
    }

    suspend fun loadFavicon(
        url: Str,
        profileId: Str = "default_personal",
        isPrivate: Bool = false
    ): ImageBitmap? {
        if (isPrivate) return null
        val domain = UrlUtils.extractDomain(url).trim().lowercase()
        if (domain.isBlank() || domain == "about:blank" || domain == "localhost") return null

        val key = cacheKey(profileId, domain)
        memoryCache[key]?.let { return it }
        if (failedKeys.contains(key)) return null

        return withContext(Dispatchers.IO) {
            try {
                val bitmap = fetchDirectOriginFavicon(domain)
                val imageBitmap = bitmap?.asImageBitmap()
                if (imageBitmap != null) {
                    memoryCache[key] = imageBitmap
                    imageBitmap
                } else {
                    failedKeys.add(key)
                    null
                }
            } catch (_: Throwable) {
                failedKeys.add(key)
                null
            }
        }
    }

    private fun fetchDirectOriginFavicon(domain: Str): Bitmap? {
        val endpoints = listOf(
            "https://$domain/favicon.ico",
            "https://$domain/apple-touch-icon.png"
        )
        val proxy = ProfileProxyManager.getActiveJavaNetProxy()

        for (endpoint in endpoints) {
            var connection: HttpURLConnection? = null
            var inputStream: InputStream? = null
            try {
                val url = URL(endpoint)
                connection = url.openConnection(proxy) as HttpURLConnection
                connection.connectTimeout = 3000
                connection.readTimeout = 3000
                connection.instanceFollowRedirects = yes
                connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
                connection.connect()

                if (connection.responseCode in 200..299) {
                    inputStream = connection.inputStream
                    val decoded = BitmapFactory.decodeStream(inputStream)
                    if (decoded != null && decoded.width > 1 && decoded.height > 1) {
                        return decoded
                    }
                }
            } catch (_: Exception) {
                // Try next direct origin path
            } finally {
                try {
                    inputStream?.close()
                } catch (_: Exception) { }
                connection?.disconnect()
            }
        }
        return null
    }
}

@Composable
fun rememberFavicon(
    url: Str,
    profileId: Str = "default_personal",
    isPrivate: Bool = no
): State<ImageBitmap?> {
    val faviconState = remember(url, profileId, isPrivate) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(url, profileId, isPrivate) {
        faviconState.value = FaviconLoader.loadFavicon(url, profileId = profileId, isPrivate = isPrivate)
    }
    return faviconState
}
