package com.smilezevil.hotelbooking.report;

import com.smilezevil.hotelbooking.entity.Booking;
import com.smilezevil.hotelbooking.entity.Guest;
import com.smilezevil.hotelbooking.entity.Hotel;
import com.smilezevil.hotelbooking.entity.Room;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class BookingDocumentFactory {

    static final String CONFIRMATION_TITLE = "Підтвердження бронювання";
    static final String INVOICE_TITLE = "Рахунок на оплату";

    static final Map<String, String> STATUSES = Map.of(
            "PENDING", "Очікує підтвердження",
            "CONFIRMED", "Підтверджено",
            "COMPLETED", "Проживання завершено",
            "CANCELLED", "Скасовано");

    static final Map<String, String> ROOM_TYPES = Map.of(
            "STANDARD", "Стандарт",
            "DELUXE", "Делюкс",
            "LUXURY", "Люкс",
            "SUITE", "Сюїт");

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final DocumentProperties properties;
    private final DocumentFormatter format;

    public BookingDocumentFactory(DocumentProperties properties, DocumentFormatter format) {
        this.properties = properties;
        this.format = format;
    }

    public BookingDocumentView confirmation(Booking booking, Instant issuedAt) {
        return build(CONFIRMATION_TITLE, confirmationNumber(booking.getId()), null, booking, issuedAt);
    }

    public BookingDocumentView invoice(Booking booking, String number, Instant issuedAt) {
        LocalDate payUntil = format.localDate(issuedAt).plusDays(properties.invoicePaymentDays());
        return build(INVOICE_TITLE, number, format.date(payUntil), booking, issuedAt);
    }

    public static String confirmationNumber(Long bookingId) {
        return "BK-%06d".formatted(bookingId);
    }

    private BookingDocumentView build(String title, String number, String payUntil, Booking booking, Instant issuedAt) {
        Room room = booking.getRoom();
        Hotel hotel = room.getHotel();
        Guest guest = booking.getGuest();
        int nights = nights(booking);
        BigDecimal subtotal = booking.getTotalPrice().setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = discount(subtotal, nights);
        boolean discounted = discount.signum() > 0;

        return new BookingDocumentView(
                title,
                number,
                format.dateTime(issuedAt),
                format.zoneName(),
                payUntil,
                STATUSES.getOrDefault(booking.getStatus(), booking.getStatus()),
                hotel.getName(),
                address(hotel),
                guest.getFirstName() + " " + guest.getLastName(),
                guest.getEmail(),
                "№ " + room.getRoomNumber() + ", " + ROOM_TYPES.getOrDefault(room.getType(), room.getType()),
                format.dateWithWeekday(booking.getCheckInDate()) + ", з " + properties.checkIn(),
                format.dateWithWeekday(booking.getCheckOutDate()) + ", до " + properties.checkOut(),
                DocumentFormatter.nights(nights),
                lines(booking, room, nights, subtotal),
                format.money(subtotal),
                discounted,
                discounted ? discountLabel() : null,
                format.money(discount),
                format.money(subtotal.subtract(discount)));
    }

    private int nights(Booking booking) {
        long nights = ChronoUnit.DAYS.between(booking.getCheckInDate(), booking.getCheckOutDate());
        if (nights < 1) {
            throw new IllegalStateException("Бронювання #" + booking.getId() + " має дату виїзду не пізніше дати заїзду");
        }
        return Math.toIntExact(nights);
    }

    private List<DocumentLine> lines(Booking booking, Room room, int nights, BigDecimal subtotal) {
        BigDecimal perNight = subtotal.divide(BigDecimal.valueOf(nights), 2, RoundingMode.DOWN);
        BigDecimal lastNight = subtotal.subtract(perNight.multiply(BigDecimal.valueOf(nights - 1L)));
        String description = "Проживання, номер " + room.getRoomNumber();
        List<DocumentLine> lines = new ArrayList<>(nights);
        for (int i = 0; i < nights; i++) {
            LocalDate night = booking.getCheckInDate().plusDays(i);
            BigDecimal amount = i == nights - 1 ? lastNight : perNight;
            lines.add(new DocumentLine(i + 1,
                    format.dateWithWeekday(night) + " – " + format.date(night.plusDays(1)),
                    description,
                    format.money(amount)));
        }
        return lines;
    }

    private BigDecimal discount(BigDecimal subtotal, int nights) {
        if (nights < properties.longStayNights()) {
            return BigDecimal.ZERO.setScale(2);
        }
        return subtotal.multiply(properties.longStayDiscountPercent())
                .divide(HUNDRED, 2, RoundingMode.HALF_UP);
    }

    private String discountLabel() {
        return "Знижка " + properties.longStayDiscountPercent().stripTrailingZeros().toPlainString()
                + "% за проживання від " + DocumentFormatter.nights(properties.longStayNights());
    }

    private static String address(Hotel hotel) {
        String address = Stream.of(hotel.getAddress(), hotel.getCity())
                .filter(part -> part != null && !part.isBlank())
                .collect(Collectors.joining(", "));
        return address.isEmpty() ? "—" : address;
    }
}