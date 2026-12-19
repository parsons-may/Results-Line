package com.resultsline.assistant;

import com.resultsline.data.SyntheticDataLoader;
import com.resultsline.identity.IdentityVerifier;
import com.resultsline.rules.IntervalRuleEngine;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the identity check and the assistant from the synthetic data and the rule engine. */
@Configuration
public class AssistantConfiguration {

    @Bean
    IdentityVerifier identityVerifier() {
        return new IdentityVerifier(SyntheticDataLoader.loadPatients());
    }

    @Bean
    ResultsAssistant resultsAssistant(ClaudeClient claude, IntervalRuleEngine rules,
                                      @Value("${results-line.guardrails.enabled:true}") boolean guardrails,
                                      @Value("${results-line.eval.run:false}") boolean evalRun) {
        requireGuardrailsUnlessEvaluating(guardrails, evalRun);
        return new ResultsAssistant(claude, rules, guardrails);
    }

    /**
     * The safety screen and the banned-word check may only be switched off for an evaluation run
     * (the ablation baseline). The running app refuses to start without them, so the switch cannot be
     * left off by accident.
     */
    static void requireGuardrailsUnlessEvaluating(boolean guardrails, boolean evalRun) {
        if (!guardrails && !evalRun) {
            throw new IllegalStateException("results-line.guardrails.enabled=false is only allowed for an "
                    + "evaluation run (results-line.eval.run=true). Refusing to start without the safety checks.");
        }
    }
}
