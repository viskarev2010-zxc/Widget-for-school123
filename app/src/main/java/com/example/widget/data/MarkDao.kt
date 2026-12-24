package com.example.widget.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MarkDao {

    @Query("SELECT * FROM marks ORDER BY date DESC, id DESC")
    fun observeAll(): Flow<List<Mark>>

    @Query("SELECT * FROM marks ORDER BY date DESC, id DESC")
    suspend fun getAll(): List<Mark>

    @Query("SELECT * FROM marks ORDER BY date DESC, id DESC LIMIT :limit")
    suspend fun getLatest(limit: Int): List<Mark>

    @Query(
        "SELECT * FROM marks WHERE date >= :fromEpochDay AND date <= :toEpochDay " +
            "ORDER BY date DESC, id DESC LIMIT :limit"
    )
    suspend fun getBetween(fromEpochDay: Long, toEpochDay: Long, limit: Int): List<Mark>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(marks: List<Mark>): List<Long>

    @Query("DELETE FROM marks")
    suspend fun clear()

    @Transaction
    suspend fun replaceAll(marks: List<Mark>) {
        clear()
        insertAll(marks)
    }
}
