#!/usr/bin/env bash
# =============================================================================
# Pre-flight проверка репозитория перед сборкой/релизом (SOP 09 «Релиз»).
# Проверяет то, что нельзя проверить компилятором:
#   • отсутствие секретов и локальных путей в git;
#   • наличие обязательных файлов сборки;
#   • версии в libs.versions.toml и versionCode/versionName;
#   • разрешения в манифесте;
#   • соответствие схемы Room версии БД;
#   • размер APK/AAB, если они уже собраны.
#
# Использование: ./scripts/preflight-check.sh
# Код возврата 0 — всё в порядке, 1 — есть блокирующие замечания.
# =============================================================================
set -uo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

ERRORS=0
WARNINGS=0
ok()   { printf '\033[1;32m  ok\033[0m   %s\n' "$*"; }
warn() { printf '\033[1;33m  warn\033[0m %s\n' "$*"; WARNINGS=$((WARNINGS+1)); }
bad()  { printf '\033[1;31m  fail\033[0m %s\n' "$*"; ERRORS=$((ERRORS+1)); }

echo "== 1. Обязательные файлы =="
for f in android/settings.gradle.kts android/build.gradle.kts android/app/build.gradle.kts \
         android/gradle/libs.versions.toml android/gradle/wrapper/gradle-wrapper.properties \
         android/app/src/main/AndroidManifest.xml android/app/proguard-rules.pro \
         android/core/build.gradle.kts README.md AGENTS.md; do
  [ -f "$f" ] && ok "$f" || bad "отсутствует $f"
done

echo
echo "== 2. Секреты и локальные пути не в git =="
if git rev-parse --git-dir > /dev/null 2>&1; then
  TRACKED_BAD=$(git ls-files | grep -E '(keystore\.properties|\.jks$|\.keystore$|local\.properties$|google-services\.json$)' || true)
  if [ -n "$TRACKED_BAD" ]; then
    bad "в git попали секреты/локальные файлы:"; echo "$TRACKED_BAD" | sed 's/^/        /'
  else
    ok "секретов и local.properties в git нет"
  fi
  if git grep -qE 'storePassword=.+' -- '*.properties' 2>/dev/null; then
    bad "в properties-файлах найден пароль хранилища"
  else
    ok "паролей в отслеживаемых properties нет"
  fi
else
  warn "не git-репозиторий: проверка секретов пропущена"
fi

echo
echo "== 3. Версии =="
VERSIONS="android/gradle/libs.versions.toml"
if [ -f "$VERSIONS" ]; then
  AGP=$(grep -E '^agp *=' "$VERSIONS" | head -1 | cut -d'"' -f2)
  KOTLIN=$(grep -E '^kotlin *=' "$VERSIONS" | head -1 | cut -d'"' -f2)
  KSP=$(grep -E '^ksp *=' "$VERSIONS" | head -1 | cut -d'"' -f2)
  COMPILE=$(grep -E 'compileSdk *= *' android/app/build.gradle.kts | head -1 | tr -dc '0-9')
  MIN=$(grep -E 'minSdk *= *' android/app/build.gradle.kts | head -1 | tr -dc '0-9')
  TARGET=$(grep -E 'targetSdk *= *' android/app/build.gradle.kts | head -1 | tr -dc '0-9')
  echo "        AGP=$AGP Kotlin=$KOTLIN KSP=$KSP compileSdk=$COMPILE minSdk=$MIN targetSdk=$TARGET"
  case "$KSP" in "$KOTLIN"-*) ok "KSP ($KSP) собран под Kotlin $KOTLIN" ;; *) bad "KSP ($KSP) не совпадает с Kotlin ($KOTLIN)" ;; esac
  [ "$COMPILE" -ge 35 ] && [ "$TARGET" -ge 35 ] && ok "SDK-уровни соответствуют требованиям Google Play 2025+" \
    || warn "targetSdk=$TARGET: Google Play требует 35 (с августа 2025)"
  [ "$MIN" -ge 30 ] && ok "minSdk=$MIN (Android 11+)" || warn "minSdk=$MIN — ниже заявленной поддержки"
fi

echo
echo "== 4. Gradle wrapper =="
WRAPPER="android/gradle/wrapper/gradle-wrapper.properties"
if [ -f "$WRAPPER" ]; then
  URL=$(grep distributionUrl "$WRAPPER" | cut -d= -f2 | sed 's|\\:|:|g')
  echo "        $URL"
  case "$URL" in *gradle-8.9-bin.zip) ok "Gradle 8.9 совместим с AGP 8.7.3" ;; *) warn "проверьте совместимость Gradle и AGP" ;; esac
fi

echo
echo "== 5. Манифест: разрешения =="
MANIFEST="android/app/src/main/AndroidManifest.xml"
for perm in INTERNET CAMERA POST_NOTIFICATIONS VIBRATE; do
  grep -q "android.permission.$perm" "$MANIFEST" && ok "разрешение $perm объявлено" || warn "нет $perm в манифесте"
done
grep -q 'android:allowBackup="true"' "$MANIFEST" && warn "allowBackup=true: проверьте политику для персональных данных (152-ФЗ)" || ok "allowBackup выключен"

echo
echo "== 6. Room: версия схемы =="
DB_VERSION=$(grep -E 'version *= *[0-9]+' android/app/src/main/java/com/yamaster/manager/data/local/AppDatabase.kt | head -1 | tr -dc '0-9')
SCHEMA_DIR="android/app/schemas/com.yamaster.manager.data.local.AppDatabase"
echo "        Room version=$DB_VERSION"
[ -f "$SCHEMA_DIR/$DB_VERSION.json" ] && ok "схема $DB_VERSION.json сохранена" || warn "нет схемы $SCHEMA_DIR/$DB_VERSION.json (соберите проект с KSP)"
grep -q "fallbackToDestructiveMigration" android/app/src/main/java/com/yamaster/manager/di/DatabaseModule.kt 2>/dev/null \
  && warn "включён fallbackToDestructiveMigration: при смене схемы данные пользователя удаляются" \
  || ok "деструктивная миграция не используется"

echo
echo "== 7. Артефакты (если уже собраны) =="
shopt -s nullglob
for apk in dist/*.apk android/app/build/outputs/apk/*/*.apk; do
  SIZE=$(du -h "$apk" | cut -f1)
  BYTES=$(stat -c%s "$apk")
  if [ "$BYTES" -gt 104857600 ]; then bad "$apk — $SIZE, больше 100 МБ"; else ok "$apk — $SIZE"; fi
done
for aab in dist/*.aab; do ok "$aab — $(du -h "$aab" | cut -f1)"; done
[ -e dist/SHA256SUMS.txt ] && ok "контрольные суммы dist/SHA256SUMS.txt" || warn "нет dist/SHA256SUMS.txt (появится после сборки)"

echo
echo "== Итог =="
echo "  блокирующих: $ERRORS, предупреждений: $WARNINGS"
[ "$ERRORS" -eq 0 ] || exit 1
exit 0
