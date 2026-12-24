package com.example.widget.glance

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.widget.MainActivity
import com.example.widget.data.AppDatabase
import com.example.widget.data.Mark
import com.example.widget.domain.ScheduleStatusCalculator
import com.example.widget.domain.ScheduleStatusCalculator.ScheduleStatus
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

class ScheduleWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val now = LocalTime.now()
        val dayOfWeek = LocalDate.now().dayOfWeek.value
        val dao = AppDatabase.getInstance(context).scheduleDao()
        val daySchedule = dao.getDaySchedule(dayOfWeek)
        val lessons = dao.getLessonsForDay(dayOfWeek)

        val status = ScheduleStatusCalculator.calculate(
            lessons = lessons,
            isDayOff = daySchedule?.isDayOff ?: false,
            now = now
        )
        val timeText = now.format(TIME_FORMATTER)
        val latestMarks = AppDatabase.getInstance(context).markDao().getLatest(2)

        provideContent {
            GlanceTheme {
                ScheduleWidgetContent(
                    status = status,
                    timeText = timeText,
                    latestMarks = latestMarks
                )
            }
        }
    }

    private companion object {
        val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}

@Composable
private fun ScheduleWidgetContent(
    status: ScheduleStatus,
    timeText: String,
    latestMarks: List<Mark>
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(24.dp)
            .padding(16.dp)
            .clickable(
                actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))
            )
    ) {
        Text(
            text = "Расписание  •  $timeText",
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(4.dp))

        when (status) {
            is ScheduleStatus.LessonInProgress -> LessonInProgressContent(status)
            is ScheduleStatus.Break -> BreakContent(status)
            ScheduleStatus.NoLessonsToday -> Text(
                text = "Сегодня уроков нет",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 2
            )
            ScheduleStatus.LessonsFinished -> Text(
                text = "Уроки закончились",
                style = TextStyle(
                    color = GlanceTheme.colors.onSurface,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 2
            )
        }

        if (latestMarks.isNotEmpty()) {
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = "Оценки: " + latestMarks.joinToString("  •  ") {
                    "${it.subject}: ${it.value}"
                },
                style = TextStyle(
                    color = GlanceTheme.colors.primary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 2
            )
        }
    }
}

@Composable
private fun LessonInProgressContent(status: ScheduleStatus.LessonInProgress) {
    Text(
        text = "Идёт урок",
        style = TextStyle(
            color = GlanceTheme.colors.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        ),
        maxLines = 1
    )
    Text(
        text = status.subject,
        style = TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        ),
        maxLines = 1
    )
    Spacer(modifier = GlanceModifier.height(6.dp))

    ProgressBar(progress = status.progress)
    Spacer(modifier = GlanceModifier.height(6.dp))

    Text(
        text = "Осталось ${status.minutesLeft} мин  •  До конца дня: ${status.timeUntilDayEnd}",
        style = TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = 12.sp
        ),
        maxLines = 1
    )
    if (status.nextSubject != null && status.nextStartTime != null) {
        Text(
            text = "Далее: ${status.nextSubject} в ${status.nextStartTime}",
            style = TextStyle(
                color = GlanceTheme.colors.onSurfaceVariant,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
    }
}

@Composable
private fun BreakContent(status: ScheduleStatus.Break) {
    Text(
        text = "Перемена",
        style = TextStyle(
            color = GlanceTheme.colors.primary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        ),
        maxLines = 1
    )
    Text(
        text = status.nextSubject,
        style = TextStyle(
            color = GlanceTheme.colors.onSurface,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        ),
        maxLines = 1
    )
    Spacer(modifier = GlanceModifier.height(4.dp))

    Text(
        text = "До начала ${status.minutesUntilStart} мин",
        style = TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = 12.sp
        ),
        maxLines = 1
    )
    Text(
        text = "До конца дня: ${status.timeUntilDayEnd}",
        style = TextStyle(
            color = GlanceTheme.colors.onSurfaceVariant,
            fontSize = 12.sp
        ),
        maxLines = 1
    )
}

@Composable
private fun ProgressBar(progress: Float) {
    LinearProgressIndicator(
        progress = progress.coerceIn(0f, 1f),
        modifier = GlanceModifier
            .fillMaxWidth()
            .height(8.dp)
            .cornerRadius(4.dp),
        color = GlanceTheme.colors.primary,
        backgroundColor = GlanceTheme.colors.surfaceVariant
    )
}
