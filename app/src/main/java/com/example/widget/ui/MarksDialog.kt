package com.example.widget.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.widget.data.Mark
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM.yyyy")
private val SYNC_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM HH:mm")

@Composable
fun MarksDialog(
    marks: List<Mark>,
    lastSyncMillis: Long,
    hasSession: Boolean,
    refreshing: Boolean,
    message: String?,
    messageIsError: Boolean,
    onRefresh: () -> Unit,
    onLogin: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Оценки",
                    style = MaterialTheme.typography.headlineSmall
                )
                Text(
                    text = if (lastSyncMillis > 0L) {
                        "Обновлено: " + Instant.ofEpochMilli(lastSyncMillis)
                            .atZone(ZoneId.systemDefault())
                            .format(SYNC_FORMATTER)
                    } else {
                        "Ещё не обновлялось"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                val bannerText = message ?: if (!hasSession) {
                    "Сессия истекла — войдите через Госуслуги"
                } else {
                    null
                }
                if (bannerText != null) {
                    val isError = messageIsError || message == null
                    Surface(
                        color = if (isError) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = bannerText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isError) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (marks.isEmpty()) {
                    Text(
                        text = if (hasSession) "Оценок пока нет" else "Войдите через Госуслуги, чтобы загрузить оценки",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(marks, key = { it.id }) { mark ->
                            MarkRow(mark)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onLogin, enabled = !refreshing) {
                        Text("Войти через Госуслуги")
                    }
                    TextButton(onClick = onRefresh, enabled = !refreshing) {
                        Text(if (refreshing) "Обновление…" else "Обновить")
                    }
                    TextButton(onClick = onDismiss) {
                        Text("Закрыть")
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkRow(mark: Mark) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = mark.value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = markColor(mark.value)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = mark.subject,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
            val dateText = LocalDate.ofEpochDay(mark.date).format(DATE_FORMATTER)
            val commentText = mark.comment?.let { " • $it" } ?: ""
            Text(
                text = dateText + commentText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun markColor(value: String) = when {
    value.startsWith("5") -> MaterialTheme.colorScheme.primary
    value.startsWith("4") -> MaterialTheme.colorScheme.tertiary
    value.startsWith("2") -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurface
}
