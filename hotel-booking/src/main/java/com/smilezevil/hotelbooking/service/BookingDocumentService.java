package com.smilezevil.hotelbooking.service;

import com.smilezevil.hotelbooking.entity.Booking;
import com.smilezevil.hotelbooking.entity.BookingDocument;
import com.smilezevil.hotelbooking.exception.DocumentUnavailableException;
import com.smilezevil.hotelbooking.exception.ResourceNotFoundException;
import com.smilezevil.hotelbooking.report.BookingDocumentFactory;
import com.smilezevil.hotelbooking.report.DocumentFormatter;
import com.smilezevil.hotelbooking.report.PdfRenderer;
import com.smilezevil.hotelbooking.report.Requester;
import com.smilezevil.hotelbooking.report.StoredDocument;
import com.smilezevil.hotelbooking.repository.BookingDocumentRepository;
import com.smilezevil.hotelbooking.repository.BookingRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

@Service
public class BookingDocumentService {

    static final String CONFIRMATION_TEMPLATE = "booking-confirmation.ftlh";
    static final String INVOICE_TEMPLATE = "invoice.ftlh";
    static final String CANCELLED = "CANCELLED";

    private static final Logger log = LoggerFactory.getLogger(BookingDocumentService.class);

    private final BookingRepository bookingRepository;
    private final BookingDocumentRepository documentRepository;
    private final BookingDocumentFactory factory;
    private final DocumentFormatter format;
    private final PdfRenderer renderer;
    private final Clock clock;

    public BookingDocumentService(BookingRepository bookingRepository,
                                  BookingDocumentRepository documentRepository,
                                  BookingDocumentFactory factory,
                                  DocumentFormatter format,
                                  PdfRenderer renderer,
                                  Clock clock) {
        this.bookingRepository = bookingRepository;
        this.documentRepository = documentRepository;
        this.factory = factory;
        this.format = format;
        this.renderer = renderer;
        this.clock = clock;
    }

    public byte[] confirmationPdf(Long bookingId, Requester requester) {
        Booking booking = bookingFor(bookingId, requester);
        byte[] pdf = renderer.render(CONFIRMATION_TEMPLATE, "doc", factory.confirmation(booking, clock.instant()));
        log.info("DOCUMENT confirmation {} generated for {}, {} bytes",
                BookingDocumentFactory.confirmationNumber(bookingId), requester.username(), pdf.length);
        return pdf;
    }

    public StoredDocument invoice(Long bookingId, Requester requester) {
        Booking booking = bookingFor(bookingId, requester);
        Optional<BookingDocument> stored = documentRepository.findByBookingIdAndType(bookingId, BookingDocument.INVOICE);
        if (stored.isPresent()) {
            log.info("DOCUMENT invoice {} for booking #{} returned from storage, sha256 {}",
                    stored.get().getNumber(), bookingId, stored.get().getSha256());
            return new StoredDocument(stored.get(), false);
        }
        if (CANCELLED.equals(booking.getStatus())) {
            throw new DocumentUnavailableException("Бронювання #" + bookingId + " скасоване, рахунок на нього не виставляється");
        }
        Instant issuedAt = clock.instant();
        String number = invoiceNumber(issuedAt);
        byte[] pdf = renderer.render(INVOICE_TEMPLATE, "doc", factory.invoice(booking, number, issuedAt));
        try {
            BookingDocument saved = documentRepository.saveAndFlush(BookingDocument.invoice(bookingId, number, pdf));
            log.info("DOCUMENT invoice {} for booking #{} generated and stored, sha256 {}",
                    number, bookingId, saved.getSha256());
            return new StoredDocument(saved, true);
        } catch (DataIntegrityViolationException e) {
            log.info("DOCUMENT invoice for booking #{} was stored by a parallel request, number {} is not used",
                    bookingId, number);
            return documentRepository.findByBookingIdAndType(bookingId, BookingDocument.INVOICE)
                    .map(document -> new StoredDocument(document, false))
                    .orElseThrow(() -> e);
        }
    }

    private String invoiceNumber(Instant issuedAt) {
        return "INV-%d-%06d".formatted(format.localDate(issuedAt).getYear(), documentRepository.nextInvoiceNumber());
    }

    private Booking bookingFor(Long bookingId, Requester requester) {
        Booking booking = bookingRepository.findWithDetailsById(bookingId)
                .orElseThrow(() -> notFound(bookingId));
        if (!requester.canSee(booking.getGuest().getEmail())) {
            log.warn("DOCUMENT access denied: {} requested booking #{}", requester.username(), bookingId);
            throw notFound(bookingId);
        }
        return booking;
    }

    private static ResourceNotFoundException notFound(Long bookingId) {
        return new ResourceNotFoundException("Бронювання #" + bookingId + " не знайдено");
    }
}