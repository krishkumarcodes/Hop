package com.showden.hop.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "tabs")
data class TabEntity(
    @PrimaryKey val id: String,
    val url: String,
    val title: String,
    val isPrivate: Boolean = false,
    val isPinned: Boolean = false,
    val groupName: String = "",
    val sortOrder: Int = 0,
    val lastActiveAt: Long = System.currentTimeMillis(),
    val thumbnailPath: String? = null
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val folder: String = "default",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_list")
data class ReadingListEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val byline: String = "",
    val siteName: String = "",
    val textContent: String = "",
    val filePath: String? = null,
    val isRead: Boolean = false,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "speed_dials")
data class SpeedDialEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val sortOrder: Int = 0,
    val folder: String = "general",
    val iconType: String = "letter", // letter | favicon | icon | emoji | image
    val iconValue: String = "",
    val iconColorHex: String = "",
    val bgColorHex: String = ""
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey val id: String,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val localPath: String,
    val bytesDownloaded: Long = 0L,
    val totalBytes: Long = -1L,
    val status: String = "QUEUED", // QUEUED, RUNNING, PAUSED, COMPLETED, FAILED
    val supportsRange: Boolean = false,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "search_engines")
data class SearchEngineEntity(
    @PrimaryKey val id: String,
    val name: String,
    val bang: String, // without '!', e.g. "g", "d"
    val urlTemplate: String, // must contain %s
    val suggestUrlTemplate: String = "",
    val isBuiltIn: Boolean = false
)

@Entity(tableName = "userscripts")
data class UserscriptEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val matchPattern: String, // e.g. *://*.wikipedia.org/*
    val code: String,
    val runAt: String = "document-end", // document-start | document-end
    val enabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "site_permissions", primaryKeys = ["origin", "permissionType"])
data class SitePermissionEntity(
    val origin: String,
    val permissionType: String, // CAMERA, MICROPHONE, LOCATION, PROTECTED_MEDIA
    val granted: Boolean,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "site_rules")
data class SiteRuleEntity(
    @PrimaryKey val host: String,
    val adBlockAllowlisted: Boolean = false,
    val desktopMode: Boolean = false,
    val forceDark: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "diagnostic_logs")
data class DiagnosticLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val level: String, // INFO, WARN, ERROR, CRASH, SSL
    val source: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_themes")
data class CustomThemeEntity(
    @PrimaryKey val id: String,
    val name: String,
    val seedHex: String,
    val forceLight: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "daily_stats")
data class DailyStatEntity(
    @PrimaryKey val dateKey: String, // YYYY-MM-DD
    val trackersBlocked: Long = 0L,
    val pagesLoaded: Long = 0L,
    val activeSeconds: Long = 0L,
    val dataSavedBytesEstimate: Long = 0L
)

@Entity(tableName = "blocked_domains")
data class BlockedDomainEntity(
    @PrimaryKey val domain: String,
    val count: Long = 0L,
    val lastBlockedAt: Long = System.currentTimeMillis()
)

