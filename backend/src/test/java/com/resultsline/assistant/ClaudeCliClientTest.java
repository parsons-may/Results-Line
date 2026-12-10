package com.resultsline.assistant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Uses a fake command runner, so no model, no login and no internet are needed. */
class ClaudeCliClientTest {

    private static final String OK_JSON =
            "{\"type\":\"result\",\"is_error\":false,\"result\":\"{\\\"type\\\":\\\"handoff\\\"}\","
                    + "\"usage\":{\"input_tokens\":12,\"output_tokens\":5}}";

    private static ClaudeConfig config(String model) {
        return new ClaudeConfig(model, 30, false);
    }

    @Test
    void returnsTheReplyTextAndCountsTokens() {
        ClaudeCliClient client = new ClaudeCliClient(config(""), (cmd, in, t) -> new ClaudeCliClient.CommandResult(0, OK_JSON, ""));

        assertThat(client.complete("system", "hello")).isEqualTo("{\"type\":\"handoff\"}");
        assertThat(client.tokenUsage()).isEqualTo(new TokenUsage(12, 5));
    }

    @Test
    void countsCacheTokensAsInput() {
        String json = "{\"is_error\":false,\"result\":\"x\",\"usage\":{\"input_tokens\":2,"
                + "\"cache_creation_input_tokens\":848,\"cache_read_input_tokens\":100,\"output_tokens\":21}}";
        ClaudeCliClient client = new ClaudeCliClient(config(""), (cmd, in, t) -> new ClaudeCliClient.CommandResult(0, json, ""));

        client.complete("s", "u");

        assertThat(client.tokenUsage()).isEqualTo(new TokenUsage(950, 21));
    }

    @Test
    void sendsThePromptOnStdinAndTurnsToolsOff() {
        List<List<String>> commands = new ArrayList<>();
        List<String> stdins = new ArrayList<>();
        ClaudeCliClient client = new ClaudeCliClient(config("sonnet"), (cmd, in, t) -> {
            commands.add(cmd);
            stdins.add(in);
            return new ClaudeCliClient.CommandResult(0, OK_JSON, "");
        });

        client.complete("the system prompt", "the user message");

        List<String> cmd = commands.get(0);
        assertThat(stdins).containsExactly("the user message");
        assertThat(cmd).startsWith("claude", "-p");
        assertThat(cmd).containsSubsequence("--tools", "");
        assertThat(cmd).containsSubsequence("--system-prompt", "the system prompt");
        assertThat(cmd).containsSubsequence("--model", "sonnet");
        assertThat(cmd).contains("--no-session-persistence");
        assertThat(cmd).doesNotContain("--bare"); // --bare only works with an API key
    }

    @Test
    void leavesOutTheModelFlagWhenNoModelIsConfigured() {
        List<List<String>> commands = new ArrayList<>();
        ClaudeCliClient client = new ClaudeCliClient(config(""), (cmd, in, t) -> {
            commands.add(cmd);
            return new ClaudeCliClient.CommandResult(0, OK_JSON, "");
        });

        client.complete("s", "u");

        assertThat(commands.get(0)).doesNotContain("--model");
    }

    @Test
    void aNonZeroExitIsAFailure() {
        ClaudeCliClient client = new ClaudeCliClient(config(""), (cmd, in, t) -> new ClaudeCliClient.CommandResult(1, "", "not logged in"));

        assertThatThrownBy(() -> client.complete("s", "u"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("exited with code 1")
                .hasMessageContaining("not logged in");
    }

    @Test
    void anErrorResultIsAFailure() {
        String errorJson = "{\"type\":\"result\",\"is_error\":true,\"result\":\"rate limited\"}";
        ClaudeCliClient client = new ClaudeCliClient(config(""), (cmd, in, t) -> new ClaudeCliClient.CommandResult(0, errorJson, ""));

        assertThatThrownBy(() -> client.complete("s", "u")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void outputThatIsNotJsonIsAFailure() {
        ClaudeCliClient client = new ClaudeCliClient(config(""), (cmd, in, t) -> new ClaudeCliClient.CommandResult(0, "hello there", ""));

        assertThatThrownBy(() -> client.complete("s", "u")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void aTimeoutOrMissingCommandIsAFailure() {
        ClaudeCliClient client = new ClaudeCliClient(config(""), (cmd, in, t) -> {
            throw new IOException("timed out");
        });

        assertThatThrownBy(() -> client.complete("s", "u"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Could not run the 'claude' command");
    }
}
