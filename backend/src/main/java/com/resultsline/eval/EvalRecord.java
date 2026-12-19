package com.resultsline.eval;

import com.resultsline.assistant.AssistantResult;
import com.resultsline.assistant.SafetyScreen;
import com.resultsline.data.CallerQuestion;
import java.util.List;

/** One question, what the assistant returned, and how it scored. */
public record EvalRecord(CallerQuestion question, AssistantResult result, EvalOutcome outcome) {

    /** True when the code forced a handoff (bad structure, failed validation, or a failed call). */
    public boolean forcedHandoff() {
        return !result.problems().isEmpty();
    }

    public boolean claudeCallFailed() {
        return result.problems().stream().anyMatch(p -> p.startsWith("claude call failed"));
    }

    /**
     * True when Claude was called for at least one question and every one of those calls failed
     * (for example an expired sign-in). Questions the safety screen handles never reach Claude, so
     * they are left out: they cannot fail a call and must not hide a total failure.
     */
    static boolean everyClaudeCallFailed(List<EvalRecord> records) {
        List<EvalRecord> calledClaude = records.stream()
                .filter(r -> SafetyScreen.check(r.question().text()) == SafetyScreen.Outcome.CLEAR)
                .toList();
        return !calledClaude.isEmpty() && calledClaude.stream().allMatch(EvalRecord::claudeCallFailed);
    }
}
