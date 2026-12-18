package com.showden.hop.domain.userscripts

import com.showden.hop.data.db.UserscriptEntity

object UserscriptMatcher {
    fun matches(pattern: String, url: String): Boolean {
        val trimmed = pattern.trim()
        if (trimmed.isEmpty()) return false
        if (trimmed == "*" || trimmed == "*://*/*") return true

        // Support comma-separated patterns
        val parts = trimmed.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        return parts.any { singlePattern ->
            matchesSingle(singlePattern, url)
        }
    }

    private fun matchesSingle(pattern: String, url: String): Boolean {
        if (pattern == "*" || pattern == "*://*/*") return true
        // Convert glob pattern with * to safe regex
        val sb = StringBuilder("^")
        for (ch in pattern) {
            when (ch) {
                '*' -> sb.append(".*")
                '?' -> sb.append(".")
                '.', '+', '(', ')', '[', ']', '{', '}', '^', '$', '|', '\\' -> sb.append('\\').append(ch)
                else -> sb.append(ch)
            }
        }
        sb.append("$")
        return runCatching { Regex(sb.toString(), RegexOption.IGNORE_CASE).matches(url) }.getOrDefault(false)
    }

    fun matchingScriptsFor(scripts: List<UserscriptEntity>, url: String, runAt: String): List<UserscriptEntity> {
        return scripts.filter { script ->
            script.enabled &&
                script.runAt.equals(runAt, ignoreCase = true) &&
                matches(script.matchPattern, url)
        }
    }
}
