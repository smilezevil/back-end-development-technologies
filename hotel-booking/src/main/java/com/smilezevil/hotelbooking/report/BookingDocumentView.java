package com.smilezevil.hotelbooking.report;

import java.util.List;

public record BookingDocumentView(String title,
                                  String number,
                                  String issuedAt,
                                  String timeZone,
                                  String payUntil,
                                  String status,
                                  String hotelName,
                                  String hotelAddress,
                                  String guestName,
                                  String guestEmail,
                                  String room,
                                  String checkIn,
                                  String checkOut,
                                  String nights,
                                  List<DocumentLine> lines,
                                  String subtotal,
                                  boolean discounted,
                                  String discountLabel,
                                  String discount,
                                  String total) {
}