package com.smilezevil.hotelbooking.service;

import com.smilezevil.hotelbooking.entity.Booking;
import com.smilezevil.hotelbooking.exception.ReportTooLargeException;
import com.smilezevil.hotelbooking.report.BookingCsvWriter;
import com.smilezevil.hotelbooking.report.BookingExportRow;
import com.smilezevil.hotelbooking.report.BookingsReportFactory;
import com.smilezevil.hotelbooking.report.BookingsReportView;
import com.smilezevil.hotelbooking.report.DocumentFormatter;
import com.smilezevil.hotelbooking.report.DocumentProperties;
import com.smilezevil.hotelbooking.report.PdfRenderer;
import com.smilezevil.hotelbooking.report.ReportFilter;
import com.smilezevil.hotelbooking.report.ReportFixtures;
import com.smilezevil.hotelbooking.report.Requester;
import com.smilezevil.hotelbooking.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminReportServiceTest {

    private static final Requester BOB = new Requester("bob", "bob@example.com", true);
    private static final LocalDate FROM = LocalDate.of(2027, 1, 1);
    private static final LocalDate TO = LocalDate.of(2027, 6, 30);
    private static final byte[] PDF = "%PDF-test".getBytes(StandardCharsets.US_ASCII);

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private PdfRenderer renderer;

    private AdminReportService service;

    @BeforeEach
    void setUp() {
        DocumentProperties properties = ReportFixtures.properties();
        service = new AdminReportService(bookingRepository,
                new BookingsReportFactory(new DocumentFormatter(properties)), new BookingCsvWriter(),
                renderer, properties, Clock.fixed(ReportFixtures.NOW, ZoneOffset.UTC));
    }

    @Test
    void bookingsPdf_moreRowsThanLimit_isRefusedWithoutLoadingData() {
        when(bookingRepository.countForReport(null, null, null)).thenReturn(201L);

        assertThatThrownBy(() -> service.bookingsPdf(new ReportFilter(null, null, null), BOB))
                .isInstanceOf(ReportTooLargeException.class)
                .hasMessageContaining("бронювань: 201")
                .hasMessageContaining("не більше 200");
        verify(bookingRepository, never()).findForReport(any(), any(), any());
        verifyNoInteractions(renderer);
    }

    @Test
    void bookingsPdf_withinLimit_rendersReportWithAllRows() {
        List<Booking> bookings = List.of(
                ReportFixtures.booking(1L, "carol@example.com", "CONFIRMED"),
                ReportFixtures.booking(2L, "demo@example.com", "CONFIRMED"));
        when(bookingRepository.countForReport(FROM, TO, "CONFIRMED")).thenReturn(2L);
        when(bookingRepository.findForReport(FROM, TO, "CONFIRMED")).thenReturn(bookings);
        when(renderer.render(eq("bookings-report.ftlh"), eq("report"), any())).thenReturn(PDF);

        assertThat(service.bookingsPdf(new ReportFilter(FROM, TO, "confirmed"), BOB)).isEqualTo(PDF);

        ArgumentCaptor<Object> view = ArgumentCaptor.forClass(Object.class);
        verify(renderer).render(eq("bookings-report.ftlh"), eq("report"), view.capture());
        BookingsReportView report = (BookingsReportView) view.getValue();
        assertThat(report.count()).isEqualTo(2);
        assertThat(report.period()).isEqualTo("заїзд з 01.01.2027 по 30.06.2027");
        assertThat(report.status()).isEqualTo("Підтверджено");
        assertThat(report.generatedBy()).isEqualTo("bob");
        assertThat(report.totalAmount()).isEqualTo("21\u00A0600,00");
    }

    @Test
    void bookingsCsv_writesRowsStreamedFromRepository() throws IOException {
        BookingExportRow row = new BookingExportRow(12L, "Кароліна", "Користувач", "carol@example.com",
                "Буковина Палац", "101", LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 9),
                "CONFIRMED", new BigDecimal("10800.00"));
        when(bookingRepository.streamForExport(null, null, "CONFIRMED")).thenReturn(Stream.of(row));
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        long rows = service.bookingsCsv(new ReportFilter(null, null, "confirmed"), out);

        assertThat(rows).isEqualTo(1);
        assertThat(out.toString(StandardCharsets.UTF_8))
                .contains("BK-000012;Кароліна Користувач;carol@example.com;Буковина Палац;101;2027-02-01;2027-02-09;8;Підтверджено;10800,00");
    }
}