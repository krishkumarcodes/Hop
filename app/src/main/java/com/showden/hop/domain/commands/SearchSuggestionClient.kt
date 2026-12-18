package com.showden.hop.domain.commands

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.TimeUnit

class SearchSuggestionClient(private val httpClient: OkHttpClient) {

    suspend fun fetchSuggestions(query: String, suggestUrlTemplate: String): List<String> =
        withContext(Dispatchers.IO) {
            if (query.isBlank() || suggestUrlTemplate.isBlank() || !suggestUrlTemplate.contains("%s")) {
                return@withContext emptyList()
            }
            runCatching {
                val encoded = URLEncoder.encode(query.trim(), StandardCharsets.UTF_8.toString())
                val url = suggestUrlTemplate.replace("%s", encoded)
                val client = httpClient.newBuilder()
                    .callTimeout(2500, TimeUnit.MILLISECONDS)
                    .build()
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", "Mozilla/5.0 (Android) HOP/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use emptyList()
                    val body = resp.body?.string().orEmpty().trim()
                    if (body.isEmpty()) return@use emptyList()
                    parseOpenSearchJson(body)
                }
            }.getOrDefault(emptyList())
        }

    internal fun parseOpenSearchJson(jsonText: String): List<String> {
        // OpenSearch format: ["query", ["sug1", "sug2", ...]]
        if (!jsonText.startsWith("[")) return emptyList()
        val root = JSONArray(jsonText)
        if (root.length() < 2) return emptyList()
        val arr = root.optJSONArray(1) ?: return emptyList()
        val out = ArrayList<String>(arr.length().coerceAtMost(6))
        for (i in 0 until arr.length().coerceAtMost(6)) {
            val item = arr.optString(i)
            if (item.isNotBlank()) out.add(item)
        }
        return out
    }
}
