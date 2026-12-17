# Attestation: what is verified, what is inferred, what is missing

Results Line is a **simulation with made-up data**. This file says where every field and number the project produces comes from, so a reader can tell what was measured, what Claude produced, what a person decided, and what nobody has confirmed.

**Status of this file (2026-12-17):** Part 4a (the boundary table) is written. Parts 4b (every number traces), 4c (the privacy check and honesty check output, and the failing-gate demo) and 4d (Maya's signed statement) are **not yet written** and are marked below. The file is not an attestation until 4d is signed.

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
| `followUpInterval` (for example "10 years", "3 to 5 years", none) | script-output | `IntervalRuleEngine` and the 14 rows in `application.yml` | The rows are from the 2020 US Multi-Society Task Force guideline (Gupta et al.), used at the reviewing clinician's direction. **A clinician has not confirmed each row.** Not medical guidance. Where the guideline gives no rule, the result is "none" and the call goes to staff. |
| Claude's answer text | model-inference | `claude -p`, then checked by `ReplyParser` and `ReplyValidator` | The validator checks structure, that cited fields exist, that every number appears in a cited field, and a banned-word list. It cannot check that the text is true to the record or that it is not reassuring in unlisted wording. |
| `fieldsUsed` (the record fields a reply cites) | model-inference | Claude names them; the validator checks that each is a real field | A real field can still be the wrong one to cite. |
| Handoff reason text (when Claude hands off) | model-inference | Claude | Shown only when the handoff was Claude's choice. When code forced the handoff, the reason is hidden because it can describe internals. |
| Handoff reason "possible emergency" | script-output | `SafetyScreen` | Fixed text. |
| "I'm not able to help with that, so I'll pass you to a staff member." | script-output | `CallController.HANDOFF_MESSAGE` | Fixed text, not clinician-reviewed. |
| Greeting and identity messages | script-output | `CallController` constants | Fixed text. |
| "This may be an emergency. Please hang up and call 911 now." | external-source | Office phone scripts and a Mayo Clinic page on bleeding after a colonoscopy | **Not clinician-confirmed.** |

### The safety rules

| Field or number | Label | Comes from | Not confirmed or limit |
|---|---|---|---|
| Emergency screen rules for bleeding (including "bleeding a lot", "can't stop", dizziness with bleeding) | your-input | Written by Claude as patterns, from the 911 wording above and Maya's decisions | **Not clinician-confirmed.** Keyword patterns, English only, no negation handling ("I'm not bleeding a lot" still gives 911, on purpose). |
| Emergency screen rules for severe belly pain, chest pain and trouble breathing | your-input | Maya decided on 2026-12-16 that these give the 911 message; Claude wrote the patterns | **Not clinician-confirmed.** Plain chest pain gives 911 by Maya's decision, which is the open question for the doctor. |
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
| Test counts: 229 backend, 13 frontend | script-output | `cd backend && mvn test`, `cd frontend && npm test` | Tests use no real Claude. |
| Token counts (about 77,000 input and 3,500 output per full real run) | script-output | The usage that `claude -p` reports, summed in each eval report | About 1,000 input tokens per call are not explained by our own prompt; I did not confirm the cause. |
| The model that produced the replies | missing | Reports say "account default model" | The model name and version were **not recorded**, so a later run may differ. |
| Clinician confirmation of the interval rows, emergency rules and Q008 and Q010 | missing | Not yet received | Questions for the doctor are listed in the README. |

### The project record

| Field or number | Label | Comes from | Not confirmed or limit |
|---|---|---|---|
| Automatic `RUN_LOG.md` entries (commit, tree state, counts, pasted output) | script-output | `scripts/log-run.sh`, called by `run-eval.sh` | The commit is recorded by the script. |
| Hand-written `RUN_LOG.md` entries and `FRICTIONAL.md` entries | your-input | Written with Claude, approved by Maya before they were added | Claude drafted the wording; the "what I understand now" rows are in Maya's words. |
| Privacy check result | script-output | `./scripts/privacy-check.sh` | Pattern-based. It can miss a secret in an unusual form. |

## 4b. Every number traces (not yet written)

A second table will list each number printed in the README, the human card and the portfolio, with the exact command and the file it came from. I will write it after the docs sweep, because those numbers are not final yet. Known stale numbers right now: the human card still says 159 backend tests, and the README Status table is dated 2026-12-14.

## 4c. The privacy check, the honesty check and the failing gate (not yet written)

To come: the full output of `./scripts/privacy-check.sh` and `scripts/honesty-check.sh` on the final commit, and a demonstration that the gate stops a run when a fake key is present.

## 4d. Maya's statement (not yet written, not signed)

This part is written and signed by Maya in her own words: what she checked herself, what she did not check, and that no number was invented. Claude does not write or sign it.
