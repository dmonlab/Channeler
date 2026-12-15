package com.dmonlab.channeler.data.archive

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

/**
 * Room database for Milestone 5 background thread archival.
 *
 * Schema version 1 stores watched-thread metadata, raw thread post snapshots and
 * downloaded-media records. Future schema changes must add explicit [Migration]s to
 * [MIGRATIONS] instead of destructive fallbacks so saved threads and media links survive
 * app updates.
 */
@Database(
    entities = [
        ArchivedThreadEntity::class,
        ArchivedPostEntity::class,
        ArchivedMediaEntity::class,
    ],
    version = ArchiveDatabase.VERSION,
    exportSchema = false,
)
abstract class ArchiveDatabase : RoomDatabase() {

    abstract fun archiveThreadDao(): ArchiveThreadDao

    abstract fun archivePostDao(): ArchivePostDao

    abstract fun archiveMediaDao(): ArchiveMediaDao

    companion object {
        const val VERSION = 1
        private const val DATABASE_NAME = "archives.db"

        val MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var instance: ArchiveDatabase? = null

        fun getInstance(context: Context): ArchiveDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    ArchiveDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(*MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
    }
}
