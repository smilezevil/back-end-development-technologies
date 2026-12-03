package com.smilezevil.hotelbooking.report;

import com.smilezevil.hotelbooking.entity.Booking;
import com.smilezevil.hotelbooking.exception.ReportGenerationException;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PdfRendererTest {

    private static PdfRenderer renderer;
    private static BookingDocumentFactory factory;
    private static BookingsReportFactory reportFactory;

    @BeforeAll
    static void setUp() {
        DocumentProperties properties = ReportFixtures.properties();
        DocumentFormatter format = new DocumentFormatter(properties);
        renderer = new PdfRenderer(properties, new ReportFonts(properties));
        factory = new BookingDocumentFactory(properties, format);
        reportFactory = new BookingsReportFactory(format);
    }

    @Test
    void confirmation_ukrainianTextIsReadableAndFontIsEmbedded() throws IOException {
        Booking booking = ReportFixtures.booking(12L, "Олена", "Коваль-Ґудзь", "olena@example.com",
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 5), "5400.00", "CONFIRMED");

        byte[] pdf = renderer.render("booking-confirmation.ftlh", "doc", factory.confirmation(booking, ReportFixtures.NOW));

        List<String> pages = ReportFixtures.pageTexts(pdf);
        assertThat(pages).hasSize(1);
        assertThat(pages.get(0))
                .contains("Підтвердження бронювання")
                .contains("Олена Коваль-Ґудзь")
                .contains("До сплати, грн")
                .contains("Сторінка 1 з 1");
        assertThat(ReportFixtures.fontNames(pdf)).isNotEmpty().allMatch(name -> name.contains("DejaVuSans"));
    }

    @Test
    void markupInData_isPrintedAsText() throws IOException {
        Booking booking = ReportFixtures.booking(13L, "<script>alert(1)</script>", "Фільтр & Co", "x@example.com",
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 3), "2000.00", "CONFIRMED");

        byte[] pdf = renderer.render("booking-confirmation.ftlh", "doc", factory.confirmation(booking, ReportFixtures.NOW));

        assertThat(ReportFixtures.pageTexts(pdf).get(0)).contains("<script>alert(1)</script> Фільтр & Co");
    }

    @Test
    void longStay_repeatsTableHeaderAndPageNumberOnEveryPage() throws IOException {
        Booking booking = ReportFixtures.booking(14L, "Тарас", "Шевчук", "t@example.com",
                LocalDate.of(2027, 3, 1), LocalDate.of(2027, 3, 31), "40500.00", "CONFIRMED");

        List<String> pages = ReportFixtures.pageTexts(
                renderer.render("booking-confirmation.ftlh", "doc", factory.confirmation(booking, ReportFixtures.NOW)));

        assertThat(pages).hasSizeGreaterThan(1);
        for (int i = 0; i < pages.size(); i++) {
            assertThat(pages.get(i))
                    .contains("Послуга")
                    .contains("Сторінка " + (i + 1) + " з " + pages.size());
        }
        assertThat(pages.get(pages.size() - 1)).contains("Знижка 10% за проживання від 7 ночей");
    }

    @Test
    void adminReport_repeatsTableHeaderAndPageNumberOnEveryPage() throws IOException {
        List<Booking> bookings = new ArrayList<>();
        for (int i = 1; i <= 150; i++) {
            bookings.add(ReportFixtures.booking((long) i, "Гість" + i, "Тестовий", "g" + i + "@example.com",
                    LocalDate.of(2027, 1, 1).plusDays(i % 60), LocalDate.of(2027, 1, 4).plusDays(i % 60),
                    "4050.00", "CONFIRMED"));
        }
        BookingsReportView report = reportFactory.build(bookings,
                new ReportFilter(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30), "confirmed"), "bob", ReportFixtures.NOW);

        List<String> pages = ReportFixtures.pageTexts(renderer.render("bookings-report.ftlh", "report", report));

        assertThat(pages).hasSizeGreaterThan(2);
        assertThat(pages.get(0)).contains("Звіт про бронювання").contains("заїзд з 01.01.2027 по 30.06.2027");
        for (int i = 0; i < pages.size(); i++) {
            assertThat(pages.get(i))
                    .contains("Готель")
                    .contains("Ночей")
                    .contains("Сторінка " + (i + 1) + " з " + pages.size());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "test/broken-missing-field.ftlh",
            "test/broken-markup.ftlh",
            "test/broken-syntax.ftlh",
            "test/no-such-template.ftlh"
    })
    void brokenTemplate_throwsInsteadOfReturningDocument(String template) {
        BookingDocumentView view = factory.confirmation(
                ReportFixtures.booking(12L, "carol@example.com", "CONFIRMED"), ReportFixtures.NOW);

        assertThatThrownBy(() -> renderer.render(template, "doc", view))
                .isInstanceOf(ReportGenerationException.class)
                .hasMessageContaining(template)
                .hasCauseInstanceOf(Exception.class);
    }

    @Test
    void dataThatCannotBePrinted_throwsInsteadOfReturningDocument() {
        Booking booking = ReportFixtures.booking(18L, "Ольга\u0001", "Коваль", "o@example.com",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 2), "100.00", "CONFIRMED");
        BookingDocumentView view = factory.confirmation(booking, ReportFixtures.NOW);

        assertThatThrownBy(() -> renderer.render("booking-confirmation.ftlh", "doc", view))
                .isInstanceOf(ReportGenerationException.class)
                .hasMessageContaining("на PDF");
    }
}