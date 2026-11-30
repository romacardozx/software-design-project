package ar.edu.unsam.ddso.tp.errors;

import jakarta.servlet.http.HttpServletRequest;

import org.jspecify.annotations.Nullable;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

final class ProblemDetailFactory {

    private ProblemDetailFactory() {}

    static ResponseEntity<ProblemDetail> build(
            ErrorCode code,
            @Nullable String detail,
            String fallbackDetail,
            HttpServletRequest request) {
        ProblemDetail problem = createBase(code, messageOrDefault(detail, fallbackDetail), request);
        return toResponse(code, problem);
    }

    static ResponseEntity<ProblemDetail> buildValidation(
            List<FieldValidationError> fieldErrors, HttpServletRequest request) {
        List<FieldValidationError> copy = List.copyOf(fieldErrors);
        String detail =
                copy.isEmpty()
                        ? "Request validation failed"
                        : copy.stream()
                                .map(err -> err.field() + ": " + err.message())
                                .collect(Collectors.joining("; "));
        ProblemDetail problem = createBase(ErrorCode.VALIDATION_ERROR, detail, request);
        problem.setProperty("fieldErrors", copy);
        return toResponse(ErrorCode.VALIDATION_ERROR, problem);
    }

    static String messageOrDefault(@Nullable String message, String fallback) {
        return message != null && !message.isBlank() ? message : fallback;
    }

    private static ProblemDetail createBase(
            ErrorCode code, String detail, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(code.getStatus(), detail);
        problem.setType(code.typeUri());
        problem.setTitle(code.getTitle());
        String requestUri = request.getRequestURI();
        if (requestUri != null && !requestUri.isBlank()) {
            problem.setInstance(URI.create(requestUri));
        }
        problem.setProperty("errorCode", code.name());
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    private static ResponseEntity<ProblemDetail> toResponse(ErrorCode code, ProblemDetail problem) {
        return ResponseEntity.status(code.getStatus())
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body(problem);
    }
}
