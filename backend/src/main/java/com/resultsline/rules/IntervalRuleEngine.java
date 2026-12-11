package com.resultsline.rules;

import com.resultsline.rules.IntervalRulesConfig.PolypType;
import com.resultsline.rules.IntervalRulesConfig.Row;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Decides the follow-up interval from a record using the configured guideline rows.
 * Plain code, no AI: the assistant never decides an interval (hard rule 2).
 *
 * <p>Gives NO interval (so the call goes to staff) when the guideline does not cover the record:
 * excluded history, possible cancer, pending pathology, poor prep, unclassified or mixed polyp types,
 * or no matching row. When several rows match, the shortest interval wins.
 */
@Component
public class IntervalRuleEngine {

    private static final Comparator<Row> SHORTEST_FIRST =
            Comparator.comparingInt(Row::minMonths).thenComparingInt(Row::maxMonths);

    private final List<Row> rows;

    public IntervalRuleEngine(IntervalRulesConfig config) {
        if (config == null || config.rows() == null || config.rows().isEmpty()) {
            throw new IllegalArgumentException("Interval rules need at least one row");
        }
        Set<String> ids = new HashSet<>();
        for (Row row : config.rows()) {
            if (row.id() == null || !ids.add(row.id())) {
                throw new IllegalArgumentException("Interval rule rows need unique ids, problem with " + row.id());
            }
            if (row.type() == null || row.minMonths() <= 0 || row.maxMonths() < row.minMonths()) {
                throw new IllegalArgumentException("Interval rule row " + row.id() + " has a bad type or interval");
            }
        }
        this.rows = List.copyOf(config.rows());
    }

    public FollowUpDecision decide(PolypRecord r) {
        if (r.excludedFromGuideline()) {
            return none("family history of colon cancer, IBD, serrated polyposis or a hereditary syndrome: "
                    + "the guideline does not cover this");
        }
        if (r.suggestsCancer()) {
            return none("the result may involve cancer or a malignant polyp, which the guideline does not cover");
        }
        if (r.pathologyPending()) {
            return none("the lab result is still pending");
        }
        if (!r.bowelPrepAdequate()) {
            return none("the bowel prep was not adequate, and the guideline assumes an adequate prep");
        }

        PolypType type;
        int count;
        if (r.polypCount() == 0) {
            type = PolypType.NORMAL;
            count = 0;
        } else {
            int classified = r.adenomaCount() + r.serratedPolypCount() + r.hyperplasticPolypCount();
            if (classified != r.polypCount()) {
                return none("some polyps are not classified as adenoma, serrated or hyperplastic");
            }
            List<PolypType> present = new ArrayList<>();
            if (r.adenomaCount() > 0) {
                present.add(PolypType.ADENOMA);
            }
            if (r.serratedPolypCount() > 0) {
                present.add(PolypType.SERRATED);
            }
            if (r.hyperplasticPolypCount() > 0) {
                present.add(PolypType.HYPERPLASTIC);
            }
            if (present.size() > 1) {
                return none("more than one polyp type was found, and the guideline gives no combined rule");
            }
            type = present.get(0);
            if (type == PolypType.SERRATED && !r.serratedIsSessileOnly()) {
                return none("the serrated polyp type is not one the record can represent yet");
            }
            count = switch (type) {
                case ADENOMA -> r.adenomaCount();
                case SERRATED -> r.serratedPolypCount();
                default -> r.hyperplasticPolypCount();
            };
        }

        final PolypType matchType = type;
        final int matchCount = count;
        return rows.stream()
                .filter(row -> matches(row, matchType, matchCount, r))
                .min(SHORTEST_FIRST)
                .<FollowUpDecision>map(row ->
                        new FollowUpDecision.Interval(row.minMonths(), row.maxMonths(), row.id(), row.strength()))
                .orElseGet(() -> none("no guideline row matches this finding"));
    }

    private static boolean matches(Row row, PolypType type, int count, PolypRecord r) {
        return row.type() == type
                && count >= row.minCount()
                && (row.maxCount() == null || count <= row.maxCount())
                && (row.largestMmAtLeast() == null || r.largestPolypMm() >= row.largestMmAtLeast())
                && (row.largestMmBelow() == null || r.largestPolypMm() < row.largestMmBelow())
                && (!row.requiresVillous() || r.hasVillousFeatures())
                && (!row.requiresHighGradeDysplasia() || r.hasHighGradeDysplasia());
    }

    private static FollowUpDecision none(String reason) {
        return new FollowUpDecision.NoInterval(reason);
    }
}
