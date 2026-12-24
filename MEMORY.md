# MEMORY.md — краткая выжимка о проекте Widget

## Состояние на 2026-12-24
Готовы: Room, домен, виджет, планировщик, UI расписания и интеграция оценок с edu.gounn.ru (вход ЕСИА, парсинг, фоновое обновление, показ в виджете). Сборка `assembleDebug` успешна.

## Стек
AGP 9.5.3, Gradle 9.6.0, Kotlin 2.2.10, minSdk 24, compileSdk 37, KSP 2.3.16 (2.2.10-2.0.2 несовместим с built-in Kotlin в AGP 9), Glance 1.2.0, Room 2.8.5, WorkManager 2.11.2, material-icons-core, Jsoup 1.24.1, desugar_jdk_libs 2.1.5 (isCoreLibraryDesugaringEnabled = true).

## Структура пакетов
- `data` — BellSlot, DaySchedule, Lesson, Mark, ScheduleDao, MarkDao, AppDatabase (v2, миграция 1→2), ScheduleDefaults.
- `domain` — ScheduleStatusCalculator (4 состояния).
- `glance` — ScheduleWidget, ScheduleWidgetReceiver.
- `sync` — DiaryCookieStore, DiaryParser, MarksRepository, SessionExpiredException, HttpException.
- `worker` — WidgetUpdateScheduler, WidgetUpdateWorker, WidgetUpdateReceiver, BootReceiver, MarksSyncScheduler, MarksSyncWorker.
- `ui` — ScheduleScreen, LessonEditDialog, BellSlotsDialog, TimeValidation, MarksDialog, LoginActivity, MainActivity.

## Что уже реализовано
- Room-расписание: BellSlot, DaySchedule (isDayOff), Lesson; DAO с Flow и CRUD; шаблон 7 уроков (08:30–09:15 … 14:10–14:55).
- Домен: LessonInProgress, Break, NoLessonsToday, LessonsFinished.
- Виджет 4×2 Material You (GlanceTheme, 24dp, LinearProgressIndicator, клик → MainActivity) + последние 2 оценки с подписью предмета.
- Планировщик виджета: AlarmManager на следующую минуту + fallback, периодический WorkManager 15 мин, BootReceiver.
- UI расписания: TopAppBar «Расписание» + «Оценки» + «Звонки», чипсы Пн–Вс, Switch «Уроков нет», карточки уроков, FAB; любое изменение → updateAll + scheduleNext.
- Интеграция оценок edu.gounn.ru (`https://edu.gounn.ru/?show=home`): вход через ЕСИА в WebView (LoginActivity), сохранение всех cookie из CookieManager (DiaryCookieStore); парсинг ul.ej-accordions jsoup (DiaryParser); исправления — только итоговая оценка, comment = «испр. с N»; «Н» пропускается; дата → epochDay с годом относительно текущего месяца.
- Синхронизация оценок (MarksRepository): cookie в заголовке, timeout 15s, до 3 попыток exponential backoff (1/2/4 с), 5xx → HttpException, captcha/«Сервис недоступен» → 503, отсутствие `.navigation-top-item__label`/форма логина/ЕСИА → SessionExpiredException; замена marks в Room только при успехе (кэш последних данных); последнее время синхронизации и ошибка в SharedPreferences.
- Фоновое обновление оценок: MarksSyncScheduler (PeriodicWork 15 мин + syncNow, сеть, backoff), MarksSyncWorker (успех → updateAll виджета); запуск из ScheduleScreen и onEnabled виджета.
- MarksDialog: список оценок, дата, комментарий, время последнего обновления, кнопки «Войти через Госуслуги», «Обновить», «Закрыть».
- README.md, MEMORY.md; Git в `main/`, remote Widget-for-school123.

## Что в работе / не сделано
- Нет автоматической проверки сессии при показе диалога (проверяется при запросе).
- Нет выхода/смены аккаунта (cookie можно только перезаписать повторным входом).

## Принятые решения (и почему)
- Только оценки интегрируются с дневником; расписание остаётся ручным.
- KSP 2.3.16, а не 2.2.10-2.0.2 — совместимость с built-in Kotlin в AGP 9.
- WorkManager 15 мин — минимальный период PeriodicWork.
- Контекст Ollama 16384 — экономия памяти.
- Jsoup для парсинга HTML — надёжнее регулярных выражений.
- Сохранять все cookie строкой из CookieManager; studentId в URL не нужен.
- «Н» пропускается; при исправлении («испр. с 2») берётся только итоговая оценка.
- Mark.date — epochDay; год: month > текущего → год−1.
- Оценки в Room заменяются только при успешном парсинге — кэш сохраняется при ошибках.

## Известные ограничения
- Cookie системного браузера недоступны (изоляция Android) — вход только в WebView приложения.
- Сессия ЕСИА истекает — нужен ручной повторный вход через «Войти через Госуслуги».
- HTML и селекторы edu.gounn.ru могут измениться.
- С 09.2026 возможен переход на «Госуслуги Моя школа».
- `opencode.json` лежит в `Widget/` (вне `main/`) и в Git не коммитится.

## Открытые вопросы
- Нужно ли скрывать/удалять старые оценки (сейчас хранится вся история из дневника).
- Нужен ли выбор количества оценок в виджете (сейчас последние 2).

## Последние изменения
- 2026-12-24 — созданы Room, домен, виджет, планировщик, UI, README, MEMORY.md; запушено в GitHub.
- 2026-12-24 — реализована интеграция оценок edu.gounn.ru: Mark/MarkDao, AppDatabase v2 + миграция, sync-слой, WebView-вход, MarksSyncWorker, MarksDialog, показ оценок в виджете.
- 2026-12-24 — добавлен баннер ошибки/истёкшей сессии в MarksDialog (errorContainer) и unit-тесты DiaryParserTest (парсинг, «Н», исправления, год, сессия, captcha).
