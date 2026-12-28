package com.example.widget.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Card
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.widget.data.AppDatabase
import com.example.widget.data.DEFAULT_BELL_SLOTS
import com.example.widget.data.DaySchedule
import com.example.widget.data.Lesson
import com.example.widget.data.ScheduleDao
import com.example.widget.sync.DiaryCookieStore
import com.example.widget.sync.HttpException
import com.example.widget.sync.MarksRepository
import com.example.widget.sync.SessionExpiredException
import com.example.widget.worker.MarksSyncScheduler
import com.example.widget.worker.NextLessonNotification
import com.example.widget.worker.ScheduleRefresh
import com.example.widget.worker.WidgetUpdateScheduler
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate

private val DAY_LABELS = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val dao = remember { AppDatabase.getInstance(appContext).scheduleDao() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(dao) {
        if (dao.observeBellSlots().first().isEmpty()) {
            dao.insertBellSlots(DEFAULT_BELL_SLOTS)
            syncWidget(appContext)
        }
    }

    LaunchedEffect(Unit) {
        MarksSyncScheduler.schedulePeriodic(appContext)
    }

    val bellSlots by remember(dao) { dao.observeBellSlots() }
        .collectAsState(initial = emptyList())

    var selectedDay by rememberSaveable {
        mutableStateOf(LocalDate.now().dayOfWeek.value)
    }

    val daySchedule by remember(dao, selectedDay) { dao.observeDaySchedule(selectedDay) }
        .collectAsState(initial = null)
    val lessons by remember(dao, selectedDay) { dao.observeLessons(selectedDay) }
        .collectAsState(initial = emptyList())

    var showBellSlots by remember { mutableStateOf(false) }
    var showAddLesson by remember { mutableStateOf(false) }
    var editingLesson by remember { mutableStateOf<Lesson?>(null) }
    var showMarks by remember { mutableStateOf(false) }
    var refreshingMarks by remember { mutableStateOf(false) }
    var marksMessage by remember { mutableStateOf<String?>(null) }
    var marksMessageIsError by remember { mutableStateOf(false) }
    var lastSyncMillis by remember { mutableStateOf(MarksRepository.lastSyncTime(appContext)) }

    val markDao = remember { AppDatabase.getInstance(appContext).markDao() }
    val marks by remember(markDao) { markDao.observeAll() }
        .collectAsState(initial = emptyList())

    suspend fun syncMarksAndWidget() {
        refreshingMarks = true
        val result = MarksRepository.syncMarks(appContext)
        refreshingMarks = false
        result.onSuccess { loaded ->
            marksMessageIsError = false
            lastSyncMillis = MarksRepository.lastSyncTime(appContext)
            marksMessage = if (loaded.isEmpty()) "Оценок нет" else "Загружено оценок: ${loaded.size}"
            ScheduleRefresh.refreshWidgetAndNotification(appContext)
            WidgetUpdateScheduler.scheduleNext(appContext)
        }.onFailure { error ->
            marksMessageIsError = true
            marksMessage = when (error) {
                is SessionExpiredException -> "Сессия истекла — войдите через Госуслуги"
                is HttpException -> "Ошибка сервера: ${error.code}"
                else -> "Ошибка загрузки: ${error.message ?: "нет соединения"}"
            }
        }
    }

    val loginLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                marksMessageIsError = false
                marksMessage = "Вход сохранён, загружаем оценки…"
                syncMarksAndWidget()
            }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    // Android 13+: запрашиваем POST_NOTIFICATIONS один раз при первом запуске,
    // чтобы уведомление «Следующий урок» могло показываться на экране блокировки.
    LaunchedEffect(Unit) {
        if (NextLessonNotification.shouldRequestPermission(appContext)) {
            NextLessonNotification.markPermissionRequested(appContext)
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    val isDayOff = daySchedule?.isDayOff == true
    val nextLessonNumber = (lessons.maxOfOrNull { it.lessonNumber } ?: 0) + 1

    ScheduleContent(
        selectedDay = selectedDay,
        isDayOff = isDayOff,
        lessons = lessons,
        onSelectDay = { selectedDay = it },
        onToggleDayOff = { checked ->
            scope.launch {
                dao.insertDaySchedule(
                    DaySchedule(dayOfWeek = selectedDay, isDayOff = checked)
                )
                syncWidget(appContext)
            }
        },
        onEditLesson = { editingLesson = it },
        onDeleteLesson = { lesson ->
            scope.launch {
                dao.deleteLesson(lesson)
                syncWidget(appContext)
            }
        },
        onShowMarks = { showMarks = true },
        onShowBellSlots = { showBellSlots = true },
        onAddLesson = { showAddLesson = true }
    )

    if (showMarks) {
        MarksDialog(
            marks = marks,
            lastSyncMillis = lastSyncMillis,
            hasSession = DiaryCookieStore.hasSession(appContext),
            refreshing = refreshingMarks,
            message = marksMessage,
            messageIsError = marksMessageIsError,
            onRefresh = { scope.launch { syncMarksAndWidget() } },
            onLogin = {
                loginLauncher.launch(Intent(context, LoginActivity::class.java))
            },
            onDismiss = { showMarks = false }
        )
    }

    if (showBellSlots) {
        BellSlotsDialog(
            slots = bellSlots,
            onDismiss = { showBellSlots = false },
            onSave = { updatedSlots ->
                showBellSlots = false
                scope.launch {
                    dao.insertBellSlots(updatedSlots)
                    syncWidget(appContext)
                }
            }
        )
    }

    if (showAddLesson) {
        LessonEditDialog(
            title = "Новый урок",
            dayOfWeek = selectedDay,
            initialLesson = null,
            nextLessonNumber = nextLessonNumber,
            bellSlots = bellSlots,
            onDismiss = { showAddLesson = false },
            onSave = { lesson ->
                showAddLesson = false
                scope.launch {
                    dao.insertLesson(lesson)
                    syncWidget(appContext)
                }
            }
        )
    }

    editingLesson?.let { lesson ->
        LessonEditDialog(
            title = "Редактировать урок",
            dayOfWeek = selectedDay,
            initialLesson = lesson,
            nextLessonNumber = lesson.lessonNumber,
            bellSlots = bellSlots,
            onDismiss = { editingLesson = null },
            onSave = { updated ->
                editingLesson = null
                scope.launch {
                    dao.updateLesson(updated)
                    syncWidget(appContext)
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleContent(
    selectedDay: Int,
    isDayOff: Boolean,
    lessons: List<Lesson>,
    onSelectDay: (Int) -> Unit,
    onToggleDayOff: (Boolean) -> Unit,
    onEditLesson: (Lesson) -> Unit,
    onDeleteLesson: (Lesson) -> Unit,
    onShowMarks: () -> Unit,
    onShowBellSlots: () -> Unit,
    onAddLesson: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Расписание") },
                actions = {
                    TextButton(onClick = onShowMarks) {
                        Text("Оценки")
                    }
                    TextButton(onClick = onShowBellSlots) {
                        Text("Звонки")
                    }
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddLesson,
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Добавить урок") }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                DayChipsRow(
                    selectedDay = selectedDay,
                    onSelectDay = onSelectDay
                )
            }

            item {
                DayOffCard(
                    isDayOff = isDayOff,
                    onToggle = onToggleDayOff
                )
            }

            if (isDayOff) {
                item {
                    DayOffEmptyState()
                }
            } else {
                items(lessons, key = { it.id }) { lesson ->
                    LessonCard(
                        lesson = lesson,
                        onEdit = { onEditLesson(lesson) },
                        onDelete = { onDeleteLesson(lesson) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DayChipsRow(
    selectedDay: Int,
    onSelectDay: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        DAY_LABELS.forEachIndexed { index, label ->
            val day = index + 1
            FilterChip(
                selected = selectedDay == day,
                onClick = { onSelectDay(day) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun DayOffEmptyState() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Сегодня уроков нет",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DayOffCard(
    isDayOff: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Уроков нет",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Выходной или занятия отменены",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = isDayOff, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun LessonCard(
    lesson: Lesson,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, top = 12.dp, bottom = 12.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${lesson.lessonNumber}. ${lesson.subject}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "${lesson.startTime} – ${lesson.endTime}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Удалить урок",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

private suspend fun syncWidget(context: Context) {
    ScheduleRefresh.refreshWidgetAndNotification(context)
    WidgetUpdateScheduler.scheduleNext(context)
}
