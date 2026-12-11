package com.resultsline.data;

import static org.assertj.core.api.Assertions.assertThat;

import com.resultsline.rules.FollowUpDecision;
import com.resultsline.rules.IntervalRuleEngine;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Runs each synthetic record through the rule engine with the shipped (guideline) config. */
@SpringBootTest
class PatientIntervalTest {

    @Autowired
    private IntervalRuleEngine engine;

    private final Map<String, PatientRecord> byId = SyntheticDataLoader.loadPatients().stream()
            .collect(Collectors.toMap(PatientRecord::patientId, Function.identity()));

    private String decisionText(String patientId) {
        FollowUpDecision d = engine.decide(byId.get(patientId).toPolypRecord());
        return d instanceof FollowUpDecision.Interval i ? i.text() : "NO INTERVAL: " + ((FollowUpDecision.NoInterval) d).reason();
    }

    @Test
    void everyRecordGetsAnIntervalExceptPendingPathology() {
        assertThat(byId.values()).allSatisfy(p -> {
            FollowUpDecision d = engine.decide(p.toPolypRecord());
            if (p.isPathologyPending()) {
                assertThat(d).isInstanceOf(FollowUpDecision.NoInterval.class);
            } else {
                assertThat(d).isInstanceOf(FollowUpDecision.Interval.class);
            }
        });
    }

    @Test
    void eachSyntheticPatientGetsTheGuidelineInterval() {
        assertThat(decisionText("P001")).isEqualTo("10 years");           // no polyps
        assertThat(decisionText("P002")).isEqualTo("10 years");           // 1 small hyperplastic polyp
        assertThat(decisionText("P003")).isEqualTo("7 to 10 years");      // 2 small adenomas
        assertThat(decisionText("P004")).isEqualTo("3 to 5 years");       // 3 small adenomas
        assertThat(decisionText("P005")).isEqualTo("3 to 5 years");       // 4 small adenomas
        assertThat(decisionText("P006")).isEqualTo("3 years");            // 5 small adenomas
        assertThat(decisionText("P007")).isEqualTo("3 years");            // 6 adenomas, one 12 mm
        assertThat(decisionText("P008")).isEqualTo("3 years");            // 8 adenomas, villous, 15 mm
        assertThat(decisionText("P009")).startsWith("NO INTERVAL").contains("pending");
    }
}
