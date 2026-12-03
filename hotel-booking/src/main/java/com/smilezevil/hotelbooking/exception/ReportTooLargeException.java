package com.smilezevil.hotelbooking.exception;

public class ReportTooLargeException extends RuntimeException {

    public ReportTooLargeException(long found, int limit) {
        super("Під умови звіту підходить бронювань: " + found + ", а в PDF дозволено не більше " + limit
                + " (documents.report-max-rows). Звузьте період (from, to) або оберіть статус (status). "
                + "Повний список можна вивантажити в CSV: /api/reports/bookings.csv");
    }
}