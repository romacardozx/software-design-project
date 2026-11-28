package ar.edu.unsam.ddso.tp.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
    }

    @Test
    void handleNotFoundReturns404WithErrorMessage() {
        // Given
        ResourceNotFoundException exception = new ResourceNotFoundException("Piece 42 not found");

        // When
        ResponseEntity<Map<String, String>> response = handler.handleNotFound(exception);

        // Then
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Piece 42 not found", response.getBody().get("error"));
    }

    @Test
    void handleDomainReturns400WithErrorMessage() {
        // Given
        DomainException exception = new DomainException("Tag is inactive");

        // When
        ResponseEntity<Map<String, String>> response = handler.handleDomain(exception);

        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Tag is inactive", response.getBody().get("error"));
    }

    @Test
    void handleIllegalArgumentReturns400WithFallbackWhenMessageIsBlank() {
        // Given
        IllegalArgumentException exception = new IllegalArgumentException("   ");

        // When
        ResponseEntity<Map<String, String>> response = handler.handleIllegalArgument(exception);

        // Then
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Invalid argument", response.getBody().get("error"));
    }
}
