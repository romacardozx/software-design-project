package ar.edu.unsam.ddso.tp.exception;

import ar.edu.unsam.ddso.tp.model.exceptions.ConflictDomainException;
import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFound(ResourceNotFoundException ex) {
        return errorResponse(HttpStatus.NOT_FOUND, ex.getMessage(), "Resource not found");
    }

    @ExceptionHandler(ConflictDomainException.class)
    public ResponseEntity<Map<String, String>> handleConflict(ConflictDomainException ex) {
        return errorResponse(HttpStatus.CONFLICT, ex.getMessage(), "Resource conflict");
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<Map<String, String>> handleDomain(DomainException ex) {
        return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), "Domain rule violation");
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleIllegalArgument(IllegalArgumentException ex) {
        return errorResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), "Invalid argument");
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidation(
            MethodArgumentNotValidException ex) {
        String message =
                ex.getBindingResult().getFieldErrors().stream()
                        .map(this::formatFieldError)
                        .collect(Collectors.joining("; "));
        return errorResponse(HttpStatus.BAD_REQUEST, message, "Validation error");
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex) {
        String message = "Invalid value for parameter '" + ex.getName() + "'";
        return errorResponse(HttpStatus.BAD_REQUEST, message, "Invalid parameter");
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleUnreadableBody(
            HttpMessageNotReadableException ex) {
        return errorResponse(HttpStatus.BAD_REQUEST, "Malformed request body", "Bad request");
    }

    private String formatFieldError(FieldError error) {
        String detail = messageOrDefault(error.getDefaultMessage(), "invalid value");
        return error.getField() + ": " + detail;
    }

    private ResponseEntity<Map<String, String>> errorResponse(
            HttpStatus status, @Nullable String message, String fallback) {
        return ResponseEntity.status(status)
                .body(Map.of("error", messageOrDefault(message, fallback)));
    }

    private String messageOrDefault(@Nullable String message, String fallback) {
        return message != null && !message.isBlank() ? message : fallback;
    }
}
