package com.dmonlab.channeler.data.filter

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

/**
 * Room database for persisted content filter rules.
 *
 * Schema version 1 is the Milestone 4 filter table. Future schema changes should add
 * explicit [Migration]s to [MIGRATIONS] instead of relying on destructive fallbacks so
 * user-defined filter rules survive app updates.
 */
@Database(
    entities = [FilterRuleEntity::class],
    version = FilterDatabase.VERSION,
    exportSchema = false,
)
abstract class FilterDatabase : RoomDatabase() {

    abstract fun filterRuleDao(): FilterRuleDao

    companion object {
        const val VERSION = 1
        private const val DATABASE_NAME = "filters.db"

        val MIGRATIONS: Array<Migration> = emptyArray()

        @Volatile
        private var instance: FilterDatabase? = null

        fun getInstance(context: Context): FilterDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FilterDatabase::class.java,
                    DATABASE_NAME,
                )
                    .addMigrations(*MIGRATIONS)
                    .build()
                    .also { instance = it }
            }
    }
}
