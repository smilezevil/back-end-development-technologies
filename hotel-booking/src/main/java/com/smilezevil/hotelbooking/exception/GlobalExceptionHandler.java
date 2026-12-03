package com.smilezevil.hotelbooking.exception;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ServiceOverloadedException.class)
    public ResponseEntity<Map<String, String>> handleServiceOverloaded(ServiceOverloadedException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .header(HttpHeaders.RETRY_AFTER, "5")
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(RateNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleRateNotFound(RateNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(RatesUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleRatesUnavailable(RatesUnavailableException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(RatesCircuitOpenException.class)
    public ResponseEntity<Map<String, String>> handleRatesCircuitOpen(RatesCircuitOpenException ex) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleResourceNotFound(ResourceNotFoundException ex) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(ImportConflictException.class)
    public ResponseEntity<Map<String, String>> handleImportConflict(ImportConflictException ex) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(DocumentUnavailableException.class)
    public ResponseEntity<Map<String, String>> handleDocumentUnavailable(DocumentUnavailableException ex) {
        return json(HttpStatus.CONFLICT, ex.getMessage());
    }

    @ExceptionHandler(ReportTooLargeException.class)
    public ResponseEntity<Map<String, String>> handleReportTooLarge(ReportTooLargeException ex) {
        return json(HttpStatus.UNPROCESSABLE_ENTITY, ex.getMessage());
    }

    @ExceptionHandler(ReportGenerationException.class)
    public ResponseEntity<Map<String, String>> handleReportGeneration(ReportGenerationException ex) {
        log.error("REPORT generation failed: {}", ex.getMessage(), ex);
        return json(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage() + ". Документ не створено");
    }

    private static ResponseEntity<Map<String, String>> json(HttpStatus status, String message) {
        return ResponseEntity.status(status)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("message", message));
    }
}