package com.example.widget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import com.example.widget.data.BellSlot
import com.example.widget.data.Lesson

@Composable
fun LessonEditDialog(
    title: String,
    dayOfWeek: Int,
    initialLesson: Lesson?,
    nextLessonNumber: Int,
    bellSlots: List<BellSlot>,
    onDismiss: () -> Unit,
    onSave: (Lesson) -> Unit
) {
    val defaultNumber = initialLesson?.lessonNumber ?: nextLessonNumber
    val template = remember(initialLesson, bellSlots) {
        bellSlots.firstOrNull { it.lessonNumber == defaultNumber }
    }

    var subject by remember { mutableStateOf(initialLesson?.subject ?: "") }
    var startTime by remember {
        mutableStateOf(initialLesson?.startTime ?: template?.startTime ?: "")
    }
    var endTime by remember {
        mutableStateOf(initialLesson?.endTime ?: template?.endTime ?: "")
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Урок №$defaultNumber")
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Предмет") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it },
                        label = { Text("Начало") },
                        placeholder = { Text("08:30") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it },
                        label = { Text("Конец") },
                        placeholder = { Text("09:15") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                        modifier = Modifier.weight(1f)
                    )
                }
                error?.let { message ->
                    Text(
                        text = message,
                        color = androidx.compose.material3.MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val trimmedSubject = subject.trim()
                when {
                    trimmedSubject.isEmpty() -> error = "Введите название предмета"
                    !isValidTimeRange(startTime, endTime) ->
                        error = "Время должно быть в формате ЧЧ:ММ, конец позже начала"

                    else -> onSave(
                        Lesson(
                            id = initialLesson?.id ?: 0L,
                            dayOfWeek = dayOfWeek,
                            lessonNumber = defaultNumber,
                            subject = trimmedSubject,
                            startTime = startTime.trim(),
                            endTime = endTime.trim()
                        )
                    )
                }
            }) {
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена") }
        }
    )
}
