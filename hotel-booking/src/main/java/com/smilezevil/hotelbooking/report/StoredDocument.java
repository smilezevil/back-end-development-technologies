package com.smilezevil.hotelbooking.report;

import com.smilezevil.hotelbooking.entity.BookingDocument;

public record StoredDocument(BookingDocument document, boolean generated) {
}