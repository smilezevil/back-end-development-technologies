package com.smilezevil.hotelbooking.report;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public record ReportFilter(LocalDate from, LocalDate to, String status) {

    static final List<String> STATUSES = List.of("PENDING", "CONFIRMED", "COMPLETED", "CANCELLED");

    public ReportFilter {
        if (from != null && to != null && from.isAfter(to)) {
            throw new IllegalArgumentException("Дата from (" + from + ") пізніша за дату to (" + to + ")");
        }
        if (status != null && status.isBlank()) {
            status = null;
        }
        if (status != null) {
            status = status.trim().toUpperCase(Locale.ROOT);
            if (!STATUSES.contains(status)) {
                throw new IllegalArgumentException("Невідомий статус " + status + ", допустимі: " + String.join(", ", STATUSES));
            }
        }
    }
}