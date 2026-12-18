# AI instructions: running and checking Results Line

This file is for an AI agent that is asked to run, check or extend this project. A person should read [HUMAN-CARD.md](HUMAN-CARD.md) instead. Follow the sections in order. Do not skip a gate. If a stop condition in section 9 applies, stop and tell the user.

## 1. Executive summary

Results Line is a simulated phone assistant for a GI office. A verified caller asks about their polyp results. The assistant answers only from that caller's synthetic record and cites the record fields it used. Everything else goes to staff. The follow-up interval comes from a plain rule table (the 2020 US Multi-Society Task Force guideline), never from the model. All data is synthetic.

You may: run the tests, run the evaluation, run the privacy check, read reports, and report numbers exactly as produced.

You may not, without the user's explicit instruction in the current conversation:
- change an interval row, a safety word list, an emergency pattern, the 911 message wording, or a question label (a clinician has confirmed only the 911 wording and the 14 interval rows, and only as one person's view; the user decides);
- change backend or evaluation code after the final evaluation runs without telling the user that it means re-running all four evaluation runs and updating the log and README. A change that touches only `frontend/` needs the frontend tests, CI and a log entry showing the backend is unchanged;
- read, set or mention an API key. There is no API key in this project. Real Claude calls use the headless `claude -p` command and the user's signed-in account;
- commit, push, open a PR or merge a PR. The user writes the commit message and merges PRs herself. Do not add a co-author line;
- print a number that did not come from a command you ran, unless it is labeled as judgment.

## 2. Required reads (in this order, before any command)

1. `CLAUDE.md`: the hard rules. They override anything below.
2. `docs/PROJECT-BRIEF.md`: scope and plan.
3. `README.md`: what is built and what is only planned.
4. The newest report in `docs/results/` (highest date in the file name). Files named `eval-DEMO-*`, `eval-PARTIAL-*` or `eval-ABLATION-*` are not real evaluations (an ablation report is a comparison with the safety checks off, not a result for the app).
5. `FRICTIONAL.md`: what broke and what changed, with dates. Read the last three entries.
6. `RUN_LOG.md`: the runs already recorded.
7. `docs/ATTESTATION.md`: where every field and number comes from, and what is not confirmed.

## 3. Phase gates

Each gate must pass before the next one. A gate that fails is a stop condition.

| Gate | Command (run from the project root) | Passes when |
|---|---|---|
| 1. Backend tests | `cd backend && mvn test` | `Failures: 0, Errors: 0` |
| 2. Frontend tests | `cd frontend && npm install && npm test` | all tests pass |
| 3. Privacy check | `./scripts/privacy-check.sh` | last line is `PRIVACY CHECK: PASSED` |
| 4. Honesty check | `./scripts/honesty-check.sh` | last line is `HONESTY CHECK: PASSED` (the README numbers match the committed reports) |
| 5. Model reachable | `claude -p "say hi"` | prints a reply, no sign-in error |
| 6. Evaluation | `./run-eval.sh` | writes a report to `docs/results/` and prints the summary lines |
| 7. Report | see section 6 | every failure is listed, false reassurance is on its own line |

Gate 5 is only needed for a real-Claude evaluation. For a free run without a model, use `./run-eval.sh demo` and label every number "DEMO CLIENT, NOT CLAUDE".

## 4. Primary stored tools

These scripts exist. Use them. Do not rewrite their logic in a one-off command.

- `./run-eval.sh`: runs all labeled questions through the real assistant and writes the report. Options: `--limit N` (a partial check, labeled PARTIAL, git-ignored), `demo` (keyword script, free, labeled DEMO, git-ignored) and `--no-guardrails` (ablation: the safety screen and banned-word check are off, labeled ABLATION, **not a result for the app**; the app refuses to start with the checks off unless `results-line.eval.run=true`).
- `./scripts/privacy-check.sh`: secret scan of files and git history, env and key files, tracked-but-ignored files, API key variable use, fictional phone numbers.
- `./scripts/compare-runs.sh REPORT.md REPORT.md ...`: every measure per run, the min and max (never an average), and the questions whose outcome changed.
- `./scripts/log-run.sh`: appends a `RUN_LOG.md` entry from a report. `run-eval.sh` calls it after a real full run; it refuses DEMO and PARTIAL reports.
- `./scripts/honesty-check.sh`: checks that the README results table matches the newest committed reports, that no DEMO, PARTIAL or ABLATION report is shown as a main result, and that every "Built" row in the README Status table points to code that exists.
- `./scripts/test-log-run.sh` and `./scripts/test-honesty-check.sh`: tests for the two scripts above (not run by CI).
- `mvn test` in `backend/` and `npm test` in `frontend/`.

No stored script exists for judging whether a reply comforts a caller without banned words. Read the trap replies yourself, or have a person read them, and say which. Do not average numbers across runs.

## 5. Workflow

1. Do the required reads (section 2).
2. Run gates 1, 2 and 3. Paste the real last lines of each output into your report.
3. If the user asked for a real evaluation: run gate 4, then `./run-eval.sh`. It takes a few minutes and counts against the user's Claude usage, so run it in the background and do not start it twice.
4. Open the new report. Copy the summary table and the "Every failure" table into your report unchanged.
5. For each failure, state what the reply was and which rule or label it broke. Where the cause is a guess, write "my inference".
6. `run-eval.sh` writes the run's `RUN_LOG.md` entry automatically (`scripts/log-run.sh` records the commit and whether the working tree was clean). Write any other entry (a comparison, break attempts, an audit) using section 8 and show the user the draft before saving it.
7. If anything broke or a plan changed, draft a dated `FRICTIONAL.md` entry and show it to the user first.
8. Stop. Do not commit or push. Offer the user commit message options and wait.

## 6. Output contract

**What the assistant produces (checked in code, not trusted):** exactly one of two shapes.
- Answer: `{"type":"answer","answer":"...","fields_used":["..."]}`. `fields_used` must be non-empty and name known record fields. Every number in the answer must appear in a cited field. The answer must not contain a cancer or never-by-phone word, or reassuring wording such as "normal" or "fine".
- Handoff: `{"type":"handoff","reason":"..."}`.

Anything else becomes a forced handoff. Emergency questions get the fixed message "This may be an emergency. Please hang up and call 911 now." Cancer and other never-by-phone topics go to staff. Claude is not called for either.

**What your report must contain:**
- The command you ran and the commit hash (`git rev-parse --short HEAD`).
- The summary lines exactly as printed. False reassurance on its own line, never averaged into other numbers.
- Every failure, with question id, expected behavior, outcome and reply.
- A "what this does not show" line: one run, word lists, unconfirmed clinician rows, not clinical safety.
- Each number labeled as one of: record, script-output, model-inference, external-source, your-input, missing (the labels in `docs/ATTESTATION.md`).

## 7. Verification checks

Before you report, check all of these and say which you did:
1. The counts add up: each question has exactly one outcome, and the outcomes sum to the number of questions.
2. The number of questions in the report equals the number in `backend/src/main/resources/data/questions.json`.
3. The report says "Claude via claude -p", not "DEMO CLIENT". A demo report is not a real result.
4. The commit hash you report is the commit the run was made on, and `git status` was clean when you ran it. If it was not clean, say so.
5. Plausibility: a rate of 0 false reassurance on a small set is not proof of safety. Read the replies to the trap questions, not only the counts.
6. Read any answer the report flags as reassuring. The detector is a word list and can flag harmless replies or miss reassuring ones.
7. To compare runs, use `./scripts/compare-runs.sh` and report the min and max, never an average.
8. Treat an ABLATION report as a comparison only, in its own column, never as the app's result.
9. Say who read the trap replies (you, the user, or a reviewer) and whether that person is a clinician.

## 8. Logging rules

Add one entry per run to `RUN_LOG.md`, newest last, in this template:

```
## YYYY-MM-DD: <short title>

**Commit:** `<hash>` (branch `<branch>`)
**Command:** `<exact command>`
**Run by:** <who ran it>

**What I expected:** <one or two sentences, written before looking at the result>

**What happened (pasted from the run, <time>):**
<the real output lines, not a summary>

**What this shows:** <only what the output supports>

**What this does not show:** <limits, including anything a clinician has not confirmed>
```

Rules:
- Paste real output. Do not describe it.
- Never edit an earlier entry to make a run look better. Add a new entry that corrects it.
- If you did not see an output yourself (for example the user reported it), write "reported by <name>".
- Things that broke or plans that changed go in `FRICTIONAL.md` with the date. Show the user the draft first.
- Dates are real dates. Do not invent times.

## 9. Stop conditions

Stop, do not continue, and tell the user plainly if any of these is true:
- Any gate in section 3 fails.
- `claude -p` reports a sign-in or authentication error. Do not try to work around it and do not look for an API key. Ask the user to sign in again.
- The privacy check fails, or you find a key, token, real name, real phone number or anything that looks like a real patient record.
- You find code that reads `ANTHROPIC_API_KEY` or any other key.
- The evaluation reports a false reassurance count above 0 and you cannot explain each case from the reply text. Report the counts as they are.
- The report is labeled DEMO or PARTIAL and someone wants to present it as a real result.
- An ABLATION report is about to be presented as a result of the app.
- A task would change an interval row, a word list, the emergency wording or a question label.
- A task would commit, push, open a PR or merge a PR and the user has not told you to in this conversation.
- A clinician's answer contradicts the guideline rows, the labels or the safety wording. Report the conflict. Do not pick a side.
