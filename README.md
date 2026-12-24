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
- Оценки из дневника edu.gounn.ru (РГИС НОП): вход через ЕСИА в WebView, сохранение cookie, парсинг `?show=home` (jsoup), фоновое обновление WorkManager раз в 15 минут, показ последних оценок с подписью предмета в виджете.
- Синхронизация оценок: timeout, 3 попытки с exponential backoff, обработка истёкшей сессии, кэширование последних успешных данных в Room.

## Стек

- Kotlin, Jetpack Compose, Material 3
- Jetpack Glance 1.2.0 (`glance-appwidget`, `glance-material3`)
- Room 2.8.5 (SQLite) + KSP
- WorkManager 2.11.2
- AGP 9.5.3, Kotlin 2.2.10, minSdk 24, compileSdk 37
- Jsoup 1.24.1 (парсинг HTML дневника)
- Core library desugaring (`java.time` на API 24+)

## Структура

```
app/src/main/java/com/example/widget/
├─ MainActivity.kt
├─ data/        # Room: BellSlot, DaySchedule, Lesson, ScheduleDao, AppDatabase, шаблон звонков
├─ domain/      # ScheduleStatusCalculator — расчёт состояния для виджета
├─ glance/      # ScheduleWidget (GlanceAppWidget) и ScheduleWidgetReceiver
├─ sync/        # MarksRepository, DiaryParser, DiaryCookieStore, исключения
├─ ui/          # ScheduleScreen, MarksDialog, LoginActivity, диалоги урока и звонков
└─ worker/      # WidgetUpdateScheduler, MarksSyncScheduler и их воркеры/ресиверы
```

## Сборка

```bash
./gradlew assembleDebug
```

APK: `app/build/outputs/apk/debug/app-debug.apk`.
