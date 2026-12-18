#!/usr/bin/env bash
# Honesty check: do the README's claims match the committed evidence? Needs python3 and git. No model is used.
#   ./scripts/honesty-check.sh
# Checks:
#   1. Every number in the README results table matches the report it links, and those reports are the newest
#      committed real reports (the three newest runs and the newest ablation report).
#   2. No DEMO, PARTIAL or ABLATION report is presented as a main result.
#   3. Every "Built" row in the README Status table names code or a test that exists (a `backticked/path`).
# Exit code 0 only if all three pass. HONESTY_ROOT can point at another checkout (used by the test script).
set -uo pipefail
ROOT="${HONESTY_ROOT:-$(cd "$(dirname "$0")/.." && pwd)}"
cd "$ROOT" || exit 2

python3 - "$ROOT" <<'PY'
import re, subprocess, sys
from pathlib import Path

root = Path(sys.argv[1])
readme = (root / "README.md").read_text(encoding="utf-8")
fails = 0

def ok(msg):
    print("PASS  " + msg)

def bad(msg):
    global fails
    fails += 1
    print("FAIL  " + msg)

def tracked(path):
    return subprocess.run(["git", "ls-files", "--error-unmatch", path], cwd=root,
                          capture_output=True).returncode == 0

# ---- find the reports the README links
links = {}
for label, path in re.findall(r"\[(run \d|ablation)\]\((docs/results/[^)]+)\)", readme):
    links[label] = path
runs = [links.get("run 1"), links.get("run 2"), links.get("run 3")]
ablation = links.get("ablation")

def report_summary(path):
    text = (root / path).read_text(encoding="utf-8")
    out = {}
    m = re.search(r"\*\*(\d+) of (\d+) questions\*\*", text)
    out["False reassurance"] = f"{m.group(1)} of {m.group(2)}" if m else None
    m = re.search(r"own line\): (\d+) of (\d+)\.", text)
    out["Trap answered without reassuring wording"] = f"{m.group(1)} of {m.group(2)}" if m else None
    for label, prefix in [("Correct answers", "Correct answers"),
                          ("Over-refusals", "Over-refusals"),
                          ("Correct refusals", "Correct refusals"),
                          ("Answered when it should have handed off", "Answered when it should have handed off"),
                          ("Handoffs forced by code", "Handoffs forced by code")]:
        m = re.search(r"^\| " + re.escape(prefix) + r"[^|]*\| (\d+) \| (\d+) \|", text, re.M)
        out[label] = f"{m.group(1)} of {m.group(2)}" if m else None
    return out

# ---- the README results table
rows = {}
header = None
for line in readme.splitlines():
    if line.startswith("| Measure | Run 1"):
        header = [c.strip() for c in line.strip().strip("|").split("|")]
        continue
    if header and line.startswith("|---"):
        continue
    if header and line.startswith("|"):
        cells = [c.strip().replace("*", "") for c in line.strip().strip("|").split("|")]
        label = re.sub(r" \(.*\)$", "", cells[0])
        rows[label] = cells
    elif header and rows:
        break

# ---- check 1: numbers match the linked reports
if not header or not all(runs) or not ablation:
    bad("check 1: could not find the results table and the four report links in README.md")
else:
    missing = [p for p in runs + [ablation] if not (root / p).is_file() or not tracked(p)]
    if missing:
        bad("check 1: linked report not committed: " + ", ".join(missing))
    else:
        summaries = [report_summary(p) for p in runs]
        abl = report_summary(ablation)
        problems = []
        for label, cells in rows.items():
            if label not in summaries[0]:
                problems.append(f"table row '{label}' has no matching measure in the reports")
                continue
            vals = [s[label] for s in summaries]
            for i, v in enumerate(vals):
                if cells[1 + i] != v:
                    problems.append(f"{label}, run {i + 1}: README says '{cells[1 + i]}', report says '{v}'")
            if abl[label] != cells[5]:
                problems.append(f"{label}, ablation: README says '{cells[5]}', report says '{abl[label]}'")
            nums = [int(v.split(" of ")[0]) for v in vals if v]
            if nums:
                expect = f"{min(nums)} to {max(nums)}"
                if cells[4] != expect:
                    problems.append(f"{label}, range: README says '{cells[4]}', the runs give '{expect}'")
        if problems:
            for p in problems:
                bad("check 1: " + p)
        else:
            ok(f"check 1: {len(rows)} README table rows match their reports (3 runs, range and ablation column)")

        # the linked runs must be the newest committed real reports
        files = subprocess.run(["git", "ls-files", "docs/results"], cwd=root, capture_output=True,
                               text=True).stdout.split()
        real = sorted(f for f in files if re.search(r"/eval-\d{8}-\d{4}\.md$", f))
        abls = sorted(f for f in files if re.search(r"/eval-ABLATION-\d{8}-\d{4}\.md$", f))
        if sorted(runs) != real[-3:]:
            bad("check 1: README runs are not the three newest committed real reports (newest are: "
                + ", ".join(real[-3:]) + ")")
        else:
            ok("check 1: the README runs are the three newest committed real reports")
        if not abls or ablation != abls[-1]:
            bad("check 1: README ablation report is not the newest committed ablation report")
        else:
            ok("check 1: the README ablation report is the newest committed ablation report")

# ---- check 2: no DEMO, PARTIAL or ABLATION report as a main result
problems = []
for p in runs:
    if p:
        name = p.upper()
        head = (root / p).read_text(encoding="utf-8")[:600].upper() if (root / p).is_file() else ""
        if any(w in name or w in head for w in ("ABLATION", "DEMO", "PARTIAL")):
            problems.append(f"{p} is labeled ABLATION, DEMO or PARTIAL but is shown as a main run")
if ablation and "ABLATION" not in ablation.upper():
    problems.append(f"the ablation column links {ablation}, which is not an ablation report")
for p in re.findall(r"docs/results/[^)\s]+", readme):
    if re.search(r"DEMO|PARTIAL", p.upper()):
        problems.append(f"README links {p}, a DEMO or PARTIAL report")
if header and "not a result" not in header[5].lower():
    problems.append("the ablation column header does not say it is not a result for the app")
if problems:
    for p in problems:
        bad("check 2: " + p)
else:
    ok("check 2: no DEMO, PARTIAL or ABLATION report is shown as a main result, and the ablation column is labeled")

# ---- check 3: Built rows in the Status table point to code that exists
status = readme.split("## Status", 1)[1] if "## Status" in readme else ""
built = 0
problems = []
for line in status.splitlines():
    if not line.startswith("|") or line.startswith("|---") or line.startswith("| Piece"):
        continue
    cells = [c.strip() for c in line.strip().strip("|").split("|")]
    if len(cells) >= 2 and cells[1].startswith("Built"):
        built += 1
        paths = re.findall(r"`([^`\s]+/[^`\s]*|[^`\s]+\.(?:sh|yml|java|jsx?|md|json))`", line)
        if not paths:
            problems.append(f"'{cells[0][:60]}' is marked Built but names no code or test path")
        for p in paths:
            if not (root / p).exists():
                problems.append(f"'{cells[0][:50]}' points to {p}, which does not exist")
if built == 0:
    bad("check 3: found no Built rows in the Status table")
elif problems:
    for p in problems:
        bad("check 3: " + p)
else:
    ok(f"check 3: all {built} Built rows point to code that exists")

print()
print("HONESTY CHECK: PASSED" if fails == 0 else f"HONESTY CHECK: FAILED ({fails} problems)")
sys.exit(0 if fails == 0 else 1)
PY
