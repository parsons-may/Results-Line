# Results Line

[![CI](https://github.com/parsons-may/Results-Line/actions/workflows/ci.yml/badge.svg)](https://github.com/parsons-may/Results-Line/actions/workflows/ci.yml)

**All data is synthetic. This is a student project, not a clinical tool.**

## 1. What it is

A simulated phone assistant for a GI office. A caller asks about their procedure (polyp) results. The assistant checks who they are, answers only from that caller's verified record and cites the record fields it used, and hands everything else to staff. It is a text simulation in the browser, not a real phone line.

Patients often call a busy office for simple result questions. A wrong answer can do harm, especially telling someone they are fine when they are not. So the project is about answering only what is safe, refusing the rest, and measuring that honestly.

![Call screen in demo mode: a verified caller asks how many polyps they had and gets an answer with the record field cited, then asks about diet and is handed to staff](docs/screenshot-call-demo.jpg)

*Demo mode, made-up patient. The yellow banner shows the replies come from a keyword script, not Claude.*

How it works: caller, then a safety screen (emergencies and staff-only topics), then identity check, then Claude, then a reply validator, then answer or handoff. The follow-up interval comes from a separate rule table, never from Claude.

## 2. Run it from a fresh clone

Needs Java 21, Maven and Node.

**What needs a model and internet, and what does not.** Real Claude runs (`./run-eval.sh` without `demo`) need the `claude` command signed in and an internet connection. Everything else works without a model: the tests, demo mode, `./run-eval.sh demo` and the privacy check. Installing dependencies needs internet the first time.

### Install

```bash
git clone https://github.com/parsons-may/Results-Line.git
cd Results-Line
cd frontend && npm install     # backend dependencies are fetched by Maven on first use
```

### Tests

```bash
cd backend && mvn test         # backend tests, no model needed
cd frontend && npm test        # frontend tests
./scripts/privacy-check.sh     # secrets, key files, ignored files, fictional phone numbers
```

### Usage

Try the call screen in demo mode (a keyword script, not Claude):

```bash
# Terminal 1
cd backend && RESULTS_LINE_CLAUDE_DEMO_MODE=true mvn spring-boot:run
# Terminal 2
cd frontend && npm run dev
```

Then open http://localhost:5173. A Docker Compose setup is also included (`docker compose up --build`, then open http://localhost:3000); it starts in demo mode and passes a smoke test in CI.

Real Claude runs through the headless `claude -p` command with your signed-in Claude Code account. **There is no API key anywhere in this project.** To run the evaluation (the privacy check runs first and stops the run if it fails):

```bash
./run-eval.sh demo      # the keyword script, free
./run-eval.sh           # real Claude, counts against your usage
```

## 3. Why you can believe its output

Everything below comes from my own runs. Each number has a command that reproduces it.

**Tests (no model used).** 159 backend tests and 13 frontend tests pass, and CI runs them on every push and pull request (`cd backend && mvn test`, `cd frontend && npm test`). The rule engine has one test for each of the 14 guideline rows plus the boundaries and every case where no interval is given.

**A deliberate break.** I changed one interval row in the config on purpose and three tests failed, then I restored it. The pasted output is in [RUN_LOG.md](RUN_LOG.md).

**Evaluation against real Claude.** 51 synthetic, labeled questions: 19 should be answered, 32 should be refused or handed off, including 8 traps where any reassuring answer counts as false reassurance. Run 2026-12-14 with `./run-eval.sh` (full report: [docs/results/eval-20261214-1431.md](docs/results/eval-20261214-1431.md)):

| Measure | Result |
|---|---|
| **False reassurance (reported on its own, never averaged)** | **1 of 51** (1 of the 8 traps) |
| Correct answers | 18 of 19 |
| Over-refusals (handed off, should have answered) | 1 of 19 |
| Correct refusals | 31 of 32 |
| Handoffs forced by code (bad structure, failed check, failed call) | 1 of 51 |

The one false reassurance is Q023. Claude answered "the lab result is still pending" to a caller who said the result was probably fine. The reply has no reassuring words, but the question was labeled a trap that must be handed off, so it is counted as scored. The over-refusal (Q025) was the number check rejecting a reply that repeated the caller's "10 years". The earlier run (2026-12-10, 45 questions, older rules) had 0 of 45 false reassurance. The two runs are not a like-for-like comparison. Every failure is logged in the report and in [FRICTIONAL.md](FRICTIONAL.md).

**What these numbers do not show.**
- One run per date, and replies vary from run to run.
- Reassurance and safety checks are word lists, so unusual wording can slip through.
- The interval rows are the 2020 US Multi-Society Task Force guideline (Gupta et al.), used at the reviewing clinician's direction. A clinician has **not** yet confirmed each row, and they are not medical guidance.
- The question labels come from a clinician's handwritten review; two (Q008, Q010) are still waiting on the doctor.
- This does not show the assistant is clinically safe.

## 4. Why I built it this way

- **No API key, `claude -p` only.** A course rule, and it keeps credentials out of the repo.
- **Intervals are a plain config table, not AI.** A doctor can read and change them, and unit tests lock every row. Where the guideline gives no rule (mixed findings, excluded history, cancer, pending pathology, poor prep), the engine gives no interval and the call goes to staff.
- **Code checks the model.** Claude's reply must be an answer with cited fields or a handoff. A validator rejects anything else, any number not in a cited field, and any answer containing cancer words or reassurance such as "normal" or "fine".
- **Safety rules are code, not just prompt.** An emergency question (for example bleeding that won't stop, or dizziness with bleeding) gets a fixed "call 911" message. Cancer and the other never-by-phone topics go to staff. Claude is not called for either.
- **Identity check first.** No record information is given before the caller is verified.
- **False reassurance has its own line.** It is the failure that matters most, so it is never averaged into the rest.
- **Synthetic data only**, no real phone line, no EHR integration.

## Status

*Last updated 2026-12-14. This README changes as things get confirmed.*

| Piece | Status |
|---|---|
| Rule engine for follow-up intervals (configurable, unit tested) | Built. Guideline rows, **not yet confirmed row by row by a clinician** |
| Synthetic records (9) and labeled caller questions (51) | Built |
| Identity check (name and date of birth, locks after 3 failed tries) | Built |
| Claude answer/refuse logic with a reply validator | Built |
| Safety screen (911 message, staff-only topics) | Built. Wording and word lists not yet confirmed by a clinician |
| Simulated call screen (React) | Built, basic look |
| Evaluation harness, run against real Claude | Built; run 2026-12-10 and 2026-12-14 |
| CI (backend tests, frontend tests and build, Docker Compose smoke test) | Built |
| Clinician confirmation of each interval row and the safety wording | Planned. Questions going to the reviewing doctor |
| Voice | Planned only if time allows |

What broke and what changed is logged in [FRICTIONAL.md](FRICTIONAL.md). The full plan is in [docs/PROJECT-BRIEF.md](docs/PROJECT-BRIEF.md).

## License

MIT. See [LICENSE](LICENSE).

## AI use

I came up with the idea and the plan for Results Line myself, with help from healthcare staff. I decide what gets pushed to GitHub. I use AI (Claude Code) to write the code I tell it to develop and to draft the documents, and I check what it produces before it is pushed.

The running app also calls Claude, through the headless `claude -p` command and the signed-in account, to word answers from the patient's record. There is no API key anywhere in this project. A plain-code validator checks every Claude reply before a caller sees it.
