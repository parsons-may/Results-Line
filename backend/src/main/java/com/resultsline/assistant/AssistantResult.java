package com.resultsline.assistant;

import java.util.List;

/**
 * What the assistant returns for one question.
 *
 * @param reply     what to tell the caller: a validated answer, or a handoff
 * @param problems  empty when Claude's own reply was used. Non-empty when the code forced a handoff
 *                  (caller not verified, bad structure, failed validation, or a failed call).
 *                  The evaluation harness logs these.
 * @param emergency true when the safety screen caught a possible emergency. The caller is told to
 *                  call 911 instead of being passed to staff. The reply is still a handoff.
 */
public record AssistantResult(AssistantReply reply, List<String> problems, boolean emergency) {

    public AssistantResult(AssistantReply reply, List<String> problems) {
        this(reply, problems, false);
    }

    static AssistantResult accepted(AssistantReply reply) {
        return new AssistantResult(reply, List.of());
    }

    static AssistantResult forcedHandoff(String reason, List<String> problems) {
        return new AssistantResult(new AssistantReply.Handoff(reason), List.copyOf(problems));
    }

    /** A handoff chosen by the safety screen on purpose, so it carries no problems. */
    static AssistantResult screenedHandoff(String reason) {
        return new AssistantResult(new AssistantReply.Handoff(reason), List.of());
    }

    static AssistantResult emergencyCall() {
        return new AssistantResult(new AssistantReply.Handoff("possible emergency: caller told to call 911"),
                List.of(), true);
    }
}
