# 02. Сборка: локально, в контейнере и в CI

## 1. Требования

| Компонент | Версия | Примечание |
|---|---|---|
| JDK | 17 | Kotlin 2.0.21 / AGP 8.7.3; JDK 21 не проверялся |
| Android SDK | platform 35, build-tools 35.0.0 | ставится `scripts/setup-android-sdk.sh` |
| Gradle | 8.9 (wrapper) | скачивается автоматически |
| Сеть | `dl.google.com`, `repo.maven.apache.org`, `services.gradle.org` | для первого resolve зависимостей |
| ОЗУ | ≥ 2 ГБ свободных | `gradle.properties` настроен на 2 ГБ (serial GC, 1 воркер) |
| Диск | ≥ 6 ГБ | SDK + Gradle-кеш + build |

## 2. Первый запуск

```bash
./scripts/setup-android-sdk.sh                 # SDK в ~/tools/android-sdk, пишет android/local.properties
cd android
./gradlew :core:test                           # быстрый гейт: только JVM
./gradlew :app:assembleDebug                   # app/build/outputs/apk/debug/app-debug.apk
```

`local.properties` (путь к SDK) в git не коммитится — он машинно-специфичен.

## 3. Сборка APK одной командой

```bash
./scripts/build-apk.sh                  # debug APK + :core:test → dist/
./scripts/build-apk.sh --release        # release APK (+AAB если включён bundleRelease)
./scripts/build-apk.sh --release --signed   # с ключом из android/keystore.properties
```

Скрипт: проверяет JDK, при необходимости скачивает SDK, запускает тесты, собирает,
копирует в `dist/`, считает `sha256`, проверяет подпись через `apksigner`.

Переменные: `VERSION_CODE`, `VERSION_NAME`, `TOOLS_DIR`.

## 4. Параметры сборки (без правки кода)

```bash
cd android
./gradlew :app:assembleRelease \
  -PversionCode=42 \
  -PversionName=1.2.0 \
  -PapiBaseUrl=https://api.example.ru/v1/ \
  -PbuildTimestamp=$(date -u +%Y-%m-%dT%H:%M:%SZ)
```

Значения попадают в `BuildConfig`:

| Поле | Использование |
|---|---|
| `VERSION_NAME`, `VERSION_CODE` | экран «О приложении», диагностика |
| `BUILD_TIMESTAMP` | трассировка сборки в отчёте поддержки |
| `API_BASE_URL` | Retrofit (задел под синхронизацию) |
| `OFFLINE_ONLY` | текущая политика: сеть не используется для бизнес-данных |

## 5. Типы сборок

| Тип | applicationId | Minify | Подпись | Назначение |
|---|---|---|---|---|
| `debug` | `com.yamaster.manager.debug` | нет | debug | разработка; ставится рядом с релизом |
| `release` | `com.yamaster.manager` | R8 + shrink | release-ключ, иначе debug | Google Play / раздача |
| `benchmark` | `com.yamaster.manager` | R8 | debug | замеры производительности |

Debug-сборка ставится параллельно с релизной (суффикс `.debug`) — удобно сравнивать поведение.

## 6. CI (GitHub Actions)

### `android-ci.yml`

| Job | Что делает | Когда |
|---|---|---|
| `core-tests` | `:core:test`, публикует отчёт | каждый push/PR |
| `build-debug` | `:app:testDebugUnitTest` + `assembleDebug` + `lintDebug`, отдаёт APK-артефакт (30 дней) | после `core-tests` |
| `build-release-unsigned` | `assembleRelease` + `bundleRelease` (проверка R8) | PR и `main` |

Кеш Gradle — `gradle/actions/setup-gradle@v4`; отменяет предыдущие прогоны по ветке
(`concurrency`), чтобы не жечь минуты.

### `android-release.yml`

Триггер: тег `v*.*.*` или ручной запуск с указанием версии.

Шаги: версия из тега → восстановление keystore из секретов → тесты → `assembleRelease` +
`bundleRelease` → `apksigner verify` → переименование → `sha256` → артефакты (90 дней)
→ GitHub Release.

**Секреты:** `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`,
`SIGNING_KEY_PASSWORD`. Без них подпись будет debug-ключом (годится для теста, не для Play).

### Как передать keystore в CI

```bash
base64 -w0 android/yamaster-release.jks   # → секрет SIGNING_KEYSTORE_BASE64
```

## 7. Офлайн-сборка (закрытый контур)

Если нет доступа к `dl.google.com` / Maven Central / services.gradle.org, полная сборка
невозможна. Варианты:

1. **Предпрогретый кеш.** На машине с сетью выполнить:
   ```bash
   cd android && ./gradlew --no-daemon :app:assembleDebug
   tar czf gradle-cache.tgz -C ~ .gradle   # ~/.gradle: caches + wrapper dists
   ```
   Перенести архив в контур, распаковать, собирать с `--offline`.
2. **Локальный Maven-прокси** (Nexus/Artifactory) + `--offline` после первого resolve.
3. **Зеркало SDK**: `ANDROID_HOME` указывает на заранее подготовленный SDK (platform 35,
   build-tools 35.0.0, platform-tools).

Команда офлайн-сборки:

```bash
cd android && ./gradlew --offline :core:test :app:assembleDebug
```

Если зависимости не в кеше — сборка упадёт с `No cached version available`. Это не дефект
кода: агент обязан зафиксировать ограничение окружения в отчёте и **не** выдавать
«сборка успешна» без реального артефакта.

## 8. Частые проблемы

| Симптом | Причина | Решение |
|---|---|---|
| `SDK location not found` | нет `local.properties` | `./scripts/setup-android-sdk.sh` |
| `Unsupported class file major version` | JDK ≠ 17 | переключить `JAVA_HOME` на 17 |
| `Could not resolve com.android.tools.build:gradle` | нет сети/кеша | см. §7 |
| OOM `Java heap space` | мало памяти | не поднимать `workers.max`; закрыть процессы |
| `Room schema ... not found` | не собран KSP | `./gradlew :app:kspDebugKotlin` затем сборка |
| `Duplicate class ...` | конфликт зависимостей | `./gradlew :app:dependencies` и выровнять через BOM/catalog |
| Долгая первая сборка (2–3 мин) | скачивание зависимостей + R8 | норма, кеш ускоряет повторные |
