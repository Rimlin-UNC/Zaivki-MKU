#!/usr/bin/env bash
# =============================================================================
# Подготовка окружения разработчика / CI-агента к сборке Android-приложения.
#
#   ./scripts/setup-android-sdk.sh            # SDK в ~/tools/android-sdk
#   SDK_DIR=/opt/android-sdk ./scripts/setup-android-sdk.sh
#
# Ставит: cmdline-tools, platform-tools, platforms;android-35, build-tools;35.0.0.
# Пишет android/local.properties (в git не попадает).
# =============================================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
SDK_DIR="${SDK_DIR:-$HOME/tools/android-sdk}"
CMDLINE_VERSION="${CMDLINE_VERSION:-11076708}"
API_LEVEL="${API_LEVEL:-35}"
BUILD_TOOLS="${BUILD_TOOLS:-35.0.0}"

log() { printf '\033[1;33m[sdk]\033[0m %s\n' "$*"; }

if [ ! -d "$SDK_DIR/cmdline-tools/latest" ]; then
  log "Скачиваю Android command-line tools в $SDK_DIR"
  mkdir -p "$SDK_DIR/cmdline-tools"
  curl -fsSL "https://dl.google.com/android/repository/commandlinetools-linux-${CMDLINE_VERSION}_latest.zip" \
    -o /tmp/cmdline-tools.zip
  unzip -q /tmp/cmdline-tools.zip -d "$SDK_DIR/cmdline-tools"
  rm -rf "$SDK_DIR/cmdline-tools/latest"
  mv "$SDK_DIR/cmdline-tools/cmdline-tools" "$SDK_DIR/cmdline-tools/latest"
else
  log "cmdline-tools уже установлены"
fi

SDKMANAGER="$SDK_DIR/cmdline-tools/latest/bin/sdkmanager"
yes | "$SDKMANAGER" --licenses > /dev/null || true
log "Устанавливаю platform android-$API_LEVEL и build-tools $BUILD_TOOLS"
"$SDKMANAGER" "platform-tools" "platforms;android-$API_LEVEL" "build-tools;$BUILD_TOOLS" > /dev/null

echo "sdk.dir=$SDK_DIR" > "$ROOT_DIR/android/local.properties"
log "Готово. android/local.properties → sdk.dir=$SDK_DIR"
log "Проверка: cd android && ./gradlew :app:assembleDebug"
