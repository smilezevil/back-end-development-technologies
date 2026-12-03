package com.smilezevil.hotelbooking.report;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReportFilterTest {

    @Test
    void fromAfterTo_isRejected() {
        assertThatThrownBy(() -> new ReportFilter(LocalDate.of(2027, 6, 30), LocalDate.of(2027, 1, 1), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Дата from (2027-06-30) пізніша за дату to (2027-01-01)");
    }

    @Test
    void unknownStatus_isRejected() {
        assertThatThrownBy(() -> new ReportFilter(null, null, "paid"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Невідомий статус PAID, допустимі: PENDING, CONFIRMED, COMPLETED, CANCELLED");
    }

    @Test
    void status_isNormalized() {
        assertThat(new ReportFilter(null, null, " confirmed ").status()).isEqualTo("CONFIRMED");
    }

    @Test
    void blankStatus_meansAllStatuses() {
        assertThat(new ReportFilter(null, null, "  ").status()).isNull();
    }
}