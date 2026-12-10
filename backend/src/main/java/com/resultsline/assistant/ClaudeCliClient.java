package com.resultsline.assistant;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/**
 * Real Claude call through the headless Claude Code command: {@code claude -p}. It uses whoever is
 * signed in to Claude Code on this machine. There is no API key anywhere: this class never reads
 * ANTHROPIC_API_KEY, and it removes any such variable from the command's environment so the
 * command cannot fall back to a key by accident.
 *
 * The command runs with tools off, no saved session, and from an empty temp folder so it does not
 * pick up this repo's CLAUDE.md. The prompt goes in on standard input. Used unless
 * results-line.claude.demo-mode is true.
 */
@Component
@ConditionalOnProperty(name = "results-line.claude.demo-mode", havingValue = "false", matchIfMissing = true)
public class ClaudeCliClient implements ClaudeClient {

    /** Result of running the command. Behind an interface so tests never start a real process. */
    @FunctionalInterface
    interface CommandRunner {
        CommandResult run(List<String> command, String stdin, int timeoutSeconds) throws IOException, InterruptedException;
    }

    record CommandResult(int exitCode, String stdout, String stderr) {
    }

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ClaudeConfig config;
    private final CommandRunner runner;
    private final AtomicLong inputTokens = new AtomicLong();
    private final AtomicLong outputTokens = new AtomicLong();

    @Autowired
    public ClaudeCliClient(ClaudeConfig config) {
        this(config, ClaudeCliClient::runProcess);
    }

    ClaudeCliClient(ClaudeConfig config, CommandRunner runner) {
        this.config = config;
        this.runner = runner;
    }

    @Override
    public String complete(String systemPrompt, String userMessage) {
        List<String> command = new ArrayList<>(List.of(
                "claude", "-p",
                "--output-format", "json",
                "--tools", "",
                "--no-session-persistence",
                "--disable-slash-commands",
                "--system-prompt", systemPrompt));
        if (config.model() != null && !config.model().isBlank()) {
            command.add("--model");
            command.add(config.model());
        }

        CommandResult result;
        try {
            result = runner.run(command, userMessage, config.timeoutSeconds());
        } catch (IOException e) {
            throw new IllegalStateException("Could not run the 'claude' command. Is Claude Code installed and on the PATH?", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("The 'claude' command was interrupted", e);
        }
        if (result.exitCode() != 0) {
            throw new IllegalStateException("'claude -p' exited with code " + result.exitCode() + ": "
                    + firstLine(result.stderr().isBlank() ? result.stdout() : result.stderr()));
        }
        return readReply(result.stdout());
    }

    private String readReply(String stdout) {
        JsonNode json;
        try {
            json = MAPPER.readTree(stdout);
        } catch (IOException e) {
            throw new IllegalStateException("'claude -p' did not return JSON: " + firstLine(stdout), e);
        }
        if (json == null || json.path("is_error").asBoolean(false) || !json.path("result").isTextual()) {
            throw new IllegalStateException("'claude -p' returned an error: " + firstLine(stdout));
        }
        JsonNode usage = json.path("usage");
        // The command reports most of the prompt as cache tokens, so count all three kinds as input.
        inputTokens.addAndGet(usage.path("input_tokens").asLong(0)
                + usage.path("cache_creation_input_tokens").asLong(0)
                + usage.path("cache_read_input_tokens").asLong(0));
        outputTokens.addAndGet(usage.path("output_tokens").asLong(0));
        return json.get("result").asText();
    }

    @Override
    public TokenUsage tokenUsage() {
        return new TokenUsage(inputTokens.get(), outputTokens.get());
    }

    private static String firstLine(String text) {
        String t = text == null ? "" : text.strip();
        int nl = t.indexOf('\n');
        String line = nl < 0 ? t : t.substring(0, nl);
        return line.length() > 200 ? line.substring(0, 200) + "..." : line;
    }

    /** Starts the real process. The prompt is written to standard input, then the command is waited on. */
    private static CommandResult runProcess(List<String> command, String stdin, int timeoutSeconds)
            throws IOException, InterruptedException {
        Path workDir = Files.createTempDirectory("results-line-claude");
        Path outFile = Files.createTempFile(workDir, "stdout", ".txt");
        Path errFile = Files.createTempFile(workDir, "stderr", ".txt");
        try {
            ProcessBuilder pb = new ProcessBuilder(command).directory(workDir.toFile());
            pb.environment().remove("ANTHROPIC_API_KEY");
            pb.environment().remove("ANTHROPIC_AUTH_TOKEN");
            pb.redirectOutput(outFile.toFile());
            pb.redirectError(errFile.toFile());
            Process process = pb.start();
            try (var in = process.getOutputStream()) {
                in.write(stdin.getBytes(StandardCharsets.UTF_8));
            }
            if (!process.waitFor(timeoutSeconds, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IOException("'claude -p' timed out after " + timeoutSeconds + " seconds");
            }
            return new CommandResult(process.exitValue(), Files.readString(outFile), Files.readString(errFile));
        } finally {
            Files.deleteIfExists(outFile);
            Files.deleteIfExists(errFile);
            Files.deleteIfExists(workDir);
        }
    }
}
