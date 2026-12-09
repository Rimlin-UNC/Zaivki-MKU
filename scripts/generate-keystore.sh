#!/usr/bin/env bash
# =============================================================================
# Генерация ключа подписи релиза (Android Keystore).
#
# ВАЖНО:
#   • ключ и пароли НИКОГДА не коммитятся в git (см. android/.gitignore);
#   • потеря ключа = невозможность обновлять приложение в Google Play;
#   • храните резервную копию ключа в менеджере секретов (1Password / Vault /
#     GitHub Environments), а не в переписке.
#
# Использование:
#   ./scripts/generate-keystore.sh "ООО Ямастер" "release@yamaster.ru"
# =============================================================================
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
ANDROID_DIR="$ROOT_DIR/android"

CN="${1:-Yamaster}"
EMAIL="${2:-release@yamaster.ru}"
KEYSTORE_FILE="$ANDROID_DIR/yamaster-release.jks"
PROPS_FILE="$ANDROID_DIR/keystore.properties"
ALIAS="${KEY_ALIAS:-yamaster}"
VALIDITY_DAYS="${VALIDITY_DAYS:-10000}"

if [ -f "$KEYSTORE_FILE" ]; then
  echo "Файл $KEYSTORE_FILE уже существует — перезапись отменена."
  echo "Если нужен новый ключ, переместите старый в безопасное место."
  exit 1
fi

read -r -s -p "Пароль хранилища (минимум 6 символов): " STORE_PASSWORD; echo
read -r -s -p "Пароль ключа (Enter — как у хранилища): " KEY_PASSWORD; echo
KEY_PASSWORD="${KEY_PASSWORD:-$STORE_PASSWORD}"

[ ${#STORE_PASSWORD} -ge 6 ] || { echo "Слишком короткий пароль"; exit 1; }

find_keytool() {
  if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/keytool" ]; then echo "$JAVA_HOME/bin/keytool"; return; fi
  for c in "$HOME/tools/jdk17/bin/keytool" /usr/lib/jvm/*17*/bin/keytool; do
    [ -x "$c" ] && { echo "$c"; return; }
  done
  command -v keytool
}
KEYTOOL="$(find_keytool)"

"$KEYTOOL" -genkeypair \
  -keystore "$KEYSTORE_FILE" \
  -alias "$ALIAS" \
  -keyalg RSA -keysize 4096 \
  -validity "$VALIDITY_DAYS" \
  -storepass "$STORE_PASSWORD" \
  -keypass "$KEY_PASSWORD" \
  -dname "CN=$CN, O=$CN, C=RU" \
  -storetype PKCS12

cat > "$PROPS_FILE" <<EOF
storeFile=yamaster-release.jks
storePassword=$STORE_PASSWORD
keyAlias=$ALIAS
keyPassword=$KEY_PASSWORD
EOF
chmod 600 "$PROPS_FILE" "$KEYSTORE_FILE"

cat <<MSG

Ключ создан:
  • $KEYSTORE_FILE
  • $PROPS_FILE (права 600, в git не попадает)

Дальше:
  1) Сохраните резервную копию .jks в менеджер секретов.
  2) Для CI добавьте секреты репозитория:
       SIGNING_KEYSTORE_BASE64 = \$(base64 -w0 android/yamaster-release.jks)
       SIGNING_STORE_PASSWORD, SIGNING_KEY_ALIAS, SIGNING_KEY_PASSWORD
  3) Сборка: ./scripts/build-apk.sh --release --signed
MSG
