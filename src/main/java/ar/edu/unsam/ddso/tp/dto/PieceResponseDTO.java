package ar.edu.unsam.ddso.tp.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;

public record PieceResponseDTO(
        Long id,
        String name,
        @Nullable String description,
        LocalDate pieceDate,
        List<DigitizationResponseDTO> digitizations,
        Instant createdAt,
        Instant updatedAt) {

    public PieceResponseDTO {
        digitizations = List.copyOf(digitizations);
    }
}
