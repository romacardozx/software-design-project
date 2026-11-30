package ar.edu.unsam.ddso.tp.errors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import ar.edu.unsam.ddso.tp.model.exceptions.ConflictDomainException;
import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;
import ar.edu.unsam.ddso.tp.model.exceptions.DuplicateDigitizationUrlException;
import ar.edu.unsam.ddso.tp.model.exceptions.DuplicateTagNameException;
import ar.edu.unsam.ddso.tp.model.exceptions.InactiveTagException;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpInputMessage;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.net.URI;
import java.util.List;
import java.util.Map;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest("POST", "/pieces");
    }

    @Test
    void handleNotFoundReturnsRfc9457ProblemDetailWith404() {
        // Given
        request.setRequestURI("/pieces/42");
        ResourceNotFoundException exception = new ResourceNotFoundException("Piece 42 not found");

        // When
        ResponseEntity<ProblemDetail> response = handler.handleNotFound(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.NOT_FOUND,
                ErrorCode.RESOURCE_NOT_FOUND,
                "Piece 42 not found",
                "/pieces/42");
    }

    @Test
    void handleDuplicateTagNameReturns409WithSpecificErrorCode() {
        // Given
        request.setRequestURI("/admin/tags");
        DuplicateTagNameException exception = new DuplicateTagNameException("fotografia");

        // When
        ResponseEntity<ProblemDetail> response = handler.handleDuplicateTagName(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.CONFLICT,
                ErrorCode.TAG_DUPLICATE_NAME,
                "Tag already exists with name: fotografia",
                "/admin/tags");
    }

    @Test
    void handleDuplicateDigitizationUrlReturns409WithSpecificErrorCode() {
        // Given
        request.setRequestURI("/pieces/1/digitizations");
        DuplicateDigitizationUrlException exception =
                new DuplicateDigitizationUrlException("https://example.org/a.jpg");

        // When
        ResponseEntity<ProblemDetail> response =
                handler.handleDuplicateDigitizationUrl(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.CONFLICT,
                ErrorCode.DIGITIZATION_DUPLICATE_URL,
                "Piece already contains a digitization with URL: https://example.org/a.jpg",
                "/pieces/1/digitizations");
    }

    @Test
    void handleGenericConflictReturns409() {
        // Given
        ConflictDomainException exception = new ConflictDomainException("Already exists");

        // When
        ResponseEntity<ProblemDetail> response = handler.handleConflict(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.CONFLICT,
                ErrorCode.RESOURCE_CONFLICT,
                "Already exists",
                "/pieces");
    }

    @Test
    void handleInactiveTagReturns400WithSpecificErrorCode() {
        // Given
        InactiveTagException exception = new InactiveTagException("obsoleto");

        // When
        ResponseEntity<ProblemDetail> response = handler.handleInactiveTag(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.BAD_REQUEST,
                ErrorCode.TAG_INACTIVE,
                "Cannot assign inactive tag: obsoleto",
                "/pieces");
    }

    @Test
    void handleDomainReturns400WithErrorMessage() {
        // Given
        DomainException exception = new DomainException("fromDate must not be after toDate");

        // When
        ResponseEntity<ProblemDetail> response = handler.handleDomain(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.BAD_REQUEST,
                ErrorCode.DOMAIN_RULE_VIOLATION,
                "fromDate must not be after toDate",
                "/pieces");
    }

    @Test
    void handleIllegalArgumentReturns400WithFallbackWhenMessageIsBlank() {
        // Given
        IllegalArgumentException exception = new IllegalArgumentException("   ");

        // When
        ResponseEntity<ProblemDetail> response = handler.handleIllegalArgument(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.BAD_REQUEST,
                ErrorCode.INVALID_PARAMETER,
                "Invalid argument",
                "/pieces");
    }

    @Test
    @SuppressWarnings("unchecked")
    void handleValidationReturns400WithStructuredFieldErrors() {
        // Given
        BeanPropertyBindingResult bindingResult =
                new BeanPropertyBindingResult(new Object(), "piece");
        bindingResult.addError(new FieldError("piece", "name", "must not be blank"));
        bindingResult.addError(new FieldError("piece", "pieceDate", "must not be null"));
        MethodArgumentNotValidException exception = mock(MethodArgumentNotValidException.class);
        when(exception.getBindingResult()).thenReturn(bindingResult);

        // When
        ResponseEntity<ProblemDetail> response = handler.handleValidation(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.BAD_REQUEST,
                ErrorCode.VALIDATION_ERROR,
                "name: must not be blank; pieceDate: must not be null",
                "/pieces");
        Map<String, Object> properties = response.getBody().getProperties();
        assertNotNull(properties);
        List<FieldValidationError> fieldErrors =
                (List<FieldValidationError>) properties.get("fieldErrors");
        assertEquals(
                List.of(
                        new FieldValidationError("name", "must not be blank"),
                        new FieldValidationError("pieceDate", "must not be null")),
                fieldErrors);
    }

    @Test
    void handleTypeMismatchReturns400WithParameterName() {
        // Given
        MethodArgumentTypeMismatchException exception =
                mock(MethodArgumentTypeMismatchException.class);
        when(exception.getName()).thenReturn("fromDate");

        // When
        ResponseEntity<ProblemDetail> response = handler.handleTypeMismatch(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.BAD_REQUEST,
                ErrorCode.INVALID_PARAMETER,
                "Invalid value for parameter 'fromDate'",
                "/pieces");
    }

    @Test
    void handleUnreadableBodyReturns400MalformedRequest() {
        // Given
        HttpMessageNotReadableException exception =
                new HttpMessageNotReadableException("bad json", mock(HttpInputMessage.class));

        // When
        ResponseEntity<ProblemDetail> response = handler.handleUnreadableBody(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.BAD_REQUEST,
                ErrorCode.MALFORMED_REQUEST,
                "Malformed request body",
                "/pieces");
    }

    @Test
    void handleNoResourceFoundReturns404InsteadOf500() {
        // Given
        MockHttpServletRequest rootRequest = new MockHttpServletRequest("GET", "/");
        NoResourceFoundException exception = new NoResourceFoundException(HttpMethod.GET, "/", "/");

        // When
        ResponseEntity<ProblemDetail> response =
                handler.handleNoResourceFound(exception, rootRequest);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.NOT_FOUND,
                ErrorCode.RESOURCE_NOT_FOUND,
                "No endpoint found for GET /",
                "/");
    }

    @Test
    void handleUnexpectedReturns500WithoutLeakingInternalDetails() {
        // Given
        RuntimeException exception = new RuntimeException("SQL connection string secret");

        // When
        ResponseEntity<ProblemDetail> response = handler.handleUnexpected(exception, request);

        // Then
        assertProblemDetail(
                response,
                HttpStatus.INTERNAL_SERVER_ERROR,
                ErrorCode.INTERNAL_ERROR,
                "An unexpected error occurred",
                "/pieces");
    }

    private void assertProblemDetail(
            ResponseEntity<ProblemDetail> response,
            HttpStatus expectedStatus,
            ErrorCode expectedCode,
            String expectedDetail,
            String expectedInstance) {
        assertEquals(expectedStatus, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON, response.getHeaders().getContentType());
        ProblemDetail body = response.getBody();
        assertNotNull(body);
        assertEquals(expectedCode.typeUri(), body.getType());
        assertEquals(expectedCode.getTitle(), body.getTitle());
        assertEquals(expectedStatus.value(), body.getStatus());
        assertEquals(expectedDetail, body.getDetail());
        assertEquals(URI.create(expectedInstance), body.getInstance());
        Map<String, Object> properties = body.getProperties();
        assertNotNull(properties);
        assertEquals(expectedCode.name(), properties.get("errorCode"));
        assertNotNull(properties.get("timestamp"));
    }
}
