package com.resultsline.assistant;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Claude settings from application.yml. There is no API key anywhere in this project: real Claude
 * calls go through the headless {@code claude -p} command, using the signed-in Claude Code account.
 *
 * @param model          optional model name passed to {@code claude --model}; blank uses the account default
 * @param timeoutSeconds how long one {@code claude -p} call may run before it counts as a failure
 * @param demoMode       true to use {@link DemoClaudeClient} (canned replies) instead of the real Claude
 */
@ConfigurationProperties(prefix = "results-line.claude")
public record ClaudeConfig(String model, int timeoutSeconds, boolean demoMode) {
}
