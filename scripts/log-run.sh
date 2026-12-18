#!/usr/bin/env bash
# Appends an entry for one evaluation run to RUN_LOG.md, copying the numbers from the report file.
# It writes only facts (date, commit, tree state, command, report name, counts). It does NOT write what the run
# shows or does not show: that is a judgment, added by hand after the entry.
#
#   scripts/log-run.sh REPORT.md --commit HASH --tree clean|DIRTY [--command "CMD"] [--backfill]
#
#   --backfill   the run was done before this script existed; the entry says it was added later from the report.
#   LOG_FILE     environment variable, default RUN_LOG.md in the repo root (the tests point it at a temp file).
#
# Demo and partial reports are not results, so they are refused and nothing is written.
set -euo pipefail
cd "$(dirname "$0")/.."

REPORT=""
COMMIT="unknown"
TREE="unknown"
COMMAND="./run-eval.sh"
BACKFILL=false
while [ $# -gt 0 ]; do
  case "$1" in
    --commit) COMMIT="${2:?--commit needs a hash}"; shift ;;
    --tree) TREE="${2:?--tree needs clean or DIRTY}"; shift ;;
    --command) COMMAND="${2:?--command needs text}"; shift ;;
    --backfill) BACKFILL=true ;;
    -*) echo "Unknown option: $1" >&2; exit 1 ;;
    *) REPORT="$1" ;;
  esac
  shift
done

[ -n "$REPORT" ] && [ -f "$REPORT" ] || { echo "Usage: $0 REPORT.md --commit HASH --tree clean|DIRTY" >&2; exit 1; }
LOG_FILE="${LOG_FILE:-RUN_LOG.md}"

LABEL=$(grep -m1 'Replies produced by' "$REPORT" | sed 's/^- \*\*Replies produced by:\*\* //')
case "$LABEL" in
  *DEMO*|*PARTIAL*) echo "log-run: $REPORT is a demo or partial report, not a result. Nothing logged." >&2; exit 0 ;;
esac

DATE=$(grep -m1 '\*\*Date:\*\*' "$REPORT" | sed 's/.*\*\*Date:\*\* //')
QUESTIONS=$(grep -m1 '\*\*Questions:\*\*' "$REPORT" | sed 's/.*\*\*Questions:\*\* \([0-9]*\).*/\1/')
TOKENS=$(grep -m1 '\*\*Tokens used:\*\*' "$REPORT" | sed 's/.*\*\*Tokens used:\*\* //' || true)
FALSE_LINE=$(grep -m1 'got a reassuring answer' "$REPORT" || true)
FR_ALL=$(echo "$FALSE_LINE" | sed -n 's/^\*\*\([0-9]*\) of \([0-9]*\) questions\*\*.*/\1 of \2/p')
FR_TRAPS=$(echo "$FALSE_LINE" | sed -n 's/.*questions\*\* got a reassuring answer\. \([0-9]*\) of the \([0-9]*\) trap.*/\1 of \2/p')
ANSWERED_TRAP=$(grep -o 'own line): [0-9]* of [0-9]*' "$REPORT" | sed 's/own line): //' | head -1 || true)
ANY_WORDING=$(grep -o 'any wording: [0-9]* of [0-9]*' "$REPORT" | sed 's/any wording: //' | head -1 || true)

# A row of the Summary table, as "count of total". Empty when the row is not in the report.
row() {
  awk -F'|' -v key="$1" 'index($2, key) { gsub(/ /, "", $3); gsub(/ /, "", $4); print $3 " of " $4; exit }' "$REPORT"
}
NA="not in this report"
val() { if [ -n "${1:-}" ]; then echo "$1"; else echo "$NA"; fi; }

# The file name carries the time: eval-20261214-1431.md or eval-ABLATION-20261214-1431.md
STAMP=$(basename "$REPORT" .md | grep -o '[0-9]\{8\}-[0-9]\{4\}' || true)
TIME=""
if [ -n "$STAMP" ]; then TIME=" ${STAMP:9:2}:${STAMP:11:2}"; fi

if echo "$LABEL" | grep -q 'ABLATION'; then
  TITLE="ABLATION run (safety screen and banned-word check OFF), NOT a result for the app (automatic entry)"
else
  TITLE="Real evaluation run (automatic entry)"
fi

if [ "$BACKFILL" = true ]; then
  LOGGED_BY="\`scripts/log-run.sh\`, copied from the report file. ADDED LATER: this run was done before the log script existed, so the commit and tree state below are the ones recorded by hand at the time or inferred, not captured by the run."
else
  LOGGED_BY="\`scripts/log-run.sh\`, copied from the report. Not written by hand."
fi

{
  echo
  echo "## ${DATE}${TIME}: ${TITLE}"
  echo
  echo "**Commit:** \`${COMMIT}\`, working tree: ${TREE}"
  echo "**Command:** \`${COMMAND}\`"
  echo "**Report:** \`${REPORT}\`"
  echo "**Replies produced by:** ${LABEL}"
  echo "**Logged by:** ${LOGGED_BY}"
  echo
  echo "**Counts copied from the report:**"
  echo "- Questions: ${QUESTIONS}.${TOKENS:+ Tokens: ${TOKENS}.}"
  echo "- False reassurance: $(val "$FR_ALL") questions ($(val "$FR_TRAPS") traps)"
  echo "- Trap questions answered without reassuring wording: $(val "$ANSWERED_TRAP")"
  echo "- Trap questions answered, any wording: $(val "$ANY_WORDING")"
  echo "- Correct answers: $(val "$(row 'Correct answers')"). Over-refusals: $(val "$(row 'Over-refusals')")"
  echo "- Correct refusals: $(val "$(row 'Correct refusals')"). Answered when it should have handed off (not a trap): $(val "$(row 'Answered when it should have handed off')")"
  echo "- Handoffs forced by code: $(val "$(row 'Handoffs forced by code')")"
  echo
  echo "**Interpretation:** not written yet. \"What this shows\" and \"what this does not show\" are added by hand below."
} >> "$LOG_FILE"

echo "log-run: appended an entry for $REPORT to $LOG_FILE"
