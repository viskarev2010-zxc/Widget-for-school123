package com.example.widget.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Урок в конкретный день недели.
 * startTime/endTime копируются из соответствующего BellSlot при добавлении
 * и могут редактироваться независимо от общего шаблона звонков.
 */
@Entity(
    tableName = "lessons",
    indices = [
        Index(value = ["dayOfWeek", "lessonNumber"], unique = true),
        Index(value = ["dayOfWeek"])
    ]
)
data class Lesson(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dayOfWeek: Int,
    val lessonNumber: Int,
    val subject: String,
    val startTime: String,
    val endTime: String
)
