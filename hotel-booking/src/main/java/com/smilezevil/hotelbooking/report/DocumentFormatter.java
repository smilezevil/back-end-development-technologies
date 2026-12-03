package com.smilezevil.hotelbooking.report;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Component
public class DocumentFormatter {

    private static final char NO_BREAK_SPACE = '\u00A0';

    private final ZoneId zone;
    private final DecimalFormatSymbols moneySymbols;
    private final DateTimeFormatter date;
    private final DateTimeFormatter weekday;
    private final DateTimeFormatter dateTime;

    public DocumentFormatter(DocumentProperties properties) {
        Locale locale = properties.locale();
        this.zone = properties.zone();
        this.moneySymbols = DecimalFormatSymbols.getInstance(locale);
        this.moneySymbols.setGroupingSeparator(NO_BREAK_SPACE);
        this.moneySymbols.setDecimalSeparator(',');
        this.date = DateTimeFormatter.ofPattern("dd.MM.yyyy", locale);
        this.weekday = DateTimeFormatter.ofPattern("EEE", locale);
        this.dateTime = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", locale);
    }

    public String money(BigDecimal amount) {
        DecimalFormat format = new DecimalFormat("#,##0.00", moneySymbols);
        format.setRoundingMode(RoundingMode.HALF_UP);
        return format.format(amount);
    }

    public String date(LocalDate value) {
        return date.format(value);
    }

    public String dateWithWeekday(LocalDate value) {
        return date.format(value) + " (" + weekday.format(value) + ")";
    }

    public String dateTime(Instant instant) {
        return dateTime.format(instant.atZone(zone));
    }

    public LocalDate localDate(Instant instant) {
        return instant.atZone(zone).toLocalDate();
    }

    public String zoneName() {
        return zone.getId();
    }

    public static String nights(long count) {
        long lastTwo = count % 100;
        long last = count % 10;
        if (lastTwo >= 11 && lastTwo <= 14) {
            return count + " ночей";
        }
        if (last == 1) {
            return count + " ніч";
        }
        if (last >= 2 && last <= 4) {
            return count + " ночі";
        }
        return count + " ночей";
    }
}