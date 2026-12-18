package com.showden.hop.domain.commands

import com.showden.hop.data.db.SearchEngineEntity
import com.showden.hop.data.db.SpeedDialEntity

object BuiltInData {
    const val START_URL = "hop://start"

    val defaultSearchEngines = listOf(
        SearchEngineEntity(
            id = "ddg",
            name = "DuckDuckGo",
            bang = "d",
            urlTemplate = "https://duckduckgo.com/?q=%s",
            suggestUrlTemplate = "https://duckduckgo.com/ac/?q=%s&type=list",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "google",
            name = "Google",
            bang = "g",
            urlTemplate = "https://www.google.com/search?q=%s",
            suggestUrlTemplate = "https://suggestqueries.google.com/complete/search?client=firefox&q=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "brave",
            name = "Brave",
            bang = "b",
            urlTemplate = "https://search.brave.com/search?q=%s",
            suggestUrlTemplate = "https://search.brave.com/api/suggest?q=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "startpage",
            name = "Startpage",
            bang = "s",
            urlTemplate = "https://www.startpage.com/sp/search?query=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "qwant",
            name = "Qwant",
            bang = "q",
            urlTemplate = "https://www.qwant.com/?q=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "ecosia",
            name = "Ecosia",
            bang = "e",
            urlTemplate = "https://www.ecosia.org/search?q=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "mojeek",
            name = "Mojeek",
            bang = "m",
            urlTemplate = "https://www.mojeek.com/search?q=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "marginalia",
            name = "Marginalia",
            bang = "ma",
            urlTemplate = "https://search.marginalia.nu/search?query=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "wiby",
            name = "Wiby",
            bang = "w",
            urlTemplate = "https://wiby.me/?q=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "youtube",
            name = "YouTube",
            bang = "yt",
            urlTemplate = "https://www.youtube.com/results?search_query=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "github",
            name = "GitHub",
            bang = "gh",
            urlTemplate = "https://github.com/search?q=%s",
            isBuiltIn = true
        ),
        SearchEngineEntity(
            id = "wikipedia",
            name = "Wikipedia",
            bang = "wiki",
            urlTemplate = "https://en.wikipedia.org/w/index.php?search=%s",
            suggestUrlTemplate = "https://en.wikipedia.org/w/api.php?action=opensearch&search=%s&limit=5&format=json",
            isBuiltIn = true
        )
    )

    val defaultSpeedDials = listOf(
        SpeedDialEntity(title = "duckduckgo", url = "https://duckduckgo.com", sortOrder = 0),
        SpeedDialEntity(title = "wikipedia", url = "https://en.wikipedia.org", sortOrder = 1),
        SpeedDialEntity(title = "github", url = "https://github.com", sortOrder = 2),
        SpeedDialEntity(title = "hacker news", url = "https://news.ycombinator.com", sortOrder = 3),
        SpeedDialEntity(title = "marginalia", url = "https://search.marginalia.nu", sortOrder = 4),
        SpeedDialEntity(title = "mdn docs", url = "https://developer.mozilla.org", sortOrder = 5)
    )
}
