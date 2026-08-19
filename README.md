# Rotate Suggestion

Android-приложение, которое показывает иконку для быстрого поворота экрана, когда автоповорот выключен.

**Версия:** 1.0 (versionCode: 1)  
**Пакет:** `com.rotate.suggestion`  
**Лицензия:** MIT

## Архитектура

Приложение состоит из двух foreground-сервисов, BroadcastReceiver и Accessibility Service:

1. **RotationMonitorService** — слушает акселерометр, отслеживает состояние автоповорота и решает, когда показать иконку
2. **OverlayService** — отображает floating-иконку поверх других приложений
3. **ServiceRestartReceiver** — восстанавливает сервисы после перезагрузки или разблокировки
4. **BlacklistAccessibilityService** — определяет текущее foreground-приложение для blacklist-функциональности

Поворот экрана работает через hidden API `SurfaceControl.setDisplayRotation` с fallback на `Settings.System`.

## Компоненты

Компоненты расположены в `app/src/main/java/com/rotate/suggestion/`:

| Файл | Назначение |
|------|------------|
| `MainActivity.kt` | Центральный UI: запуск/остановка сервисов, запросы разрешений, настройки внешнего вида overlay, языка и темы |
| `RotationMonitorService.kt` | Foreground-сервис: слушает акселерометр, отслеживает автоповорот, решает когда показать иконку |
| `OverlayService.kt` | Foreground-сервис: отображает floating-иконку поверх других приложений, обрабатывает нажатия |
| `SurfaceRotation.kt` | Поворот экрана: hidden API (`SurfaceControl`) с fallback на `Settings.System` |
| `AppStatus.kt` | Глобальный статус запущенных сервисов |
| `OverlayManager.kt` | Управление overlay-разрешением и запуск/остановка OverlayService |
| `RotationUtils.kt` | Утилиты чтения настроек системы (автоповорот, текущая ориентация) |
| `ServiceRestartReceiver.kt` | Восстановление сервисов после `BOOT_COMPLETED`, `USER_PRESENT`, или вручную |
| `BlacklistManager.kt` | Хранение и проверка blacklist в SharedPreferences: `getBlacklist`, `isInBlacklist`, `addToBlacklist`, `removeFromBlacklist`, `clearBlacklist` |
| `BlacklistActivity.kt` | UI выбора приложений для blacklist: RecyclerView + поиск по имени/package, отмена изменений |
| `BlacklistAccessibilityService.kt` | Определяет текущее foreground-приложение: `TYPE_WINDOW_STATE_CHANGED` + `TYPE_WINDOWS_CHANGED`, игнорирует системные пакеты |
| `LogUtil.kt` | Обёртка над `android.util.Log` — отключает d()/w() в release, e() всегда активен (TAG_PREFIX = "Rotate/") |
| `IgnoredPackages.kt` | 24 системных пакета для игнора в BlacklistAccessibilityService (системные UI, жесты, рекордеры и т.д.) |

## Технологический стек

| Параметр | Значение |
|----------|----------|
| Язык | Kotlin 100% |
| Min SDK | 34 (Android 14) |
| Target SDK | 36 (Android 15) |
| UI | Material 3, XML layouts (ViewBinding) |

## Зависимости

| Зависимость | Версия | Назначение |
|-------------|--------|------------|
| `androidx.core:core-ktx` | 1.15.0 | Kotlin extensions, ContextCompat |
| `androidx.appcompat:appcompat` | 1.7.0 | AppCompatActivity, AppCompat theming |
| `com.google.android.material:material` | 1.12.0 | MaterialCardView и другие компоненты |
| `androidx.constraintlayout:constraintlayout` | 2.2.1 | Layout engine |

## Разрешения

### Запрашиваются в UI (пользователь может выдать/не выдать)

| Разрешение | Зачем нужно |
|------------|-------------|
| `SYSTEM_ALERT_WINDOW` | Без этого разрешения невозможно показать overlay-иконку поверх других приложений — приложение не сможет выполнять свою основную функцию |
| `POST_NOTIFICATIONS` | Без этого разрешения система убьёт foreground-сервисы за отсутствие уведомления (Android 13+) |
| `WRITE_SETTINGS` | Без этого разрешения поворот экрана через `Settings.System` не сработает — нажатие на иконку не повернёт экран (кроме fallback через SurfaceControl) |
| `BIND_ACCESSIBILITY_SERVICE` | Без этого разрешения blacklist не будет работать — иконка показывалась бы во всех приложениях, включая заблокированные (например, лаунчеры) |

### Запрашиваются при установке (manifest-only)

| Разрешение | Зачем нужно |
|------------|-------------|
| `FOREGROUND_SERVICE` | Без этого разрешения Android 14+ убьёт сервисы при попытке запуска — приложение не запустится вообще |
| `FOREGROUND_SERVICE_SPECIAL_USE` | Без этого разрешения сервисы не запустятся на Android 14+ — сервис не попадает ни в одну стандартную категорию (музыка, навигация и т.д.) |
| `RECEIVE_BOOT_COMPLETED` | Без этого разрешения сервисы не запустятся после перезагрузки — пользователю придётся запускать их вручную после каждого включения телефона |
| `VIBRATE` | Без этого разрешения вибрация при нажатии на иконку не сработает — тихий нажим без обратной связи |
| `QUERY_ALL_PACKAGES` | Без этого разрешения BlacklistActivity увидит только часть установленных приложений — пользователь не сможет выбрать приложения для blacklist |
| `GET_TASKS` | Без этого разрешения определение foreground-приложения не будет работать — blacklist не сможет реагировать на смену приложений |
| `PACKAGE_USAGE_STATS` | Без этого разрешения определение foreground-приложения не будет работать — blacklist будет реагировать с задержкой или не будет работать вовсе |

### Требуется выдать по ADB

| Разрешение | Как выдать | Зачем нужно |
|------------|-----------|-------------|
| `WRITE_SETTINGS` | `adb shell appops set com.rotate.suggestion WRITE_SETTINGS allow` + `adb shell pm grant com.rotate.suggestion android.permission.WRITE_SETTINGS` | На некоторых устройствах (например Xiaomi/MIUI) разрешение не выдаётся через UI настроек |

## Установка

### Требования
- Java 17
- Android SDK 34+
- ADB (для установки на устройство)

### Сборка

```bash
# Windows PowerShell
.\gradlew.bat assembleDebug

# Linux/Mac
./gradlew assembleDebug
```

### Сборка с подписью (release)

В проекте используется `key.jks` (укажите свои параметры в `signingConfigs` в `app/build.gradle.kts`).

```bash
# Windows PowerShell
.\gradlew.bat assembleRelease

# Linux/Mac
./gradlew assembleRelease
```

Результат: `app/build/outputs/apk/release/app-release.apk`

### Установка на устройство

```bash
# Debug
adb install app/build/outputs/apk/debug/app-debug.apk

# Release
adb install app/build/outputs/apk/release/app-release.apk
```

## Настройки в приложении

В главном окне можно настроить:

**Внешний вид overlay:**
- **Цвет иконки и фона**: цветовой круг + слайдер смешивания (0–127 затемнение, 128–255 осветление)
- **Размер**: 16–64dp
- **Прозрачность**: 0–100%
- **Отступы внутри**: расстояние между краем овального фона и иконкой (0–48px)
- **Отступ от краёв**: расстояние от нижнего и левого/правого края экрана (0–120dp), по умолчанию 80dp
- **Длительность показа**: 0.5–4.0 сек
- **Стиль иконки**: 12 вариантов

**Прочее:**
- Язык: системный / английский / русский
- Тема: системная / светлая / тёмная
- Auto-start toggle
- Blacklist, battery optimization

## Настройка после установки

1. **Overlay Permission**:
    - Разрешите отображение поверх других приложений
    - Настройки → Приложения → Rotate Suggestion → Отображение поверх других приложений

2. **Battery Optimization** (рекомендуется отключить):
    - Настройки → Приложения → Rotate Suggestion → Батарея → Не оптимизировать

3. **WRITE_SETTINGS** (опционально, для Xiaomi/MIUI):
    - На некоторых устройствах разрешение выдаётся через ADB:
    - `adb shell appops set com.rotate.suggestion WRITE_SETTINGS allow`
    - `adb shell pm grant com.rotate.suggestion android.permission.WRITE_SETTINGS`

4. **Accessibility Service** (для Blacklist функциональности):
    - Настройки → Специальные возможности → Rotate Suggestion Blacklist
    - Включите Accessibility Service — он нужен для определения текущего foreground-приложения и скрытия иконки в black list приложениях

## Black List (Чёрный список)

### Назначение
Black list — список приложений, в которых иконка поворота показываться не будет. Например, в Nova Launcher (`com.teslacoilsw.launcher`) иконка не нужна, так как он сам управляет ориентацией.

### Как добавить приложение
1. Откройте настройки приложения (MainActivity)
2. Найдите раздел "Black List"
3. Нажмите кнопку "Указать" — откроется `BlacklistActivity` со списком всех установленных приложений
4. Отметьте нужные приложения чекбоксами (можно искать по имени или package name)
5. Нажмите "Done" для сохранения

Black list хранится в SharedPreferences. `BlacklistAccessibilityService` определяет foreground-приложение через accessibility events и скрывает иконку если пакет в blacklist.

Некоторые системные приложения перехватывают accessibility events между реальными приложениями — их список определён в `IgnoredPackages.kt` (24 пакета: системные UI, жестикуляции, экранные рекордеры, переводчики, лаунчеры и т.д.) и может быть дополнен при необходимости.

`BlacklistActivity` показывает все установленные приложения (отфильтровывает системные без launch intent), поддерживает поиск по имени и package name, отмену изменений через кнопку Cancel.

## Как работает

1. Запустите сервис через кнопку "Запустить сервис" в главном экране
2. Когда автоповорот выключен и устройство физически поворачивается, через 250мс debounce появляется полупрозрачная иконка
3. Если после поворота телефона ориентация экрана уже совпадает с физической ориентацией — иконка не показывается (или скрывается если уже отображалась)
4. Если ориентация не совпадает — иконка отображается настраиваемое время (по умолчанию 1.0 сек, диапазон 0.5–4.0 сек), в позиции BOTTOM или LEFT/RIGHT (зависит от ландшафта), с овальным фоном
5. Пока MainActivity активна — иконка остаётся видимой непрерывно в принудительном портретном режиме
6. Клик по иконке поворачивает экран в соответствии с физической ориентацией + вибрация (50ms)
7. Когда автоповорот включается, иконка автоматически скрывается
8. При screen off акселерометр отключается, overlay скрывается; при screen on — акселерометр перерегистрируется, overlay восстанавливается если нужно
9. `BlacklistAccessibilityService` слушает `TYPE_WINDOW_STATE_CHANGED` и `TYPE_WINDOWS_CHANGED`, игнорирует системные пакеты из `IgnoredPackages`, отсылает broadcast при смене foreground
10. SurfaceRotation поворачивает экран через hidden API `SurfaceControl.setDisplayRotation` (без разрешений) с маппингом `90→3, 270→1` (инверсия обязательна, иначе экран переворачивается зеркально) и fallback на `Settings.System.putInt` — если оба метода не удались, показывается Toast "Failed to rotate screen"
11. Notification ID 1 для OverlayService, ID 2 для RotationMonitorService, оба с иконкой `ic_lock_lock`

### Self-healing механизм

Сервис устойчив к убийству системой:
- **Screen on/off**: акселерометр полностью отключается при `SCREEN_OFF` и перерегистрируется при `SCREEN_ON`, overlay скрывается и восстанавливается
- **Boot recovery**: ServiceRestartReceiver восстанавливает оба сервиса после `BOOT_COMPLETED`, `USER_PRESENT` (разблокировка) и кастомного `RESTART_SERVICES`
- **START_STICKY**: система автоматически пересоздаёт сервисы после убийства
- **Rebind**: при повторном подключении сервисов listeners перерегистрируются
- **UPDATE_APPEARANCE**: OverlayService обновляет позицию и внешний вид при изменении настроек без пересоздания

## Структура проекта

```
app/src/main/
   ├── java/com/rotate/suggestion/
│   ├── MainActivity.kt                    # UI, запуск/остановка, настройки overlay, язык, тема, auto_start
│   ├── RotationMonitorService.kt          # Акселерометр, debounce 250мс, auto-rotate listener, screen on/off
│   ├── OverlayService.kt                  # Floating overlay (oval bg, force_portrait, UPDATE_APPEARANCE)
│   ├── SurfaceRotation.kt                 # SurfaceControl (90→3, 270→1 инверсия) + Settings.System fallback
│   ├── AppStatus.kt                       # Глобальный статус сервисов (monitorServiceRunning)
│   ├── OverlayManager.kt                  # Facade для overlay (isOverlayEnabled, show/hide)
│   ├── RotationUtils.kt                   # Утилиты настроек (isAutoRotateEnabled, getCurrentRotation)
│   ├── ServiceRestartReceiver.kt          # Автозапуск: BOOT_COMPLETED, USER_PRESENT, RESTART_SERVICES
│   ├── BlacklistManager.kt                # getBlacklist, isInBlacklist, addToBlacklist, removeFromBlacklist, clearBlacklist
│   ├── BlacklistActivity.kt               # UI blacklist: RecyclerView, поиск, отмена, сортировка по label
│   ├── BlacklistAccessibilityService.kt   # TYPE_WINDOW_STATE_CHANGED + TYPE_WINDOWS_CHANGED, broadcast foreground
│   ├── LogUtil.kt                         # Обёртка Log: d()/w() в debug, e() всегда, TAG_PREFIX = "Rotate/"
│   └── IgnoredPackages.kt               # 24 системных пакета для игнора (systemui, жесты, рекордеры, переводчики)
├── res/
│   ├── layout/
│   │   ├── activity_main.xml              # Главный экран
│   │   ├── overlay_view.xml               # Floating иконка
│   │   ├── dialog_color_picker.xml        # Выбор цвета
│   │   ├── dialog_icon_picker.xml         # Выбор стиля
│   │   ├── dialog_language_picker.xml     # Выбор языка
│   │   └── dialog_theme_picker.xml        # Выбор темы
│   ├── values/
│   │   ├── strings.xml                    # Строки (RU)
│   │   ├── colors.xml                     # Цвета темы
│   │   ├── themes.xml                     # Material3 темы
│   │   └── attrs.xml                      # Кастомные атрибуты
│   ├── values-en/
│   │   └── strings.xml                    # Строки (EN)
│   ├── values-night/
│   │   └── themes.xml                     # Night-вариант
│   ├── drawable/
│   │   ├── ic_rotate_1.xml - ic_rotate_12.xml  # Стили 1-12
│   │   ├── rotation_icon_bg.xml           # Фон overlay
│   │   ├── color_white.xml                # Белый цвет (color picker)
│   │   ├── dialog_bg_light.xml            # Фон светлых диалогов
│   │   ├── dialog_bg_dark.xml             # Фон тёмных диалогов
│   │   └── ic_launcher_regular.xml        # Launcher иконка
│   ├── xml/
│   │   └── blacklist_accessibility_service.xml  # Конфиг: TYPE_WINDOW_STATE_CHANGED + TYPE_WINDOWS_CHANGED, flagDefault, flagIncludeNotImportantViews, flagReportViewIds, feedbackAllMask, canRetrieveWindowContent
│   └── AndroidManifest.xml
```

## Логирование

Приложение использует `LogUtil` — `d()`/`w()` отключены в release, `e()` всегда активен. Для включения логов в release: `adb shell setprop log.tag.TagName V`.

| Тег | Компонент | Описание |
|-----|-----------|----------|
| `RotationMonitor` | `RotationMonitorService` | Состояние overlay, blacklist, screen on/off |
| `OverlayService` | `OverlayService` | Ошибки вибрации |
| `BlacklistA11y` | `BlacklistAccessibilityService` | Подключение, смена foreground-пакета, игнорируемые пакеты |
| `SurfaceRotation` | `SurfaceRotation` | Fallback поворота, ошибки |
| `MainActivity` | `MainActivity` | Запросы разрешений |

Основные логи: `Accessibility service connected`, `Foreground package changed: <pkg>`, `Foreground: <pkg>, In blacklist: true/false`, `SurfaceControl method failed` (ожидается, используется фоллбэк).

Просмотр: `adb logcat -s RotationMonitor OverlayService BlacklistA11y SurfaceRotation MainActivity *:S`

## Лицензия

MIT
