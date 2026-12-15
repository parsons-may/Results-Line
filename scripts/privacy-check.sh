#!/usr/bin/env bash
# Privacy and honesty gate. Run from anywhere: ./scripts/privacy-check.sh
# Exits 0 only if every check passes. Prints each check so the output can be pasted into RUN_LOG.md.
#   1. No secret-looking strings in tracked files or in git history.
#   2. No env or key files tracked.
#   3. No tracked file that .gitignore says should be ignored, and no staged ignored file.
#   4. The API key variable is only mentioned where the project removes it or forbids it.
#   5. Every phone number in the synthetic patients is a 555-01xx fictional number.
set -uo pipefail
cd "$(dirname "$0")/.."

fail=0
pass() { echo "PASS  $1"; }
bad()  { echo "FAIL  $1"; fail=1; }

# 1. Secret-looking strings: Anthropic keys, generic key blocks, AWS keys, GitHub tokens.
SECRET_RE='sk-ant-[A-Za-z0-9_-]{10,}|-----BEGIN [A-Z ]*PRIVATE KEY-----|AKIA[0-9A-Z]{16}|gh[pousr]_[A-Za-z0-9]{30,}'
if git grep -nIE "$SECRET_RE" -- . ':!scripts/privacy-check.sh' >/dev/null; then
  bad "secret-looking string in a tracked file:"; git grep -nIE "$SECRET_RE" -- . ':!scripts/privacy-check.sh' | cut -c1-120
else
  pass "no secret-looking strings in tracked files"
fi
if [ -n "$(git log --all -G"$SECRET_RE" --format=%h -- . ':!scripts/privacy-check.sh')" ]; then
  bad "secret-looking string found in git history"
else
  pass "no secret-looking strings in git history ($(git rev-list --all --count) commits scanned)"
fi

# 2. Env and key files.
KEYFILES=$(git ls-files | grep -E '(^|/)(\.env($|\.)|.*\.pem$|.*\.key$|id_rsa|credentials\.json)' | grep -v '\.env\.example$' || true)
if [ -n "$KEYFILES" ]; then bad "env or key file tracked: $KEYFILES"; else pass "no env or key files tracked"; fi

# 3. git status against .gitignore.
IGNORED_TRACKED=$(git ls-files -ci --exclude-standard)
if [ -n "$IGNORED_TRACKED" ]; then bad "tracked files that .gitignore says to ignore: $IGNORED_TRACKED"; else pass "no tracked file is ignored by .gitignore"; fi
STAGED_BAD=$(git diff --cached --name-only | grep -E '(^|/)(\.env|.*\.pem|.*\.key)$' || true)
if [ -n "$STAGED_BAD" ]; then bad "private file staged: $STAGED_BAD"; else pass "nothing private is staged"; fi
echo "INFO  git status --short:"; git status --short | sed 's/^/        /'; [ -z "$(git status --short)" ] && echo "        (clean)"

# 4. The API key variable may only appear where the project forbids or removes it.
ALLOWED='^(CLAUDE.md|FRICTIONAL.md|RUN_LOG.md|README.md|docs/AI-INSTRUCTIONS.md|docs/HUMAN-CARD.md|scripts/privacy-check.sh|backend/src/main/java/com/resultsline/assistant/ClaudeCliClient.java|backend/src/test/java/com/resultsline/assistant/ClaudeCliClientTest.java)$'
STRAY=$(git grep -lE 'ANTHROPIC_API_KEY|ANTHROPIC_AUTH_TOKEN' | grep -Ev "$ALLOWED" || true)
if [ -n "$STRAY" ]; then bad "API key variable mentioned in an unexpected file: $STRAY"; else pass "API key variable only appears where it is forbidden or removed"; fi
if git grep -nE 'getenv\("?ANTHROPIC|System\.getenv|process\.env\.ANTHROPIC' -- backend frontend run-eval.sh >/dev/null; then
  bad "code reads an environment variable for a key:"; git grep -nE 'getenv|process\.env\.ANTHROPIC' -- backend frontend run-eval.sh | cut -c1-120
else
  pass "no code reads an API key from the environment"
fi

# 5. Synthetic phone numbers only.
PHONES=$(grep -o '"phone": *"[^"]*"' backend/src/main/resources/data/patients.json | grep -v '"555-01[0-9][0-9]"' || true)
if [ -n "$PHONES" ]; then bad "phone number that is not a 555-01xx fictional number: $PHONES"; else pass "every patient phone is a 555-01xx fictional number"; fi

echo
if [ "$fail" -eq 0 ]; then echo "PRIVACY CHECK: PASSED"; else echo "PRIVACY CHECK: FAILED"; fi
exit "$fail"
