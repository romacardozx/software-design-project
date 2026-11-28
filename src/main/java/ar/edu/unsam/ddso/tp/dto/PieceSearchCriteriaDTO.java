package ar.edu.unsam.ddso.tp.dto;

import org.jspecify.annotations.Nullable;

import java.time.LocalDate;
import java.util.List;

public record PieceSearchCriteriaDTO(
        @Nullable String name,
        @Nullable String description,
        @Nullable LocalDate fromDate,
        @Nullable LocalDate toDate,
        List<String> tags) {

    public PieceSearchCriteriaDTO {
        tags = List.copyOf(tags);
    }
}
