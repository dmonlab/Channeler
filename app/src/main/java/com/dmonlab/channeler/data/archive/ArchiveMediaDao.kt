package com.dmonlab.channeler.data.archive

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArchiveMediaDao {

    @Query(
        "SELECT * FROM archived_media " +
            "WHERE boardCode = :boardCode AND threadId = :threadId " +
            "ORDER BY downloadedAtMillis DESC, id DESC",
    )
    fun observeForThread(boardCode: String, threadId: Long): Flow<List<ArchivedMediaEntity>>

    @Query(
        "SELECT * FROM archived_media " +
            "WHERE boardCode = :boardCode AND threadId = :threadId " +
            "ORDER BY downloadedAtMillis DESC, id DESC",
    )
    suspend fun getForThread(boardCode: String, threadId: Long): List<ArchivedMediaEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ArchivedMediaEntity): Long

    @Query("SELECT COUNT(*) FROM archived_media WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun countForThread(boardCode: String, threadId: Long): Int

    @Query("DELETE FROM archived_media WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun deleteForThread(boardCode: String, threadId: Long)
}
