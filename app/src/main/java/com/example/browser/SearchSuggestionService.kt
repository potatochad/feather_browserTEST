package com.example.browser

import com.example.privacy.ProfileProxyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlin.coroutines.cancellation.CancellationException
import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.string.*
import com.lazy.kotlin.utils.save.*



object SearchSuggestions {
    val GOOGLE_SUGGEST_URL = "https://suggestqueries.google.com/complete/search?client=firefox&hl=en&q="
    
    suspend fun ask(
        query: Str,
        maxResults: Int = 7,
        isPrivateMode: Bool = no
    ): ListStr {
        val searchEngine = SearchEngine.GOOGLE
        // Privacy
        if (isPrivateMode) return emptyList()
        
        val trimmedQuery = query.trim()
        if (trimmedQuery.isBlank() || maxResults <= 0) return emptyList()

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val encodedQuery = URLEncoder.encode(trimmedQuery, "UTF-8")
                
                val endpoint = GOOGLE_SUGGEST_URL + encodedQuery
                
                val proxy = ProfileProxyManager.getActiveJavaNetProxy()
                
                connection = (URL(endpoint).openConnection(proxy) as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 2500
                    readTimeout = 2500
                    setRequestProperty("User-Agent", "Mozilla/5.0 (Android; Mobile)")
                    setRequestProperty("Accept", "application/json")
                    instanceFollowRedirects = yes
                }

                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    return@withContext emptyList()
                }

                val response = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }

                if (maxResults < 1) return emptyList()
                parseSuggestionsJson(response, maxResults)
           
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                emptyList()
            } finally {
                connection?.disconnect()
            }
        }
    }

    fun parseSuggestionsJson(jsonString: Str, maxResults: Int): ListStr {
        return try {
            val rootArray = JSONArray(jsonString)
            if (rootArray.length() < 2) return emptyList()
            val suggestionsArray = rootArray.optJSONArray(1) ?: return emptyList()
            suggestionsArray.toDistinctStrings(maxResults)
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun JSONArray.toDistinctStrings(maxResults: Int): ListStr {
        val result = mutableListOf<Str>()
        for (i in 0 until length()) {
            val suggestion = optString(i, "").trim()
            if (suggestion.isNotBlank() && !result.contains(suggestion)) result += suggestion
            if (result.size >= maxResults) break
        }
        return result
    }
}
