package ar.edu.unsam.ddso.tp.errors;

import org.springframework.http.HttpStatus;

import java.net.URI;

public enum ErrorCode {
    RESOURCE_NOT_FOUND("resource-not-found", "Resource Not Found", HttpStatus.NOT_FOUND),
    TAG_DUPLICATE_NAME("tag-duplicate-name", "Duplicate Tag Name", HttpStatus.CONFLICT),
    DIGITIZATION_DUPLICATE_URL(
            "digitization-duplicate-url", "Duplicate Digitization URL", HttpStatus.CONFLICT),
    TAG_INACTIVE("tag-inactive", "Inactive Tag", HttpStatus.BAD_REQUEST),
    RESOURCE_CONFLICT("resource-conflict", "Resource Conflict", HttpStatus.CONFLICT),
    DOMAIN_RULE_VIOLATION("domain-rule-violation", "Domain Rule Violation", HttpStatus.BAD_REQUEST),
    VALIDATION_ERROR("validation-error", "Validation Error", HttpStatus.BAD_REQUEST),
    INVALID_PARAMETER("invalid-parameter", "Invalid Parameter", HttpStatus.BAD_REQUEST),
    MALFORMED_REQUEST("malformed-request", "Malformed Request", HttpStatus.BAD_REQUEST),
    INTERNAL_ERROR("internal-error", "Internal Server Error", HttpStatus.INTERNAL_SERVER_ERROR);

    private static final String TYPE_PREFIX = "urn:archivo-digital:error:";

    private final String slug;
    private final String title;
    private final HttpStatus status;

    ErrorCode(String slug, String title, HttpStatus status) {
        this.slug = slug;
        this.title = title;
        this.status = status;
    }

    public String getTitle() {
        return title;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public URI typeUri() {
        return URI.create(TYPE_PREFIX + slug);
    }
}
