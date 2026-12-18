# Changelog

Формат — [Keep a Changelog](https://keepachangelog.com/ru/1.1.0/),
версии — [Semantic Versioning](https://semver.org/lang/ru/).

## [Unreleased]

<!-- новые изменения после 1.1.0 -->

## [1.1.0] - 2026-12-09

### Added
- Модуль `:core` — бизнес-логика на чистом Kotlin (суммы, валидация, нумерация счетов,
  НДС, контрольная сумма ИНН, CSV) с JVM-тестами.
- Диагностический отчёт для поддержки: `Настройки → Поддержка` (без персональных данных).
- JVM-тесты маппинга Entity ⇄ Domain (`MappersTest`, 6 кейсов).
- Логика списка заявок вынесена из `OrdersViewModel` в `OrdersQuery` и покрыта
  11 тестами (поиск, фильтр, 5 сортировок, счётчики).
- Инструментальные тесты Room/DAO на эмуляторе (`OrderDaoTest`, 7 тестов: каскады,
  статусы, номера счетов) + workflow `Android instrumented tests`.
- CI публикует факты о сборке аннотациями: количество JVM-тестов, сборка androidTest APK,
  размер/package/version/подпись APK и AAB.
- `scripts/ci-report-failure.sh` — причины падения сборки в аннотациях (для окружений,
  где логи job'ов недоступны).
- Сборка `./scripts/build-apk.sh` теперь прогоняет тесты `:app` и компилирует androidTest.
- Релиз по тегу: монотонный `versionCode` (от `main`), сверка тега с CHANGELOG,
  факты сборки в теле GitHub Release, защита от нулевых артефактов.
- Скрипты `setup-android-sdk.sh`, `build-apk.sh`, `generate-keystore.sh`,
  `preflight-check.sh`.
- CI: тесты `:core`, debug APK, проверка release-сборки с R8; релизный workflow по тегу.
- `AGENTS.md` — регламент отделов, SDLC, quality gates, правила для агентов.
- Документация: архитектура, сборка, тестирование, релиз, поддержка, безопасность, roadmap, тест-план.

### Changed
- Описание артефактов сборки перенесено из `dist/` в `docs/release/artifacts.md`
  (в git от каталога сборки остаётся только `.gitkeep`).
- `Formatters` перенесён в `:core` (`com.yamaster.manager.shared.util`), единая точка форматирования;
  добавлен `numberForCsv()` — числа в CSV без валюты и разделителей разрядов.
- Экспорт CSV переведён на общий `CsvBuilder` из `:core` (одинаковое экранирование и BOM).
- Числа в UI и документах используют обычный пробел вместо неразрывного (предсказуемый текст).
- Адрес API берётся из `BuildConfig.API_BASE_URL` (задаётся при сборке, не в коде).
- Версия и параметры сборки передаются через `BuildConfig` (`versionCode`, `versionName`,
  `API_BASE_URL`, `BUILD_TIMESTAMP`, `OFFLINE_ONLY`).
- Экран «О приложении» показывает фактическую версию сборки.
- `release` подписывается ключом из `keystore.properties`, при его отсутствии — debug-ключом
  с предупреждением (для CI-превью).

## [1.0.0] - 2026-12-09

### Added
- Первая версия Android-приложения «Ямастер»: заявки, форма в 3 шага, каталог 144 услуг,
  профили исполнителей, аналитика, настройки, QR-сканер, PDF-счёт, CSV-экспорт,
  бэкап JSON, напоминания (WorkManager), биометрия.
- Офлайн-хранение (Room), архитектура MVVM + Clean, Hilt, Compose Material 3
  с фирменной палитрой.
