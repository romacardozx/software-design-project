package ar.edu.unsam.ddso.tp.service;

import ar.edu.unsam.ddso.tp.dto.DigitizationResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PageResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceResponseDTO;
import ar.edu.unsam.ddso.tp.dto.TagResponseDTO;
import ar.edu.unsam.ddso.tp.model.Digitization;
import ar.edu.unsam.ddso.tp.model.Piece;
import ar.edu.unsam.ddso.tp.model.Tag;

import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Page;

import java.util.Comparator;
import java.util.List;

final class DtoMapper {

    private DtoMapper() {}

    static TagResponseDTO toTagResponse(Tag tag) {
        return new TagResponseDTO(
                requireId(tag.getId(), "Tag"),
                tag.getName(),
                tag.isActive(),
                tag.getDeletedAt(),
                tag.getCreatedAt(),
                tag.getUpdatedAt());
    }

    static DigitizationResponseDTO toDigitizationResponse(Digitization digitization) {
        List<TagResponseDTO> tags =
                digitization.getTags().stream()
                        .sorted(Comparator.comparing(Tag::getName))
                        .map(DtoMapper::toTagResponse)
                        .toList();
        return new DigitizationResponseDTO(
                requireId(digitization.getId(), "Digitization"),
                digitization.getUrl(),
                digitization.getDescription(),
                tags,
                digitization.getCreatedAt(),
                digitization.getUpdatedAt());
    }

    static PieceResponseDTO toPieceResponse(Piece piece) {
        List<DigitizationResponseDTO> digitizations =
                piece.getDigitizations().stream().map(DtoMapper::toDigitizationResponse).toList();
        return new PieceResponseDTO(
                requireId(piece.getId(), "Piece"),
                piece.getName(),
                piece.getDescription(),
                piece.getPieceDate(),
                digitizations,
                piece.getCreatedAt(),
                piece.getUpdatedAt());
    }

    static PageResponseDTO<PieceResponseDTO> toPiecePageResponse(Page<Piece> page) {
        List<PieceResponseDTO> content =
                page.getContent().stream().map(DtoMapper::toPieceResponse).toList();
        return new PageResponseDTO<>(
                content,
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

    private static Long requireId(@Nullable Long id, String entityName) {
        if (id == null) {
            throw new IllegalStateException(entityName + " must be persisted before mapping");
        }
        return id;
    }
}
