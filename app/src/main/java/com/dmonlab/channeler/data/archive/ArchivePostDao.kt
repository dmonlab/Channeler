package com.dmonlab.channeler.data.archive

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ArchivePostDao {

    @Query(
        "SELECT * FROM archived_posts " +
            "WHERE boardCode = :boardCode AND threadId = :threadId " +
            "ORDER BY sortIndex ASC, timestampSeconds ASC, postId ASC",
    )
    fun observeForThread(boardCode: String, threadId: Long): Flow<List<ArchivedPostEntity>>

    @Query(
        "SELECT * FROM archived_posts " +
            "WHERE boardCode = :boardCode AND threadId = :threadId " +
            "ORDER BY sortIndex ASC, timestampSeconds ASC, postId ASC",
    )
    suspend fun getForThread(boardCode: String, threadId: Long): List<ArchivedPostEntity>

    @Query("SELECT postId FROM archived_posts WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun getPostIds(boardCode: String, threadId: Long): List<Long>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(entities: List<ArchivedPostEntity>): List<Long>

    @Query("SELECT COUNT(*) FROM archived_posts WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun count(boardCode: String, threadId: Long): Int

    @Query(
        "SELECT COUNT(*) FROM archived_posts " +
            "WHERE boardCode = :boardCode AND threadId = :threadId AND attachmentTim IS NOT NULL",
    )
    suspend fun countWithMedia(boardCode: String, threadId: Long): Int

    @Query("DELETE FROM archived_posts WHERE boardCode = :boardCode AND threadId = :threadId")
    suspend fun deleteForThread(boardCode: String, threadId: Long)
}
