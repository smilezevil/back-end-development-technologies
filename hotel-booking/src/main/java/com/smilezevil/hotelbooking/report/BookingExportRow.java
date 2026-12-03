package com.smilezevil.hotelbooking.report;

import java.math.BigDecimal;
import java.time.LocalDate;

public record BookingExportRow(Long id,
                               String guestFirstName,
                               String guestLastName,
                               String guestEmail,
                               String hotel,
                               String room,
                               LocalDate checkIn,
                               LocalDate checkOut,
                               String status,
                               BigDecimal totalPrice) {
}