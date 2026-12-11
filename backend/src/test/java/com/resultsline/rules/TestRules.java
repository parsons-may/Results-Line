package com.resultsline.rules;

import com.resultsline.rules.IntervalRulesConfig.PolypType;
import com.resultsline.rules.IntervalRulesConfig.Row;
import java.util.List;

/**
 * The guideline rows as test data (Gupta et al., Gastroenterology 2020, Tables 4 and 5). A test checks that the
 * shipped application.yml matches this list exactly, so a changed threshold cannot slip in unnoticed.
 */
public final class TestRules {

    public static final List<Row> ROWS = List.of(
            new Row("T4-normal", PolypType.NORMAL, 0, null, null, null, false, false, 120, 120, "strong"),
            new Row("T4-1-2-adenomas-under-10mm", PolypType.ADENOMA, 1, 2, null, 10, false, false, 84, 120, "strong"),
            new Row("T4-3-4-adenomas-under-10mm", PolypType.ADENOMA, 3, 4, null, 10, false, false, 36, 60, "weak"),
            new Row("T4-5-10-adenomas", PolypType.ADENOMA, 5, 10, null, null, false, false, 36, 36, "strong"),
            new Row("T4-adenoma-10mm-or-larger", PolypType.ADENOMA, 1, null, 10, null, false, false, 36, 36, "strong"),
            new Row("T4-villous-adenoma", PolypType.ADENOMA, 1, null, null, null, true, false, 36, 36, "strong"),
            new Row("T4-high-grade-dysplasia", PolypType.ADENOMA, 1, null, null, null, false, true, 36, 36, "strong"),
            new Row("T4-more-than-10-adenomas", PolypType.ADENOMA, 11, null, null, null, false, false, 12, 12, "weak"),
            new Row("T5-up-to-20-hyperplastic-under-10mm", PolypType.HYPERPLASTIC, 1, 20, null, 10, false, false, 120, 120, "strong"),
            new Row("T5-hyperplastic-10mm-or-larger", PolypType.HYPERPLASTIC, 1, 20, 10, null, false, false, 36, 60, "weak"),
            new Row("T5-1-2-sessile-serrated-under-10mm", PolypType.SERRATED, 1, 2, null, 10, false, false, 60, 120, "weak"),
            new Row("T5-3-4-sessile-serrated-under-10mm", PolypType.SERRATED, 3, 4, null, 10, false, false, 36, 60, "weak"),
            new Row("T5-5-10-sessile-serrated-under-10mm", PolypType.SERRATED, 5, 10, null, 10, false, false, 36, 36, "weak"),
            new Row("T5-sessile-serrated-10mm-or-larger", PolypType.SERRATED, 1, null, 10, null, false, false, 36, 36, "weak"));

    private TestRules() {
    }

    public static IntervalRuleEngine engine() {
        return new IntervalRuleEngine(new IntervalRulesConfig("test rows", ROWS));
    }
}
