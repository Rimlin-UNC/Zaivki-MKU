# Заявки МКУ / Ямастер

Android-приложение для оформления и учёта заявок на строительно-монтажные работы
по объектам МКУ: каталог из 144 услуг, фотофиксация, PDF-счёт с QR, CSV-реестры,
аналитика. Работает **полностью офлайн** (Room), сеть — задел под будущую синхронизацию.

| | |
|---|---|
| Платформа | Android 11+ (minSdk 30), targetSdk 35 |
| Стек | Kotlin 2.0.21, Jetpack Compose (Material 3), Hilt, Room, WorkManager, CameraX, ML Kit, ZXing |
| Сборка | Gradle 8.9, AGP 8.7.3, JDK 17 |
| Артефакты | APK (debug/release), AAB для Google Play |
| Процесс | [AGENTS.md](./AGENTS.md) — операционная модель «компании» |

## Быстрый старт

```bash
./scripts/setup-android-sdk.sh     # один раз: JDK 17 + Android SDK 35
./scripts/preflight-check.sh       # состояние репозитория и проверки
./scripts/build-apk.sh             # debug APK + 36 тестов → dist/yamaster-1.1.0-debug.apk
./scripts/build-apk.sh --release   # release APK/AAB (R8), подпись — ключ или debug
```

Текущая версия: **1.1.0** (см. [docs/release/CHANGELOG.md](./docs/release/CHANGELOG.md)).
Готовая сборка: [Releases → v1.1.0](https://github.com/Rimlin-UNC/Zaivki-MKU/releases/tag/v1.1.0)
— `yamaster-1.1.0.apk` (26 МБ, Android 11+), `yamaster-1.1.0.aab` для Google Play,
`SHA256SUMS.txt`. Debug-сборки — в артефактах CI.

Или вручную:

```bash
cd android
./gradlew :core:test                 # бизнес-логика (быстро, без SDK-эмулятора)
./gradlew :app:assembleDebug         # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease       # APK + app/build/outputs/bundle/release/*.aab
./gradlew :app:installDebug          # установить на подключённое устройство
```

## Что уже работает

- **Заявки** — список, поиск, фильтры по статусам, сортировка, swipe-to-delete,
  экспорт реестра в CSV, pull-to-refresh, напоминания о незавершённых (WorkManager).
- **Форма заявки в 3 шага** — заказчик (обычный или объект МКУ: 8 объектов «УС»,
  3 объекта «УЗНТ»), работы (каталог 144 услуги, автоподстановка цены, drag & drop,
  до 10 фото на позицию), итог (статус, реквизиты, сумма, счёт).
- **Счёт** — номер присваивается при статусе «Выполнена» (0001, 0002, …),
  PDF А4 с фирменной шапкой, таблицей работ, итогом и QR-кодом на заявку.
- **Каталог услуг** — поиск, фильтр по МКУ, CRUD, импорт CSV из Excel, сброс к стандарту.
- **Профили исполнителей** — ООО / ИП / самозанятый / физлицо, полные банковские реквизиты.
- **Аналитика** — заявки, суммы, средний чек, динамика по 6 месяцам, топ-5 услуг.
- **Настройки** — тема, валюта, формат даты, вибрация, биометрия, напоминания,
  бэкап/восстановление JSON, отчёт для поддержки (`Настройки → Поддержка`).
- **QR-сканер** (CameraX + ML Kit) — открывает заявку по `yamaster://invoice/0007`.

## Структура

```
android/
├── app/    Android-приложение (Compose UI, Hilt, Room) — слой presentation/data/domain
└── core/   общая бизнес-логика на чистом Kotlin + JVM-тесты (суммы, валидация, НДС, CSV)
legacy/web/ архив веб-прототипа (источник бизнес-логики, заморожен)
docs/       архитектура, сборка, тесты, релиз, поддержка, безопасность, roadmap
scripts/    setup-android-sdk, build-apk, generate-keystore, preflight-check
dist/       готовые APK/AAB и SHA256SUMS.txt (в git не коммитятся)
```

## Документация

- [AGENTS.md](./AGENTS.md) — регламент: отделы, SDLC, quality gates, правила для агентов
- [docs/01-architecture.md](./docs/01-architecture.md) — архитектура и инварианты данных
- [docs/02-build-local-and-ci.md](./docs/02-build-local-and-ci.md) — сборка локально и в CI
- [docs/03-quality-and-testing.md](./docs/03-quality-and-testing.md) — тесты и гейты
- [docs/04-release-runbook.md](./docs/04-release-runbook.md) — релиз APK/AAB по шагам
- [docs/05-support-and-incidents.md](./docs/05-support-and-incidents.md) — поддержка и инциденты
- [docs/06-security-and-compliance.md](./docs/06-security-and-compliance.md) — ИБ и 152-ФЗ
- [docs/07-roadmap.md](./docs/07-roadmap.md) — план развития
- [docs/qa/test-plan.md](./docs/qa/test-plan.md) — матрица устройств и сценариев
- [docs/release/artifacts.md](./docs/release/artifacts.md) — что лежит в `dist/` и откуда скачать APK

## Требования Google Play

- `targetSdk` 35, AAB для публикации, `versionCode` уникален и монотонно растёт.
- Политика конфиденциальности обязательна (обрабатываются ФИО, телефон, адрес, фото).
- Ключ подписи хранится в менеджере секретов; потеря ключа = невозможность обновлений.
