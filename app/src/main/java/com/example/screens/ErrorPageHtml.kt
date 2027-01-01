
package com.example.screens

import java.net.URLEncoder
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*

object ErrorPageHtml {

    fun buildErrorPage(
        failingUrl: Str,
        errorCode: Int,
        description: Str,
        isDarkTheme: Bool = yes,
        searchQueryUrl: Str = ""
    ): Str {
        val domain = android.net.Uri.parse(failingUrl).host ?: failingUrl

        val bgColor = if (isDarkTheme) "#0F172A" else "#F8FAFC"
        val cardBg = if (isDarkTheme) "#1E293B" else "#FFFFFF"
        val textPrimary = if (isDarkTheme) "#F1F5F9" else "#0F172A"
        val textSecondary = if (isDarkTheme) "#94A3B8" else "#64748B"
        val accentColor = "#3B82F6"

        val safeDomain = escapeHtml(domain)
        val safeDescription = escapeHtml(description.ifBlank { "ERR_CONNECTION_FAILED" })
        val safeRetryUrl = escapeHtml(escapeJavaScriptString(failingUrl))

        val humanTitle = when {
            errorCode == -2 || description.contains("ERR_NAME_NOT_RESOLVED", true) -> "This site can’t be reached"
            errorCode == -6 || description.contains("ERR_CONNECTION_REFUSED", true) -> "Unable to connect"
            errorCode == -8 || description.contains("ERR_TIMED_OUT", true) -> "Connection timed out"
            errorCode == -11 || description.contains("ERR_SSL", true) -> "Secure Connection Failed"
            else -> "Website not reachable"
        }

        val humanExplanation = when {
            errorCode == -2 || description.contains("ERR_NAME_NOT_RESOLVED", true) ->
                "Check if <strong>$safeDomain</strong> is spelled correctly, or search for it using your search engine."
            errorCode == -6 ->
                "The server at <strong>$safeDomain</strong> refused the connection or is currently offline."
            errorCode == -8 ->
                "The server took too long to respond. Your connection might be slow or interrupted."
            errorCode == -11 ->
                "The security certificate presented by <strong>$safeDomain</strong> could not be verified."
            else ->
                "An error occurred while attempting to load <strong>$safeDomain</strong> ($safeDescription)."
        }

        val query = try {
            URLEncoder.encode(
                failingUrl.removePrefix("https://").removePrefix("http://"),
                "UTF-8"
            )
        } catch (e: Exception) {
            URLEncoder.encode(domain, "UTF-8")
        }

        val searchLink = if (searchQueryUrl.isNotBlank()) {
            searchQueryUrl + query
        } else {
            "https://www.google.com/search?q=$query"
        }

        return """
            <!DOCTYPE html>
            <html>
            <head>
                <meta name="viewport" content="width=device-width, initial-scale=1">
                <style>
                    body {
                        background: $bgColor;
                        color: $textPrimary;
                        font-family: sans-serif;
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        min-height: 100vh;
                        margin: 0;
                        padding: 20px;
                        box-sizing: border-box;
                    }
                    .container {
                        background: $cardBg;
                        padding: 30px 24px;
                        border-radius: 16px;
                        max-width: 440px;
                        width: 100%;
                        text-align: center;
                    }
                    h1 { font-size: 20px; }
                    p { color: $textSecondary; line-height: 1.5; }
                    strong { color: $textPrimary; }
                    .error-code {
                        display: inline-block;
                        padding: 8px;
                        margin: 12px;
                        font-size: 11px;
                        color: $textSecondary;
                    }
                    .actions {
                        display: flex;
                        flex-direction: column;
                        gap: 10px;
                    }
                    .btn {
                        display: flex;
                        align-items: center;
                        justify-content: center;
                        height: 44px;
                        border-radius: 10px;
                        font-size: 14px;
                        font-weight: 600;
                        text-decoration: none;
                        cursor: pointer;
                        border: none;
                    }
                    .btn-primary {
                        background: $accentColor;
                        color: white;
                    }
                    .btn-secondary {
                        background: transparent;
                        color: $textPrimary;
                    }
                    .btn-search {
                        background: rgba(59,130,246,0.12);
                        color: $accentColor;
                    }
                </style>
            </head>
            <body>
                <div class="container">
                    <h1>$humanTitle</h1>
                    <p>$humanExplanation</p>
                    <div class="error-code">ERROR: $safeDescription</div>
                    <div class="actions">
                        <button class="btn btn-primary"
                            onclick="window.location.href='$safeRetryUrl'">
                            Try Again
                        </button>
                        <a class="btn btn-search" href="${escapeHtml(searchLink)}">
                            Search for this address
                        </a>
                        <button class="btn btn-secondary"
                            onclick="location.href='about:blank'">
                            Go to Home Page
                        </button>
                    </div>
                </div>
            </body>
            </html>
        """.trimIndent()
    }

    private fun escapeHtml(value: Str): Str =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    private fun escapeJavaScriptString(value: Str): Str =
        value.replace("\\", "\\\\")
            .replace("'", "\\'")
            .replace("\"", "\\\"")
            .replace("\r", "\\r")
            .replace("\n", "\\n")
            .replace("</", "<\\/")
}
