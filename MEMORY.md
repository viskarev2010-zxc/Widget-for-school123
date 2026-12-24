# MEMORY.md — краткая выжимка о проекте Widget

## Состояние на 2026-12-24
Готовы: слой Room, домен расчёта статуса, виджет Glance, планировщик, UI Compose и README. Интеграция с edu.gounn.ru (РГИС НОП) запланирована, но не начата.

## Стек
AGP 9.5.3, Gradle 9.6.0, Kotlin 2.2.10, minSdk 24, compileSdk 37, KSP 2.3.16 (2.2.10-2.0.2 несовместим с built-in Kotlin в AGP 9), Glance 1.2.0 (glance-appwidget, glance-material3), Room 2.8.5 (room-runtime, room-ktx, room-compiler), WorkManager 2.11.2 (work-runtime-ktx), material-icons-core, isCoreLibraryDesugaringEnabled = true + desugar_jdk_libs 2.1.5 (java.time на API 24).

## Структура пакетов
- `data` — Room-сущности (BellSlot, DaySchedule, Lesson), ScheduleDao, AppDatabase (синглтон), ScheduleDefaults.
- `domain` — ScheduleStatusCalculator (расчёт состояния для виджета).
- `glance` — ScheduleWidget (GlanceAppWidget), ScheduleWidgetReceiver.
- `worker` — WidgetUpdateScheduler, WidgetUpdateWorker, WidgetUpdateReceiver, BootReceiver.
- `ui` — ScheduleScreen, LessonEditDialog, BellSlotsDialog, TimeValidation, MainActivity.

## Что уже реализовано
- Room: BellSlot (id, lessonNumber, startTime, endTime), DaySchedule (id, dayOfWeek, isDayOff = false), Lesson (id, dayOfWeek, lessonNumber, subject, startTime, endTime); ScheduleDao (Flow + CRUD, getDaySchedule/getLessonsForDay); шаблон 7 уроков 08:30–09:15 … 14:10–14:55 с автозаполнением.
- Домен: LessonInProgress (прогресс 0f..1f, минуты до конца, следующий урок + время, остаток до конца дня), Break, NoLessonsToday, LessonsFinished.
- Виджет 4×2 (растягиваемый) в стиле Material You: GlanceTheme, скругление 24dp, LinearProgressIndicator, клик → MainActivity, данные из Room.
- Планировщик: AlarmManager на начало следующей минуты + fallback без точного разрешения, страховочный периодический WorkManager 15 мин, перепланирование после загрузки; SCHEDULE_EXACT_ALARM и RECEIVE_BOOT_COMPLETED в манифесте.
- UI: TopAppBar «Расписание» + «Звонки», чипсы Пн–Вс (старт с текущего дня), Switch «Уроков нет», карточки уроков (редактирование по клику, удаление корзиной), FAB «Добавить урок»; любое изменение → `ScheduleWidget().updateAll(context)` + `WidgetUpdateScheduler.scheduleNext(context)`.
- Диалоги: урок (следующий номер + время из BellSlot, индивидуальная правка времени, валидация ЧЧ:ММ и конца позже начала), шаблон звонков (правка времени, добавление слота).
- README.md; Git в `main/`, ветка `main`, remote `https://github.com/viskarev2010-zxc/Widget-for-school123`, коммиты `06aa498` и `ba7f714`.

## Что в работе / не сделано
- Интеграция с `https://edu.gounn.ru/journal-app` (РГИС НОП, МАОУ Школа № 84): вход через ЕСИА, парсинг HTML по cookie, GET расписания текущей недели и сохранение в Room, оценки с фоновым обновлением каждые 15 мин, кнопка «Обновить расписание», отображение оценок в виджете.
- Требуемое в интеграции: timeout, retry с exponential backoff, обработка истечения сессии, кэш последних успешных данных.

## Принятые решения (и почему)
- KSP 2.3.16, а не 2.2.10-2.0.2 — совместимость с built-in Kotlin в AGP 9.
- Контекст Ollama 16384, а не 32768 — экономия памяти.
- WorkManager 15 мин, а не 10 — минимальный период PeriodicWork.
- `studentId` извлекается из href `/journal-app/u.(\d+)`, а не хардкодится.
- Сохранять все cookie (включая CSRF-TOKEN); для GET он в заголовке не нужен.
- Оценки «Н» не отображаются; при исправлении («испр. с 2») берётся только итоговая оценка.
- `Mark.date` хранится как epochDay; год вычисляется относительно текущего месяца (month > текущего → год−1).

## Известные ограничения
- Cookie системного браузера недоступны (изоляция Android).
- Сессия ЕСИА истекает — нужен ручной повторный вход.
- HTML и селекторы РГИС НОП могут измениться.
- С 09.2026 возможен переход на «Госуслуги Моя школа».
- `opencode.json` лежит в `Widget/` (вне `main/`) и в Git не коммитится.

## Открытые вопросы
- Как показывать оценки в виджете: сколько последних и как выбирать предмет.
- Нужен ли WebView-вход в приложении или внешний браузер с передачей cookie.
- Как обрабатывать несколько детей/аккаунтов.

## Последние изменения
- 2026-12-24 — созданы Room-слой, домен, виджет Glance, планировщик, UI Compose; добавлен README.md; запушено в GitHub.
- 2026-12-24 — создан MEMORY.md по итогам анализа проекта (helper).
