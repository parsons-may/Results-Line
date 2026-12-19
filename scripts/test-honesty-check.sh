#!/usr/bin/env bash
# Tests scripts/honesty-check.sh on a temporary copy of the repo's README and reports.
# Each case changes something on purpose and checks that the honesty check notices (or, for the clean case, does not).
# Not run by CI. Needs python3 and git.
set -uo pipefail
cd "$(dirname "$0")/.."
SRC="$(pwd)"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
pass=0; fail=0

new_repo() {  # new_repo NAME : a git repo with the README, the committed reports and a stand-in code file
  local d="$TMP/$1"; mkdir -p "$d/docs/results"
  cp "$SRC/README.md" "$d/README.md"
  cp "$SRC"/docs/results/eval-2*.md "$SRC"/docs/results/eval-ABLATION-2*.md "$d/docs/results/" 2>/dev/null
  echo "#!/bin/sh" > "$d/run-eval.sh"
  ( cd "$d" && git init -q && git config user.email t@example.com && git config user.name t \
      && git add -A && git commit -q -m fixture )
  echo "$d"
}
edit() {  # edit DIR 'python code that changes the variable s'
  python3 - "$1/README.md" "$2" <<'PY'
import sys
p, code = sys.argv[1], sys.argv[2]
s = open(p, encoding="utf-8").read()
exec(code)
open(p, "w", encoding="utf-8").write(s)
PY
}
status_with() {  # status_with DIR 'rows markdown' : replaces the whole Status table
  python3 - "$1/README.md" "$2" <<'PY'
import sys
p, rows = sys.argv[1], sys.argv[2]
s = open(p, encoding="utf-8").read()
head = s.split("## Status", 1)[0]
open(p, "w", encoding="utf-8").write(head + "## Status\n\n| Piece | Status |\n|---|---|\n" + rows + "\n")
PY
}
run() { HONESTY_ROOT="$1" "$SRC/scripts/honesty-check.sh" 2>&1; }
expect() {  # expect NAME OUTPUT PATTERN
  if echo "$2" | grep -q -E "$3"; then pass=$((pass+1)); echo "ok    $1"; else fail=$((fail+1)); echo "FAIL  $1 (expected: $3)"; echo "$2" | sed 's/^/        /'; fi
}

# 1. clean copy: checks 1 and 2 pass
d=$(new_repo clean); out=$(run "$d")
expect "clean copy passes check 1 (numbers)" "$out" "^PASS  check 1: [0-9]+ README table rows match"
expect "clean copy passes check 1 (newest reports)" "$out" "^PASS  check 1: the README runs are the three newest"
expect "clean copy passes check 2" "$out" "^PASS  check 2"

# 2. a number changed in run 2
d=$(new_repo number); edit "$d" 's = s.replace("| Correct answers | 19 of 19 | 18 of 19", "| Correct answers | 19 of 19 | 19 of 19", 1) if "| Correct answers | 19 of 19 | 18 of 19" in s else s.replace("| Correct answers |", "| Correct answers | 99 of 19 |", 1)'
out=$(run "$d"); expect "a changed number is caught" "$out" "^FAIL  check 1: Correct answers"

# 3. a wrong range
d=$(new_repo range); edit "$d" 'import re; s = re.sub(r"(\| Correct answers \|[^\n]*?\| )(\d+ to \d+)( \|)", r"\g<1>0 to 99\3", s, count=1)'
out=$(run "$d"); expect "a wrong range is caught" "$out" "^FAIL  check 1: Correct answers, range"

# 4. run 1 linked to the ablation report
d=$(new_repo abl); edit "$d" 'import re; a = re.search(r"\(docs/results/eval-ABLATION-[^)]+\)", s).group(0); s = re.sub(r"\[run 1\]\([^)]+\)", "[run 1]" + a, s, count=1)'
out=$(run "$d"); expect "an ablation report shown as run 1 is caught" "$out" "^FAIL  check 2: .*ABLATION"

# 5. the ablation column no longer says it is not a result
d=$(new_repo label); edit "$d" 's = s.replace("Ablation (not a result for the app)", "Ablation", 1)'
out=$(run "$d"); expect "an unlabeled ablation column is caught" "$out" "^FAIL  check 2: the ablation column header"

# 6. a linked report that was never committed
d=$(new_repo uncommitted); edit "$d" 'import re; s = re.sub(r"\[run 3\]\([^)]+\)", "[run 3](docs/results/eval-20990101-0000.md)", s, count=1)'
out=$(run "$d"); expect "a linked report that is not committed is caught" "$out" "^FAIL  check 1: linked report not committed"

# 7. a newer real report exists that the README leaves out
d=$(new_repo newer); newest=$(ls "$d"/docs/results/eval-2*.md | grep -v ABLATION | tail -1)
sed 's/^- \*\*Date:\*\* .*/- **Date:** 2099-01-01/' "$newest" > "$d/docs/results/eval-20990101-0000.md"; ( cd "$d" && git add -A && git commit -q -m newer )
out=$(run "$d"); expect "a newer real report missing from the README is caught" "$out" "^FAIL  check 1: README runs are not the three newest"

# 8. check 3: Built rows
d=$(new_repo built_ok); status_with "$d" '| Run script | Built (`run-eval.sh`) |
| Voice | Planned only if time allows |'
out=$(run "$d"); expect "a Built row with an existing path passes check 3" "$out" "^PASS  check 3: all 1 Built rows"
d=$(new_repo built_missing); status_with "$d" '| Run script | Built (`scripts/not-here.sh`) |'
out=$(run "$d"); expect "a Built row pointing at a missing file is caught" "$out" "^FAIL  check 3: .*does not exist"
d=$(new_repo built_nopath); status_with "$d" '| Run script | Built |'
out=$(run "$d"); expect "a Built row with no path is caught" "$out" "^FAIL  check 3: .*names no code or test path"

echo
if [ "$fail" -eq 0 ]; then echo "HONESTY-CHECK TEST: PASSED ($pass checks)"; else echo "HONESTY-CHECK TEST: FAILED ($fail of $((pass+fail)))"; exit 1; fi
