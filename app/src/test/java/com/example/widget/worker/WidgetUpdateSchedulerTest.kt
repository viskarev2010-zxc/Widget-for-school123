package com.example.widget.worker

import android.content.Context
import androidx.work.Configuration
import androidx.work.NetworkType
import androidx.work.WorkManager
import androidx.work.testing.SynchronousExecutor
import androidx.work.testing.WorkManagerTestInitHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WidgetUpdateSchedulerTest {

    private lateinit var context: Context
    private lateinit var workManager: WorkManager

    @Before
    fun setUp() {
        context = RuntimeEnvironment.getApplication()
        val config = Configuration.Builder()
            .setExecutor(SynchronousExecutor())
            .setMinimumLoggingLevel(android.util.Log.DEBUG)
            .build()
        WorkManagerTestInitHelper.initializeTestWorkManager(context, config)
        workManager = WorkManager.getInstance(context)
    }

    @Test
    fun `schedule widget works do not require network`() {
        WidgetUpdateScheduler.scheduleNext(context)
        WidgetUpdateScheduler.enqueueUpdate(context)

        val oneTime = workManager
            .getWorkInfosForUniqueWork("schedule_widget_one_time_update")
            .get()
            .single()
        val periodic = workManager
            .getWorkInfosForUniqueWork("schedule_widget_periodic_update")
            .get()
            .single()

        assertEquals(NetworkType.NOT_REQUIRED, oneTime.constraints.requiredNetworkType)
        assertEquals(NetworkType.NOT_REQUIRED, periodic.constraints.requiredNetworkType)
    }

    @Test
    fun `marks sync keeps network constraint and unique names do not clash`() {
        WidgetUpdateScheduler.scheduleNext(context)
        WidgetUpdateScheduler.enqueueUpdate(context)
        MarksSyncScheduler.schedulePeriodic(context)
        MarksSyncScheduler.syncNow(context)

        val widgetPeriodic = workManager
            .getWorkInfosForUniqueWork("schedule_widget_periodic_update")
            .get()
            .single()
        val widgetOneTime = workManager
            .getWorkInfosForUniqueWork("schedule_widget_one_time_update")
            .get()
            .single()
        val marksPeriodic = workManager
            .getWorkInfosForUniqueWork("marks_sync_periodic")
            .get()
            .single()
        val marksNow = workManager
            .getWorkInfosForUniqueWork("marks_sync_now")
            .get()
            .single()

        // Расписание — без сети, оценки — только с сетью.
        assertEquals(NetworkType.NOT_REQUIRED, widgetPeriodic.constraints.requiredNetworkType)
        assertEquals(NetworkType.NOT_REQUIRED, widgetOneTime.constraints.requiredNetworkType)
        assertEquals(NetworkType.CONNECTED, marksPeriodic.constraints.requiredNetworkType)
        assertEquals(NetworkType.CONNECTED, marksNow.constraints.requiredNetworkType)

        // Все четыре задачи независимы (разные unique names).
        val ids = listOf(widgetPeriodic.id, widgetOneTime.id, marksPeriodic.id, marksNow.id)
        assertEquals(4, ids.toSet().size)
        assertNotEquals(widgetPeriodic.id, marksPeriodic.id)
    }
}
