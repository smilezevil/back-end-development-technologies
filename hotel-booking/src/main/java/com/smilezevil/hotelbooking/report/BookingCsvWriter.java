package com.smilezevil.hotelbooking.report;

import org.springframework.stereotype.Component;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.temporal.ChronoUnit;
import java.util.Iterator;
import java.util.List;
import java.util.stream.Stream;

@Component
public class BookingCsvWriter {

    static final char SEPARATOR = ';';
    static final List<String> HEADER = List.of(
            "Бронювання", "Гість", "Email", "Готель", "Номер", "Заїзд", "Виїзд", "Ночей", "Статус", "Сума, грн");

    private static final char BYTE_ORDER_MARK = '\uFEFF';
    private static final int FLUSH_EVERY_ROWS = 500;

    public long write(Stream<BookingExportRow> rows, OutputStream out) throws IOException {
        Writer writer = new BufferedWriter(new OutputStreamWriter(out, StandardCharsets.UTF_8));
        writer.write(BYTE_ORDER_MARK);
        writeLine(writer, HEADER);
        long count = 0;
        Iterator<BookingExportRow> iterator = rows.iterator();
        while (iterator.hasNext()) {
            writeLine(writer, cells(iterator.next()));
            count++;
            if (count % FLUSH_EVERY_ROWS == 0) {
                writer.flush();
            }
        }
        writer.flush();
        return count;
    }

    private static List<String> cells(BookingExportRow row) {
        return List.of(
                BookingDocumentFactory.confirmationNumber(row.id()),
                text(row.guestFirstName() + " " + row.guestLastName()),
                text(row.guestEmail()),
                text(row.hotel()),
                text(row.room()),
                row.checkIn().toString(),
                row.checkOut().toString(),
                String.valueOf(ChronoUnit.DAYS.between(row.checkIn(), row.checkOut())),
                BookingDocumentFactory.STATUSES.getOrDefault(row.status(), row.status()),
                row.totalPrice().setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ','));
    }

    static String text(String value) {
        if (value == null) {
            return "";
        }
        if (!value.isEmpty() && "=+-@\t\r".indexOf(value.charAt(0)) >= 0) {
            return "'" + value;
        }
        return value;
    }

    private static void writeLine(Writer writer, List<String> cells) throws IOException {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                writer.write(SEPARATOR);
            }
            writer.write(quoteIfNeeded(cells.get(i)));
        }
        writer.write("\r\n");
    }

    static String quoteIfNeeded(String cell) {
        boolean needsQuotes = cell.indexOf(SEPARATOR) >= 0 || cell.indexOf('"') >= 0
                || cell.indexOf('\n') >= 0 || cell.indexOf('\r') >= 0;
        if (!needsQuotes) {
            return cell;
        }
        return '"' + cell.replace("\"", "\"\"") + '"';
    }
}