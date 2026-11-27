package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SnapItemDao {

    @Query("SELECT * FROM snap_items ORDER BY createdAtMillis DESC")
    fun observeAllItems(): Flow<List<SnapItemEntity>>

    @Query("SELECT * FROM snap_items WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): SnapItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: SnapItemEntity): Long

    @Query("UPDATE snap_items SET actionItemsJson = :actionItemsJson WHERE id = :id")
    suspend fun updateActionItems(id: Long, actionItemsJson: String)

    @Query("UPDATE snap_items SET keepForever = :keepForever WHERE id = :id")
    suspend fun updateKeepForever(id: Long, keepForever: Boolean)

    @Query("DELETE FROM snap_items WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query(
        "SELECT * FROM snap_items WHERE autoExpire24h = 1 AND keepForever = 0 AND createdAtMillis < :cutoffMillis"
    )
    suspend fun getExpiredItems(cutoffMillis: Long): List<SnapItemEntity>

    @Query(
        "DELETE FROM snap_items WHERE autoExpire24h = 1 AND keepForever = 0 AND createdAtMillis < :cutoffMillis"
    )
    suspend fun deleteExpiredItems(cutoffMillis: Long)
}
