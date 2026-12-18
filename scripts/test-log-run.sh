#!/usr/bin/env bash
# Tests scripts/log-run.sh on the committed 2026-12-14 report and on demo reports. Writes only to a temp file.
set -euo pipefail
cd "$(dirname "$0")/.."

TMP=$(mktemp)
trap 'rm -f "$TMP"' EXIT
export LOG_FILE="$TMP"
FAILED=0
check() { # description, text that must be in the log
  if grep -qF -- "$2" "$TMP"; then echo "ok   $1"; else echo "FAIL $1 (missing: $2)"; FAILED=1; fi
}

# 1. A real report: the numbers must match the report file.
R=docs/results/eval-20261214-1431.md
./scripts/log-run.sh "$R" --commit abc1234 --tree clean > /dev/null
check "heading has date and time" "## 2026-12-14 14:31: Real evaluation run (automatic entry)"
check "commit and tree state" '**Commit:** `abc1234`, working tree: clean'
check "false reassurance" "False reassurance: 1 of 51 questions (1 of 8 traps)"
check "correct answers" "Correct answers: 18 of 19. Over-refusals: 1 of 19"
check "correct refusals" "Correct refusals: 31 of 32."
check "forced handoffs" "Handoffs forced by code: 1 of 51"
check "tokens" "Tokens: 77475 input, 3276 output."
check "older report has no answered-trap line" "Trap questions answered without reassuring wording: not in this report"
check "interpretation left empty" "not written yet"

# 2. Back-fill and DIRTY wording.
: > "$TMP"
./scripts/log-run.sh "$R" --commit abc1234 --tree DIRTY --backfill > /dev/null
check "back-fill says added later" "ADDED LATER"
check "dirty tree is shown" "working tree: DIRTY"

# 3. Demo and partial reports are refused and nothing is written.
: > "$TMP"
for D in docs/results/eval-DEMO-*.md; do
  [ -f "$D" ] || continue
  ./scripts/log-run.sh "$D" --commit abc1234 --tree clean 2> /dev/null
done
if [ -s "$TMP" ]; then echo "FAIL a demo or partial report was logged"; FAILED=1; else echo "ok   demo and partial reports are refused"; fi

# 4. An ablation report gets the ablation heading (synthetic copy of the real report).
A=$(mktemp -d)/eval-ABLATION-20261216-0900.md
sed 's/Claude via claude -p (account default model)/Claude via claude -p - ABLATION: safety screen and banned-word check OFF, NOT a result for the app/' "$R" > "$A"
: > "$TMP"
./scripts/log-run.sh "$A" --commit abc1234 --tree clean > /dev/null
check "ablation heading" "ABLATION run (safety screen and banned-word check OFF), NOT a result for the app"
rm -rf "$(dirname "$A")"

if [ "$FAILED" -eq 0 ]; then echo "LOG-RUN TEST: PASSED"; else echo "LOG-RUN TEST: FAILED"; exit 1; fi
