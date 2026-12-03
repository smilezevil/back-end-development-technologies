package com.smilezevil.hotelbooking.report;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Locale;

@Validated
@ConfigurationProperties(prefix = "documents")
public record DocumentProperties(@NotBlank String timeZone,
                                 @NotBlank String languageTag,
                                 @NotBlank String regularFont,
                                 @NotBlank String boldFont,
                                 @NotBlank String checkInTime,
                                 @NotBlank String checkOutTime,
                                 @Positive int longStayNights,
                                 @NotNull @DecimalMin("0") @DecimalMax("100") BigDecimal longStayDiscountPercent,
                                 @Positive int invoicePaymentDays,
                                 @Positive int reportMaxRows) {

    public ZoneId zone() {
        return ZoneId.of(timeZone);
    }

    public Locale locale() {
        return Locale.forLanguageTag(languageTag);
    }

    public LocalTime checkIn() {
        return LocalTime.parse(checkInTime);
    }

    public LocalTime checkOut() {
        return LocalTime.parse(checkOutTime);
    }
}