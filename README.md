# Schedule Widget

Android-приложение для ведения школьного расписания с домашним виджетом на Jetpack Glance.

## Возможности

- Расписание уроков по дням недели (Пн–Вс) с выбором текущего дня при запуске.
- Шаблон звонков на 7 уроков (заполняется автоматически при первом запуске), редактирование времени и добавление новых слотов.
- Добавление, редактирование и удаление уроков; при добавлении номер урока и время подставляются из шаблона звонков.
- Режим «Уроков нет» для выходного или отменённых занятий.
- Виджет 4×3 (растягиваемый) в стиле Material You: чёрный фон в белую точку, тёмные карточки, кольцо прогресса:
  - текущий урок, прогресс-бар, оставшееся время и следующий урок;
  - перемена с обратным отсчётом до следующего урока;
  - статусы «Сегодня уроков нет» и «Уроки закончились»;
  - клик по виджету открывает приложение.
- Автоматическое обновление виджета: точный AlarmManager-таймер на следующую минуту, WorkManager-задача и периодическая страховка раз в 15 минут; перепланирование после перезагрузки устройства.
- Мгновенная синхронизация виджета при любом изменении расписания.
- Оценки из дневника edu.gounn.ru (РГИС НОП): вход через ЕСИА в WebView, сохранение cookie в `EncryptedSharedPreferences`, парсинг `?show=home` (jsoup), фоновое обновление WorkManager раз в 15 минут, показ последних оценок с подписью предмета в виджете.
- Синхронизация оценок: timeout, 3 попытки с exponential backoff, обработка истёкшей сессии, кэширование последних успешных данных в Room.

## Безопасность и качество кода

- Cookie ЕСИА хранятся в `EncryptedSharedPreferences` (`diary_secure_prefs`, ключ в Android Keystore); старые cookie из открытого `diary_prefs` переносятся при первом обращении и удаляются оттуда.
- `diary_prefs.xml`, `diary_secure_prefs.xml` и `schedule.db` (включая `-shm`/`-wal`) исключены из облачного бэкапа и переноса на новое устройство (`backup_rules.xml`, `data_extraction_rules.xml`).
- Общие константы: `DiaryContract` (URL), `PrefsKeys` (имена prefs и ключи), `WorkConstants` (unique names, 15 мин, backoff 30 с), `TimeUtils` (парсинг/формат `HH:mm`), `ScheduleRefresh` (обновление виджета и уведомления).
- `CancellationException` в воркерах и репозитории пробрасывается (не превращается в `retry`); ошибки фоновых обновлений логируются через `Log.w` без cookie и персональных данных.
- Длинные функции разбиты на приватные composable/helper'ы (`ScheduleContent`, `CurrentLessonSection`, `BreakSection`, `loadWidgetData`, `DiaryHttpClient`, `DiarySyncState`).
- Удалён неиспользуемый код: drawable `bg_dots.xml`, `dot_pattern.xml`, `circle_progress_bg.xml`, неиспользуемые DAO-методы, лишний импорт и зависимости `ui-tooling-preview`, `lifecycle-runtime-ktx`.
- Unit-тесты (41): `ScheduleStatusCalculatorTest` (4 состояния, выходной, пустой список, границы урока, некорректное время), `DiaryParserTest` (включая пустой HTML, отсутствие аккордеонов, некорректные даты, fallback без `<b>`), `NextLessonNotificationTest` (пустой список, некорректное время, ровно начало урока), `TimeValidationTest`, `ArcBitmapTest`, `DotsBackgroundTest`, `WidgetUpdateSchedulerTest`.

## Стек

- Kotlin, Jetpack Compose, Material 3
- Jetpack Glance 1.2.0 (`glance-appwidget`, `glance-material3`)
- Room 2.8.5 (SQLite) + KSP
- WorkManager 2.11.2
- AGP 9.5.3, Kotlin 2.2.10, minSdk 24, compileSdk 37
- Jsoup 1.24.1 (парсинг HTML дневника)
- security-crypto 1.1.0-alpha06 (`EncryptedSharedPreferences` для cookie ЕСИА)
- Core library desugaring (`java.time` на API 24+)

## Структура

```
app/src/main/java/com/example/widget/
├─ MainActivity.kt
├─ data/        # Room: BellSlot, DaySchedule, Lesson, ScheduleDao, AppDatabase, шаблон звонков, PrefsKeys
├─ domain/      # ScheduleStatusCalculator — расчёт состояния для виджета
├─ glance/      # ScheduleWidget (GlanceAppWidget) и ScheduleWidgetReceiver
├─ sync/        # MarksRepository, DiaryHttpClient, DiarySyncState, DiaryContract, DiaryParser, DiaryCookieStore, исключения
├─ ui/          # ScheduleScreen, MarksDialog, LoginActivity, диалоги урока и звонков, TimeValidation
├─ util/        # ArcBitmap, DotsBackground (Bitmap + LruCache), TimeUtils (HH:mm)
└─ worker/      # WidgetUpdateScheduler, MarksSyncScheduler, ScheduleRefresh, WorkConstants, воркеры/ресиверы, NextLessonNotification
```

## Сборка

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.

Юнит-тесты (JUnit + Robolectric для `Bitmap`/`Canvas`):

```bash
./gradlew testDebugUnitTest
```

## Виджет: дизайн

- **Фон**: чёрный `#0D0D0D` с редкими белыми точками (плитка 8dp, точка 2dp, белый alpha ≈ 0.15) и скруглёнными углами 16dp. В RemoteViews XML-фон не отображался, поэтому он рендерится в `Bitmap` через `Canvas` (`util/DotsBackground.kt`) и передаётся как `ImageProvider(bitmap)`; `Bitmap` кэшируется в `LruCache` по размеру виджета (dp из `AppWidgetManager.getAppWidgetOptions`) и плотности экрана.
- **Скругление фона**: `Canvas.drawRoundRect`/`Path.addRoundRect` с радиусом 16dp + `clipPath` (точки не выходят за скруглённый контур, углы прозрачные) — работает на всех API от `minSdk 24`; `GlanceModifier.cornerRadius` доступен только с API 31+.
- **Карточки**: овальные, `rounded_card.xml` — rectangle `#1A1A1A`, `corners radius="24dp"`; используются для верхней карточки статуса и нижней карточки оценок.
- **Кольцо прогресса**: `Canvas.drawCircle` (трек) + `Canvas.drawArc` от −90°, `Paint.Cap.ROUND`, `ANTI_ALIAS_FLAG` → `Bitmap` → `ImageProvider(bitmap)` (`util/ArcBitmap.kt`); результат кэшируется в `LruCache` по размеру, проценту, толщине и цветам; цвета: трек `#333333`, прогресс `#4CAF50`.
- **Оценки**: показываются 6 последних (`getLatest(6)`) без фильтра по дате; `LazyColumn` (вертикальная прокрутка) внутри нижней карточки; строка вида «География — 3 · 22.12» с кругом `circle_bg.xml` (oval `#2A2A2A`).
- **Прокрутка**: в Glance горизонтальной прокрутки (`LazyRow`) нет, а горизонтальный свайп на рабочем столе зарезервирован системой, поэтому список оценок прокручивается только вертикально (`LazyColumn`); верхняя карточка урока остаётся фиксированной.
- **Дата выставления**: `DiaryParser` берёт дату из скобок в `?show=home` (например `(22.12)`) и трактует её как дату выставления — это приближение (фактически дата урока/записи). Точная дата выставления есть в дневнике `/journal-app/u.{studentId}/week.0` в `i.item-mark-info[date="2026-12-22"]`; парсинг дневника пока не добавлен. Если нужна точность — вернуть загрузку недели дневника и сопоставление по предмету/оценке/дате.
- **Размер**: 4×3 (`schedule_widget_info.xml`: `minWidth 250dp`, `minHeight 180dp`, `targetCellWidth 4`, `targetCellHeight 3`, `minResizeWidth 180dp`, `minResizeHeight 110dp`) — 4×2 не вмещает две карточки; при 4×3 список оценок прокручивается.
- **Ограничение**: Glance не поддерживает `Canvas`, поэтому кольцо и фон рисуются заранее в `Bitmap`, а не как Compose-элементы.
- **Ограничение**: `GlanceModifier.cornerRadius` работает только на API 31+, поэтому скругления сделаны через Shape Drawable (`minSdk = 24`).

## Уведомление на экране блокировки

- Текст: «Следующий урок: [предмет] в [время]» (например, «Следующий урок: Математика в 10:00»); заголовок «Расписание». Метка времени скрыта (`setShowWhen(false)`), поэтому «Сейчас» на экране блокировки не показывается.
- Реализация: `worker/NextLessonNotification.kt` — `NotificationCompat.Builder`, `setVisibility(VISIBILITY_PUBLIC)`, `setOngoing(true)` (не смахивается), `setOnlyAlertOnce(true)`, `setSilent(true)`, `setSound(null)`, `setVibrate(null)`, `setDefaults(0)`, `setShowWhen(false)`, `PRIORITY_LOW`, клик открывает `MainActivity`. Обновление идёт с тем же `NOTIFICATION_ID = 2001`, поэтому не создаёт новое уведомление и не издаёт звук повторно.
- Канал: `next_lesson_channel_v2`, `IMPORTANCE_LOW` (без звука/вибрации), `setSound(null, null)`, `enableVibration(false)`, `setShowBadge(false)`, `lockscreenVisibility = PUBLIC`. Версия `_v2` и удаление старого `next_lesson_channel` нужны, чтобы сбросить настройки канала, созданного ранее со звуком/вибрацией: на Android 8.0+ свойства канала после создания не меняются.
- Обновление: вызывается в `WidgetUpdateWorker.doWork()` (в `finally`, каждую минуту через AlarmManager), `MarksSyncWorker` после успешного синка оценок, а также в `ScheduleScreen` при изменении расписания и ручном обновлении.
- Если следующего урока нет (выходной, все уроки прошли/начались) — уведомление скрывается (`cancel`).
- Android 13+: `POST_NOTIFICATIONS` объявлен в манифесте и запрашивается один раз при первом запуске (`ScheduleScreen`, флаг в `notification_prefs`).
- **Ограничения**: Android не поддерживает виджеты на экране блокировки — используется только уведомление. Некоторые производители (Xiaomi/Samsung) требуют включить «Показывать на экране блокировки» в настройках приложения, а также «Показывать все уведомления на экране блокировки» в системных настройках.

## Обновление виджета

- **Расписание обновляется без интернета**: расписание хранится локально в Room, `WidgetUpdateScheduler` ставит AlarmManager-будильник на начало следующей минуты и периодический `WorkManager`-запрос `schedule_widget_periodic_update` (15 мин) **без сетевых ограничений** (`NetworkType.NOT_REQUIRED`); разовый воркер `schedule_widget_one_time_update` тоже без сети.
- **Оценки обновляются только с сетью**: `MarksSyncScheduler` (`marks_sync_periodic`, `marks_sync_now`) имеет `NetworkType.CONNECTED`; это отдельные unique names и не влияет на расписание.
- `WidgetUpdateReceiver` при срабатывании будильника сразу перепланирует следующий будильник (`scheduleNext`) и ставит разовое обновление; `WidgetUpdateWorker` перепланирует будильник в `finally` даже при ошибке.
- **Ограничение Doze**: в режиме сна `setExactAndAllowWhileIdle`/`setAndAllowWhileIdle` срабатывает не чаще примерно раза в 9 минут; без разрешения «Будильники и напоминания» (Android 12+) используется неточный `setAndAllowWhileIdle`. Это ограничение системы, а не сети.
- Ручная проверка офлайна:
  1. Включить авиарежим.
  2. Добавить виджет на главный экран.
  3. Дождаться смены урока (или перевести время вручную) — виджет должен обновиться.
  4. `adb shell dumpsys activity service WorkManager` — задача `schedule_widget_periodic_update` / `schedule_widget_one_time_update` без сетевого ограничения.
  5. Включить интернет — оценки синхронизируются, расписание продолжает обновляться.

## Ручной чек-лист проверки виджета

1. Установить APK: `adb install -r app/build/outputs/apk/debug/app-debug.apk` (данные сохраняются).
2. Добавить виджет на главный экран.
3. Проверить фон: чёрный с белыми точками (не сплошной).
4. Проверить овальную карточку текущего урока: название, «осталось N мин», следующий урок.
5. Проверить кольцо прогресса справа: зелёная дуга, 100% — полная окружность, 50% — половина.
6. Проверить нижнюю карточку оценок: 6 последних оценок (без фильтра по дате), круг с оценкой, строка «Предмет — оценка · дд.мм»; список прокручивается вертикально.
7. Проверить состояния: «Перемена», «Уроков нет», «Уроки закончились».
8. Проверить `sessionExpired` → текст «Требуется вход».
9. Проверить, что виджет обновляется при смене урока (AlarmManager) и после синка оценок (`MarksSyncWorker`).
10. Заблокировать экран — должно быть видно уведомление «Следующий урок: [предмет] в [время]» без метки «Сейчас» (нужно разрешить уведомления и показ на экране блокировки).
11. Дождаться смены урока/перемены — текст уведомления обновляется без звука/вибрации; после последнего урока уведомление исчезает.
