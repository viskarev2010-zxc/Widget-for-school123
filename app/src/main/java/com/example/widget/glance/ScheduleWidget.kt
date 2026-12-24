package com.example.widget.glance

import android.appwidget.AppWidgetManager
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
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.AppWidgetId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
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
import com.example.widget.util.DotsBackground
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Виджет расписания и оценок.
 * Фон (чёрный с точками) рендерится в Bitmap через Canvas (DotsBackground),
 * карточки — фиксированные Shape Drawable (rounded_card, circle_bg).
 */
class ScheduleWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val now = LocalTime.now()
        val today = LocalDate.now()
        val dayOfWeek = today.dayOfWeek.value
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

        // Оценки за сегодня и вчера (date — дата из скобок в дневнике, см. README),
        // максимум 6, список вертикально прокручивается через LazyColumn.
        val todayEpochDay = today.toEpochDay()
        val yesterdayEpochDay = today.minusDays(1).toEpochDay()
        val marks = database.markDao().getBetween(
            fromEpochDay = yesterdayEpochDay,
            toEpochDay = todayEpochDay,
            limit = MAX_MARKS
        )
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

        val (widthDp, heightDp) = widgetSizeDp(context, id)
        val backgroundBitmap = DotsBackground.create(
            widthPx = (widthDp * density).toInt(),
            heightPx = (heightDp * density).toInt(),
            density = density
        )

        provideContent {
            GlanceTheme {
                ScheduleWidgetContent(
                    status = status,
                    timeText = timeText,
                    progressBitmap = progressBitmap,
                    backgroundBitmap = backgroundBitmap,
                    marks = marks,
                    sessionExpired = sessionExpired
                )
            }
        }
    }

    private fun widgetSizeDp(context: Context, id: GlanceId): Pair<Int, Int> {
        val appWidgetId = (id as? AppWidgetId)?.appWidgetId
        if (appWidgetId != null) {
            val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
            val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
            if (width > 0 && height > 0) return width to height
        }
        return DEFAULT_WIDTH_DP to DEFAULT_HEIGHT_DP
    }

    private companion object {
        val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
        const val RING_SIZE_DP = 40f
        const val RING_STROKE_DP = 4f
        const val RING_TRACK_COLOR = 0xFF333333.toInt()
        const val RING_PROGRESS_COLOR = 0xFF4CAF50.toInt()
        const val MAX_MARKS = 6
        // 4×3: fallback-размер, если launcher не отдал OPTION_APPWIDGET_MIN_WIDTH/HEIGHT.
        const val DEFAULT_WIDTH_DP = 250
        const val DEFAULT_HEIGHT_DP = 180
    }
}

private val MARK_DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("dd.MM")
private val TEXT_WHITE = ColorProvider(Color(0xFFFFFFFF))
private val TEXT_LIGHT_GRAY = ColorProvider(Color(0xFFB3B3B3))
private val TEXT_GREEN = ColorProvider(Color(0xFF4CAF50))

@Composable
private fun ScheduleWidgetContent(
    status: ScheduleStatus,
    timeText: String,
    progressBitmap: Bitmap?,
    backgroundBitmap: Bitmap,
    marks: List<Mark>,
    sessionExpired: Boolean
) {
    val openApp: Action = actionStartActivity(
        Intent(LocalContext.current, MainActivity::class.java)
    )

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(ImageProvider(backgroundBitmap))
            .padding(8.dp)
            .clickable(openApp)
    ) {
        TopStatusCard(
            status = status,
            timeText = timeText,
            progressBitmap = progressBitmap
        )
        Spacer(modifier = GlanceModifier.height(6.dp))
        MarksCard(
            marks = marks,
            sessionExpired = sessionExpired,
            openApp = openApp,
            modifier = GlanceModifier.fillMaxWidth().defaultWeight()
        )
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
            .padding(8.dp)
    ) {
        Text(
            text = "$header  •  $timeText",
            style = TextStyle(
                color = TEXT_LIGHT_GRAY,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(2.dp))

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
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "Осталось ${status.minutesLeft} мин",
                        style = TextStyle(
                            color = TEXT_GREEN,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        maxLines = 1
                    )
                    if (status.nextSubject != null && status.nextStartTime != null) {
                        Text(
                            text = "Следующий: ${status.nextSubject} в ${status.nextStartTime}",
                            style = TextStyle(
                                color = TEXT_LIGHT_GRAY,
                                fontSize = 10.sp
                            ),
                            maxLines = 1
                        )
                    }
                }
                if (progressBitmap != null) {
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Image(
                        provider = ImageProvider(progressBitmap),
                        contentDescription = "Прогресс урока",
                        modifier = GlanceModifier.size(40.dp)
                    )
                }
            }

            is ScheduleStatus.Break -> Column(modifier = GlanceModifier.fillMaxWidth()) {
                Text(
                    text = status.nextSubject,
                    style = TextStyle(
                        color = TEXT_WHITE,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
                Text(
                    text = "До начала ${status.minutesUntilStart} мин",
                    style = TextStyle(
                        color = TEXT_GREEN,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Text(
                    text = "До конца дня: ${status.timeUntilDayEnd}",
                    style = TextStyle(
                        color = TEXT_LIGHT_GRAY,
                        fontSize = 10.sp
                    ),
                    maxLines = 1
                )
            }

            ScheduleStatus.NoLessonsToday -> Text(
                text = "Сегодня уроков нет",
                style = TextStyle(
                    color = TEXT_WHITE,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )

            ScheduleStatus.LessonsFinished -> Text(
                text = "Все уроки на сегодня завершены",
                style = TextStyle(
                    color = TEXT_WHITE,
                    fontSize = 15.sp,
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
    sessionExpired: Boolean,
    openApp: Action,
    modifier: GlanceModifier
) {
    Column(
        modifier = modifier
            .background(ImageProvider(R.drawable.rounded_card))
            .padding(8.dp)
    ) {
        Text(
            text = "Оценки",
            style = TextStyle(
                color = TEXT_LIGHT_GRAY,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            ),
            maxLines = 1
        )
        Spacer(modifier = GlanceModifier.height(2.dp))

        when {
            sessionExpired -> Text(
                text = "Требуется вход",
                style = TextStyle(
                    color = TEXT_WHITE,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1
            )

            marks.isEmpty() -> Text(
                text = "Оценок пока нет",
                style = TextStyle(
                    color = TEXT_LIGHT_GRAY,
                    fontSize = 13.sp
                ),
                maxLines = 1
            )

            else -> LazyColumn(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .defaultWeight()
            ) {
                items(marks) { mark ->
                    MarkRow(mark = mark, openApp = openApp)
                }
            }
        }
    }
}

@Composable
private fun MarkRow(
    mark: Mark,
    openApp: Action
) {
    val dateText = LocalDate.ofEpochDay(mark.date).format(MARK_DATE_FORMATTER)
    Row(
        modifier = GlanceModifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clickable(openApp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier
                .size(24.dp)
                .background(ImageProvider(R.drawable.circle_bg)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = mark.value,
                style = TextStyle(
                    color = TEXT_WHITE,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                ),
                maxLines = 1
            )
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        Text(
            text = "${mark.subject} — ${mark.value} · $dateText",
            style = TextStyle(
                color = TEXT_WHITE,
                fontSize = 12.sp
            ),
            maxLines = 1
        )
    }
}
