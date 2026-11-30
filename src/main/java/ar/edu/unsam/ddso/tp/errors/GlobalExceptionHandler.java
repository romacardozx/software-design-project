package ar.edu.unsam.ddso.tp.errors;

import ar.edu.unsam.ddso.tp.model.exceptions.ConflictDomainException;
import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;
import ar.edu.unsam.ddso.tp.model.exceptions.DuplicateDigitizationUrlException;
import ar.edu.unsam.ddso.tp.model.exceptions.DuplicateTagNameException;
import ar.edu.unsam.ddso.tp.model.exceptions.InactiveTagException;

import jakarta.servlet.http.HttpServletRequest;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ProblemDetail> handleNotFound(
            ResourceNotFoundException ex, HttpServletRequest request) {
        return ProblemDetailFactory.build(
                ErrorCode.RESOURCE_NOT_FOUND, ex.getMessage(), "Resource not found", request);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ProblemDetail> handleNoResourceFound(
            NoResourceFoundException ex, HttpServletRequest request) {
        String uri = request.getRequestURI();
        String detail =
                uri != null && !uri.isBlank()
                        ? "No endpoint found for " + ex.getHttpMethod() + " " + uri
                        : null;
        return ProblemDetailFactory.build(
                ErrorCode.RESOURCE_NOT_FOUND, detail, "Endpoint not found", request);
    }

    @ExceptionHandler(DuplicateTagNameException.class)
    public ResponseEntity<ProblemDetail> handleDuplicateTagName(
            DuplicateTagNameException ex, HttpServletRequest request) {
        return ProblemDetailFactory.build(
                ErrorCode.TAG_DUPLICATE_NAME, ex.getMessage(), "Tag name already exists", request);
    }

    @ExceptionHandler(DuplicateDigitizationUrlException.class)
    public ResponseEntity<ProblemDetail> handleDuplicateDigitizationUrl(
            DuplicateDigitizationUrlException ex, HttpServletRequest request) {
        return ProblemDetailFactory.build(
                ErrorCode.DIGITIZATION_DUPLICATE_URL,
                ex.getMessage(),
                "Digitization URL already exists for this piece",
                request);
    }

    @ExceptionHandler(ConflictDomainException.class)
    public ResponseEntity<ProblemDetail> handleConflict(
            ConflictDomainException ex, HttpServletRequest request) {
        return ProblemDetailFactory.build(
                ErrorCode.RESOURCE_CONFLICT, ex.getMessage(), "Resource conflict", request);
    }

    @ExceptionHandler(InactiveTagException.class)
    public ResponseEntity<ProblemDetail> handleInactiveTag(
            InactiveTagException ex, HttpServletRequest request) {
        return ProblemDetailFactory.build(
                ErrorCode.TAG_INACTIVE, ex.getMessage(), "Cannot use inactive tag", request);
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ProblemDetail> handleDomain(
            DomainException ex, HttpServletRequest request) {
        return ProblemDetailFactory.build(
                ErrorCode.DOMAIN_RULE_VIOLATION, ex.getMessage(), "Domain rule violation", request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ProblemDetail> handleIllegalArgument(
            IllegalArgumentException ex, HttpServletRequest request) {
        return ProblemDetailFactory.build(
                ErrorCode.INVALID_PARAMETER, ex.getMessage(), "Invalid argument", request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        List<FieldValidationError> errors =
                ex.getBindingResult().getFieldErrors().stream()
                        .map(this::toFieldValidationError)
                        .toList();
        return ProblemDetailFactory.buildValidation(errors, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ProblemDetail> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
        String detail = "Invalid value for parameter '" + ex.getName() + "'";
        return ProblemDetailFactory.build(
                ErrorCode.INVALID_PARAMETER, detail, "Invalid parameter", request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleUnreadableBody(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        return ProblemDetailFactory.build(
                ErrorCode.MALFORMED_REQUEST, "Malformed request body", "Bad request", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(
            Exception ex, HttpServletRequest request) {
        LOGGER.error("Unhandled exception on {}", request.getRequestURI(), ex);
        return ProblemDetailFactory.build(
                ErrorCode.INTERNAL_ERROR,
                "An unexpected error occurred",
                "Internal server error",
                request);
    }

    private FieldValidationError toFieldValidationError(FieldError error) {
        String message =
                ProblemDetailFactory.messageOrDefault(error.getDefaultMessage(), "invalid value");
        return new FieldValidationError(error.getField(), message);
    }
}
