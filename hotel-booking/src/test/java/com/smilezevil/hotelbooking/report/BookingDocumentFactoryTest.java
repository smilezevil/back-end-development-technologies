package com.smilezevil.hotelbooking.report;

import com.smilezevil.hotelbooking.entity.Booking;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class BookingDocumentFactoryTest {

    private final DocumentProperties properties = ReportFixtures.properties();
    private final BookingDocumentFactory factory =
            new BookingDocumentFactory(properties, new DocumentFormatter(properties));

    @Test
    void confirmation_shortStay_printsKyivTimeDatesAndNoDiscount() {
        Booking booking = ReportFixtures.booking(12L, "Олена", "Коваль", "olena@example.com",
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 5), "5400.00", "CONFIRMED");

        BookingDocumentView view = factory.confirmation(booking, ReportFixtures.NOW);

        assertThat(view.title()).isEqualTo("Підтвердження бронювання");
        assertThat(view.number()).isEqualTo("BK-000012");
        assertThat(view.issuedAt()).isEqualTo("03.12.2026 21:45");
        assertThat(view.timeZone()).isEqualTo("Europe/Kyiv");
        assertThat(view.checkIn()).isEqualTo("01.02.2027 (пн), з 14:00");
        assertThat(view.checkOut()).isEqualTo("05.02.2027 (пт), до 12:00");
        assertThat(view.nights()).isEqualTo("4 ночі");
        assertThat(view.status()).isEqualTo("Підтверджено");
        assertThat(view.room()).isEqualTo("№ 101, Стандарт");
        assertThat(view.hotelAddress()).isEqualTo("вул. Головна, 1, Чернівці");
        assertThat(view.lines()).hasSize(4).extracting(DocumentLine::amount).containsOnly("1\u00A0350,00");
        assertThat(view.discounted()).isFalse();
        assertThat(view.total()).isEqualTo("5\u00A0400,00");
        assertThat(view.payUntil()).isNull();
    }

    @Test
    void confirmation_longStay_appliesDiscountFromConfiguration() {
        BookingDocumentView view = factory.confirmation(
                ReportFixtures.booking(15L, "carol@example.com", "CONFIRMED"), ReportFixtures.NOW);

        assertThat(view.nights()).isEqualTo("8 ночей");
        assertThat(view.subtotal()).isEqualTo("10\u00A0800,00");
        assertThat(view.discounted()).isTrue();
        assertThat(view.discountLabel()).isEqualTo("Знижка 10% за проживання від 7 ночей");
        assertThat(view.discount()).isEqualTo("1\u00A0080,00");
        assertThat(view.total()).isEqualTo("9\u00A0720,00");
    }

    @Test
    void confirmation_priceNotDivisibleByNights_lastLineTakesTheRemainder() {
        Booking booking = ReportFixtures.booking(16L, "Андрій", "Мельник", "a@example.com",
                LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 4), "1000.00", "PENDING");

        BookingDocumentView view = factory.confirmation(booking, ReportFixtures.NOW);

        assertThat(view.lines()).extracting(DocumentLine::amount).containsExactly("333,33", "333,33", "333,34");
        assertThat(view.lines().get(0).night()).isEqualTo("01.01.2027 (пт) – 02.01.2027");
        assertThat(view.status()).isEqualTo("Очікує підтвердження");
    }

    @Test
    void invoice_hasNumberAndPaymentDeadline() {
        BookingDocumentView view = factory.invoice(
                ReportFixtures.booking(15L, "carol@example.com", "CONFIRMED"), "INV-2026-000001", ReportFixtures.NOW);

        assertThat(view.title()).isEqualTo("Рахунок на оплату");
        assertThat(view.number()).isEqualTo("INV-2026-000001");
        assertThat(view.payUntil()).isEqualTo("06.12.2026");
    }

    @Test
    void hotelWithoutAddress_printsDash() {
        Booking booking = ReportFixtures.booking(17L, "carol@example.com", "CONFIRMED");
        booking.getRoom().getHotel().setAddress(null);
        booking.getRoom().getHotel().setCity(" ");

        assertThat(factory.confirmation(booking, ReportFixtures.NOW).hotelAddress()).isEqualTo("—");
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "1, 1 ніч",
            "2, 2 ночі",
            "4, 4 ночі",
            "5, 5 ночей",
            "11, 11 ночей",
            "14, 14 ночей",
            "21, 21 ніч",
            "22, 22 ночі",
            "25, 25 ночей",
            "111, 111 ночей"
    })
    void nights_useUkrainianPluralForms(long count, String expected) {
        assertThat(DocumentFormatter.nights(count)).isEqualTo(expected);
    }
}