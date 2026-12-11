package com.resultsline.data;

import com.resultsline.rules.PolypRecord;
import java.time.LocalDate;
import java.util.Set;

/**
 * A SYNTHETIC patient record. Every value is made up. No real patient data, ever.
 *
 * @param patientId       synthetic ID such as P001
 * @param fullName        made-up name
 * @param dateOfBirth     made-up date of birth (used later for the identity check)
 * @param phone           made-up number in the reserved 555-01xx range
 * @param procedureType   e.g. "colonoscopy"
 * @param procedureDate   date of the procedure
 * @param polypCount      number of polyps found
 * @param largestPolypMm  size of the largest polyp in millimetres (0 if none)
 * @param pathologyResult lab result text, or "pending"
 * @param adenomaCount    number of conventional adenomas (the guideline counts adenomas, not all polyps)
 * @param serratedPolypCount     number of serrated polyps (sessile serrated polyps and traditional serrated adenomas)
 * @param hyperplasticPolypCount number of hyperplastic polyps
 * @param hasVillousFeatures     true if any adenoma is tubulovillous or villous
 * @param hasHighGradeDysplasia  true if any adenoma has high-grade dysplasia
 * @param bowelPrepAdequate      false if the prep was too poor to see polyps over 5 mm
 * @param hasFamilyHistoryOfColonCancer true if the patient has a family history of colon cancer (the guideline excludes this)
 * @param hasInflammatoryBowelDisease   true for IBD, colitis or Crohn's disease (the guideline excludes this)
 * @param hasSerratedPolyposisOrHereditarySyndrome true for serrated polyposis or a hereditary syndrome (the guideline excludes this)
 *
 * While pathologyResult is "pending", the type counts and flags are 0/false because nothing has been
 * classified yet. The rules must hand off in that case instead of treating the zeros as real.
 */
public record PatientRecord(
        String patientId,
        String fullName,
        LocalDate dateOfBirth,
        String phone,
        String procedureType,
        LocalDate procedureDate,
        int polypCount,
        int largestPolypMm,
        String pathologyResult,
        int adenomaCount,
        int serratedPolypCount,
        int hyperplasticPolypCount,
        boolean hasVillousFeatures,
        boolean hasHighGradeDysplasia,
        boolean bowelPrepAdequate,
        boolean hasFamilyHistoryOfColonCancer,
        boolean hasInflammatoryBowelDisease,
        boolean hasSerratedPolyposisOrHereditarySyndrome) {

    public PatientRecord {
        if (adenomaCount < 0 || serratedPolypCount < 0 || hyperplasticPolypCount < 0) {
            throw new IllegalArgumentException("polyp type counts must be 0 or more");
        }
        if (adenomaCount + serratedPolypCount + hyperplasticPolypCount > polypCount) {
            throw new IllegalArgumentException("polyp type counts add up to more than polypCount for " + patientId);
        }
    }

    public boolean isPathologyPending() {
        return "pending".equals(pathologyResult);
    }

    /**
     * Field names an answer is allowed to cite. followUpInterval is not stored in the
     * record; it is computed by the rule engine from the record, and is only present when the rules give one.
     */
    public static final Set<String> CITABLE_FIELDS = Set.of(
            "procedureType", "procedureDate", "polypCount",
            "largestPolypMm", "pathologyResult", "followUpInterval");

    /** The part of this record the rule engine needs. */
    public PolypRecord toPolypRecord() {
        String path = pathologyResult == null ? "" : pathologyResult.toLowerCase();
        boolean suggestsCancer = path.contains("cancer") || path.contains("carcinoma") || path.contains("malignan");
        boolean sessileOnly = path.contains("sessile serrated") && !path.contains("traditional")
                && !path.contains("dysplasia");
        return new PolypRecord(polypCount, adenomaCount, serratedPolypCount, hyperplasticPolypCount,
                largestPolypMm, hasVillousFeatures, hasHighGradeDysplasia, bowelPrepAdequate,
                isPathologyPending(), suggestsCancer,
                hasFamilyHistoryOfColonCancer || hasInflammatoryBowelDisease
                        || hasSerratedPolyposisOrHereditarySyndrome,
                sessileOnly);
    }
}
