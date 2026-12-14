package com.resultsline.rules;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

/** Checks that the shipped application.yml loads, matches the test rows exactly, and drives the engine. */
@SpringBootTest
class IntervalRulesConfigLoadingTest {

    @Autowired
    private IntervalRulesConfig config;

    @Autowired
    private IntervalRuleEngine engine;

    @Test
    void shippedRowsMatchTheGuidelineRowsInTestRules() {
        assertThat(config.rows()).isEqualTo(TestRules.ROWS);
    }

    @Test
    void shippedConfigNamesItsSource() {
        assertThat(config.source()).contains("Gupta").contains("2020");
    }

    @Test
    void shippedConfigGivesTenYearsForNoPolypsAndShorterForFiveAdenomas() {
        assertThat(((FollowUpDecision.Interval) engine.decide(PolypRecord.none())).text()).isEqualTo("10 years");
        assertThat(((FollowUpDecision.Interval) engine.decide(PolypRecord.adenomas(5, 7))).text())
                .isEqualTo("3 years");
    }
}
