package com.smilezevil.hotelbooking.controller;

import com.smilezevil.hotelbooking.entity.BookingDocument;
import com.smilezevil.hotelbooking.report.BookingDocumentFactory;
import com.smilezevil.hotelbooking.report.Requester;
import com.smilezevil.hotelbooking.report.StoredDocument;
import com.smilezevil.hotelbooking.service.BookingDocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookings")
public class BookingDocumentController {

    public static final String DOCUMENT_NUMBER = "X-Document-Number";
    public static final String DOCUMENT_SOURCE = "X-Document-Source";

    private final BookingDocumentService documentService;

    public BookingDocumentController(BookingDocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/{id}/confirmation.pdf")
    public ResponseEntity<byte[]> confirmation(@PathVariable Long id, Authentication authentication) {
        byte[] pdf = documentService.confirmationPdf(id, Requester.from(authentication));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, inline(BookingDocumentFactory.confirmationNumber(id) + ".pdf"))
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @GetMapping("/{id}/invoice.pdf")
    public ResponseEntity<byte[]> invoice(@PathVariable Long id, Authentication authentication) {
        StoredDocument invoice = documentService.invoice(id, Requester.from(authentication));
        BookingDocument document = invoice.document();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, inline(document.getNumber() + ".pdf"))
                .header(DOCUMENT_NUMBER, document.getNumber())
                .header(DOCUMENT_SOURCE, invoice.generated() ? "generated" : "stored")
                .eTag(document.getSha256())
                .contentType(MediaType.APPLICATION_PDF)
                .body(document.getContent());
    }

    private static String inline(String fileName) {
        return ContentDisposition.inline().filename(fileName).build().toString();
    }
}