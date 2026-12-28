package com.example.widget.worker

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.widget.MainActivity
import com.example.widget.R
import com.example.widget.data.AppDatabase
import com.example.widget.data.Lesson
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Постоянное уведомление для экрана блокировки:
 * «Следующий урок: [предмет] в [время]».
 *
 * Android не позволяет размещать виджеты на экране блокировки,
 * поэтому используется обычное уведомление с VISIBILITY_PUBLIC.
 * Канал с IMPORTANCE_LOW — без звука и вибрации.
 */
object NextLessonNotification {

    // v2 — новый ID канала, чтобы сбросить старые настройки звука/вибрации:
    // на Android 8.0+ свойства канала нельзя изменить после создания,
    // поэтому старый next_lesson_channel удаляется, а настройки задаются заново.
    internal const val CHANNEL_ID = "next_lesson_channel_v2"
    private const val LEGACY_CHANNEL_ID = "next_lesson_channel"
    private const val CHANNEL_NAME = "Следующий урок"
    internal const val NOTIFICATION_ID = 2001
    private const val PREFS_NAME = "notification_prefs"
    private const val KEY_PERMISSION_ASKED = "post_notifications_asked"

    private val TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    /**
     * Следующий урок на сегодня: первый урок, время начала которого ещё не наступило.
     * Возвращает null для выходного, пустого дня или если все уроки уже начались/закончились.
     */
    fun findNextLesson(
        lessons: List<Lesson>,
        isDayOff: Boolean,
        now: LocalTime
    ): Lesson? {
        if (isDayOff) return null
        return lessons
            .mapNotNull { lesson ->
                val start = parseTime(lesson.startTime) ?: return@mapNotNull null
                if (start.isAfter(now)) start to lesson else null
            }
            .minByOrNull { it.first }
            ?.second
    }

    /**
     * Обновляет уведомление по расписанию из Room.
     * Если следующего урока нет — уведомление скрывается (cancel).
     */
    suspend fun update(context: Context) {
        val appContext = context.applicationContext
        val now = LocalTime.now()
        val today = LocalDate.now()
        val database = AppDatabase.getInstance(appContext)
        val dao = database.scheduleDao()
        val dayOfWeek = today.dayOfWeek.value
        val daySchedule = dao.getDaySchedule(dayOfWeek)
        val lessons = dao.getLessonsForDay(dayOfWeek)

        val nextLesson = findNextLesson(
            lessons = lessons,
            isDayOff = daySchedule?.isDayOff ?: false,
            now = now
        )

        if (nextLesson == null) {
            cancel(appContext)
            return
        }
        show(appContext, nextLesson)
    }

    private fun show(context: Context, lesson: Lesson) {
        ensureChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val time = formatStartTime(lesson.startTime)
        val text = "Следующий урок: ${lesson.subject} в $time"
        val notification = buildNotification(context, text)

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
        }
    }

    internal fun buildNotification(context: Context, text: String): Notification {
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_lesson)
            .setContentTitle("Расписание")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(pendingIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setSound(null)
            .setVibrate(null)
            .setDefaults(0)
            .setShowWhen(false)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .build()
    }

    fun cancel(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
        }
    }

    internal fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        // Старый канал без версии мог быть создан со звуком/вибрацией;
        // на Android 8.0+ его свойства изменить нельзя — удаляем и создаём v2.
        if (manager.getNotificationChannel(LEGACY_CHANNEL_ID) != null) {
            manager.deleteNotificationChannel(LEGACY_CHANNEL_ID)
        }
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return

        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Следующий урок по расписанию"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    /** Android 13+: нужно ли запросить POST_NOTIFICATIONS при первом запуске. */
    fun shouldRequestPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        return !prefs(context).getBoolean(KEY_PERMISSION_ASKED, false)
    }

    fun markPermissionRequested(context: Context) {
        prefs(context).edit().putBoolean(KEY_PERMISSION_ASKED, true).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun parseTime(value: String): LocalTime? =
        try {
            LocalTime.parse(value.trim(), TIME_FORMATTER)
        } catch (_: Exception) {
            null
        }

    private fun formatStartTime(value: String): String =
        parseTime(value)?.format(TIME_FORMATTER) ?: value.trim()
}
