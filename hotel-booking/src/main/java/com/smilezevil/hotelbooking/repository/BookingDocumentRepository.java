package com.smilezevil.hotelbooking.repository;

import com.smilezevil.hotelbooking.entity.BookingDocument;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface BookingDocumentRepository extends JpaRepository<BookingDocument, Long> {

    Optional<BookingDocument> findByBookingIdAndType(Long bookingId, String type);

    @Query(value = "select nextval('invoice_number_seq')", nativeQuery = true)
    long nextInvoiceNumber();
}