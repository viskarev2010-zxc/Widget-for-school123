package com.example.widget.worker

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import com.example.widget.data.Lesson
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NextLessonNotificationTest {

    private fun lesson(start: String, subject: String) = Lesson(
        id = 0,
        dayOfWeek = 1,
        lessonNumber = 1,
        subject = subject,
        startTime = start,
        endTime = "09:15"
    )

    private val lessons = listOf(
        lesson("08:30", "Математика"),
        lesson("10:00", "Физика"),
        lesson("11:00", "Химия")
    )

    @Test
    fun `before school returns first lesson`() {
        val next = NextLessonNotification.findNextLesson(lessons, false, LocalTime.of(8, 0))
        assertEquals("Математика", next?.subject)
    }

    @Test
    fun `during lesson returns following lesson`() {
        val next = NextLessonNotification.findNextLesson(lessons, false, LocalTime.of(8, 45))
        assertEquals("Физика", next?.subject)
        assertEquals("10:00", next?.startTime)
    }

    @Test
    fun `during break returns next upcoming lesson`() {
        val next = NextLessonNotification.findNextLesson(lessons, false, LocalTime.of(9, 20))
        assertEquals("Физика", next?.subject)
    }

    @Test
    fun `after last lesson returns null`() {
        assertNull(NextLessonNotification.findNextLesson(lessons, false, LocalTime.of(12, 0)))
    }

    @Test
    fun `day off returns null`() {
        assertNull(NextLessonNotification.findNextLesson(lessons, true, LocalTime.of(8, 0)))
    }

    @Test
    fun `empty list returns null`() {
        assertNull(NextLessonNotification.findNextLesson(emptyList(), false, LocalTime.of(8, 0)))
    }

    @Test
    fun `malformed lesson time is ignored`() {
        val withBroken = listOf(
            lesson("bad", "Сломанный"),
            lesson("10:00", "Физика")
        )
        val next = NextLessonNotification.findNextLesson(withBroken, false, LocalTime.of(9, 0))
        assertEquals("Физика", next?.subject)
    }

    @Test
    fun `exact lesson start returns following lesson and null if last`() {
        val next = NextLessonNotification.findNextLesson(lessons, false, LocalTime.of(10, 0))
        assertEquals("Химия", next?.subject)
        assertEquals("11:00", next?.startTime)

        val lastOnly = listOf(lesson("10:00", "Физика"))
        assertNull(NextLessonNotification.findNextLesson(lastOnly, false, LocalTime.of(10, 0)))
    }

    @Test
    fun `notification hides time and is public ongoing`() {
        val context = RuntimeEnvironment.getApplication()
        val notification = NextLessonNotification.buildNotification(
            context,
            "Следующий урок: Физика в 10:00"
        )

        assertFalse(notification.extras.getBoolean(Notification.EXTRA_SHOW_WHEN, true))
        assertTrue(notification.flags and Notification.FLAG_ONGOING_EVENT != 0)
        assertEquals(Notification.VISIBILITY_PUBLIC, notification.visibility)
        assertEquals(
            "Следующий урок: Физика в 10:00",
            notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
        )
    }

    @Test
    fun `channel is low importance silent without vibration`() {
        val context = RuntimeEnvironment.getApplication()
        NextLessonNotification.ensureChannel(context)

        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel(NextLessonNotification.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
        assertNull(channel.sound)
        assertFalse(channel.shouldVibrate())
        assertEquals(Notification.VISIBILITY_PUBLIC, channel.lockscreenVisibility)
    }

    @Test
    fun `legacy channel with sound is deleted and recreated without sound`() {
        val context = RuntimeEnvironment.getApplication()
        val manager = context.getSystemService(NotificationManager::class.java)
        val legacy = NotificationChannel(
            "next_lesson_channel",
            "Старый канал",
            NotificationManager.IMPORTANCE_DEFAULT
        )
        manager.createNotificationChannel(legacy)

        NextLessonNotification.ensureChannel(context)

        assertNull(manager.getNotificationChannel("next_lesson_channel"))
        val channel = manager.getNotificationChannel(NextLessonNotification.CHANNEL_ID)
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, channel.importance)
        assertNull(channel.sound)
        assertFalse(channel.shouldVibrate())
    }
}
