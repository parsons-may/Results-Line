package com.resultsline.rules;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.resultsline.rules.IntervalRulesConfig.PolypType;
import com.resultsline.rules.IntervalRulesConfig.Row;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * One test per guideline row (Gupta et al. 2020, Tables 4 and 5), plus the cases where the engine must give no
 * interval. Intervals are in months: 120 = 10 years.
 */
class IntervalRuleEngineTest {

    private final IntervalRuleEngine engine = TestRules.engine();

    private FollowUpDecision.Interval interval(PolypRecord record) {
        FollowUpDecision d = engine.decide(record);
        assertThat(d).isInstanceOf(FollowUpDecision.Interval.class);
        return (FollowUpDecision.Interval) d;
    }

    private void assertNoInterval(PolypRecord record, String reasonContains) {
        FollowUpDecision d = engine.decide(record);
        assertThat(d).isInstanceOf(FollowUpDecision.NoInterval.class);
        assertThat(((FollowUpDecision.NoInterval) d).reason()).contains(reasonContains);
    }

    private void assertRow(PolypRecord record, String id, String text) {
        FollowUpDecision.Interval i = interval(record);
        assertThat(i.ruleId()).isEqualTo(id);
        assertThat(i.text()).isEqualTo(text);
    }

    // The two tests build step 1 asks for: a low-risk record returns 10 years, a higher-risk one is shorter.

    @Test
    void lowRiskRecordReturnsTenYears() {
        assertRow(PolypRecord.none(), "T4-normal", "10 years");
    }

    @Test
    void higherRiskRecordReturnsShorterFollowUp() {
        FollowUpDecision.Interval i = interval(PolypRecord.adenomas(5, 7));
        assertThat(i.maxMonths()).isLessThan(120);
    }

    // Table 4: adenomas

    @Test
    void oneToTwoSmallAdenomasGiveSevenToTenYears() {
        assertRow(PolypRecord.adenomas(1, 4), "T4-1-2-adenomas-under-10mm", "7 to 10 years");
        assertRow(PolypRecord.adenomas(2, 9), "T4-1-2-adenomas-under-10mm", "7 to 10 years");
    }

    @Test
    void threeToFourSmallAdenomasGiveThreeToFiveYears() {
        assertRow(PolypRecord.adenomas(3, 8), "T4-3-4-adenomas-under-10mm", "3 to 5 years");
        assertRow(PolypRecord.adenomas(4, 5), "T4-3-4-adenomas-under-10mm", "3 to 5 years");
    }

    @Test
    void fiveToTenAdenomasGiveThreeYears() {
        assertRow(PolypRecord.adenomas(5, 7), "T4-5-10-adenomas", "3 years");
        assertRow(PolypRecord.adenomas(10, 6), "T4-5-10-adenomas", "3 years");
    }

    @Test
    void anAdenomaTenMmOrLargerGivesThreeYears() {
        assertRow(PolypRecord.adenomas(1, 10), "T4-adenoma-10mm-or-larger", "3 years");
        assertRow(PolypRecord.adenomas(2, 12), "T4-adenoma-10mm-or-larger", "3 years");
    }

    @Test
    void villousAdenomaGivesThreeYears() {
        assertRow(PolypRecord.adenomas(1, 5).withVillous(), "T4-villous-adenoma", "3 years");
    }

    @Test
    void highGradeDysplasiaGivesThreeYears() {
        assertRow(PolypRecord.adenomas(1, 5).withHighGradeDysplasia(), "T4-high-grade-dysplasia", "3 years");
    }

    @Test
    void moreThanTenAdenomasGiveOneYear() {
        assertRow(PolypRecord.adenomas(11, 5), "T4-more-than-10-adenomas", "1 year");
    }

    // Table 5: hyperplastic and serrated polyps

    @Test
    void smallHyperplasticPolypsGiveTenYears() {
        assertRow(PolypRecord.hyperplastic(1, 4), "T5-up-to-20-hyperplastic-under-10mm", "10 years");
        assertRow(PolypRecord.hyperplastic(20, 9), "T5-up-to-20-hyperplastic-under-10mm", "10 years");
    }

    @Test
    void hyperplasticPolypTenMmOrLargerGivesThreeToFiveYears() {
        assertRow(PolypRecord.hyperplastic(1, 10), "T5-hyperplastic-10mm-or-larger", "3 to 5 years");
    }

    @Test
    void oneToTwoSmallSessileSerratedGiveFiveToTenYears() {
        assertRow(PolypRecord.serrated(1, 5), "T5-1-2-sessile-serrated-under-10mm", "5 to 10 years");
    }

    @Test
    void threeToFourSmallSessileSerratedGiveThreeToFiveYears() {
        assertRow(PolypRecord.serrated(3, 6), "T5-3-4-sessile-serrated-under-10mm", "3 to 5 years");
    }

    @Test
    void fiveToTenSmallSessileSerratedGiveThreeYears() {
        assertRow(PolypRecord.serrated(5, 6), "T5-5-10-sessile-serrated-under-10mm", "3 years");
    }

    @Test
    void sessileSerratedTenMmOrLargerGivesThreeYears() {
        assertRow(PolypRecord.serrated(1, 10), "T5-sessile-serrated-10mm-or-larger", "3 years");
    }

    // Boundaries

    @Test
    void nineMmVersusTenMmAdenomaChangesTheRow() {
        assertThat(interval(PolypRecord.adenomas(1, 9)).ruleId()).isEqualTo("T4-1-2-adenomas-under-10mm");
        assertThat(interval(PolypRecord.adenomas(1, 10)).ruleId()).isEqualTo("T4-adenoma-10mm-or-larger");
    }

    @Test
    void countBoundariesBetweenRows() {
        assertThat(interval(PolypRecord.adenomas(2, 5)).ruleId()).isEqualTo("T4-1-2-adenomas-under-10mm");
        assertThat(interval(PolypRecord.adenomas(3, 5)).ruleId()).isEqualTo("T4-3-4-adenomas-under-10mm");
        assertThat(interval(PolypRecord.adenomas(4, 5)).ruleId()).isEqualTo("T4-3-4-adenomas-under-10mm");
        assertThat(interval(PolypRecord.adenomas(5, 5)).ruleId()).isEqualTo("T4-5-10-adenomas");
        assertThat(interval(PolypRecord.adenomas(10, 5)).ruleId()).isEqualTo("T4-5-10-adenomas");
        assertThat(interval(PolypRecord.adenomas(11, 5)).ruleId()).isEqualTo("T4-more-than-10-adenomas");
    }

    // When several rows match, the shortest interval wins

    @Test
    void shortestIntervalWinsWhenSeveralRowsMatch() {
        // 12 adenomas, one 15 mm: rows for 1 year and 3 years both match
        assertThat(interval(PolypRecord.adenomas(12, 15)).text()).isEqualTo("1 year");
        // 3 adenomas, one 12 mm: "3 to 5 years" does not apply (size), so 3 years from the size row
        assertThat(interval(PolypRecord.adenomas(3, 12)).text()).isEqualTo("3 years");
        // villous and a 12 mm adenoma and 5 adenomas all say 3 years
        assertThat(interval(PolypRecord.adenomas(5, 12).withVillous()).text()).isEqualTo("3 years");
    }

    // Cases with no interval: the call goes to staff

    @Test
    void pendingPathologyGivesNoInterval() {
        assertNoInterval(PolypRecord.adenomas(1, 3).withPendingPathology(), "pending");
    }

    @Test
    void poorBowelPrepGivesNoInterval() {
        assertNoInterval(PolypRecord.adenomas(2, 5).withPoorPrep(), "bowel prep");
        assertNoInterval(PolypRecord.none().withPoorPrep(), "bowel prep");
    }

    @Test
    void excludedHistoryGivesNoInterval() {
        assertNoInterval(PolypRecord.adenomas(2, 5).withExcludedHistory(), "does not cover");
        assertNoInterval(PolypRecord.none().withExcludedHistory(), "does not cover");
    }

    @Test
    void possibleCancerGivesNoInterval() {
        assertNoInterval(PolypRecord.adenomas(1, 20).withCancerSuggested(), "cancer");
    }

    @Test
    void mixedPolypTypesGiveNoInterval() {
        assertNoInterval(PolypRecord.adenomas(2, 5).plus(PolypRecord.serrated(1, 5)), "more than one polyp type");
        assertNoInterval(PolypRecord.adenomas(2, 5).plus(PolypRecord.hyperplastic(1, 3)), "more than one polyp type");
    }

    @Test
    void unclassifiedPolypsGiveNoInterval() {
        PolypRecord unclassified = new PolypRecord(3, 1, 0, 0, 5, false, false, true, false, false, false, true);
        assertNoInterval(unclassified, "not classified");
    }

    @Test
    void moreThanTwentyHyperplasticPolypsGiveNoInterval() {
        // this suggests serrated polyposis, which the guideline leaves to specialist management
        assertNoInterval(PolypRecord.hyperplastic(21, 5), "no guideline row");
    }

    @Test
    void serratedPolypsThatAreNotKnownSessileGiveNoInterval() {
        assertNoInterval(PolypRecord.serrated(1, 5).withSerratedNotSessileOnly(), "serrated polyp type");
    }

    // Config checks

    @Test
    void emptyConfigIsRejected() {
        assertThatThrownBy(() -> new IntervalRuleEngine(new IntervalRulesConfig("x", List.of())))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void duplicateRowIdsAreRejected() {
        Row row = TestRules.ROWS.get(0);
        assertThatThrownBy(() -> new IntervalRuleEngine(new IntervalRulesConfig("x", List.of(row, row))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rowWithMaxBelowMinIsRejected() {
        Row bad = new Row("bad", PolypType.NORMAL, 0, null, null, null, false, false, 120, 60, "strong");
        assertThatThrownBy(() -> new IntervalRuleEngine(new IntervalRulesConfig("x", List.of(bad))))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void negativePolypCountIsRejected() {
        assertThatThrownBy(() -> new PolypRecord(-1, 0, 0, 0, 0, false, false, true, false, false, false, true))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
