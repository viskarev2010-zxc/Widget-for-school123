package com.example.widget.glance

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.widget.MainActivity
import com.example.widget.R
import com.example.widget.data.AppDatabase
import com.example.widget.data.Mark
import com.example.widget.domain.ScheduleStatusCalculator
import com.example.widget.domain.ScheduleStatusCalculator.ScheduleStatus
import com.example.widget.sync.DiaryCookieStore
import com.example.widget.sync.MarksRepository
import com.example.widget.util.ArcBitmap
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Виджет расписания и оценок.
 * Фон и карточки — фиксированные drawable (bg_dots, rounded_card, circle_bg),
 * поэтому динамические цвета Material You используются только как акценты темы.
 */
class ScheduleWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val now = LocalTime.now()
        val dayOfWeek = LocalDate.now().dayOfWeek.value
        val database = AppDatabase.getInstance(context)
        val dao = database.scheduleDao()
        val daySchedule = dao.getDaySchedule(dayOfWeek)
        val lessons = dao.getLessonsForDay(dayOfWeek)

        val status = ScheduleStatusCalculator.calculate(
            lessons = lessons,
            isDayOff = daySchedule?.isDayOff ?: false,
            now = now
        )
        val timeText = now.format(TIME_FORMATTER)

        val marks = database.markDao().getLatest(MARKS_LIMIT)
        val sessionExpired = !DiaryCookieStore.hasSession(context) ||
            MarksRepository.isSessionExpired(context)

        val density = context.resources.displayMetrics.density
        val progressBitmap: Bitmap? = if (status is ScheduleStatus.LessonInProgress) {
            ArcBitmap.createArcBitmap(
                sizePx = (RING_SIZE_DP * density).toInt(),
                progress = status.progress,
                strokeWidthPx = RING_STROKE_DP * density,
                trackColor = RING_TRACK_COLOR,
                progressColor = RING_PROGRESS_COLOR
            )
        } else {
            null
        }

        provideContent {
            GlanceTheme {
                ScheduleWidgetContent(
                    status = status,
                    timeText = timeText,
                    progressBitmap = progressBitmap,
                    marks = marks,
                    sessionExpired = sessionExpired
                )
            }
        }
    }

    private companion object {
        val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        const val RING_SIZE_DP = 48f
        const val RING_STROKE_DP = 5f
        const val RING_TRACK_COLOR = 0xFF333333.toInt()
        const val RING_PROGRESS_COLOR = 0xFF4CAF50.toInt()
        // 4×3 (ширина ~250dp): 2 оценки по 90dp с подписями помещаются без обрезки,
        // 3 оценки уже сжимают подписи предметов.
        const val MARKS_LIMIT = 2
    }
}

private val TEXT_WHITE = ColorProvider(Color(0xFFFFFFFF))
private val TEXT_LIGHT_GRAY = ColorProvider(Color(0xFFB3B3B3))
private val TEXT_GREEN = ColorProvider(Color(0xFF4CAF50))

@Composable
private fun ScheduleWidgetContent(
    status: ScheduleStatus,
    timeText: String,
    progressBitmap: Bitmap?,
    marks: List<Mark>,
    sessionExpired: Boolean
) {
    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(R.drawable.bg_dots))
            .padding(12.dp)
            .clickable(
                actionStartActivity(Intent(LocalContext.current, MainActivity::class.java))
            )
    ) {
        TopStatusCard(
            status = status,
            timeText = timeText,
            progressBitmap = progressBitmap
        )
        Spacer(modifier = GlanceModifier.height(8.dp))
        MarksCard(marks = marks, sessionExpired = sessionExpired)
    }
}

@Composable
private fun TopStatusCard(
    status: ScheduleStatus,
    timeText: String,
    progressBitmap: Bitmap?
) {
    val header = when (status) {
        is ScheduleStatus.LessonInProgress -> "Текущий урок"
        is ScheduleStatus.Break -> "Перемена"
        ScheduleStatus.NoLessonsToday -> "Уроков нет"
        ScheduleStatus.LessonsFinished -> "Уроки закончились"
    }

    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ImageProvider(R.drawable.rounded_card))
            .padding(12.dp)
    ) {
        Text(
            text = "$header  •  $timeText",
            style = TextStyle(
                color = TEXT_LIGHT_GRAY,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(4.dp))

        when (status) {
            is ScheduleStatus.LessonInProgress -> Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = status.subject,
                        style = TextStyle(
                            color = TEXT_WHITE,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "Осталось ${status.minutesLeft} мин",
                        style = TextStyle(
                            color = TEXT_GREEN,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    if (status.nextSubject != null && status.nextStartTime != null) {
                        Text(
                            text = "Следующий: ${status.nextSubject} в ${status.nextStartTime}",
                            style = TextStyle(
                                color = TEXT_LIGHT_GRAY,
                                fontSize = 11.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
                if (progressBitmap != null) {
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Image(
                        provider = ImageProvider(progressBitmap),
                        contentDescription = "Прогресс урока",
                        modifier = GlanceModifier.size(48.dp)
                    )
                }
            }

            is ScheduleStatus.Break -> Column(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = status.nextSubject,
                    style = TextStyle(
                        color = TEXT_WHITE,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = "До начала ${status.minutesUntilStart} мин",
                    style = TextStyle(
                        color = TEXT_GREEN,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Text(
                    text = "До конца дня: ${status.timeUntilDayEnd}",
                    style = TextStyle(
                        color = TEXT_LIGHT_GRAY,
                        fontSize = 11.sp
                    ),
                    maxLines = 1
                )
            }

            ScheduleStatus.NoLessonsToday -> Text(
                text = "Сегодня уроков нет",
                style = TextStyle(
                    color = TEXT_WHITE,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )

            ScheduleStatus.LessonsFinished -> Text(
                text = "Все уроки на сегодня завершены",
                style = TextStyle(
                    color = TEXT_WHITE,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MarksCard(
    marks: List<Mark>,
    sessionExpired: Boolean
) {
    Column(
        modifier = GlanceModifier
            .fillMaxWidth()
            .background(ImageProvider(R.drawable.rounded_card))
            .padding(12.dp)
    ) {
        Text(
            text = "Оценки",
            style = TextStyle(
                color = TEXT_LIGHT_GRAY,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(6.dp))

        when {
            sessionExpired -> Text(
                text = "Требуется вход",
                style = TextStyle(
                    color = TEXT_WHITE,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )

            marks.isEmpty() -> Text(
                text = "Оценок пока нет",
                style = TextStyle(
                    color = TEXT_LIGHT_GRAY,
                    fontSize = 14.sp
                ),
                maxLines = 1
            )

            else -> Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                marks.forEachIndexed { index, mark ->
                    if (index > 0) {
                        Spacer(modifier = GlanceModifier.width(8.dp))
                    }
                    MarkItem(mark = mark)
                }
            }
        }
    }
}

@Composable
private fun MarkItem(mark: Mark) {
    Column(
        modifier = GlanceModifier.width(90.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = GlanceModifier
                .size(36.dp)
                .background(ImageProvider(R.drawable.circle_bg)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = mark.value,
                style = TextStyle(
                    color = TEXT_WHITE,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.height(3.dp))
        Text(
            text = mark.subject,
            style = TextStyle(
                color = TEXT_LIGHT_GRAY,
                fontSize = 10.sp
            ),
            maxLines = 1
        )
    }
}
