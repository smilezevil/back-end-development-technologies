package com.smilezevil.hotelbooking.controller;

import com.smilezevil.hotelbooking.config.SecurityConfig;
import com.smilezevil.hotelbooking.entity.BookingDocument;
import com.smilezevil.hotelbooking.exception.ReportGenerationException;
import com.smilezevil.hotelbooking.exception.ResourceNotFoundException;
import com.smilezevil.hotelbooking.report.Requester;
import com.smilezevil.hotelbooking.report.StoredDocument;
import com.smilezevil.hotelbooking.service.BookingDocumentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.nio.charset.StandardCharsets;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = BookingDocumentController.class,
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ResourceServerAutoConfiguration.class
        }
)
@Import(SecurityConfig.class)
class BookingDocumentControllerTest {

    private static final Requester CAROL = new Requester("carol", "carol@example.com", false);
    private static final byte[] PDF = "%PDF-test".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private BookingDocumentService documentService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private ClientRegistrationRepository clientRegistrationRepository;

    @Test
    void confirmation_owner_getsInlinePdf() throws Exception {
        when(documentService.confirmationPdf(12L, CAROL)).thenReturn(PDF);

        mockMvc.perform(get("/api/bookings/12/confirmation.pdf").with(carol()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"BK-000012.pdf\""))
                .andExpect(content().bytes(PDF));
    }

    @Test
    void invoice_storedDocument_hasNumberSourceAndETag() throws Exception {
        BookingDocument document = BookingDocument.invoice(12L, "INV-2026-000001", PDF);
        when(documentService.invoice(12L, CAROL)).thenReturn(new StoredDocument(document, false));

        mockMvc.perform(get("/api/bookings/12/invoice.pdf").with(carol()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(BookingDocumentController.DOCUMENT_NUMBER, "INV-2026-000001"))
                .andExpect(header().string(BookingDocumentController.DOCUMENT_SOURCE, "stored"))
                .andExpect(header().string(HttpHeaders.ETAG, "\"" + document.getSha256() + "\""))
                .andExpect(content().bytes(PDF));
    }

    @Test
    void confirmation_foreignBooking_returns404() throws Exception {
        when(documentService.confirmationPdf(13L, CAROL))
                .thenThrow(new ResourceNotFoundException("Бронювання #13 не знайдено"));

        mockMvc.perform(get("/api/bookings/13/confirmation.pdf").with(carol()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Бронювання #13 не знайдено"));
    }

    @Test
    void confirmation_renderingFailed_returns500JsonInsteadOfFile() throws Exception {
        when(documentService.confirmationPdf(12L, CAROL)).thenThrow(new ReportGenerationException(
                "Не вдалося перетворити документ booking-confirmation.ftlh на PDF", new IllegalStateException("bad xml")));

        mockMvc.perform(get("/api/bookings/12/confirmation.pdf").with(carol()))
                .andExpect(status().isInternalServerError())
                .andExpect(content().contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message")
                        .value("Не вдалося перетворити документ booking-confirmation.ftlh на PDF. Документ не створено"));
    }

    @Test
    void confirmation_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/api/bookings/12/confirmation.pdf"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(documentService);
    }

    private static RequestPostProcessor carol() {
        return jwt()
                .jwt(token -> token.claim("preferred_username", "carol").claim("email", "carol@example.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_USER"));
    }
}