package com.smilezevil.hotelbooking.report;

import com.smilezevil.hotelbooking.entity.Booking;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Component
public class BookingsReportFactory {

    static final String TITLE = "Звіт про бронювання";

    private final DocumentFormatter format;

    public BookingsReportFactory(DocumentFormatter format) {
        this.format = format;
    }

    public BookingsReportView build(List<Booking> bookings, ReportFilter filter, String generatedBy, Instant generatedAt) {
        List<BookingsReportView.Row> rows = new ArrayList<>(bookings.size());
        BigDecimal total = BigDecimal.ZERO;
        for (Booking booking : bookings) {
            rows.add(row(rows.size() + 1, booking));
            total = total.add(booking.getTotalPrice());
        }
        return new BookingsReportView(
                TITLE,
                period(filter),
                filter.status() == null ? "усі" : BookingDocumentFactory.STATUSES.get(filter.status()),
                format.dateTime(generatedAt),
                format.zoneName(),
                generatedBy,
                rows.size(),
                format.money(total),
                rows);
    }

    private BookingsReportView.Row row(int number, Booking booking) {
        return new BookingsReportView.Row(
                number,
                BookingDocumentFactory.confirmationNumber(booking.getId()),
                booking.getGuest().getFirstName() + " " + booking.getGuest().getLastName(),
                booking.getRoom().getHotel().getName(),
                booking.getRoom().getRoomNumber(),
                format.date(booking.getCheckInDate()),
                format.date(booking.getCheckOutDate()),
                String.valueOf(ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate())),
                BookingDocumentFactory.STATUSES.getOrDefault(booking.getStatus(), booking.getStatus()),
                format.money(booking.getTotalPrice()));
    }

    private String period(ReportFilter filter) {
        if (filter.from() == null && filter.to() == null) {
            return "усі дати заїзду";
        }
        if (filter.to() == null) {
            return "заїзд від " + format.date(filter.from());
        }
        if (filter.from() == null) {
            return "заїзд до " + format.date(filter.to());
        }
        return "заїзд з " + format.date(filter.from()) + " по " + format.date(filter.to());
    }
}