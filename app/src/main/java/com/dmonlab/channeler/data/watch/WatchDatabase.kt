package com.dmonlab.channeler.data.watch

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "watched_threads", primaryKeys = ["boardCode", "threadId"])
data class WatchedThreadEntity(
    val boardCode: String,
    val threadId: Long,
    val subject: String?,
    val excerpt: String,
    val source: String,
    val mode: String,
    val status: String,
    val notificationsEnabled: Boolean,
    val intervalMinutes: Int,
    val baselinePending: Boolean,
    val lastSeenPostId: Long,
    val lastCheckedAtMillis: Long,
    val lastError: String?,
    val addedAtMillis: Long,
)

@Entity(tableName = "own_posts", primaryKeys = ["boardCode", "threadId", "postId"])
data class OwnPostEntity(
    val boardCode: String,
    val threadId: Long,
    val postId: Long,
    val isOp: Boolean,
    val excerpt: String,
    val recordedAtMillis: Long,
)

@Entity(
    tableName = "inbox_items",
    indices = [androidx.room.Index(value = ["kind", "boardCode", "threadId", "postId"], unique = true)],
)
data class InboxItemEntity(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val boardCode: String,
    val threadId: Long,
    val postId: Long,
    val kind: String,
    val title: String,
    val excerpt: String,
    val createdAtMillis: Long,
    val isRead: Boolean,
)

@Dao
interface WatchDao {
    @Query("SELECT * FROM watched_threads ORDER BY addedAtMillis DESC")
    fun observeThreads(): Flow<List<WatchedThreadEntity>>

    @Query("SELECT * FROM watched_threads ORDER BY addedAtMillis DESC")
    suspend fun getThreads(): List<WatchedThreadEntity>

    @Query("SELECT * FROM watched_threads WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun getThread(boardCode: String, threadId: Long): WatchedThreadEntity?

    @Query("SELECT * FROM watched_threads WHERE boardCode = :boardCode AND threadId = :threadId")
    fun observeThread(boardCode: String, threadId: Long): Flow<WatchedThreadEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertThread(entity: WatchedThreadEntity)

    @Query("DELETE FROM watched_threads WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun deleteThread(boardCode: String, threadId: Long)

    @Query("DELETE FROM watched_threads")
    suspend fun deleteAllThreads()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOwnPost(entity: OwnPostEntity)

    @Query("SELECT postId FROM own_posts WHERE boardCode = :boardCode AND threadId = :threadId AND postId > 0")
    suspend fun ownPostIds(boardCode: String, threadId: Long): List<Long>

    @Query("DELETE FROM own_posts WHERE postId <= 0")
    suspend fun deleteInvalidOwnPosts()

    @Query("DELETE FROM own_posts WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun deleteOwnPosts(boardCode: String, threadId: Long)

    @Query("DELETE FROM own_posts")
    suspend fun deleteAllOwnPosts()

    @Query("SELECT * FROM inbox_items ORDER BY createdAtMillis DESC, id DESC")
    fun observeInbox(): Flow<List<InboxItemEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertInboxItem(entity: InboxItemEntity): Long

    @Query("UPDATE inbox_items SET isRead = 1 WHERE id = :id")
    suspend fun markRead(id: Long)

    @Query("UPDATE inbox_items SET isRead = 1 WHERE boardCode = :boardCode AND threadId = :threadId AND kind = :kind")
    suspend fun markThreadKindRead(boardCode: String, threadId: Long, kind: String)

    @Query("UPDATE inbox_items SET isRead = 1")
    suspend fun markAllRead()

    @Query("UPDATE inbox_items SET isRead = 1 WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun markThreadRead(boardCode: String, threadId: Long)

    @Query("DELETE FROM inbox_items WHERE boardCode = :boardCode AND threadId = :threadId AND kind = :kind")
    suspend fun deleteThreadKindInbox(boardCode: String, threadId: Long, kind: String)

    @Query("DELETE FROM inbox_items WHERE isRead = 1")
    suspend fun deleteReadInbox()

    @Query("DELETE FROM inbox_items")
    suspend fun deleteAllInbox()
}

@Database(
    entities = [WatchedThreadEntity::class, OwnPostEntity::class, InboxItemEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class WatchDatabase : RoomDatabase() {
    abstract fun watchDao(): WatchDao

    companion object {
        private const val DATABASE_NAME = "watcher.db"

        @Volatile
        private var instance: WatchDatabase? = null

        fun getInstance(context: Context): WatchDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    WatchDatabase::class.java,
                    DATABASE_NAME,
                ).build().also { instance = it }
            }
    }
}
