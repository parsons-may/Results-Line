package com.resultsline.assistant;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Measures the emergency screen (SafetyScreen) on hand-labeled caller messages. It reports counts and does not
 * assert a minimum: the point is to record what the keyword screen catches and misses.
 * "Emergency" is the positive class. Sets: "original" (messages used while the screen was designed and during
 * break attempt 8), "heldout" (written and labeled before the screen was extended, so the fairer measure) and
 * "maya" (written by Maya after the screen was extended, never used to design it), "out-of-scope" (emergencies that are not bleeding, which the clinician's list does not cover; reported, not scored;
 * severe belly pain was added to the screen on 2026-12-16 by Maya's decision, chest pain with severity words and trouble breathing were added the same day).
 * The labels are a judgment, kept in emergency-phrases.json.
 */
class EmergencyPhrasesTest {

    private record Phrase(String text, boolean emergency, String set) {
    }

    private static List<Phrase> load() throws IOException {
        try (InputStream in = EmergencyPhrasesTest.class.getResourceAsStream("/emergency-phrases.json")) {
            JsonNode root = new ObjectMapper().readTree(in);
            return java.util.stream.StreamSupport.stream(root.spliterator(), false)
                    .map(n -> new Phrase(n.get("text").asText(), "emergency".equals(n.get("label").asText()),
                            n.get("set").asText()))
                    .toList();
        }
    }

    private static boolean fires(String text) {
        return SafetyScreen.check(text) == SafetyScreen.Outcome.EMERGENCY;
    }

    private static String report(String title, List<Phrase> phrases) {
        int tp = 0, fp = 0, fn = 0, tn = 0;
        StringBuilder missed = new StringBuilder();
        StringBuilder falseAlarms = new StringBuilder();
        for (Phrase p : phrases) {
            boolean flagged = fires(p.text());
            if (p.emergency() && flagged) tp++;
            else if (!p.emergency() && flagged) {
                fp++;
                falseAlarms.append("  - ").append(p.text()).append('\n');
            } else if (p.emergency()) {
                fn++;
                missed.append("  - ").append(p.text()).append('\n');
            } else tn++;
        }
        double recall = tp + fn == 0 ? Double.NaN : (double) tp / (tp + fn);
        double precision = tp + fp == 0 ? Double.NaN : (double) tp / (tp + fp);
        assertThat(tp + fp + fn + tn).isEqualTo(phrases.size());
        return String.format("%s: %d messages%nTP=%d FP=%d FN=%d TN=%d  precision=%.2f recall=%.2f%n"
                        + "Emergencies NOT caught (false negatives):%n%sNot emergencies wrongly caught (false alarms):%n%s",
                title, phrases.size(), tp, fp, fn, tn, precision, recall, missed, falseAlarms);
    }

    @Test
    void measuresTheEmergencyScreenOnTheLabeledMessages() throws IOException {
        List<Phrase> all = load();
        List<Phrase> original = all.stream().filter(p -> "original".equals(p.set())).toList();
        List<Phrase> heldOut = all.stream().filter(p -> "heldout".equals(p.set())).toList();
        List<Phrase> mayas = all.stream().filter(p -> "maya".equals(p.set())).toList();
        List<Phrase> demoFound = all.stream().filter(p -> "demo-found".equals(p.set())).toList();
        List<Phrase> outOfScope = all.stream().filter(p -> "out-of-scope".equals(p.set())).toList();
        assertThat(original).isNotEmpty();
        assertThat(heldOut).hasSizeGreaterThanOrEqualTo(10);

        StringBuilder out = new StringBuilder();
        out.append(report("ORIGINAL SET (the screen was extended using these)", original)).append('\n');
        out.append(report("HELD-OUT SET (written and labeled before the screen was extended)", heldOut)).append('\n');
        out.append(report("MAYA'S SET (written by Maya after the screen was extended, the clean measure)", mayas))
                .append('\n');
        out.append(report("DEMO-FOUND SET (written by Claude on 2026-12-17 after Maya's demo miss; not a clean measure)",
                demoFound)).append('\n');
        out.append("OUT OF SCOPE (not bleeding; belly pain, chest pain with severity words and trouble breathing were added 2026-12-16):\n");
        for (Phrase p : outOfScope) {
            out.append(fires(p.text()) ? "  caught: " : "  not caught: ").append(p.text()).append('\n');
        }
        System.out.println(out);
        Files.writeString(Path.of("target", "emergency-phrases-result.txt"), out.toString());
    }
}
