# Ямастер — управление заявками (Android)

Нативное Android-приложение, переносящее бизнес-логику веб-приложения `index.html`
(заявки, каталог услуг, профили исполнителей, фотофиксация, счета) на Kotlin + Jetpack Compose.

* **minSdk** 30 (Android 11), **targetSdk** 35
* **UI**: Jetpack Compose + Material Design 3 (фирменные оранжевый/чёрный)
* **Архитектура**: MVVM + Clean Architecture (data / domain / presentation)
* **БД**: Room (офлайн-первый, единственный источник истины)
* **DI**: Hilt, **навигация**: Navigation Compose
* **Сеть**: Retrofit + OkHttp (задел под будущий API, работа не требуется)

---

## 1. Быстрый старт

```bash
# Вариант A — Android Studio
File → Open → выбрать папку yamaster → Sync → Run ▶

# Вариант B — командная строка (нужен JDK 17)
./gradlew :app:assembleDebug      # APK:  app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease    # AAB/APK: app/build/outputs/...
./gradlew :app:installDebug       # установить на подключённое устройство
```

Первый запуск скачивает зависимости Gradle (нужен интернет). Приложение после установки
работает полностью офлайн.

> Иконка приложения — адаптивная векторная (`res/mipmap-anydpi-v26`): фирменная
> монограмма «Я» в строительной каске, оранжевый знак на графитовом фоне. Отдельный
> одноцветный слой используется для тематических иконок Android 13+; launcher- и
> round-вариант подключены в манифесте. Для карточки приложения в Play Console по-прежнему
> понадобится отдельное маркетинговое изображение 512×512 PNG.

---

## 2. Что перенесено из веб-версии

| Веб-приложение (index.html) | Android-приложение |
|---|---|
| Заявка: `id, customerName, customerPhone, customerAddress, customerFloor, items, notes, status, photos, mkuInfo, paymentPurpose` | `Order` + `OrderEntity` (Room) |
| Статусы `new / in_progress / done / cancelled` | `enum class OrderStatus` |
| Позиции работ `{name, unit, quantity, price}` | `WorkItem` + `WorkItemEntity` |
| Фото работ (dataUrl) | `WorkPhoto` + JPEG во `filesDir/photos`, сжатие ≤ 150 КБ |
| Каталог: 144 услуги, 11 категорий | `assets/services.json` → таблица `services` при первом запуске |
| МКУ «УС» (8 объектов) и «УЗНТ» (3 объекта) | `assets/mku_objects.json` + `MkuRepository` |
| Профиль ООО «Ямастер» (ИНН/КПП/БИК/Р-С/банк) | `ProfileEntity`, профиль `default-ooo` создаётся автоматически |
| Номер счёта = число выполненных + 1 | `OrderRepositoryImpl.nextInvoiceNumber()` |
| Сумма заявки = Σ кол-во × цена | `Order.total`, пересчёт в реальном времени |

Данные каталога и объектов МКУ взяты **один в один** из HTML (распарсены из бандла).

---

## 3. Экраны

1. **Заявки** (`OrdersScreen`) — поиск по номеру/ФИО/адресу/телефону/работам, фильтр-чипы
   со счётчиками, сортировка (дата ↑↓, сумма ↑↓, статус), pull-to-refresh,
   swipe-to-delete с подтверждением, экспорт реестра в CSV, печать счёта в PDF.
2. **Форма заявки** (`OrderFormScreen`) — 3 шага с индикатором прогресса:
   * *Заказчик*: профиль исполнителя (ИП/ООО/ФЛ → поле «Назначение платежа»),
     чекбокс «МКУ», выбор УС/УЗНТ, аккордеон объектов с описанием и адресом,
     обычный заказчик — ФИО/телефон/адрес/этаж (маска телефона).
   * *Работы*: фильтр каталога по МКУ, выпадающий список услуг, автодополнение
     наименования (подстановка цены и единицы), ручное добавление,
     перетаскивание позиций (drag & drop), до 10 фото на позицию + просмотр на весь экран.
   * *Итог*: статус (при «Выполнена» показывается номер счёта), реквизиты исполнителя,
     данные заказчика, перечень работ, общая сумма, примечание, удаление.
3. **Каталог услуг** — поиск, фильтр по МКУ, добавление/редактирование/удаление,
   импорт из CSV и шаблон файла, сброс к стандартному каталогу.
4. **Профили компаний** — карточки с цветной рамкой по типу, полные реквизиты,
   «сделать активным» (активный попадает в PDF-счёт).
5. **Аналитика** — заявки/сумма/средний чек, распределение по статусам,
   динамика по 6 месяцам, топ-5 услуг.
6. **Настройки** — тема (системная/светлая/тёмная), валюта (₽/$/€), формат даты,
   вибрация, вход по биометрии, напоминания, экспорт/импорт JSON-бэкапа, размер фото.
7. **Сканирование QR** (CameraX + ML Kit) — открывает заявку по `yamaster://order/<id>`
   или `yamaster://invoice/<номер>`.

Дополнительно: ярлыки Android 11+ («Новая заявка», «Сканировать QR»), splash-экран,
ежедневные напоминания о незавершённых заявках (WorkManager), генерация QR-кода в счёте,
шаринг файлов через систему, автосохранение черновика при выходе из формы.

---

## 4. Структура

```
app/src/main/java/com/yamaster/manager/
├── YamasterApp.kt, MainActivity.kt      # Hilt, splash, тема, биометрия, deep links
├── core/
│   ├── util/     Formatters, ImageCompressor, InvoicePdfGenerator, CsvExporter,
│   │             QrCodeGenerator, FileShare, BackupManager, HapticHelper
│   ├── work/     ReminderWorker, ReminderScheduler, NotificationHelper
│   └── biometric/ BiometricLock
├── data/
│   ├── local/    AppDatabase (Room), entities, dao, Converters, PhotoStorage, prefs
│   ├── mappers/  entity ⇄ domain
│   ├── repository/ реализации репозиториев
│   ├── remote/   ApiService (Retrofit, будущая синхронизация)
│   └── seed/     DatabaseSeeder (каталог + профиль по умолчанию)
├── domain/
│   ├── model/    Order, WorkItem, WorkPhoto, ServiceItem, CompanyProfile, MkuObject, enum-ы
│   ├── repository/ интерфейсы репозиториев
│   └── usecase/  Orders, Catalog, Profiles, Analytics
├── di/           AppModule, DatabaseModule, RepositoryModule, NetworkModule
└── presentation/
    ├── theme/    Color (фирменная палитра), Theme, Type, Shape
    ├── navigation/ Routes, AppTab, MainScaffold, NavGraph
    ├── components/ AppCard, AppTopBar, StatusChip, FilterChipRow, AppDropdown,
    │              ReorderableList, PhotoComponents, ConfirmDialog …
    ├── orders/ orderform/ catalog/ profiles/ analytics/ settings/ qr/
```

---

## 5. База данных (Room, версия 1)

| Таблица | Назначение |
|---|---|
| `orders` | заявка (статус, заказчик, МКУ, номер и дата счёта, примечание) |
| `work_items` | позиции работ (FK → orders, `onDelete = CASCADE`) |
| `work_photos` | фото работ (FK → work_items, путь к файлу) |
| `services` | каталог услуг (144 позиции при первом запуске) |
| `profiles` | профили исполнителей (реквизиты для счёта) |

Схемы экспортируются в `app/schemas` при сборке (KSP-аргумент `room.schemaLocation`).

---

## 6. Фирменный стиль

```kotlin
Orange       = #F57C00   // основной
OrangeDeep   = #E65100
OrangeBright = #FF6D00
OrangeAccent = #FFAB00   // акцент
Black        = #1A1A1A   // вторичный / фон тёмной темы
LightGray    = #F5F5F5   // фон светлой темы
Success      = #43A047   Danger = #E53935
```

Радиусы 12–16 dp, elevation 2–8 dp, анимации переходов 300 мс, статусные чипы,
крупные тап-цели (≥ 44 dp), haptic feedback.

---

## 7. Что нужно доделать перед публикацией

1. Заменить иконку и добавить растровые `mipmap-*`, указать `applicationId` своего бренда.
2. В `data/remote/ApiService.kt` и `di/NetworkModule.kt` указать реальный `BASE_URL`
   (сейчас `https://api.yamaster.ru/v1/`) и, при необходимости, добавить `SyncWorker`.
3. Для релиза настроить подпись: заменить `signingConfig = signingConfigs.getByName("debug")`
   на release-конфигурацию в `app/build.gradle.kts`.
4. При появлении второй версии схемы Room добавить миграцию и убрать
   `fallbackToDestructiveMigration()`.
5. При необходимости — локализация (`res/values-*`), политики, описание в Play Console.
