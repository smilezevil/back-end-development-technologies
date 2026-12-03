package com.smilezevil.hotelbooking.report;

import com.smilezevil.hotelbooking.entity.Booking;
import com.smilezevil.hotelbooking.entity.Guest;
import com.smilezevil.hotelbooking.entity.Hotel;
import com.smilezevil.hotelbooking.entity.Room;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDResources;
import org.apache.pdfbox.text.PDFTextStripper;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public final class ReportFixtures {

    public static final Instant NOW = Instant.parse("2026-12-03T19:45:00Z");

    private ReportFixtures() {
    }

    public static DocumentProperties properties() {
        return new DocumentProperties("Europe/Kyiv", "uk-UA",
                "reports/fonts/DejaVuSans.ttf", "reports/fonts/DejaVuSans-Bold.ttf",
                "14:00", "12:00", 7, new BigDecimal("10"), 3, 200);
    }

    public static Booking booking(Long id, String guestEmail, String status) {
        return booking(id, "Кароліна", "Користувач", guestEmail,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 9), "10800.00", status);
    }

    public static Booking booking(Long id, String firstName, String lastName, String guestEmail,
                                  LocalDate checkIn, LocalDate checkOut, String total, String status) {
        Hotel hotel = new Hotel();
        hotel.setId(1L);
        hotel.setName("Буковина Палац");
        hotel.setAddress("вул. Головна, 1");
        hotel.setCity("Чернівці");

        Room room = new Room();
        room.setId(1L);
        room.setHotel(hotel);
        room.setRoomNumber("101");
        room.setType("STANDARD");
        room.setPricePerNight(new BigDecimal("1350.00"));
        room.setCapacity(2);

        Guest guest = new Guest();
        guest.setId(1L);
        guest.setFirstName(firstName);
        guest.setLastName(lastName);
        guest.setEmail(guestEmail);

        Booking booking = new Booking();
        booking.setId(id);
        booking.setRoom(room);
        booking.setGuest(guest);
        booking.setCheckInDate(checkIn);
        booking.setCheckOutDate(checkOut);
        booking.setStatus(status);
        booking.setTotalPrice(new BigDecimal(total));
        return booking;
    }

    public static List<String> pageTexts(byte[] pdf) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf)) {
            PDFTextStripper stripper = new PDFTextStripper();
            List<String> pages = new ArrayList<>();
            for (int page = 1; page <= document.getNumberOfPages(); page++) {
                stripper.setStartPage(page);
                stripper.setEndPage(page);
                pages.add(stripper.getText(document));
            }
            return pages;
        }
    }

    public static Set<String> fontNames(byte[] pdf) throws IOException {
        Set<String> names = new TreeSet<>();
        try (PDDocument document = Loader.loadPDF(pdf)) {
            for (PDPage page : document.getPages()) {
                PDResources resources = page.getResources();
                for (COSName name : resources.getFontNames()) {
                    names.add(resources.getFont(name).getName());
                }
            }
        }
        return names;
    }
}