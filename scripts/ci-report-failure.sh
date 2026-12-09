#!/usr/bin/env bash
# =============================================================================
# Превращает лог упавшей сборки в аннотации GitHub Actions.
#
# Зачем: логи job'а лежат в хранилище, недоступном из закрытых окружений
# (и из агентских песочниц). Аннотации же доступны через REST API
# (GET /repos/{owner}/{repo}/check-runs/{id}/annotations), поэтому ключевые
# строки ошибки выводятся как `::error::` — их видно и в UI, и через API.
#
# Использование: scripts/ci-report-failure.sh <лог-файл> [макс-строк]
# =============================================================================
set -uo pipefail

LOG="${1:-/tmp/build.log}"
LIMIT="${2:-12}"

[ -f "$LOG" ] || { echo "::error::лог $LOG не найден"; exit 0; }

# Убираем ANSI-раскраску Gradle и длинные пути CI
clean() {
  sed -e 's/\x1B\[[0-9;]*[mK]//g' \
      -e 's|/home/runner/work/[^/]*/[^/]*/||g' \
      -e 's|/home/runner/work/[^/]*/[^/]*|.|g' "$1"
}

echo "=== Выдержка из лога ($LIMIT строк) ==="
clean "$LOG" | grep -nE '^e: |^w: .*(deprecat|Unresolved)|FAILURE:|Caused by:|Could not (resolve|find)|error:|Exception|Task .* FAILED|What went wrong' \
  | head -n "$LIMIT" || true

# Основные причины — отдельными аннотациями
i=0
while IFS= read -r line; do
  i=$((i+1))
  [ "$i" -gt "$LIMIT" ] && break
  msg=$(printf '%s' "$line" | cut -c1-900)
  echo "::error::$msg"
done < <(clean "$LOG" | grep -E '^e: |FAILURE:|Caused by:|Could not (resolve|find)|error:|Task .* FAILED|What went wrong' | head -n "$LIMIT")

# Компилятор Kotlin: показываем контекст вокруг первых ошибок
if clean "$LOG" | grep -q '^e: '; then
  echo "=== Компилятор Kotlin: контекст ==="
  clean "$LOG" | grep -n -A 3 '^e: ' | head -n 40
fi

echo "=== Последние 30 строк лога ==="
clean "$LOG" | tail -n 30
