package ar.edu.unsam.ddso.tp.dto;

import java.time.Instant;
import java.util.List;

public record DigitizationResponseDTO(
        Long id,
        String url,
        String description,
        List<TagResponseDTO> tags,
        Instant createdAt,
        Instant updatedAt) {

    public DigitizationResponseDTO {
        tags = List.copyOf(tags);
    }
}
