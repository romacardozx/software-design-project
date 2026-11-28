package ar.edu.unsam.ddso.tp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DigitizationCreateRequestDTO(
        @NotBlank @Size(max = 2048) String url,
        @NotBlank @Size(max = 1000) String description) {}
