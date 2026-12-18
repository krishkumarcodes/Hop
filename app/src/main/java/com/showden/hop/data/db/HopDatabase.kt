package com.showden.hop.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TabEntity::class,
        BookmarkEntity::class,
        HistoryEntity::class,
        ReadingListEntity::class,
        SpeedDialEntity::class,
        DownloadEntity::class,
        SearchEngineEntity::class,
        UserscriptEntity::class,
        SitePermissionEntity::class,
        SiteRuleEntity::class,
        DiagnosticLogEntity::class,
        CustomThemeEntity::class,
        DailyStatEntity::class,
        BlockedDomainEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class HopDatabase : RoomDatabase() {
    abstract fun tabDao(): TabDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun readingListDao(): ReadingListDao
    abstract fun speedDialDao(): SpeedDialDao
    abstract fun downloadDao(): DownloadDao
    abstract fun searchEngineDao(): SearchEngineDao
    abstract fun userscriptDao(): UserscriptDao
    abstract fun sitePermissionDao(): SitePermissionDao
    abstract fun siteRuleDao(): SiteRuleDao
    abstract fun diagnosticLogDao(): DiagnosticLogDao
    abstract fun customThemeDao(): CustomThemeDao
    abstract fun dailyStatDao(): DailyStatDao
    abstract fun blockedDomainDao(): BlockedDomainDao

    companion object {
        @Volatile
        private var INSTANCE: HopDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sessions` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `tabsJson` TEXT NOT NULL,
                        `tabCount` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        `updatedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `custom_themes` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `seedHex` TEXT NOT NULL,
                        `forceLight` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `daily_stats` (
                        `dateKey` TEXT NOT NULL,
                        `trackersBlocked` INTEGER NOT NULL,
                        `pagesLoaded` INTEGER NOT NULL,
                        `activeSeconds` INTEGER NOT NULL,
                        `dataSavedBytesEstimate` INTEGER NOT NULL,
                        PRIMARY KEY(`dateKey`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `sessions`")
                db.execSQL("ALTER TABLE `speed_dials` ADD COLUMN `folder` TEXT NOT NULL DEFAULT 'general'")
                db.execSQL("ALTER TABLE `speed_dials` ADD COLUMN `iconType` TEXT NOT NULL DEFAULT 'letter'")
                db.execSQL("ALTER TABLE `speed_dials` ADD COLUMN `iconValue` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `speed_dials` ADD COLUMN `iconColorHex` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `speed_dials` ADD COLUMN `bgColorHex` TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `blocked_domains` (
                        `domain` TEXT NOT NULL,
                        `count` INTEGER NOT NULL,
                        `lastBlockedAt` INTEGER NOT NULL,
                        PRIMARY KEY(`domain`)
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): HopDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HopDatabase::class.java,
                    "hop_browser.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
