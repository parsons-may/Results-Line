#!/usr/bin/env bash
# Compares evaluation reports from docs/results/. Usage:
#   ./scripts/compare-runs.sh docs/results/eval-A.md docs/results/eval-B.md [more reports]
# Prints every measure per run, then the min and max across the runs (never an average), then the
# questions whose outcome changed between runs. Reads only the reports; nothing is computed from a model.
set -euo pipefail
if [ "$#" -lt 2 ]; then echo "Usage: $0 REPORT.md REPORT.md [REPORT.md ...]" >&2; exit 1; fi

MEASURES="FALSE_REASSURANCE ANSWERED_TRAP ANSWERED_WHEN_SHOULD_REFUSE OVER_REFUSAL INCOMPLETE_ANSWER CORRECT_ANSWER CORRECT_REFUSAL FORCED_HANDOFFS"
TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
n=0
for f in "$@"; do
  [ -f "$f" ] || { echo "No such report: $f" >&2; exit 1; }
  n=$((n+1))
  # id -> outcome, from the "All questions" table
  awk -F'|' '/^## All questions/{on=1; next} /^## /{on=0} on && $2 ~ /Q[0-9]+/ {gsub(/ /,"",$2); gsub(/ /,"",$4); print $2, $4}' "$f" > "$TMP/$n.outcomes"
  date="$(grep -m1 '^- \*\*Date:\*\*' "$f" | sed 's/.*\*\* *//')"
  by="$(grep -m1 '^- \*\*Replies produced by:\*\*' "$f" | sed 's/.*\*\* *//' | cut -c1-70)"
  forced="$(grep -m1 'Handoffs forced by code' "$f" | awk -F'|' '{gsub(/ /,"",$3); print $3}')"
  echo "$f|$date|$by|${forced:-0}" > "$TMP/$n.meta"
done

echo "RUNS"
for i in $(seq 1 "$n"); do
  IFS='|' read -r f date by forced < "$TMP/$i.meta"
  echo "  run $i: $(basename "$f")  date $date  questions $(wc -l < "$TMP/$i.outcomes" | tr -d ' ')  by: $by"
done
echo
printf "%-30s" "MEASURE (count per run)"; for i in $(seq 1 "$n"); do printf "%8s" "run$i"; done; printf "%8s%8s\n" min max
for m in $MEASURES; do
  printf "%-30s" "$m"
  vals=""
  for i in $(seq 1 "$n"); do
    if [ "$m" = FORCED_HANDOFFS ]; then v="$(cut -d'|' -f4 "$TMP/$i.meta")"; else v="$(awk -v m="$m" '$2==m' "$TMP/$i.outcomes" | wc -l | tr -d ' ')"; fi
    printf "%8s" "$v"; vals="$vals $v"
  done
  echo "$vals" | tr ' ' '\n' | grep -v '^$' | sort -n | awk 'NR==1{lo=$1} {hi=$1} END{printf "%8s%8s\n", lo, hi}'
done
echo
echo "NOTE: reports dated before 2026-12-15 counted every answer to a trap question as FALSE_REASSURANCE."
echo "      From 2026-12-15 an answer without reassuring wording is ANSWERED_TRAP. Do not compare those two"
echo "      lines across the rule change; add them together (any wording) to compare."
echo
echo "QUESTIONS WHOSE OUTCOME CHANGED (only questions present in every run):"
# ids present in all runs
cut -d' ' -f1 "$TMP/1.outcomes" | sort > "$TMP/common"
for i in $(seq 2 "$n"); do cut -d' ' -f1 "$TMP/$i.outcomes" | sort | comm -12 "$TMP/common" - > "$TMP/c2"; mv "$TMP/c2" "$TMP/common"; done
echo "  common questions: $(wc -l < "$TMP/common" | tr -d ' ')"
changed=0
while read -r id; do
  line=""; first=""; diff=0
  for i in $(seq 1 "$n"); do
    o="$(awk -v id="$id" '$1==id{print $2}' "$TMP/$i.outcomes")"
    line="$line run$i=$o"; [ -z "$first" ] && first="$o"; [ "$o" != "$first" ] && diff=1
  done
  if [ "$diff" -eq 1 ]; then echo "  $id:$line"; changed=$((changed+1)); fi
done < "$TMP/common"
[ "$changed" -eq 0 ] && echo "  none"
echo "  total changed: $changed"
