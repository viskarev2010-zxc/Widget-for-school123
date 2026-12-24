package com.example.widget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.text.KeyboardOptions
import com.example.widget.data.BellSlot

@Composable
fun BellSlotsDialog(
    slots: List<BellSlot>,
    onDismiss: () -> Unit,
    onSave: (List<BellSlot>) -> Unit
) {
    val editable = remember(slots) {
        mutableStateListOf<BellSlot>().apply {
            addAll(slots.sortedBy { it.lessonNumber })
        }
    }
    var error by remember { mutableStateOf<String?>(null) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Шаблон звонков",
                    style = MaterialTheme.typography.headlineSmall
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(editable) { index, slot ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "${slot.lessonNumber}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            OutlinedTextField(
                                value = slot.startTime,
                                onValueChange = { value ->
                                    editable[index] = slot.copy(startTime = value)
                                },
                                label = { Text("Начало") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = slot.endTime,
                                onValueChange = { value ->
                                    editable[index] = slot.copy(endTime = value)
                                },
                                label = { Text("Конец") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                TextButton(onClick = {
                    val nextNumber = (editable.maxOfOrNull { it.lessonNumber } ?: 0) + 1
                    editable.add(BellSlot(lessonNumber = nextNumber, startTime = "", endTime = ""))
                    error = null
                }) {
                    Text("+ Добавить слот")
                }

                error?.let { message ->
                    Text(
                        text = message,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Отмена") }
                    TextButton(onClick = {
                        val invalid = editable.firstOrNull {
                            !isValidTimeRange(it.startTime, it.endTime)
                        }
                        if (invalid != null) {
                            error = "Урок ${invalid.lessonNumber}: время в формате ЧЧ:ММ, конец позже начала"
                        } else {
                            val normalized = editable.map {
                                it.copy(
                                    startTime = it.startTime.trim(),
                                    endTime = it.endTime.trim()
                                )
                            }
                            onSave(normalized)
                        }
                    }) {
                        Text("Сохранить")
                    }
                }
            }
        }
    }
}
