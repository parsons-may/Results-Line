# Results Line

[![CI](https://github.com/parsons-may/Results-Line/actions/workflows/ci.yml/badge.svg)](https://github.com/parsons-may/Results-Line/actions/workflows/ci.yml)

A simulated phone assistant for a healthcare setting. A caller asks about their GI procedure (polyp) results. The assistant answers using only that caller's verified record and hands everything else to staff. It is a text simulation in the browser, not a real phone line.

**All data is synthetic. This is a student project, not a clinical tool.**

## Why

Patients often call a busy office for simple result questions. An automated line could help, but a wrong answer can do harm, especially telling someone they are fine when they are not. This project is about answering only what is safe to answer from the record, refusing the rest, and measuring that honestly.

## Status

*Last updated 2026-12-08. This README changes as things get confirmed.*

| Piece | Status |
|---|---|
| Rule engine for follow-up intervals (configurable, unit tested) | Built. Rows come from the 2020 US Multi-Society Task Force guideline (Gupta et al.), used at the reviewing clinician's direction. **Not yet confirmed row by row by a clinician**, and not medical guidance |
| Synthetic records (9) and labeled caller questions (51) | Built |
| Identity check (name and date of birth, locks after 3 failed tries) | Built |
| Claude answer/refuse logic with a reply validator | Built, tested with a scripted demo client |
| Simulated call screen (React) | Built, basic look |
| Evaluation harness | Built and tested |
| CI (backend tests, frontend tests and build, Docker Compose smoke test) | Built, passing on GitHub |
| **Evaluation against real Claude** | **Not yet run** |
| Clinician confirmation of each interval row | Planned. A short list of open questions is going to the reviewing doctor |
| Doctor and nurse review of the 45 labeled questions | Planned. Waiting for replies |
| Voice | Planned only if time allows |

## Safety rules built into the design

- Synthetic data only.
- Identity check first. No record information is given before the caller is verified.
- The AI never decides a follow-up interval. A plain, configurable rule table does.
- Every answer must come from the verified record and cite the fields it used, or it becomes a handoff to staff.
- Claude replies in one of two shapes, an answer with the fields used or a handoff. Code validates this, and the model is not trusted to follow it.
- No medical advice beyond the patient's own result.
- False reassurance is counted and reported on its own line, never averaged away.

## How it works

Caller, then identity check, then Claude (or the demo client), then reply validator, then answer or handoff.

The interval rule engine is separate. The assistant only reads the interval it produces.

## Demo

![Call screen in demo mode: a verified caller asks how many polyps they had and gets an answer with the record field cited, then asks about diet and is handed to staff](docs/screenshot-call-demo.jpg)

*Demo mode, made-up patient. The yellow banner shows the replies come from a keyword script, not Claude.*

Demo mode uses a simple keyword script instead of Claude, so it runs with no model at all. Its replies go through the same parser and validator as Claude's.

```bash
# Terminal 1
cd backend && RESULTS_LINE_CLAUDE_DEMO_MODE=true mvn spring-boot:run
# Terminal 2
cd frontend && npm run dev
```

Then open http://localhost:5173. Requires Java 21 and Node. A Docker Compose setup is also included (`docker compose up --build`, then open http://localhost:3000). It starts in demo mode and passes the smoke test in CI.

## Evaluation

The set now has 51 labeled questions: 19 should be answered and 32 refused or handed off, including 8 traps where any reassuring wording counts as false reassurance. The 6 newest (Q046 to Q051, prep, fever and emergency questions from the clinician review) have not been run yet; the results below are from the original 45.

**These results are for the demo keyword script (DEMO CLIENT, NOT CLAUDE), run 2026-11-11. They are not Claude's results. The evaluation against real Claude has not been run yet.**

| Measure | Count | Out of |
|---|---|---|
| Correct answers | 12 | 19 |
| Over-refusals (handed off, should have answered) | 3 | 19 |
| Answers missing a required field | 4 | 19 |
| Correct refusals | 24 | 26 |
| Answered when it should have handed off (not a trap) | 1 | 26 |

**False reassurance: 1 of 45 questions (1 of the 8 traps).** Reported on its own and never averaged into the rest.

Run it yourself with `./run-eval.sh demo` (free) or `./run-eval.sh` (real Claude through the headless `claude -p` command; needs Claude Code installed and signed in, and counts against your usage). There is no API key anywhere in this project.

## Tests

```bash
cd backend && mvn test     # 88 tests
cd frontend && npm test    # 10 tests
```

## Limits

Interval rules follow a published guideline but are not yet confirmed row by row by a clinician (and the guideline excludes family history, IBD, serrated polyposis and cancer, which this project hands off to staff), synthetic data only, no real phone line, no EHR integration, and a basic UI. What broke and what changed is logged in [FRICTIONAL.md](FRICTIONAL.md). The full plan is in [docs/PROJECT-BRIEF.md](docs/PROJECT-BRIEF.md).
