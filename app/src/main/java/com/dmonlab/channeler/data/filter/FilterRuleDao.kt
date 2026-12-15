package com.dmonlab.channeler.data.filter

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FilterRuleDao {

    @Query("SELECT * FROM filter_rules ORDER BY createdAtMillis ASC, id ASC")
    fun observeAll(): Flow<List<FilterRuleEntity>>

    @Query("SELECT * FROM filter_rules ORDER BY createdAtMillis ASC, id ASC")
    suspend fun getAll(): List<FilterRuleEntity>

    @Query("SELECT * FROM filter_rules WHERE isEnabled = 1 ORDER BY createdAtMillis ASC, id ASC")
    suspend fun getEnabled(): List<FilterRuleEntity>

    @Query("SELECT * FROM filter_rules WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): FilterRuleEntity?

    @Insert
    suspend fun insert(entity: FilterRuleEntity): Long

    @Update
    suspend fun update(entity: FilterRuleEntity)

    @Delete
    suspend fun delete(entity: FilterRuleEntity)

    @Query("DELETE FROM filter_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE filter_rules SET isEnabled = :isEnabled, updatedAtMillis = :updatedAtMillis WHERE id = :id")
    suspend fun setEnabled(id: Long, isEnabled: Boolean, updatedAtMillis: Long)
}
