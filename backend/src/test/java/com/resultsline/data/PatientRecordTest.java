package com.resultsline.data;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class PatientRecordTest {

    private static PatientRecord record(int polyps, int adenomas, int serrated, int hyperplastic, String pathology) {
        return new PatientRecord("PX", "Test Person", LocalDate.of(1960, 1, 1), "555-0100", "colonoscopy",
                LocalDate.of(2026, 10, 13), polyps, polyps == 0 ? 0 : 5, pathology,
                adenomas, serrated, hyperplastic, false, false, true, false, false, false);
    }

    @Test
    void typeCountsCannotExceedTotalPolyps() {
        assertThatThrownBy(() -> record(2, 2, 1, 0, "tubular adenoma"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void negativeTypeCountsAreRejected() {
        assertThatThrownBy(() -> record(2, -1, 0, 0, "tubular adenoma"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void pendingPathologyIsDetected() {
        assertThat(record(1, 0, 0, 0, "pending").isPathologyPending()).isTrue();
        assertThat(record(1, 1, 0, 0, "tubular adenoma").isPathologyPending()).isFalse();
    }
}
