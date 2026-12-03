package com.smilezevil.hotelbooking.controller;

import com.smilezevil.hotelbooking.config.SecurityConfig;
import com.smilezevil.hotelbooking.exception.ReportTooLargeException;
import com.smilezevil.hotelbooking.report.ReportFilter;
import com.smilezevil.hotelbooking.report.Requester;
import com.smilezevil.hotelbooking.service.AdminReportService;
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

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = AdminReportController.class,
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ResourceServerAutoConfiguration.class
        }
)
@Import(SecurityConfig.class)
class AdminReportControllerTest {

    private static final Requester BOB = new Requester("bob", "bob@example.com", true);
    private static final ReportFilter FIRST_HALF_CONFIRMED =
            new ReportFilter(LocalDate.of(2027, 1, 1), LocalDate.of(2027, 6, 30), "CONFIRMED");
    private static final byte[] PDF = "%PDF-test".getBytes(StandardCharsets.US_ASCII);

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private AdminReportService reportService;

    @MockBean
    private JwtDecoder jwtDecoder;

    @MockBean
    private ClientRegistrationRepository clientRegistrationRepository;

    @Test
    void bookingsPdf_admin_getsReportForFilter() throws Exception {
        when(reportService.bookingsPdf(FIRST_HALF_CONFIRMED, BOB)).thenReturn(PDF);

        mockMvc.perform(get("/api/reports/bookings.pdf")
                        .param("from", "2027-01-01").param("to", "2027-06-30").param("status", "confirmed")
                        .with(bob()))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"bookings-report.pdf\""))
                .andExpect(content().bytes(PDF));
    }

    @Test
    void bookingsPdf_tooManyRows_returns422WithAdvice() throws Exception {
        ReportTooLargeException tooLarge = new ReportTooLargeException(252, 200);
        when(reportService.bookingsPdf(new ReportFilter(null, null, null), BOB)).thenThrow(tooLarge);

        mockMvc.perform(get("/api/reports/bookings.pdf").with(bob()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.message").value(tooLarge.getMessage()));
    }

    @Test
    void bookingsPdf_fromAfterTo_returns400() throws Exception {
        mockMvc.perform(get("/api/reports/bookings.pdf")
                        .param("from", "2027-06-30").param("to", "2027-01-01")
                        .with(bob()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Дата from (2027-06-30) пізніша за дату to (2027-01-01)"));

        verifyNoInteractions(reportService);
    }

    @Test
    void bookingsPdf_userWithoutAdminRole_returns403() throws Exception {
        mockMvc.perform(get("/api/reports/bookings.pdf").with(jwt()
                        .jwt(token -> token.claim("preferred_username", "carol"))
                        .authorities(new SimpleGrantedAuthority("ROLE_USER"))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(reportService);
    }

    @Test
    void bookingsCsv_admin_getsAttachmentStreamedByService() throws Exception {
        when(reportService.bookingsCsv(eq(new ReportFilter(null, null, null)), any(OutputStream.class)))
                .thenAnswer(invocation -> {
                    OutputStream out = invocation.getArgument(1);
                    out.write("Бронювання;Гість\r\n".getBytes(StandardCharsets.UTF_8));
                    return 1L;
                });

        mockMvc.perform(get("/api/reports/bookings.csv").with(bob()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("text/csv;charset=UTF-8"))
                .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bookings.csv\""))
                .andExpect(content().string("Бронювання;Гість\r\n"));
    }

    private static RequestPostProcessor bob() {
        return jwt()
                .jwt(token -> token.claim("preferred_username", "bob").claim("email", "bob@example.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }
}