package com.smilezevil.hotelbooking.service;

import com.smilezevil.hotelbooking.entity.Booking;
import com.smilezevil.hotelbooking.exception.ReportTooLargeException;
import com.smilezevil.hotelbooking.report.BookingCsvWriter;
import com.smilezevil.hotelbooking.report.BookingExportRow;
import com.smilezevil.hotelbooking.report.BookingsReportFactory;
import com.smilezevil.hotelbooking.report.DocumentProperties;
import com.smilezevil.hotelbooking.report.PdfRenderer;
import com.smilezevil.hotelbooking.report.ReportFilter;
import com.smilezevil.hotelbooking.report.Requester;
import com.smilezevil.hotelbooking.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.OutputStream;
import java.time.Clock;
import java.util.List;
import java.util.stream.Stream;

@Service
public class AdminReportService {

    static final String TEMPLATE = "bookings-report.ftlh";

    private static final Logger log = LoggerFactory.getLogger(AdminReportService.class);

    private final BookingRepository bookingRepository;
    private final BookingsReportFactory reportFactory;
    private final BookingCsvWriter csvWriter;
    private final PdfRenderer renderer;
    private final DocumentProperties properties;
    private final Clock clock;

    public AdminReportService(BookingRepository bookingRepository,
                              BookingsReportFactory reportFactory,
                              BookingCsvWriter csvWriter,
                              PdfRenderer renderer,
                              DocumentProperties properties,
                              Clock clock) {
        this.bookingRepository = bookingRepository;
        this.reportFactory = reportFactory;
        this.csvWriter = csvWriter;
        this.renderer = renderer;
        this.properties = properties;
        this.clock = clock;
    }

    public byte[] bookingsPdf(ReportFilter filter, Requester requester) {
        long count = bookingRepository.countForReport(filter.from(), filter.to(), filter.status());
        if (count > properties.reportMaxRows()) {
            log.warn("REPORT bookings PDF refused for {}: {} rows, limit {}",
                    requester.username(), count, properties.reportMaxRows());
            throw new ReportTooLargeException(count, properties.reportMaxRows());
        }
        List<Booking> bookings = bookingRepository.findForReport(filter.from(), filter.to(), filter.status());
        byte[] pdf = renderer.render(TEMPLATE, "report",
                reportFactory.build(bookings, filter, requester.username(), clock.instant()));
        log.info("REPORT bookings PDF for {}: {} rows, {} bytes", requester.username(), bookings.size(), pdf.length);
        return pdf;
    }

    @Transactional(readOnly = true)
    public long bookingsCsv(ReportFilter filter, OutputStream out) throws IOException {
        try (Stream<BookingExportRow> rows = bookingRepository.streamForExport(filter.from(), filter.to(), filter.status())) {
            return csvWriter.write(rows, out);
        }
    }
}