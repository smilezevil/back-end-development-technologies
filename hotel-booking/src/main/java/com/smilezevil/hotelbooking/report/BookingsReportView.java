package com.smilezevil.hotelbooking.report;

import java.util.List;

public record BookingsReportView(String title,
                                 String period,
                                 String status,
                                 String generatedAt,
                                 String timeZone,
                                 String generatedBy,
                                 int count,
                                 String totalAmount,
                                 List<Row> rows) {

    public record Row(int number,
                      String booking,
                      String guest,
                      String hotel,
                      String room,
                      String checkIn,
                      String checkOut,
                      String nights,
                      String status,
                      String amount) {
    }
}