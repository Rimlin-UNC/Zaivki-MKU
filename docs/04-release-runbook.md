# 04. Release runbook (APK/AAB)

> Роли: **Release Manager** (QA) + **DevOps** + **Product**. Решение Go/No-Go — за
> Release Manager. Один релиз = один тег = один набор артефактов.

## 1. Подготовка версии

```bash
git checkout main && git pull
git checkout -b release/1.1.0

# Версия задаётся тегом и параметрами сборки; в коде ничего не хардкодим.
VERSION=1.1.0
```

Обновить `docs/release/CHANGELOG.md`:

```markdown
## [1.1.0] - 2026-12-09
### Added
- отчёт для поддержки на экране настроек
### Fixed
- номер счёта не сбрасывается при отмене заявки
```

## 2. Гейты перед сборкой

```bash
./scripts/preflight-check.sh          # G6: файлы, секреты, версии, схемы, размеры
cd android
./gradlew :core:test                  # G1
./gradlew :app:testDebugUnitTest      # G2
./gradlew :app:lintDebug              # G5 (отчёт)
```

Все гейты зелёные → продолжаем. Любой красный → стоп, фикс, повтор.

## 3. Ключ подписи (один раз на проект)

```bash
./scripts/generate-keystore.sh "ООО Ямастер" "release@yamaster.ru"
# → android/yamaster-release.jks + android/keystore.properties (600, в git не попадают)
```

Обязательно: резервная копия ключа в менеджере секретов + запись в `docs/06-...` §7
(кто владелец, где копия). Потеря ключа = невозможность обновлять приложение в Play.

CI-секреты: `SIGNING_KEYSTORE_BASE64`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS`,
`SIGNING_KEY_PASSWORD`.

## 4. Smoke-тест (G7, 12 шагов, реальное устройство)

| # | Шаг | Ожидание |
|---|---|---|
| 1 | Установка APK «поверх» прошлой версии | данные и настройки сохранились |
| 2 | Запуск в авиарежиме | работает, нет ошибок сети |
| 3 | Новая заявка: заказчик ФИО/телефон/адрес | маска телефона, валидация |
| 4 | Заявка на объект МКУ (УС) | список объектов, адрес подставляется |
| 5 | Добавить 2 работы из каталога | цена/ед. подставляются, сумма верна |
| 6 | 3 фото на позицию | сжатие, превью, полноэкранный просмотр |
| 7 | Drag & drop порядка позиций | порядок сохраняется после перезапуска |
| 8 | Статус «Выполнена» | номер счёта `0001`, дата |
| 9 | PDF-счёт: просмотр и шаринг | А4, реквизиты, QR читается |
| 10 | Экспорт реестра CSV → Excel | кириллица корректна, разделитель `;` |
| 11 | Сканирование QR счёта | открывает нужную заявку |
| 12 | Настройки → Поддержка → отчёт | файл создан, ПДн отсутствуют |

## 5. Сборка релиза

Локально:

```bash
./scripts/build-apk.sh --release --signed
ls -lh dist/ && cat dist/SHA256SUMS.txt
```

Через CI (предпочтительно):

```bash
git commit -am "chore(release): 1.1.0"
git push origin release/1.1.0
# PR → main → merge
git tag -a v1.1.0 -m "Ямастер 1.1.0"
git push origin v1.1.0
```

Workflow `android-release.yml` соберёт, подпишет, проверит подпись и опубликует
GitHub Release с `yamaster-1.1.0.apk`, `yamaster-1.1.0.aab`, `SHA256SUMS.txt`.

## 6. Проверка артефакта

```bash
APK=dist/yamaster-1.1.0-release.apk
$ANDROID_HOME/build-tools/35.0.0/apksigner verify --print-certs "$APK"
$ANDROID_HOME/build-tools/35.0.0/aapt2 dump badging "$APK" | head -5
# package name, versionCode, versionName, minSdk/targetSdk, разрешения
```

Требования: `versionCode` больше предыдущего, `versionName` совпадает с тегом,
подпись — release-ключ (не debug), размер APK < 100 МБ, AAB собран.

## 7. Публикация

1. Google Play Console → Internal testing → AAB → загрузить → проверить pre-launch report.
2. Закрытый тест (12 тестеров, 14 дней — требование для новых аккаунтов) → Production.
3. Заполнить «Что нового» из CHANGELOG.
4. Убедиться, что политика конфиденциальности доступна по URL из карточки.
5. Поэтапная раскатка: 10 % → 50 % → 100 %, интервал 24 ч, следим за отзывами.

## 8. После релиза

- Отметить версию в `docs/release/CHANGELOG.md` (`Unreleased` → версия).
- Обновить `README.md`, если изменились возможности.
- Сообщить поддержке: версия, дата, что изменилось, известные ограничения.
- Через 48 ч — сводка: установки, отказы, отзывы, дефекты.

## 9. Откат

Google Play не позволяет понизить версию. Поэтому:

- остановить раскатку в консоли (halt rollout);
- выпустить `versionCode+1` с фиксом или с фича-флагом, отключающим проблему;
- при S1 — hotfix-процесс: ветка `fix/*` → гейты G1–G4, G8 → тег `vX.Y.Z+1`.

## 10. Чек-лист релиза (копировать в PR)

```markdown
- [ ] CHANGELOG обновлён
- [ ] preflight-check зелёный
- [ ] :core:test, :app:testDebugUnitTest зелёные
- [ ] release собирается с R8 (bundleRelease)
- [ ] smoke 12/12 пройден на устройстве (модель: ____, API: ____)
- [ ] apksigner verify → release-ключ
- [ ] versionCode/versionName соответствуют тегу
- [ ] AAB загружен в Play Console, pre-launch без блокеров
- [ ] политика конфиденциальности актуальна
- [ ] поддержка проинформирована
```
