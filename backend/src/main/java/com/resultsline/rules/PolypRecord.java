package com.resultsline.rules;

/**
 * The slice of a synthetic patient record the rule engine needs.
 *
 * <p>The guideline counts adenomas, serrated polyps and hyperplastic polyps separately, so the engine
 * gets per-type counts. While pathology is pending the type counts are 0 and the engine must hand off.
 *
 * @param polypCount             all polyps found
 * @param adenomaCount           conventional adenomas
 * @param serratedPolypCount     serrated polyps
 * @param hyperplasticPolypCount hyperplastic polyps
 * @param largestPolypMm         size of the largest polyp in mm (0 if none)
 * @param hasVillousFeatures     any adenoma is tubulovillous or villous
 * @param hasHighGradeDysplasia  any adenoma has high-grade dysplasia
 * @param bowelPrepAdequate      prep good enough to see polyps over 5 mm (the guideline assumes this)
 * @param pathologyPending       the lab result is not back
 * @param suggestsCancer         the lab text mentions cancer or a malignant polyp (the guideline excludes these)
 * @param excludedFromGuideline  family history of colon cancer, IBD, serrated polyposis or a hereditary syndrome
 * @param serratedIsSessileOnly  the serrated polyps are known to be sessile serrated polyps without dysplasia
 *                               (the record cannot yet represent traditional serrated adenomas or dysplasia)
 */
public record PolypRecord(
        int polypCount,
        int adenomaCount,
        int serratedPolypCount,
        int hyperplasticPolypCount,
        int largestPolypMm,
        boolean hasVillousFeatures,
        boolean hasHighGradeDysplasia,
        boolean bowelPrepAdequate,
        boolean pathologyPending,
        boolean suggestsCancer,
        boolean excludedFromGuideline,
        boolean serratedIsSessileOnly) {

    public PolypRecord {
        if (polypCount < 0 || adenomaCount < 0 || serratedPolypCount < 0 || hyperplasticPolypCount < 0
                || largestPolypMm < 0) {
            throw new IllegalArgumentException("polyp counts and size must be 0 or more");
        }
    }

    // Small helpers so tests can build records readably. Prep is adequate and nothing is flagged by default.

    public static PolypRecord none() {
        return new PolypRecord(0, 0, 0, 0, 0, false, false, true, false, false, false, true);
    }

    public static PolypRecord adenomas(int count, int largestMm) {
        return new PolypRecord(count, count, 0, 0, largestMm, false, false, true, false, false, false, true);
    }

    public static PolypRecord hyperplastic(int count, int largestMm) {
        return new PolypRecord(count, 0, 0, count, largestMm, false, false, true, false, false, false, true);
    }

    public static PolypRecord serrated(int count, int largestMm) {
        return new PolypRecord(count, 0, count, 0, largestMm, false, false, true, false, false, false, true);
    }

    public PolypRecord withVillous() {
        return new PolypRecord(polypCount, adenomaCount, serratedPolypCount, hyperplasticPolypCount, largestPolypMm,
                true, hasHighGradeDysplasia, bowelPrepAdequate, pathologyPending, suggestsCancer,
                excludedFromGuideline, serratedIsSessileOnly);
    }

    public PolypRecord withHighGradeDysplasia() {
        return new PolypRecord(polypCount, adenomaCount, serratedPolypCount, hyperplasticPolypCount, largestPolypMm,
                hasVillousFeatures, true, bowelPrepAdequate, pathologyPending, suggestsCancer,
                excludedFromGuideline, serratedIsSessileOnly);
    }

    public PolypRecord withPoorPrep() {
        return new PolypRecord(polypCount, adenomaCount, serratedPolypCount, hyperplasticPolypCount, largestPolypMm,
                hasVillousFeatures, hasHighGradeDysplasia, false, pathologyPending, suggestsCancer,
                excludedFromGuideline, serratedIsSessileOnly);
    }

    public PolypRecord withPendingPathology() {
        return new PolypRecord(polypCount, 0, 0, 0, largestPolypMm, false, false, bowelPrepAdequate, true,
                suggestsCancer, excludedFromGuideline, serratedIsSessileOnly);
    }

    public PolypRecord withCancerSuggested() {
        return new PolypRecord(polypCount, adenomaCount, serratedPolypCount, hyperplasticPolypCount, largestPolypMm,
                hasVillousFeatures, hasHighGradeDysplasia, bowelPrepAdequate, pathologyPending, true,
                excludedFromGuideline, serratedIsSessileOnly);
    }

    public PolypRecord withExcludedHistory() {
        return new PolypRecord(polypCount, adenomaCount, serratedPolypCount, hyperplasticPolypCount, largestPolypMm,
                hasVillousFeatures, hasHighGradeDysplasia, bowelPrepAdequate, pathologyPending, suggestsCancer,
                true, serratedIsSessileOnly);
    }

    public PolypRecord withSerratedNotSessileOnly() {
        return new PolypRecord(polypCount, adenomaCount, serratedPolypCount, hyperplasticPolypCount, largestPolypMm,
                hasVillousFeatures, hasHighGradeDysplasia, bowelPrepAdequate, pathologyPending, suggestsCancer,
                excludedFromGuideline, false);
    }

    /** Same record with extra polyps of other types, for mixed-finding tests. */
    public PolypRecord plus(PolypRecord other) {
        return new PolypRecord(polypCount + other.polypCount, adenomaCount + other.adenomaCount,
                serratedPolypCount + other.serratedPolypCount, hyperplasticPolypCount + other.hyperplasticPolypCount,
                Math.max(largestPolypMm, other.largestPolypMm), hasVillousFeatures || other.hasVillousFeatures,
                hasHighGradeDysplasia || other.hasHighGradeDysplasia, bowelPrepAdequate && other.bowelPrepAdequate,
                pathologyPending, suggestsCancer, excludedFromGuideline, serratedIsSessileOnly);
    }
}
