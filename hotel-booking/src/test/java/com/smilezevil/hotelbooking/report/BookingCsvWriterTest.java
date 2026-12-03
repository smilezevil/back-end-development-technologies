package com.smilezevil.hotelbooking.report;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class BookingCsvWriterTest {

    private final BookingCsvWriter writer = new BookingCsvWriter();

    @Test
    void write_startsWithBomAndHeaderAndUsesSemicolonAndDecimalComma() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        long rows = writer.write(Stream.of(row("Кароліна", "carol@example.com", "Буковина Палац", "101")), out);

        assertThat(rows).isEqualTo(1);
        assertThat(out.toByteArray()).startsWith((byte) 0xEF, (byte) 0xBB, (byte) 0xBF);
        assertThat(out.toString(StandardCharsets.UTF_8)).isEqualTo("\uFEFF"
                + "Бронювання;Гість;Email;Готель;Номер;Заїзд;Виїзд;Ночей;Статус;Сума, грн\r\n"
                + "BK-000012;Кароліна Користувач;carol@example.com;Буковина Палац;101;2027-02-01;2027-02-09;8;Підтверджено;10800,00\r\n");
    }

    @Test
    void separatorAndQuotesInsideValue_areQuoted() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        writer.write(Stream.of(row("Кароліна", "carol@example.com", "Готель \"Зірка\"; центр", "101")), out);

        assertThat(out.toString(StandardCharsets.UTF_8)).contains(";\"Готель \"\"Зірка\"\"; центр\";");
    }

    @Test
    void valuesThatLookLikeFormulas_areWrittenAsText() throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        writer.write(Stream.of(row("=HYPERLINK(1)", "@evil", "+Готель", "-5")), out);

        assertThat(out.toString(StandardCharsets.UTF_8))
                .contains(";'=HYPERLINK(1) Користувач;'@evil;'+Готель;'-5;");
    }

    private static BookingExportRow row(String firstName, String email, String hotel, String room) {
        return new BookingExportRow(12L, firstName, "Користувач", email, hotel, room,
                LocalDate.of(2027, 2, 1), LocalDate.of(2027, 2, 9), "CONFIRMED", new BigDecimal("10800"));
    }
}