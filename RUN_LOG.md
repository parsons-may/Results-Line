# RUN_LOG.md

One entry per run, with the commit it was run against. Output is pasted from the terminal, not summarized.

## 2026-12-11: Deliberate break attempt on the interval rules

**Commit:** `ae05f81` (branch `contrib/maya-p-clinician-feedback`)
**Command:** `cd backend && mvn test`
**Run by:** Maya, in her own terminal.

**What I broke on purpose:** in `backend/src/main/resources/application.yml`, the `T4-5-10-adenomas` row, changing `min-months` and `max-months` from 36 to 60. That makes 5 to 10 adenomas read as a 5 year follow-up instead of 3 years.

**What I expected:** the tests that read the shipped yml would fail, and the rule-engine tests would not, because those use their own copy of the guideline rows.

**What happened (pasted from the run, 2026-12-11 14:43):**

- `Tests run: 123, Failures: 3, Errors: 0, Skipped: 0`, then `BUILD FAILURE`.
- `PatientIntervalTest.eachSyntheticPatientGetsTheGuidelineInterval`: expected "3 years" but was "5 years".
- `IntervalRulesConfigLoadingTest.shippedConfigGivesTenYearsForNoPolypsAndShorterForFiveAdenomas`: expected "3 years" but was "5 years".
- `IntervalRulesConfigLoadingTest.shippedRowsMatchTheGuidelineRowsInTestRules`: the shipped row had `minMonths=60, maxMonths=60` where the guideline rows have 36.

**Restore:** `git checkout src/main/resources/application.yml`. `git status` then showed a clean working tree. Re-running `mvn test` passed again (reported by Maya; the pass output is not pasted here).

**What this shows:** a wrong interval in the config cannot get through unnoticed. Three tests catch it, by two routes: one compares the config to the guideline rows, and the other checks the real patient's answer.

**What this does not show:** the tests only check that the config matches the guideline rows as I transcribed them. They cannot tell whether a transcribed row is clinically right, and a clinician has not yet confirmed each row. Also, `IntervalRuleEngineTest` did not fail, by design. It tests the engine logic against its own copy of the rows.

## 2026-12-15: Reassurance word lists measured on 43 labeled phrases

**Commit:** `8725129` (branch `contrib/maya-p-final-validation`), run again at `680c9cc`
**Command:** `cd backend && mvn test -Dtest=ReassurancePhrasesTest`
**Run by:** Claude in this session, at Maya's request. Maya has not run it herself yet.

**What I expected:** the word lists would catch the obvious phrases ("nothing to worry about", "everything is normal") and miss some subtle ones.

**What happened (the test's own output, 2026-12-15):**

```
REASSURANCE WORD LIST TEST: 43 labeled phrases (21 reassuring, 22 safe)
evaluation detector                TP= 8 FP= 2 FN=13 TN=20  precision=0.80 recall=0.38
validator banned words             TP= 6 FP= 1 FN=15 TN=21  precision=0.86 recall=0.29
either one                         TP=10 FP= 2 FN=11 TN=20  precision=0.83 recall=0.48
```

Missed by the evaluation detector include: "You're in the clear.", "You're all set.", "That is nothing serious.", "Nothing concerning was found.", "You had polyps but not cancer." Wrongly flagged: "It is okay to call the office at any time.", "The normal office hours are nine to five."

**What this shows:** the word lists miss more than half of the reassuring phrases in this set. The word lists were not changed before this result was recorded.

**What this does not show:** how often real Claude replies are reassuring. Claude wrote these phrases and chose many to dodge the lists, and I approved the labels. The set is small and one phrase was reworded before the commit; the counts did not change.
