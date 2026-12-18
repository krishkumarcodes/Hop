package com.showden.hop.data.backup

import com.showden.hop.data.db.BookmarkEntity
import com.showden.hop.data.db.SearchEngineEntity
import com.showden.hop.data.db.SpeedDialEntity
import com.showden.hop.data.db.UserscriptEntity
import org.json.JSONArray
import org.json.JSONObject

object BackupExporter {

    fun exportBookmarksHtml(bookmarks: List<BookmarkEntity>): String {
        val sb = StringBuilder()
        sb.appendLine("<!DOCTYPE NETSCAPE-Bookmark-file-1>")
        sb.appendLine("<META HTTP-EQUIV=\"Content-Type\" CONTENT=\"text/html; charset=UTF-8\">")
        sb.appendLine("<TITLE>HOP Bookmarks</TITLE>")
        sb.appendLine("<H1>HOP Bookmarks</H1>")
        sb.appendLine("<DL><p>")
        val byFolder = bookmarks.groupBy { it.folder.ifBlank { "default" } }
        for ((folder, items) in byFolder) {
            if (folder != "default") {
                sb.appendLine("  <DT><H3>${escapeHtml(folder)}</H3>")
                sb.appendLine("  <DL><p>")
            }
            for (item in items) {
                val addDate = item.createdAt / 1000L
                val prefix = if (folder != "default") "    " else "  "
                sb.appendLine("$prefix<DT><A HREF=\"${escapeHtml(item.url)}\" ADD_DATE=\"$addDate\">${escapeHtml(item.title)}</A>")
            }
            if (folder != "default") {
                sb.appendLine("  </DL><p>")
            }
        }
        sb.appendLine("</DL><p>")
        return sb.toString()
    }

    fun importBookmarksHtml(html: String): List<BookmarkEntity> {
        val results = ArrayList<BookmarkEntity>()
        var currentFolder = "default"
        val folderRegex = Regex("<H3[^>]*>(.*?)</H3>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
        val linkRegex = Regex("<A\\s+[^>]*HREF=\"([^\"]+)\"[^>]*>(.*?)</A>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

        for (line in html.lines()) {
            val fMatch = folderRegex.find(line)
            if (fMatch != null) {
                val fName = unescapeHtml(fMatch.groupValues[1].trim())
                if (fName.isNotEmpty()) currentFolder = fName
            }
            if (line.contains("</DL>", ignoreCase = true)) {
                currentFolder = "default"
            }
            val lMatch = linkRegex.find(line)
            if (lMatch != null) {
                val url = unescapeHtml(lMatch.groupValues[1].trim())
                val title = unescapeHtml(lMatch.groupValues[2].trim()).ifBlank { url }
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    results.add(BookmarkEntity(title = title, url = url, folder = currentFolder))
                }
            }
        }
        return results
    }

    fun exportFullJson(
        bookmarks: List<BookmarkEntity>,
        speedDials: List<SpeedDialEntity>,
        customEngines: List<SearchEngineEntity>,
        userscripts: List<UserscriptEntity>
    ): String {
        val root = JSONObject()
        root.put("app", "HOP")
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val bmArr = JSONArray()
        bookmarks.forEach { b ->
            bmArr.put(JSONObject().apply {
                put("title", b.title)
                put("url", b.url)
                put("folder", b.folder)
                put("createdAt", b.createdAt)
            })
        }
        root.put("bookmarks", bmArr)

        val sdArr = JSONArray()
        speedDials.forEach { s ->
            sdArr.put(JSONObject().apply {
                put("title", s.title)
                put("url", s.url)
                put("sortOrder", s.sortOrder)
                put("folder", s.folder)
                put("iconType", s.iconType)
                put("iconValue", s.iconValue)
                put("iconColorHex", s.iconColorHex)
                put("bgColorHex", s.bgColorHex)
            })
        }
        root.put("speedDials", sdArr)

        val engArr = JSONArray()
        customEngines.filter { !it.isBuiltIn }.forEach { e ->
            engArr.put(JSONObject().apply {
                put("id", e.id)
                put("name", e.name)
                put("bang", e.bang)
                put("urlTemplate", e.urlTemplate)
                put("suggestUrlTemplate", e.suggestUrlTemplate)
            })
        }
        root.put("customSearchEngines", engArr)

        val usArr = JSONArray()
        userscripts.forEach { u ->
            usArr.put(JSONObject().apply {
                put("name", u.name)
                put("matchPattern", u.matchPattern)
                put("code", u.code)
                put("runAt", u.runAt)
                put("enabled", u.enabled)
            })
        }
        root.put("userscripts", usArr)

        return root.toString(2)
    }

    data class ParsedBackup(
        val bookmarks: List<BookmarkEntity>,
        val speedDials: List<SpeedDialEntity>,
        val customEngines: List<SearchEngineEntity>,
        val userscripts: List<UserscriptEntity>
    )

    fun importFullJson(jsonText: String): ParsedBackup {
        val root = JSONObject(jsonText)
        val bookmarks = ArrayList<BookmarkEntity>()
        root.optJSONArray("bookmarks")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                bookmarks.add(
                    BookmarkEntity(
                        title = obj.optString("title"),
                        url = obj.optString("url"),
                        folder = obj.optString("folder", "default"),
                        createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                    )
                )
            }
        }
        val speedDials = ArrayList<SpeedDialEntity>()
        root.optJSONArray("speedDials")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                speedDials.add(
                    SpeedDialEntity(
                        title = obj.optString("title"),
                        url = obj.optString("url"),
                        sortOrder = obj.optInt("sortOrder", i),
                        folder = obj.optString("folder", "general"),
                        iconType = obj.optString("iconType", "letter"),
                        iconValue = obj.optString("iconValue", ""),
                        iconColorHex = obj.optString("iconColorHex", ""),
                        bgColorHex = obj.optString("bgColorHex", "")
                    )
                )
            }
        }
        val engines = ArrayList<SearchEngineEntity>()
        root.optJSONArray("customSearchEngines")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val tpl = obj.optString("urlTemplate")
                if (tpl.contains("%s")) {
                    engines.add(
                        SearchEngineEntity(
                            id = obj.optString("id").ifBlank { "custom_$i" },
                            name = obj.optString("name"),
                            bang = obj.optString("bang"),
                            urlTemplate = tpl,
                            suggestUrlTemplate = obj.optString("suggestUrlTemplate"),
                            isBuiltIn = false
                        )
                    )
                }
            }
        }
        val scripts = ArrayList<UserscriptEntity>()
        root.optJSONArray("userscripts")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                scripts.add(
                    UserscriptEntity(
                        name = obj.optString("name"),
                        matchPattern = obj.optString("matchPattern", "*://*/*"),
                        code = obj.optString("code"),
                        runAt = obj.optString("runAt", "document-end"),
                        enabled = obj.optBoolean("enabled", true)
                    )
                )
            }
        }
        return ParsedBackup(bookmarks, speedDials, engines, scripts)
    }

    private fun escapeHtml(text: String): String =
        text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun unescapeHtml(text: String): String =
        text.replace("&quot;", "\"").replace("&gt;", ">").replace("&lt;", "<").replace("&amp;", "&")
}
