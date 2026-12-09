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

# Контекст Gradle «What went wrong» — самое ценное место лога
echo "=== Gradle: What went wrong ==="
clean "$LOG" | grep -n -A 12 'What went wrong' | head -n 25

# По одной аннотации на каждую содержательную строку ошибки Gradle
while IFS= read -r line; do
  msg=$(printf '%s' "$line" | sed -e 's/^[[:space:]]*//' | cut -c1-900)
  [ -n "$msg" ] && echo "::error::$msg"
done < <(clean "$LOG" | grep -A 6 'What went wrong' | grep -vE 'What went wrong|^\* Try|^--$|^$' | head -n 6)

# ---------------------------------------------------------------------------
# Детали упавших тестов: строки "Test > case FAILED" из консоли
# ---------------------------------------------------------------------------
echo "=== Упавшие тесты (консоль) ==="
clean "$LOG" | grep -E 'FAILED$|^[A-Za-z0-9_.]+ > .* FAILED' | grep -v 'Task :' | head -n 25 || true
while IFS= read -r line; do
  msg=$(printf '%s' "$line" | sed -e 's/^[[:space:]]*//' | cut -c1-900)
  echo "::error::тест: $msg"
done < <(clean "$LOG" | grep -E '^[A-Za-z0-9_.]+ > .* FAILED$' | head -n 12)

# ---------------------------------------------------------------------------
# То же из JUnit XML (надёжнее, чем консоль)
# ---------------------------------------------------------------------------
shopt -s nullglob
for xml in android/core/build/test-results/test/*.xml \
           android/app/build/test-results/testDebugUnitTest/*.xml \
           android/app/build/test-results/test/*.xml; do
  python3 - "$xml" <<'PY_XML' || true
import sys, xml.etree.ElementTree as ET
path = sys.argv[1]
try:
    root = ET.parse(path).getroot()
except Exception as exc:
    print(f"::warning::не удалось разобрать {path}: {exc}")
    sys.exit(0)
for case in root.iter('testcase'):
    for failure in list(case.findall('failure')) + list(case.findall('error')):
        text = [l.strip() for l in (failure.text or '').splitlines() if l.strip()]
        head = text[0] if text else (failure.get('message') or 'без сообщения')
        # expected/actual обычно во второй-третьей строке — самое важное для диагноза
        detail = ' | '.join(text[1:3])
        msg = f"{case.get('classname','?')}.{case.get('name','?')}: {head}"
        if detail:
            msg += f" -> {detail}"
        print(f"::error::{msg[:900]}")
        for line in text[3:5]:
            print(f"    {line[:300]}")
PY_XML
done

echo "=== Последние 30 строк лога ==="
clean "$LOG" | tail -n 30
