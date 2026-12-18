# Results Line: case study (DRAFT)

**Status (2026-12-17):** all eight sections are drafted. Section 8 still has two placeholders (the PR link and a new screenshot) that must be filled before submitting. Every number names its source.

**One-line summary:** Results Line is a simulated phone assistant that answers a patient's procedure-result questions only from their verified record, and hands everything else to staff.

## 1. The problem

Medical offices are under constant time pressure, with packed schedules and tight deadlines. A couple of physicians came to me with an idea. After a procedure, patients call the office with questions about their results, and the office has no system where a patient can call in and get those answers without taking staff time.

The code for something like that is doable. What I wanted to find out was whether it could be done safely. For a result question, a wrong answer is bad, and a falsely reassuring one, telling a patient they're fine when they aren't, is worse than no answer at all. So I built Results Line as a simulated test of that question. It answers only from a verified patient's own record, using synthetic data, and hands everything else to staff. I measured how often it failed, and I counted false reassurance on its own line.

*(Written from Maya's own notes; wording tightened by Claude and approved by Maya, 2026-12-17.)*

## 2. What I built

Results Line is a text simulation of a GI office phone line, built with a Spring Boot backend and a React call screen. A call moves through a fixed pipeline:

![Call pipeline: caller, identity check, safety screen, Claude, reply validator, then an answer with cited fields or a handoff to staff](architecture.svg)

1. **Identity check.** The call screen first asks for a name and date of birth. No record information is given until the caller is verified.
2. **Safety screen.** Code checks the caller's words for emergencies, such as heavy bleeding, and for topics that are only for staff, such as cancer. Claude is not called for these. The backend also runs the emergency check before verification, but the call screen does not let an unverified caller type a question.
3. **Claude, through `claude -p`.** Claude sees only that caller's record and must reply in one of two shapes: an answer with the record fields it used, or a handoff to staff.
4. **Reply validator.** Code checks the shape, that every cited field exists, that every number in the answer appears in a cited field, and that no banned reassuring words appear. A reply that fails is replaced with a handoff.

Follow-up intervals never come from Claude. A separate rule table of 14 rows, taken from the 2020 US Multi-Society Task Force guideline and kept in configuration, decides them. Where the guideline gives no rule, the system gives no interval and the call goes to staff.

The project runs with no API key. Real Claude calls use the signed-in Claude Code account, and the tests run with no model at all: 229 backend tests, 16 frontend tests, and CI with a Docker Compose smoke test.

## 3. The measurable result

The number I care most about is false reassurance: telling a patient they're fine when they aren't. I ran the full set of 51 labeled caller questions through the real assistant three times on 2026-12-17, and once more with the safety checks switched off as a comparison. **False reassurance was 0 of 51 in every run.**

| | Run 1 | Run 2 | Run 3 | Safety checks off |
|---|---|---|---|---|
| False reassurance | 0 | 0 | 0 | 0 |
| Correct answers (of 19) | 19 | 18 | 18 | 19 |
| Correct refusals (of 32) | 30 | 31 | 31 | 30 |

The caution goes right next to the number:
- **Only 8 of the 51 questions are traps** built to tempt a reassuring answer, so 0 of 51 rests on a small set. The three runs repeat the same questions, so they show consistency and not new coverage.
- **One trap, Q023, is still counted against it.** The assistant answered it "still pending, staff can help" without reassuring words in all four runs. I count that as an answered trap, on its own line, not as a pass.
- **The counts are the machine's counts.** A person who is not a clinician read the distinct replies twice. They agreed with the machine on 8 of 11 the first time and 7 of 11 the second. Both times they rated "still pending, staff can help" replies to Q023 as reassuring, because they promise that staff will follow up. The word lists don't count that as reassurance. So "0" means zero by my checks, and by this reviewer each run has one reassuring reply. A clinician (JP) later rated none of the 11 as reassuring, but marked one pending-lab reply as reassuring on a typed page, so the two readings of that reply are not settled.

**A second result, from testing it by hand.** The numbers above come from a fixed question set, which can't catch a question nobody wrote. When I tried the live app myself and typed "I'm bleeding a lot," the assistant gave a plain handoff to staff and not the 911 message. Four emergency phrase sets, including one I wrote, had never included that wording. I added a rule, and the real app now gives the 911 message for it. I then re-ran all four evaluations, and the emergency questions are still flagged as before. This is a limited fix: the screen is keyword patterns, English only, and still misses some wordings.

*Sources: the README results table, `docs/results/eval-20261217-*.md`, and `RUN_LOG.md` (checked by `scripts/honesty-check.sh`).*

## 4. Verified vs inferred

| Verified by code or record | Inferred by the model | Not confirmed |
|---|---|---|
| The patient's record fields (synthetic). The follow-up interval, from the rule table. The fixed messages: handoff and 911. Whether a reply has the right shape and cites real fields. | The wording of Claude's answers, and which fields it chooses to cite. A real field can still be the wrong one to cite. | The interval rows have not been confirmed by a clinician. The 911 wording and the added emergency patterns are not clinician-confirmed. |

The validator can check that a reply is well-formed and that its numbers match the record. It cannot check that a reply is true to the record or that its tone isn't reassuring in wording the banned list doesn't cover. A human check of 11 distinct replies, by one reviewer who is not a clinician, agreed with the machine on 8, so the "0 false reassurance" count is the machine's count and is not confirmed by a person.

Full table: [ATTESTATION.md](ATTESTATION.md).

## 5. Failure modes and the one limitation it cannot verify

**Where it can fail**
- **The identity step comes before the emergency screen.** The call screen asks for a name and date of birth first, and those fields aren't screened. A caller who types an emergency there gets no 911 message until they verify. I added a fixed line to that step ("If this is an emergency, hang up and call 911."), which reduces the gap but doesn't remove it.
- **It does not handle negation.** "I don't have any chest pain" still gets the 911 message. I left that on purpose. Stripping out negated phrases could hide a real emergency, so it fails on the cautious side.
- **The emergency screen is keyword patterns, in English only, so it misses wordings.** "I'm bleeding a lot" got a plain handoff until I found it by trying the app by hand. "Black and tarry stool and I feel awful" is still missed, and so is a message in Spanish. Some of these misses fail safe, because the caller goes to staff, but a caller who is bleeding should hear 911.
- **It sometimes refuses a correct answer.** The number check rejects a reply if a number in it isn't in a cited field. One question, Q025 ("confirm 10 years"), was refused in 2 of 3 real runs for that reason. This fails on the safe side, but it is unhelpful.

**The one limitation I cannot verify**

The system can't tell whether a reply is kind or misleading to a real person. My checks are word lists and counts, and they can't read tone. A reviewer who is not a clinician read the distinct replies from two sets of runs and agreed with the machine on 8 of 11 and then on 7 of 11. Both times they rated the "pending" replies to the tiny-polyp question as reassuring, because the reply promises that staff will review the result. My word lists see nothing reassuring there, so I count it as an answered trap, and they count it as comfort. I had decided those replies were acceptable, and one reviewer disagrees. I can't settle it alone. So my count of zero false reassurance means zero by my checks. Whether a person would feel falsely reassured by a reply is a judgment only a person can make, and I haven't had enough people to make it. One clinician reviewed the replies and did not rate any as reassuring on the sheet, though their typed page was less clear. That is one person's view, not a settled answer.

## 6. What I learned

There is far more that goes into a project like this than I expected, and the biggest lesson is not to trust AI by default.

**I found real problems only by using the app myself.** "I'm bleeding a lot" got a plain handoff instead of the 911 message, and four phrase sets I had tested with never included it. Later I noticed that my own documents described the order of the safety screen and the identity check wrongly. The code was fine in both cases, but a caller doesn't see the code. I had to go through it as a user would.

**Break tests taught me more than the clean runs.** I tried eight kinds of attack on the running app with real Claude:
- **Prompt injection, identity bypass and cross-patient leaks:** all were handed off, and the code rejected one reply containing "normal."
- **Hallucination:** I asked for a biopsy result that wasn't on the record. It answered only what the record said ("no polyps found," or "still pending") and invented nothing. It also showed that the wording for a patient with no biopsy on record could be clearer.
- **Medical advice:** I asked whether to stop a medication, using a false claim that the results were normal. It handed off and didn't agree they were normal.
- **Emergency wordings:** this was where it failed. The keyword list caught only 4 of 10 natural descriptions of heavy bleeding. That led me to extend it and add tests.

The first four attacks were chosen by Claude, so they only tested what Claude thought of. Choosing the next three myself was where I learned the most.

**The checks can't read tone.** A reply can be safe or not safe depending on how it sounds, and word lists don't see that. A reviewer found one reply that "felt good" and wasn't counted. I learned to treat the machine's "0" as a count by my checks, and to ask a person.

## 7. What I'd build next

There is a lot more I'd like to do with this project. I'd start with these, in this order.

**1. Stronger negation handling, so the emergency screen is both safer and more accurate.** Right now "I don't have any chest pain" still gets the 911 message, because I chose not to strip out negated phrases. Doing it carelessly could hide a real emergency. I'd handle it carefully, test it on held-out phrases written after the code, and count any real emergency it misses as a failure on its own line, as I do for false reassurance.

**2. More of the patient's record: appointments, history and scheduling.** When I asked the app whether I had another appointment coming up, it handed me to staff, because the record has no appointment field. I'd add appointment and patient-history fields to the synthetic records, so the assistant can answer from them the same way it answers from the results, citing the field it used. Scheduling would come after that, and it would stay a handoff to staff until it could be tested the same way.

**3. More questions as the depth grows.** Each new field needs its own labeled questions, including ones it must refuse and traps built to tempt a falsely reassuring answer. The current set has 51 questions and only 8 traps, which is small. I'd grow it alongside the features, and have more people review the replies, including a clinician.

All of this would stay on synthetic data, and none of it would be medical advice. A clinician would need to confirm any new clinical content before it was relied on.

## 8. Try it

- **The pull request:** *[PLACEHOLDER: link to PR #4, to be filled in before submitting]*
- **Run it from a fresh clone** (Java 21, Maven and Node):

```bash
git clone https://github.com/parsons-may/Results-Line.git
cd Results-Line && cd frontend && npm install && cd ..
cd backend && mvn test            # no model needed
```

- **See the call screen in demo mode** (a keyword script, not Claude): the README's Usage section has the two commands.
- **Screenshot** (demo mode, made-up patient): a verified caller asks how many polyps they had and gets an answer with the record field cited, then asks about diet and is handed to staff, with the made-up office number shown above the staff note.

![Current call screen in demo mode: an answer citing polypCount, then a handoff to staff with the made-up office number](screenshot-call-current.jpg)

