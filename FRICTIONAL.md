# FRICTIONAL

Dated log of what broke, what changed in the plan, and what I did instead.

## 2026-11-04

We are now using Java 21 instead of Java 19.

## 2026-11-06

Currently responses are still vague and need to answer more questions rather than handing a good amount off.

This is about the demo mode keyword script, which hands off anything it does not recognize. It is not Claude. How often the real Claude hands off will be measured in the evaluation (step 5) against the labeled questions.

## 2026-11-11

We are not using the real Claude yet. The evaluation harness is built and tested, but it has only been run with the demo keyword script, not Claude, so there are no real evaluation results. I have not set up API access yet. Demo results are labeled and not committed.

I tested the beginning of the application with very basic questions, like: what is the risk, high risk versus low risk? When should I be seen? What are my results? Currently the responses are immediately being handed off. Some should be handed off, but some should be answered, so right now the responses are very vague. This is something to look into.

## 2026-12-07

Sending questions to healthcare professionals to confirm or deny. I made a PDF of the 45 labeled caller questions (docs/Results-Line-Questions-for-Review.pdf) and a document of questions about the interval rules and what the assistant may say, so a doctor or nurse can confirm or reject the expected answer or refusal for each. Until they reply, the labels, the interval thresholds (placeholders) and the false reassurance definition are my own and unconfirmed.

Using Claude without an API key. My professor said I should not need an API key to use Claude. Claude models cannot be run locally(so says Claude), so there are two options: (1) call the local Claude Code command (claude -p) from the backend, using my own login and plan instead of a key, which is still real Claude; or (2) use a local open-source model, which is not Claude and would have to be labeled that way in the README and results. I have not confirmed that option 1 is allowed for automated use under my plan, since it is meant for interactive use and scripts, and I have not read the terms. Next step: ask my professor how they expect it to be run. Until then, the evaluation has not been run against real Claude, and the project brief still says Claude API. If the plan changes, I will log it here.
