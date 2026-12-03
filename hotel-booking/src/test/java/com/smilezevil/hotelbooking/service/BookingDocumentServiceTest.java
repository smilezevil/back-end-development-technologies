package com.smilezevil.hotelbooking.service;

import com.smilezevil.hotelbooking.entity.Booking;
import com.smilezevil.hotelbooking.entity.BookingDocument;
import com.smilezevil.hotelbooking.exception.DocumentUnavailableException;
import com.smilezevil.hotelbooking.exception.ResourceNotFoundException;
import com.smilezevil.hotelbooking.report.BookingDocumentFactory;
import com.smilezevil.hotelbooking.report.BookingDocumentView;
import com.smilezevil.hotelbooking.report.DocumentFormatter;
import com.smilezevil.hotelbooking.report.DocumentProperties;
import com.smilezevil.hotelbooking.report.PdfRenderer;
import com.smilezevil.hotelbooking.report.ReportFixtures;
import com.smilezevil.hotelbooking.report.Requester;
import com.smilezevil.hotelbooking.report.StoredDocument;
import com.smilezevil.hotelbooking.repository.BookingDocumentRepository;
import com.smilezevil.hotelbooking.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingDocumentServiceTest {

    private static final String CAROL_EMAIL = "carol@example.com";
    private static final Requester CAROL = new Requester("carol", CAROL_EMAIL, false);
    private static final Requester STRANGER = new Requester("dave", "dave@example.com", false);
    private static final Requester ADMIN = new Requester("bob", "bob@example.com", true);
    private static final byte[] PDF = "%PDF-test".getBytes(StandardCharsets.US_ASCII);

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private BookingDocumentRepository documentRepository;

    @Mock
    private PdfRenderer renderer;

    private BookingDocumentService service;

    @BeforeEach
    void setUp() {
        DocumentProperties properties = ReportFixtures.properties();
        DocumentFormatter format = new DocumentFormatter(properties);
        service = new BookingDocumentService(bookingRepository, documentRepository,
                new BookingDocumentFactory(properties, format), format, renderer,
                Clock.fixed(ReportFixtures.NOW, ZoneOffset.UTC));
    }

    @Test
    void confirmation_owner_getsRenderedPdf() {
        bookingExists(12L, "CONFIRMED");
        when(renderer.render(eq("booking-confirmation.ftlh"), eq("doc"), any())).thenReturn(PDF);

        assertThat(service.confirmationPdf(12L, CAROL)).isEqualTo(PDF);
    }

    @Test
    void confirmation_stranger_getsNotFoundAndNothingIsRendered() {
        bookingExists(12L, "CONFIRMED");

        assertThatThrownBy(() -> service.confirmationPdf(12L, STRANGER))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Бронювання #12 не знайдено");
        verifyNoInteractions(renderer);
    }

    @Test
    void confirmation_admin_seesAnyBooking() {
        bookingExists(12L, "CONFIRMED");
        when(renderer.render(eq("booking-confirmation.ftlh"), eq("doc"), any())).thenReturn(PDF);

        assertThat(service.confirmationPdf(12L, ADMIN)).isEqualTo(PDF);
    }

    @Test
    void confirmation_unknownBooking_getsNotFound() {
        when(bookingRepository.findWithDetailsById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.confirmationPdf(99L, ADMIN))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void invoice_alreadyStored_isReturnedWithoutRendering() {
        bookingExists(12L, "CONFIRMED");
        BookingDocument stored = BookingDocument.invoice(12L, "INV-2026-000001", PDF);
        when(documentRepository.findByBookingIdAndType(12L, BookingDocument.INVOICE)).thenReturn(Optional.of(stored));

        StoredDocument result = service.invoice(12L, CAROL);

        assertThat(result.generated()).isFalse();
        assertThat(result.document()).isSameAs(stored);
        verifyNoInteractions(renderer);
        verify(documentRepository, never()).nextInvoiceNumber();
        verify(documentRepository, never()).saveAndFlush(any());
    }

    @Test
    void invoice_firstRequest_getsNumberIsRenderedAndStored() {
        bookingExists(12L, "CONFIRMED");
        when(documentRepository.findByBookingIdAndType(12L, BookingDocument.INVOICE)).thenReturn(Optional.empty());
        when(documentRepository.nextInvoiceNumber()).thenReturn(7L);
        when(renderer.render(eq("invoice.ftlh"), eq("doc"), any())).thenReturn(PDF);
        when(documentRepository.saveAndFlush(any(BookingDocument.class))).thenAnswer(invocation -> invocation.getArgument(0));

        StoredDocument result = service.invoice(12L, CAROL);

        assertThat(result.generated()).isTrue();
        assertThat(result.document().getNumber()).isEqualTo("INV-2026-000007");
        assertThat(result.document().getBookingId()).isEqualTo(12L);
        assertThat(result.document().getContent()).isEqualTo(PDF);
        assertThat(result.document().getSha256()).hasSize(64);
        ArgumentCaptor<Object> view = ArgumentCaptor.forClass(Object.class);
        verify(renderer).render(eq("invoice.ftlh"), eq("doc"), view.capture());
        assertThat(((BookingDocumentView) view.getValue()).payUntil()).isEqualTo("06.12.2026");
    }

    @Test
    void invoice_cancelledBooking_isRefused() {
        bookingExists(12L, "CANCELLED");
        when(documentRepository.findByBookingIdAndType(12L, BookingDocument.INVOICE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.invoice(12L, CAROL))
                .isInstanceOf(DocumentUnavailableException.class)
                .hasMessage("Бронювання #12 скасоване, рахунок на нього не виставляється");
        verifyNoInteractions(renderer);
        verify(documentRepository, never()).saveAndFlush(any());
    }

    @Test
    void invoice_parallelRequestStoredFirst_returnsTheStoredOne() {
        bookingExists(12L, "CONFIRMED");
        BookingDocument winner = BookingDocument.invoice(12L, "INV-2026-000006", PDF);
        when(documentRepository.findByBookingIdAndType(12L, BookingDocument.INVOICE))
                .thenReturn(Optional.empty(), Optional.of(winner));
        when(documentRepository.nextInvoiceNumber()).thenReturn(7L);
        when(renderer.render(eq("invoice.ftlh"), eq("doc"), any())).thenReturn(PDF);
        when(documentRepository.saveAndFlush(any(BookingDocument.class)))
                .thenThrow(new DataIntegrityViolationException("uq_booking_document_booking_type"));

        StoredDocument result = service.invoice(12L, CAROL);

        assertThat(result.generated()).isFalse();
        assertThat(result.document()).isSameAs(winner);
    }

    private void bookingExists(Long id, String status) {
        Booking booking = ReportFixtures.booking(id, CAROL_EMAIL, status);
        when(bookingRepository.findWithDetailsById(id)).thenReturn(Optional.of(booking));
    }
}