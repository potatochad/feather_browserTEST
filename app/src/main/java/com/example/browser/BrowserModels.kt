package com.example.browser

import android.net.Uri
import java.net.URLEncoder


enum class HttpsMode {
    PREFER_HTTPS,
    HTTPS_ONLY,
    NORMAL
}
                            
object UrlUtils {
    private val URL_REGEX = Regex("^(https?://)?[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(:[0-9]+)?([/?#].*)?$")
    private val IP_REGEX = Regex("^(https?://)?[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}(:[0-9]+)?([/?#].*)?$")

    fun parseInputToUrl(input: String, searchEngine: SearchEngine = SearchEngine.GOOGLE): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return ""

        // Support DuckDuckGo-style !bang shortcuts (!g, !ddg, !w, !yt, !gh, !r, !so, !mdn, etc.)
        OmniboxBangs.resolve(trimmed)?.let { return it.resolvedUrl }

        if (trimmed.startsWith("http://", ignoreCase = true) || 
            trimmed.startsWith("https://", ignoreCase = true) ||
            trimmed.startsWith("file://", ignoreCase = true) ||
            trimmed.startsWith("about:", ignoreCase = true) ||
            trimmed.startsWith("data:", ignoreCase = true)) {
            return trimmed
        }

        // Check if user entered localhost
        if (trimmed.startsWith("localhost", ignoreCase = true)) {
            return "http://$trimmed"
        }

        // If it looks like a domain or IP (e.g. example.com or 192.168.1.1)
        if (trimmed.contains(".") && !trimmed.contains(" ") && (URL_REGEX.matches(trimmed) || IP_REGEX.matches(trimmed))) {
            return "https://$trimmed"
        }

        // Otherwise perform search with the selected search engine
        return searchEngine.searchUrl + URLEncoder.encode(trimmed, "UTF-8")
    }

    fun extractDomain(url: String): String {
        return try {
            val uri = Uri.parse(url)
            uri.host ?: url
        } catch (e: Exception) {
            url
        }
    }

    fun isHttps(url: String): Boolean {
        return url.startsWith("https://", ignoreCase = true)
    }

    /** Matches a site exception against the site itself and its subdomains. */
    fun isSameOrSubdomain(host: String, domain: String): Boolean {
        val normalizedHost = host.trim().lowercase().removePrefix("www.")
        val normalizedDomain = domain.trim().lowercase().removePrefix("www.")
        if (normalizedHost.isBlank() || normalizedDomain.isBlank()) return false
        return normalizedHost == normalizedDomain || normalizedHost.endsWith(".$normalizedDomain")
    }

    /** Returns null when an HTTP navigation is disallowed by the selected policy. */
    fun applyHttpsMode(url: String, mode: HttpsMode): String? {
        if (!url.startsWith("http://", ignoreCase = true)) return url
        return when (mode) {
            HttpsMode.NORMAL -> url
            HttpsMode.PREFER_HTTPS -> "https://" + url.substringAfter("://")
            HttpsMode.HTTPS_ONLY -> null
        }
    }
}





