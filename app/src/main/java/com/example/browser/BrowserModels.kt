/*
Usage:

val url = UrlUtils.parse(input)
val domain = UrlUtils.domain(url)
val isHttps = UrlUtils.isHttps(url)

val sameSite = UrlUtils.isSameSite(host, domain)
val safeUrl = UrlUtils.applyHttps(url, httpsMode)
*/

package com.example.browser

import android.net.Uri
import java.net.URLEncoder

object UrlUtils {

    private val urlRegex = Regex("^(https?://)?[a-zA-Z0-9-]+(\\.[a-zA-Z0-9-]+)+(:[0-9]+)?([/?#].*)?$")
    private val ipRegex = Regex("^(https?://)?[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}\\.[0-9]{1,3}(:[0-9]+)?([/?#].*)?$")

    fun parse(input: String, search: SearchEngine = SearchEngine.GOOGLE): String {
        val text = input.trim()
        if (text.isBlank()) return ""

        OmniboxBangs.resolve(text)?.let { return it.resolvedUrl }

        if (listOf("http://", "https://", "file://", "about:", "data:").any {
                text.startsWith(it, true)
            }) return text

        if (text.startsWith("localhost", true)) return "http://$text"

        if ("." in text && " " !in text &&
            (urlRegex.matches(text) || ipRegex.matches(text))
        ) return "https://$text"

        return search.searchUrl + URLEncoder.encode(text, "UTF-8")
    }

    fun domain(url: String): String =
        try {
            Uri.parse(url).host ?: url
        } catch (e: Exception) {
            url
        }

    fun isHttps(url: String): Boolean =
        url.startsWith("https://", true)

    fun isSameSite(host: String, domain: String): Boolean {
        val a = host.trim().lowercase().removePrefix("www.")
        val b = domain.trim().lowercase().removePrefix("www.")

        return a.isNotBlank() && b.isNotBlank() &&
            (a == b || a.endsWith(".$b"))
    }

    fun applyHttps(url: String, mode: HttpsMode): String? {
        if (!url.startsWith("http://", true)) return url

        return when (mode) {
            HttpsMode.NORMAL -> url
            HttpsMode.PREFER_HTTPS -> "https://${url.substringAfter("://")}"
            HttpsMode.HTTPS_ONLY -> null
        }
    }
}
