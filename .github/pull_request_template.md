## Что и зачем

<!-- Проблема пользователя → решение. Ссылка на задачу/дефект. -->

## Отдел и слой

- [ ] Product / Design
- [ ] Core (бизнес-логика, `android/core`)
- [ ] Mobile (`android/app`: UI, ViewModel, data)
- [ ] DevOps / CI (`scripts`, `.github/workflows`)
- [ ] Docs / Process (`AGENTS.md`, `docs/`)

## Проверки (см. AGENTS.md §7)

- [ ] `./gradlew :core:test`
- [ ] `./gradlew :app:testDebugUnitTest`
- [ ] `./gradlew :app:assembleDebug`
- [ ] `./scripts/preflight-check.sh`
- [ ] release собирается (`assembleRelease`/`bundleRelease`) — если затронут R8/зависимости
- [ ] ручной smoke затронутых сценариев (устройство/API)

## Риски и данные

- Затрагиваются персональные данные? нет / да → какие меры
- Нужна миграция Room? нет / да → версия и тест миграции
- Влияние на существующие данные пользователя: нет / описано

## Скриншоты / запись

<!-- Для UI-изменений обязательны, светлая и тёмная тема -->
