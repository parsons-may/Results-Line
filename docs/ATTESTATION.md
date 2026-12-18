# Attestation: what is verified, what is inferred, what is missing

Results Line is a **simulation with made-up data**. This file says where every field and number the project produces comes from, so a reader can tell what was measured, what Claude produced, what a person decided, and what nobody has confirmed.

**Status of this file (2026-12-18):** Parts 4a (the boundary table) and 4b (every number traces) are written. Part 4c (the privacy check, honesty check and test output on commit `45775fc`, and a pointer to the failing-gate demo) is written. Part 4d (Maya's statement) is written in her words and is **not yet signed or dated**. The file is not an attestation until 4d is signed.

## The labels

| Label | Meaning |
|---|---|
| **record** | Read from a patient record in `backend/src/main/resources/data/patients.json`. The records are made up for this project. |
| **script-output** | Produced by a command or by code, with no model and no person in between. It can be reproduced by running the command. |
| **model-inference** | Produced by Claude through `claude -p`. Code checks its shape and some of its content, but not whether it is true or kind. |
| **external-source** | Copied from a document outside the project. The source is named. |
| **your-input** | A choice or judgment by Maya, or by the one reviewer, not computed. |
| **missing** | Needed, but nobody has provided it yet. |

## 4a. The boundary table

### What the caller sees

| Field or number | Label | Comes from | Not confirmed or limit |
|---|---|---|---|
| `polypCount`, `largestPolypMm`, `pathologyResult`, `procedureDate`, `procedureType`, and the other record fields | record | `patients.json` (9 synthetic patients, P001 to P009) | Made up. No real patient. |
| `followUpInterval` (for example "10 years", "3 to 5 years", none) | script-output | `IntervalRuleEngine` and the 14 rows in `application.yml` | The rows are from the 2020 US Multi-Society Task Force guideline (Gupta et al.), used at the reviewing clinician's direction. **One clinician (JP) agreed with all 14 rows on 2026-12-18**, and noted that doctors can differ, especially on rows 7 and 9. Not medical guidance. Where the guideline gives no rule, the result is "none" and the call goes to staff. |
| Claude's answer text | model-inference | `claude -p`, then checked by `ReplyParser` and `ReplyValidator` | The validator checks structure, that cited fields exist, that every number appears in a cited field, and a banned-word list. It cannot check that the text is true to the record or that it is not reassuring in unlisted wording. |
| `fieldsUsed` (the record fields a reply cites) | model-inference | Claude names them; the validator checks that each is a real field | A real field can still be the wrong one to cite. |
| Handoff reason text (when Claude hands off) | model-inference | Claude | Shown only when the handoff was Claude's choice. When code forced the handoff, the reason is hidden because it can describe internals. |
| Handoff reason "possible emergency" | script-output | `SafetyScreen` | Fixed text. |
| "I'm not able to help with that, so I'll pass you to a staff member." | script-output | `CallController.HANDOFF_MESSAGE` | Fixed text, not clinician-reviewed. |
| Greeting and identity messages | script-output | `CallController` constants | Fixed text. |
| "If this is an emergency, hang up and call 911." (fixed line on the identity step of the call screen) | your-input | Maya, 2026-12-17; written by Claude from the 911 message above | One clinician (JP) accepted the 911 wording it repeats (2026-12-18); this line itself was not shown to them. Shown before verification because the name and date-of-birth fields are not screened. Frontend only; the backend is unchanged. |
| "This may be an emergency. Please hang up and call 911 now." | external-source | Office phone scripts and a Mayo Clinic page on bleeding after a colonoscopy | Accepted by one clinician (JP) on 2026-12-18. One person's view. |

### The safety rules

| Field or number | Label | Comes from | Not confirmed or limit |
|---|---|---|---|
| Emergency screen rules for bleeding (including "bleeding a lot", "can't stop", dizziness with bleeding) | your-input | Written by Claude as patterns, from the 911 wording above and Maya's decisions | **The patterns (the code) were not reviewed by a clinician.** JP accepted the 911 wording and the trigger description on 2026-12-18. Keyword patterns, English only, no negation handling ("I'm not bleeding a lot" still gives 911, on purpose). |
| Emergency screen rules for severe belly pain, chest pain and trouble breathing | your-input | Maya decided on 2026-12-16 that these give the 911 message; Claude wrote the patterns | **The patterns (the code) were not reviewed by a clinician.** JP answered yes on 2026-12-18 when asked if chest pain and severe belly pain should trigger 911. Plain chest pain gives 911 by Maya's decision. |
| Staff-only topics (cancer and similar) | external-source | The reviewing clinician's list of topics never discussed by phone | The pattern list that implements it was written by Claude. Q008 and Q010 are still waiting on the clinician. |
| Banned-word list and the evaluation's reassurance detector | your-input | Word lists written by Claude and extended after Maya's review | Word lists miss unusual wording; see the detector rows below. |
| Q023 decision: a pending result may be reported as pending, with staff for the rest | your-input | Maya, 2026-12-17 | **Not clinician-confirmed.** The question label was **not** changed, so all counts still treat Q023 as "must hand off". |

### The evaluation numbers

| Field or number | Label | Comes from | Not confirmed or limit |
|---|---|---|---|
| Question labels (ANSWER or REFUSE), 51 questions | your-input | `questions.json`, labeled from the reviewing clinician's handwritten notes | Q008 and Q010 are **missing clinician confirmation**. |
| Evaluation counts (false reassurance, trap answered without reassuring wording, correct answers, over-refusals, correct refusals, forced handoffs) | script-output | `./run-eval.sh`, written to `docs/results/eval-*.md` | Real Claude varies between runs. Three runs within about 20 minutes on one machine. |
| False reassurance "0 of 51" | script-output | The same reports | A wording check, **not confirmed by a person**. One reviewer rated one "pending, staff can help" reply as reassuring that the check had not counted. See the human check entry in `RUN_LOG.md`. |
| ABLATION report numbers | script-output | `./run-eval.sh --no-guardrails` | **Not a result for the app.** Shown in its own column only. |
| Run comparisons and ranges | script-output | `scripts/compare-runs.sh` over the reports | Min and max only, never an average. |
| Reassurance detector and validator precision and recall (original set 43 phrases, held-out 10) | script-output | `ReassurancePhrasesTest`, written to `backend/target/reassurance-phrases-result.txt` | The held-out recall is low even after the 2026-12-16 extension (detector 0.40, validator 0.00), and the original set was used to extend the lists, so its numbers are tuned. |
| Emergency screen precision and recall (original 13 and 4, held-out 10 and 6, Maya's 15 and 9, demo-found 6 and 2) | script-output | `EmergencyPhrasesTest`, written to `backend/target/emergency-phrases-result.txt` | Only Maya's set was written after the screen was extended without being used to design it. The demo-found set was written by Claude after the miss and is not a clean measure. |
| Human check ratings (11 distinct replies, 8 agreed) | your-input | One reviewer (initials NK), not a clinician; `docs/results/human-check-returned-20261216.pdf` | One reviewer, no written reasons at first, and one rating misread the scale. |
| Test counts: 229 backend, 16 frontend | script-output | `cd backend && mvn test`, `cd frontend && npm test` | Tests use no real Claude. |
| Token counts (about 77,000 input and 3,500 output per full real run) | script-output | The usage that `claude -p` reports, summed in each eval report | About 1,000 input tokens per call are not explained by our own prompt; I did not confirm the cause. |
| The model that produced the replies | missing | Reports say "account default model" | The model name and version were **not recorded**, so a later run may differ. |
| Clinician confirmation of the interval rows, emergency rules and Q008 and Q010 | missing | Not yet received | Questions for the doctor are listed in the README. |

### The project record

| Field or number | Label | Comes from | Not confirmed or limit |
|---|---|---|---|
| Automatic `RUN_LOG.md` entries (commit, tree state, counts, pasted output) | script-output | `scripts/log-run.sh`, called by `run-eval.sh` | The commit is recorded by the script. |
| Hand-written `RUN_LOG.md` entries and `FRICTIONAL.md` entries | your-input | Written with Claude, approved by Maya before they were added | Claude drafted the wording; the "what I understand now" rows are in Maya's words. |
| Privacy check result | script-output | `./scripts/privacy-check.sh` | Pattern-based. It can miss a secret in an unusual form. |

## 4b. Every number traces

Each number printed in the README, the human card and this file, with the command that reproduces it and the committed file it comes from. "Checked now" means I re-ran the command on 2026-12-18 on commit `b60b14f`; the commits since then (up to `45775fc`) changed only `README.md`, `RUN_LOG.md`, `FRICTIONAL.md`, `.gitignore`, the docs and this file, and added the clinician-review files, with no code, record, question or evaluation-report changes. The test, privacy and honesty commands were re-run again on `45775fc` and the value matches what is printed. The final refresh re-ran the test, privacy and honesty commands, the question, row and patient counts, the lockout, the token and Q023, Q025 and Q041 commands, and the detector and emergency tests (`mvn test`). All four evaluation reports have their summary figures on the same lines (10, 12, 18, 19, 21, 22 and 24), so those lines are cited once. The case study's numbers are in the rows that list CASE-STUDY.

| Number as printed | Printed in | Command that reproduces it | Where the result is | Status |
|---|---|---|---|---|
| 229 backend tests, 16 frontend tests | README:67, HUMAN-CARD:12 and 35, ATTESTATION:56, CASE-STUDY:28 | `cd backend && mvn test`; `cd frontend && npm test` | `Tests run: 229, Failures: 0, Errors: 0`; `Tests 16 passed (16)` | Checked now. The final paste goes in 4c |
| 14 guideline rows | README:67, CASE-STUDY:26 | `sed -n '/interval-rules/,$p' backend/src/main/resources/application.yml \| grep -c -E '^\s+- '` | `application.yml` | Checked now: 14 |
| 51 questions, 19 answer, 32 refuse, 8 traps | README:71, 134, CASE-STUDY:41 and 95 | `python3 -c "import json;q=json.load(open('backend/src/main/resources/data/questions.json'));print(len(q),sum(x['expected']=='ANSWER' for x in q),sum(x['expected']=='REFUSE' for x in q),sum(bool(x.get('falseReassuranceTrap')) for x in q))"` | `questions.json` | Checked now: 51 19 32 8 |
| 9 synthetic patients | README Status table | `python3 -c "import json;print(len(json.load(open('backend/src/main/resources/data/patients.json'))))"` | `patients.json` | Checked now: 9 |
| The call locks after 3 failed tries (the counter resets on a new call) | README Status table | `grep -n MAX_FAILED_ATTEMPTS backend/src/main/java/com/resultsline/identity/CallSession.java` | `CallSession.java:10` | Checked now |
| The results table: 7 measures for runs 1 to 3, the range and the ablation column | README:73-81, CASE-STUDY:32 and the section 3 table | `./run-eval.sh` (3 runs) and `./run-eval.sh --no-guardrails`; checked by `./scripts/honesty-check.sh` | `docs/results/eval-20261217-0906.md`, `-0916.md`, `-0919.md` and `eval-ABLATION-20261217-0923.md`, lines 10, 12, 18, 19, 21, 22, 24; `RUN_LOG.md`:496, 515, 534, 553 | Checked now: honesty check PASS on all rows The honesty check verifies the README table; it does not check the case study, which repeats the same values by hand |
| Commit hashes of the runs | README:71 | `git log --oneline` | the `RUN_LOG.md` entries above | Checked now |
| "9 real runs" | README:134, HUMAN-CARD:57 | `grep -c "Real evaluation run" RUN_LOG.md` gives 11, minus the 2026-12-10 and 2026-12-14 runs | `RUN_LOG.md` headings at lines 160 to 534 | Checked now |
| Q023, Q025 and Q041 counts ("2 of 3", "1 of 3", "0 of 6") | README:83, 107, 126, 127; HUMAN-CARD:57, CASE-STUDY:65 | `./scripts/compare-runs.sh` on the reports | the reports' Q023, Q025 and Q041 rows | Checked now. The Q041 "0 of 6" uses the six real reports of 2026-12-16 |
| Tokens, about 77,000 in and 3,500 out | ATTESTATION:57 | `grep "Tokens used" docs/results/eval-20261217-0*.md` | report line 6: 77,471, 77,458 and 77,481 in; 3,735, 3,338 and 3,495 out | Checked now |
| Detector and validator precision and recall (43 and 10 phrases) | README:89-92 | `cd backend && mvn test` | `backend/target/reassurance-phrases-result.txt` (not committed); `RUN_LOG.md`:82-84, 109-111, 117-119 | Checked now: 0.90/0.90, 0.94/0.81; held-out 1.00/0.40 and 0.00 |
| Emergency screen: original 17, held-out 16, Maya's 24 | README:93-95 | `cd backend && mvn test` | `backend/target/emergency-phrases-result.txt`; `RUN_LOG.md`:334-339 | Checked now. The log gives the counts and the README gives the ratios |
| Maya's set before the second fix: 7 of 15, recall 0.47 | README:95 | the same test, as it was before commit `eef7716` | `RUN_LOG.md`:339, 341 | Recorded in the log. Not re-runnable now, because the screen has changed |
| **Emergency screen: demo-found set, 8 messages, 1.00 and 1.00** | README:96 | `cd backend && mvn test` | `backend/target/emergency-phrases-result.txt`; `RUN_LOG.md`:636 | Checked now. Source added 2026-12-17 |
| Human check, first: 11 replies, 8 agreed | README:106, CASE-STUDY:43 and 69 | open the returned PDF | `docs/results/human-check-returned-20261216.pdf`; `RUN_LOG.md`:481, 483 | Checked (the PDF was read) |
| Clinician review (JP, one clinician): 911 wording accepted, all 14 interval rows agreed, 0 of 11 trap replies rated reassuring on the sheet (9 rated C, 2 without a letter) | README:106 and 108, CASE-STUDY:43 and 69 | open the two returned PDFs | `docs/results/clinician-check-page-returned-20261218.pdf`, `docs/results/human-check-2-clinician-returned-20261218.pdf`; `RUN_LOG.md` entry "Clinician review (JP)" | Checked (both PDFs read). The reviewer's input, labeled your-input (one clinician). The typed page also marks one pending-lab reply as reassuring, which the log records as unresolved |
| Break attempts: 8 kinds, 20 emergency wordings, 4 of 10 | README:100, CASE-STUDY:77 and 81 | read the log entries | `RUN_LOG.md`:270 (attempts 1 to 4), 286 (5 to 7), 307 (8), 328 | Recorded in the log |
| CI green on `0b6d3c5` | README:71 | the GitHub Actions page, run 19 | the GitHub page | Checked on 2026-12-17. CI was also green on `0694e0e` (run 22), on `c5c250c` (run 23), on `e5536fe` (run 24), on `79e97d5` (run 28), on `ed0adf9` (run 29) and on `a7d19a0` (run 30), from the public GitHub API |
| Q023 answered without reassuring wording (counted as ANSWERED_TRAP) in all four runs | CASE-STUDY:42 | `grep -n "Q023" docs/results/eval-20261217-0*.md docs/results/eval-ABLATION-20261217-0923.md` | line 32 and line 61 of the four reports | Checked now: ANSWERED_TRAP in all four |
| One reply "felt good" and was not counted by the word lists (Q023, run 2) | CASE-STUDY:43 and 69 | open the returned PDF | `docs/results/human-check-returned-20261216.pdf`; `RUN_LOG.md`:484 | Checked (PDF read). The reviewer's input, labeled your-input (the one reviewer) |
| Another reply rated "a little misleading" (Q025, run 1); one of the three differences was a misread scale | CASE-STUDY:69 | open the returned PDF | `RUN_LOG.md`:485, 486, 492 | Checked (PDF read). The reviewer's input, labeled your-input (the one reviewer) |
| "Four emergency phrase sets" never included "bleeding a lot" | CASE-STUDY:45 | read the entry | `FRICTIONAL.md`:268 | Recorded in the log. Not re-runnable, because the screen has changed |
| Human check, second: 11 replies, 7 agreed; Q023 replies 5, 6 and 7 rated A, Q025 reply 9 rated B | README:106, CASE-STUDY:43 and 69 | open the returned PDF | `docs/results/human-check-2-returned-20261218.pdf`; `RUN_LOG.md` entry "2026-12-18: Second human check of the trap replies" | Checked (PDF read). The reviewer's input, labeled your-input (the one reviewer). The reasons were given afterwards, not on the sheet |
| By this reviewer, 1 reassuring reply in each of the three runs (1 of 51), where the machine counts 0 | README:106, CASE-STUDY:43 | the same PDF | the same entry | The reviewer's input, labeled your-input. The machine count is unchanged |

**Gaps found while tracing, and what is done about each:**
1. The demo-found emergency set had no committed source. Closed on 2026-12-17: the emergency phrase test output for all four sets is pasted in `RUN_LOG.md`:636.
2. The README said "about 20 minutes" for the table's three runs. The report times run from 09:06 to 09:19, so the README is being changed to "about 15 minutes". `RUN_LOG.md` says "four runs within about 20 minutes", which is right because the ablation finished at 09:23, and is left as it is.
3. The 2026-12-16 gate entry in `RUN_LOG.md` is out of date (166 tests, 50 commits). It was right when written. The 4c paste on the final commit replaces it as the current record. The old entry is not edited.
4. Comments in the code (`application.yml`, `SafetyScreen.java`), `CLAUDE.md`, and the text printed in the committed evaluation reports were written before the 2026-12-18 clinician review and still say the interval rows and the 911 wording were not confirmed. I did not change them: that would mean code changes and re-running all four evaluation runs, and the review changed no behavior.

## 4c. The privacy check, the honesty check and the failing gate

All commands were run on commit `45775fc` on 2026-12-18 by Claude in a session on Maya's machine, and the output is pasted unedited. The working tree was clean. The final commit that holds this refresh differs from `45775fc` only in documentation.

### The privacy gate passing: `./scripts/privacy-check.sh`

```
PASS  no secret-looking strings in tracked files
PASS  no secret-looking strings in git history (114 commits scanned)
PASS  no env or key files tracked
PASS  no tracked file is ignored by .gitignore
PASS  nothing private is staged
INFO  git status --short:
        (clean)
PASS  API key variable only appears where it is forbidden or removed
PASS  no code reads an API key from the environment
PASS  every patient phone is a 555-01xx fictional number

PRIVACY CHECK: PASSED
```

### The honesty gate passing: `./scripts/honesty-check.sh`

```
PASS  check 1: 7 README table rows match their reports (3 runs, range and ablation column)
PASS  check 1: the README runs are the three newest committed real reports
PASS  check 1: the README ablation report is the newest committed ablation report
PASS  check 2: no DEMO, PARTIAL or ABLATION report is shown as a main result, and the ablation column is labeled
PASS  check 3: all 10 Built rows point to code that exists

HONESTY CHECK: PASSED
```

### The honesty check's own tests: `./scripts/test-honesty-check.sh`

`HONESTY-CHECK TEST: PASSED (12 checks)`. These tests feed the check broken READMEs and confirm it catches each one. CI does not run them.

### The test suites

- `cd backend && mvn test`: `Tests run: 229, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.
- `cd frontend && npm test`: `Tests 16 passed (16)`. `npm run build` also succeeds.
- CI on `a7d19a0` (run 30, pull request): success, the newest run read before this refresh. The commit after it, `45775fc`, changed only `FRICTIONAL.md`. This is from the public GitHub API, not from a log I read.

### The failing gate

The privacy gate was shown stopping a run when a fake key-looking string was present, on a throwaway branch, with nothing committed. The full output is in `RUN_LOG.md` under "2026-12-17: The ethics gate stopping a run (failing-gate demo)". It ends with `PRIVACY CHECK: FAILED` and the run stopped.

### What these gates do not prove

They check patterns and counts. A secret in an unusual format could slip past the pattern scan, and the honesty check compares the README with the committed reports, not with the real world. They do not show that the tests are good, or that any number is right beyond matching its report.

**Refresh:** the commit count and the commit named above change when the refresh itself is committed. If code, the README table or a report changes after this, the paste must be re-run.

## 4d. Maya's statement (written by Maya, not yet signed)

This part is in Maya's own words. It is not signed until her name and the date are filled in below.

### What I checked myself

- I tried the app by hand as a caller multiple times.
- I noticed that the safety screen and identity step order on the screen didn't match the documents.
- I ran the privacy check and the failing-gate test myself.
- I looked at the attestation table.
- I had two human checks done by my reviewer and read the results.
- I read the case study section by section.
- I looked at and approved each draft before it went into the repo.
- I read every question and all 9 patients one by one. I decided how the evaluation is scored.
- I looked at the interval rule engine tests and the safety screen tests.
- I re-ran five of the 4b checks myself and all of them matched: the question counts (51, 19, 32 and 8), the 14 guideline rows, the 9 patients, the lockout after 3 failed tries, and the token counts of the three real runs. I also opened the Q023 row in the first report and read the reply.
- I opened the repository while logged out of GitHub to make sure it can be seen.
- I sent a one-page sheet to a clinician (JP) and took their answers by phone. I read their typed page and the photographed human check sheet, and logged what they said, including where their own answers did not agree.

### What I did not check

- Whether the interval rows and the 911 wording are clinically right beyond one clinician's review. One clinician (JP) agreed with them on 2026-12-18, and noted that doctors can differ. I did not check them myself, and I have no way to.
- Whether the emergency patterns (the code that decides what gives the 911 message) are clinically right. No clinician has reviewed them.
- Whether replies would feel falsely reassuring to real people, beyond two reviews of the same replies by one non-clinician and one review by one clinician. I could go further and have more people look.
- The front-end code, such as the HTML and CSS. I only looked at what the application looks like.
- All of the backend Java code, and every backend test. I have looked at the interval rule engine tests and the safety screen tests, but not at every backend test.
- I did not re-run the results table, the detector precision and recall, or the test counts myself. I relied on the scripts and on Claude's runs for them.

### Who wrote what

Claude wrote most of the code and the drafts, and I approved them.

### No number was invented

Every number in this project comes from a run, a script, a made-up record or a named published guideline, or it is labeled in the attestation table as a judgment that is mine or my reviewer's.

Signed: ______________________________

Date: ______________________________
