#!/usr/bin/env bash
# =============================================================================
# Сборка APK «Ямастер» во временном окружении без Android Studio.
#
# Скрипт:
#   1. проверяет JDK 17 (или ставит его через apt, если есть root);
#   2. скачивает Android SDK (cmdline-tools + platform 35 + build-tools);
#   3. прогревает Gradle и собирает debug APK (+ unit-тесты :core);
#   4. складывает результат в dist/ и печатает sha256.
#
# Требуется сеть до dl.google.com / repo.maven.apache.org / services.gradle.org
# (в закрытом окружении см. docs/13-cicd-and-release.md, раздел «Офлайн-сборка»).
#
# Использование:
#   ./scripts/build-apk.sh                      # debug APK
#   ./scripts/build-apk.sh --release            # release APK + AAB
#   ./scripts/build-apk.sh --release --signed   # с ключом из keystore.properties
# =============================================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ANDROID_DIR="$ROOT_DIR/android"
TOOLS_DIR="${TOOLS_DIR:-$HOME/tools}"
SDK_DIR="$TOOLS_DIR/android-sdk"
DIST_DIR="$ROOT_DIR/dist"

BUILD_TYPE="debug"
SIGNED="false"
for arg in "$@"; do
  case "$arg" in
    --release) BUILD_TYPE="release" ;;
    --signed) SIGNED="true" ;;
    --help|-h)
      sed -n '2,20p' "${BASH_SOURCE[0]}"; exit 0 ;;
    *) echo "Неизвестный аргумент: $arg"; exit 1 ;;
  esac
done

log() { printf '\033[1;33m[build]\033[0m %s\n' "$*"; }
fail() { printf '\033[1;31m[error]\033[0m %s\n' "$*" >&2; exit 1; }

# ---------------------------------------------------------------------------
# 1. JDK 17
# ---------------------------------------------------------------------------
find_java() {
  if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/java" ]; then
    "$JAVA_HOME/bin/java" -version 2>&1 | grep -q '17' && { echo "$JAVA_HOME"; return 0; }
  fi
  for candidate in "$TOOLS_DIR/jdk17" /usr/lib/jvm/java-17-openjdk-amd64 /usr/lib/jvm/*17*; do
    [ -x "$candidate/bin/java" ] && { echo "$candidate"; return 0; }
  done
  command -v java >/dev/null 2>&1 && java -version 2>&1 | grep -q '17' && { dirname "$(dirname "$(readlink -f "$(command -v java)")")"; return 0; }
  return 1
}

export JAVA_HOME="$(find_java || true)"
[ -n "$JAVA_HOME" ] || fail "JDK 17 не найден. Установите: sudo apt install openjdk-17-jdk"
log "JDK: $JAVA_HOME"
"$JAVA_HOME/bin/java" -version 2>&1 | head -1

# ---------------------------------------------------------------------------
# 2. Android SDK
# ---------------------------------------------------------------------------
export ANDROID_HOME="$SDK_DIR"
export ANDROID_SDK_ROOT="$SDK_DIR"

install_sdk() {
  log "Android SDK не найден в $SDK_DIR — скачиваю cmdline-tools"
  mkdir -p "$TOOLS_DIR" "$SDK_DIR/cmdline-tools"
  local url="https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip"
  curl -fsSL "$url" -o /tmp/cmdline-tools.zip || fail "Не удалось скачать cmdline-tools ($url)"
  unzip -q /tmp/cmdline-tools.zip -d "$SDK_DIR/cmdline-tools"
  mv "$SDK_DIR/cmdline-tools/cmdline-tools" "$SDK_DIR/cmdline-tools/latest"
  yes | "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" --licenses >/dev/null || true
  "$SDK_DIR/cmdline-tools/latest/bin/sdkmanager" \
    "platforms;android-35" "build-tools;35.0.0" "platform-tools" >/dev/null
}

if [ ! -d "$SDK_DIR/platforms/android-35" ]; then
  install_sdk
else
  log "Android SDK: $SDK_DIR"
fi

# ---------------------------------------------------------------------------
# 3. Сборка
# ---------------------------------------------------------------------------
cd "$ANDROID_DIR"

GRADLE_ARGS=(
  "--no-daemon"
  "-PversionCode=${VERSION_CODE:-$(git -C "$ROOT_DIR" rev-list --count HEAD 2>/dev/null || echo 1)}"
  "-PversionName=${VERSION_NAME:-1.1.0}"
  "-PbuildTimestamp=$(date -u +%Y-%m-%dT%H:%M:%SZ)"
)

log "Тесты бизнес-логики (:core)"
./gradlew "${GRADLE_ARGS[@]}" :core:test

if [ "$BUILD_TYPE" = "release" ]; then
  if [ "$SIGNED" = "true" ]; then
    [ -f "keystore.properties" ] || fail "keystore.properties не найден — см. scripts/generate-keystore.sh"
    log "Сборка подписанного release (APK + AAB)"
    ./gradlew "${GRADLE_ARGS[@]}" :app:testDebugUnitTest :app:assembleRelease :app:bundleRelease
  else
    log "Сборка release без ключа (debug-подпись) — только для проверки R8"
    ./gradlew "${GRADLE_ARGS[@]}" :app:testDebugUnitTest :app:assembleRelease
  fi
else
  log "Сборка debug APK + тесты приложения + компиляция androidTest"
  ./gradlew "${GRADLE_ARGS[@]}" :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest
fi

# ---------------------------------------------------------------------------
# 4. Артефакты
# ---------------------------------------------------------------------------
mkdir -p "$DIST_DIR"
VERSION_LABEL="${VERSION_NAME:-1.1.0}"
rm -f "$DIST_DIR"/yamaster-*.apk "$DIST_DIR"/yamaster-*.aab "$DIST_DIR"/SHA256SUMS.txt

if [ "$BUILD_TYPE" = "release" ]; then
  cp app/build/outputs/apk/release/*.apk "$DIST_DIR/yamaster-${VERSION_LABEL}-release.apk"
  [ -f app/build/outputs/bundle/release/app-release.aab ] && \
    cp app/build/outputs/bundle/release/app-release.aab "$DIST_DIR/yamaster-${VERSION_LABEL}-release.aab"
else
  cp app/build/outputs/apk/debug/*.apk "$DIST_DIR/yamaster-${VERSION_LABEL}-debug.apk"
fi

( cd "$DIST_DIR" && sha256sum yamaster-* > SHA256SUMS.txt )

# Сколько тестов прошло — фиксируем в отчёте сборки
TEST_XML=$(ls app/build/test-results/testDebugUnitTest/*.xml core/build/test-results/test/*.xml 2>/dev/null | wc -l)
log "JUnit XML-отчётов: $TEST_XML (app + core)"

APK_PATH="$ANDROID_HOME/build-tools/35.0.0/apksigner"
if [ -x "$APK_PATH" ]; then
  log "Проверка подписи"
  "$APK_PATH" verify --print-certs "$DIST_DIR"/yamaster-*.apk | head -5 || true
fi

log "Готово:"
ls -lh "$DIST_DIR"
