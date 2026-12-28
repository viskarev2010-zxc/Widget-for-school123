package com.example.widget.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {

    // --- BellSlot ---

    @Query("SELECT * FROM bell_slots ORDER BY lessonNumber")
    fun observeBellSlots(): Flow<List<BellSlot>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBellSlots(slots: List<BellSlot>)

    // --- DaySchedule ---

    @Query("SELECT * FROM day_schedules WHERE dayOfWeek = :dayOfWeek LIMIT 1")
    fun observeDaySchedule(dayOfWeek: Int): Flow<DaySchedule?>

    @Query("SELECT * FROM day_schedules WHERE dayOfWeek = :dayOfWeek LIMIT 1")
    suspend fun getDaySchedule(dayOfWeek: Int): DaySchedule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDaySchedule(schedule: DaySchedule): Long

    // --- Lesson ---

    @Query("SELECT * FROM lessons WHERE dayOfWeek = :dayOfWeek ORDER BY lessonNumber")
    fun observeLessons(dayOfWeek: Int): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons WHERE dayOfWeek = :dayOfWeek ORDER BY lessonNumber")
    suspend fun getLessonsForDay(dayOfWeek: Int): List<Lesson>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: Lesson): Long

    @Update
    suspend fun updateLesson(lesson: Lesson)

    @Delete
    suspend fun deleteLesson(lesson: Lesson)
}
