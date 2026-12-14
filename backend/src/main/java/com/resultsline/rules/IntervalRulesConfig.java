package com.resultsline.rules;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Follow-up interval rules, loaded from configuration (application.yml). No threshold is hard-coded.
 * The shipped rows come from the 2020 US Multi-Society Task Force guideline (Gupta et al.), used at the
 * reviewing clinician's direction. See application.yml for the source and its limits.
 *
 * @param source where the rows come from (shown in docs and logs)
 * @param rows   one row per guideline finding; the engine takes the shortest interval of all rows that match
 */
@ConfigurationProperties(prefix = "results-line.interval-rules")
public record IntervalRulesConfig(String source, List<Row> rows) {

    public enum PolypType { NORMAL, ADENOMA, SERRATED, HYPERPLASTIC }

    /**
     * A row matches when the record has exactly this polyp type, the count of that type is within
     * [minCount, maxCount], the largest polyp size passes the size limits, and any required flag is set.
     *
     * @param id                       short label tying the row to the guideline table, shown in test output
     * @param type                     the polyp type this row is about (NORMAL means no polyps at all)
     * @param minCount                 fewest polyps of that type
     * @param maxCount                 most polyps of that type, or null for no upper limit
     * @param largestMmAtLeast         row applies only if the largest polyp is at least this size, or null
     * @param largestMmBelow           row applies only if the largest polyp is under this size, or null
     * @param requiresVillous          row applies only when an adenoma has villous features
     * @param requiresHighGradeDysplasia row applies only when an adenoma has high-grade dysplasia
     * @param minMonths                shortest interval in months (equal to maxMonths when there is no range)
     * @param maxMonths                longest interval in months
     * @param strength                 "strong" or "weak", as the guideline rates it
     */
    public record Row(
            String id,
            PolypType type,
            int minCount,
            Integer maxCount,
            Integer largestMmAtLeast,
            Integer largestMmBelow,
            boolean requiresVillous,
            boolean requiresHighGradeDysplasia,
            int minMonths,
            int maxMonths,
            String strength) {
    }
}
