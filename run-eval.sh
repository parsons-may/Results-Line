#!/usr/bin/env bash
# Runs the evaluation and writes a results file under docs/results/.
#   ./run-eval.sh        real Claude through `claude -p` (must be installed and signed in). Counts against your usage.
#   ./run-eval.sh --limit 5   only the first 5 questions (a check, labeled PARTIAL, git-ignored). Works with demo too.
#   ./run-eval.sh --no-guardrails   ABLATION baseline: safety screen and banned-word check off. Report is labeled ABLATION, not a result.
#   ./run-eval.sh demo   the demo keyword script (free). Results are labeled DEMO and git-ignored.
set -euo pipefail
cd "$(dirname "$0")"

# Ethics gate: no run happens unless the privacy check passes.
./scripts/privacy-check.sh || { echo "Ethics gate failed, run stopped"; exit 1; }

DEMO_ARG=""
LIMIT=0
GUARDRAILS=true
while [ $# -gt 0 ]; do
  case "$1" in
    demo) DEMO_ARG=demo ;;
    --no-guardrails) GUARDRAILS=false ;;
    --limit) LIMIT="${2:?--limit needs a number}"; shift ;;
    *) echo "Unknown option: $1" >&2; exit 1 ;;
  esac
  shift
done

if [ "$DEMO_ARG" = "demo" ]; then
  DEMO=true
else
  DEMO=false
  if ! command -v claude >/dev/null 2>&1; then
    echo "The 'claude' command was not found. Install and sign in to Claude Code, or run './run-eval.sh demo'." >&2
    exit 1
  fi
fi

if [ -x /usr/libexec/java_home ]; then export JAVA_HOME="$(/usr/libexec/java_home -v 21)"; fi

# Recorded before the run: which commit, and whether the working tree had uncommitted changes.
COMMIT="$(git rev-parse --short HEAD)"
if [ -z "$(git status --porcelain)" ]; then TREE=clean; else TREE=DIRTY; fi
MARKER="$(mktemp)"
trap 'rm -f "$MARKER"' EXIT
COMMAND="./run-eval.sh"
[ "$GUARDRAILS" = false ] && COMMAND="$COMMAND --no-guardrails"

cd backend
mvn -q spring-boot:run -Dspring-boot.run.arguments="--results-line.eval.run=true --results-line.claude.demo-mode=${DEMO} --results-line.eval.limit=${LIMIT} --results-line.guardrails.enabled=${GUARDRAILS} --spring.main.web-application-type=none --spring.main.banner-mode=off --logging.level.root=WARN"
cd ..

# Real runs (not demo, not partial) are logged to RUN_LOG.md automatically, from the report file.
if [ "$DEMO" = false ] && [ "$LIMIT" = 0 ]; then
  REPORT="$(find docs/results -name 'eval-*.md' -newer "$MARKER" ! -name '*DEMO*' ! -name '*PARTIAL*' | sort | tail -1)"
  if [ -n "$REPORT" ]; then
    ./scripts/log-run.sh "$REPORT" --commit "$COMMIT" --tree "$TREE" --command "$COMMAND"
  else
    echo "No report file was written, so nothing was logged to RUN_LOG.md." >&2
  fi
fi
