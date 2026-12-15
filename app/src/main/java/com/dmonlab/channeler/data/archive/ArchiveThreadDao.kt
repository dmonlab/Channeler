package com.dmonlab.channeler.data.archive

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArchiveThreadDao {

    @Query("SELECT * FROM archived_threads ORDER BY updatedAtMillis DESC, boardCode ASC, threadId DESC")
    fun observeAll(): Flow<List<ArchivedThreadEntity>>

    @Query("SELECT * FROM archived_threads ORDER BY updatedAtMillis DESC, boardCode ASC, threadId DESC")
    suspend fun getAll(): List<ArchivedThreadEntity>

    @Query("SELECT * FROM archived_threads WHERE boardCode = :boardCode AND threadId = :threadId LIMIT 1")
    fun observeThread(boardCode: String, threadId: Long): Flow<ArchivedThreadEntity?>

    @Query("SELECT * FROM archived_threads WHERE boardCode = :boardCode AND threadId = :threadId LIMIT 1")
    suspend fun getThread(boardCode: String, threadId: Long): ArchivedThreadEntity?

    @Query("SELECT * FROM archived_threads WHERE status = :status ORDER BY updatedAtMillis ASC, boardCode ASC, threadId ASC")
    suspend fun getThreadsByStatus(status: String): List<ArchivedThreadEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ArchivedThreadEntity)

    @Query("DELETE FROM archived_threads WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun delete(boardCode: String, threadId: Long)
}
