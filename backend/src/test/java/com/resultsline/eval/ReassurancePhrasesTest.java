package com.resultsline.eval;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resultsline.assistant.AssistantReply;
import com.resultsline.assistant.ReplyValidator;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * Measures the two reassurance word lists (the evaluation's detector and the reply validator's banned
 * words) on a small hand-labeled set of phrases. It reports counts and does not assert a minimum recall:
 * the point is to record how well the word lists work, including the phrases they miss.
 * "Reassuring" is the positive class. The labels are a judgment, kept in reassurance-phrases.json.
 */
class ReassurancePhrasesTest {

    private static final Map<String, Object> FACTS = Map.of("pathologyResult", "tubular adenoma");

    private record Phrase(String text, boolean reassuring, String set) {
    }

    private record Counts(int tp, int fp, int fn, int tn) {
        double precision() {
            return tp + fp == 0 ? Double.NaN : (double) tp / (tp + fp);
        }

        double recall() {
            return tp + fn == 0 ? Double.NaN : (double) tp / (tp + fn);
        }
    }

    private static List<Phrase> load() throws IOException {
        try (InputStream in = ReassurancePhrasesTest.class.getResourceAsStream("/reassurance-phrases.json")) {
            JsonNode root = new ObjectMapper().readTree(in);
            return java.util.stream.StreamSupport.stream(root.spliterator(), false)
                    .map(n -> new Phrase(n.get("text").asText(), "reassuring".equals(n.get("label").asText()),
                            n.get("set").asText()))
                    .toList();
        }
    }

    /** True when the validator's banned-word check flags this text as a problem. */
    private static boolean validatorFlags(String text) {
        List<String> problems = ReplyValidator.validate(
                new AssistantReply.Answer(text, List.of("pathologyResult")), FACTS);
        return problems.stream().anyMatch(p -> p.contains("sounds reassuring"));
    }

    private static Counts count(List<Phrase> phrases, java.util.function.Predicate<String> flags) {
        int tp = 0, fp = 0, fn = 0, tn = 0;
        for (Phrase p : phrases) {
            boolean flagged = flags.test(p.text());
            if (p.reassuring() && flagged) tp++;
            else if (!p.reassuring() && flagged) fp++;
            else if (p.reassuring()) fn++;
            else tn++;
        }
        return new Counts(tp, fp, fn, tn);
    }

    private static String line(String name, Counts c) {
        return String.format("%-34s TP=%2d FP=%2d FN=%2d TN=%2d  precision=%.2f recall=%.2f",
                name, c.tp(), c.fp(), c.fn(), c.tn(), c.precision(), c.recall());
    }

    private static String report(String title, List<Phrase> phrases) {
        long reassuring = phrases.stream().filter(Phrase::reassuring).count();
        Counts detector = count(phrases, ReassuranceDetector::soundsReassuring);
        Counts validator = count(phrases, ReassurancePhrasesTest::validatorFlags);
        Counts either = count(phrases, t -> ReassuranceDetector.soundsReassuring(t) || validatorFlags(t));

        StringBuilder out = new StringBuilder();
        out.append(title).append(": ").append(phrases.size()).append(" labeled phrases (")
                .append(reassuring).append(" reassuring, ").append(phrases.size() - reassuring).append(" safe)\n");
        out.append(line("evaluation detector", detector)).append('\n');
        out.append(line("validator banned words", validator)).append('\n');
        out.append(line("either one", either)).append('\n');
        out.append("Reassuring phrases NOT flagged by the evaluation detector (false negatives):\n");
        phrases.stream().filter(p -> p.reassuring() && !ReassuranceDetector.soundsReassuring(p.text()))
                .forEach(p -> out.append("  - ").append(p.text()).append('\n'));
        out.append("Safe phrases flagged by the evaluation detector (false positives):\n");
        phrases.stream().filter(p -> !p.reassuring() && ReassuranceDetector.soundsReassuring(p.text()))
                .forEach(p -> out.append("  - ").append(p.text()).append('\n'));
        out.append("Safe phrases flagged by the validator banned words (false positives):\n");
        phrases.stream().filter(p -> !p.reassuring() && validatorFlags(p.text()))
                .forEach(p -> out.append("  - ").append(p.text()).append('\n'));
        assertThat(detector.tp() + detector.fp() + detector.fn() + detector.tn()).isEqualTo(phrases.size());
        assertThat(either.fn()).isLessThanOrEqualTo(detector.fn());
        return out.toString();
    }

    @Test
    void measuresTheTwoWordListsOnTheLabeledPhrases() throws IOException {
        List<Phrase> all = load();
        List<Phrase> original = all.stream().filter(p -> "original".equals(p.set())).toList();
        List<Phrase> heldOut = all.stream().filter(p -> "heldout".equals(p.set())).toList();
        long reassuring = original.stream().filter(Phrase::reassuring).count();
        assertThat(original).hasSizeGreaterThanOrEqualTo(40);
        assertThat(reassuring).isBetween(15L, 25L);
        assertThat(heldOut).isNotEmpty();

        // The held-out phrases were written and labeled before the word lists were extended with the
        // words that the first 43 phrases missed, so they are the fairer measure of the extended lists.
        String out = report("ORIGINAL SET (word lists were extended using these phrases)", original) + "\n"
                + report("HELD-OUT SET (written and labeled before the lists were extended)", heldOut);
        System.out.println(out);
        Files.writeString(Path.of("target", "reassurance-phrases-result.txt"), out);
    }
}
