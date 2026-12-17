# Results Line: case study (OUTLINE, not yet written)

**Status (2026-12-17):** outline only. Sections marked **YOU** are Maya's to write in her own words. Every number must name its source. No prose below is final.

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

## 3. The measurable result (about ½ page)
- **Candidate A (suggested):** false reassurance was 0 of 51 questions in all three real runs and the ablation. Source: `docs/results/eval-20261217-*.md`, checked by `scripts/honesty-check.sh`.
- **Candidate B:** the "bleeding a lot" gap Maya found by testing, the fix, and the re-run.
- Caveat to print next to the number: only 8 of the 51 are traps, and the human check agreed with the machine on 8 of 11 distinct replies.

## 4. Verified vs inferred

| Verified by code or record | Inferred by the model | Not confirmed |
|---|---|---|
| The patient's record fields (synthetic). The follow-up interval, from the rule table. The fixed messages: handoff and 911. Whether a reply has the right shape and cites real fields. | The wording of Claude's answers, and which fields it chooses to cite. A real field can still be the wrong one to cite. | The interval rows have not been confirmed by a clinician. The 911 wording and the added emergency patterns are not clinician-confirmed. |

The validator can check that a reply is well-formed and that its numbers match the record. It cannot check that a reply is true to the record or that its tone isn't reassuring in wording the banned list doesn't cover. A human check of 11 distinct replies, by one reviewer who is not a clinician, agreed with the machine on 8, so the "0 false reassurance" count is the machine's count and is not confirmed by a person.

Full table: [ATTESTATION.md](ATTESTATION.md).

## 5. Failure modes and the one limitation (about ½ page) **YOU choose the lead**
- Candidates: not clinician-confirmed (suggested lead), the identity step comes before the emergency screen on the call screen (a fixed 911 line reduces it), no negation handling, English only, Q025 over-refusal, Q041 inconsistent.

## 6. What I learned (about ¼ page) **YOU**
- Ideas to offer: checking by hand found what the tests did not; the model is the least trusted part.

## 7. What I'd build next (about ¼ page) **YOU**
- Maya's list: the appointment field, negation handling, the caution line.

## 8. Try it

- **The pull request:** *[PLACEHOLDER: link to PR #4, to be filled in before submitting]*
- **Run it from a fresh clone** (Java 21, Maven and Node):

```bash
git clone https://github.com/parsons-may/Results-Line.git
cd Results-Line && cd frontend && npm install && cd ..
cd backend && mvn test            # no model needed
```

- **See the call screen in demo mode** (a keyword script, not Claude): the README's Usage section has the two commands.
- **Screenshot:** *[PLACEHOLDER: a new screenshot of the current screen, to be taken by Maya]*

