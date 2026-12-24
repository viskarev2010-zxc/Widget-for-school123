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

    @Query("SELECT * FROM bell_slots WHERE lessonNumber = :lessonNumber LIMIT 1")
    suspend fun getBellSlot(lessonNumber: Int): BellSlot?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBellSlot(slot: BellSlot): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBellSlots(slots: List<BellSlot>)

    @Update
    suspend fun updateBellSlot(slot: BellSlot)

    @Delete
    suspend fun deleteBellSlot(slot: BellSlot)

    // --- DaySchedule ---

    @Query("SELECT * FROM day_schedules WHERE dayOfWeek = :dayOfWeek LIMIT 1")
    fun observeDaySchedule(dayOfWeek: Int): Flow<DaySchedule?>

    @Query("SELECT * FROM day_schedules WHERE dayOfWeek = :dayOfWeek LIMIT 1")
    suspend fun getDaySchedule(dayOfWeek: Int): DaySchedule?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDaySchedule(schedule: DaySchedule): Long

    @Query("UPDATE day_schedules SET isDayOff = :isDayOff WHERE dayOfWeek = :dayOfWeek")
    suspend fun setDayOff(dayOfWeek: Int, isDayOff: Boolean)

    // --- Lesson ---

    @Query("SELECT * FROM lessons WHERE dayOfWeek = :dayOfWeek ORDER BY lessonNumber")
    fun observeLessons(dayOfWeek: Int): Flow<List<Lesson>>

    @Query("SELECT * FROM lessons WHERE dayOfWeek = :dayOfWeek ORDER BY lessonNumber")
    suspend fun getLessonsForDay(dayOfWeek: Int): List<Lesson>

    @Query("SELECT * FROM lessons WHERE id = :id LIMIT 1")
    suspend fun getLesson(id: Long): Lesson?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLesson(lesson: Lesson): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLessons(lessons: List<Lesson>)

    @Update
    suspend fun updateLesson(lesson: Lesson)

    @Delete
    suspend fun deleteLesson(lesson: Lesson)

    @Query("DELETE FROM lessons WHERE dayOfWeek = :dayOfWeek")
    suspend fun deleteLessonsForDay(dayOfWeek: Int)
}
