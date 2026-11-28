package ar.edu.unsam.ddso.tp.controller;

import ar.edu.unsam.ddso.tp.dto.DigitizationCreateRequestDTO;
import ar.edu.unsam.ddso.tp.dto.DigitizationResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PageResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceCreateRequestDTO;
import ar.edu.unsam.ddso.tp.dto.PieceResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceSearchCriteriaDTO;
import ar.edu.unsam.ddso.tp.service.PieceSearchService;
import ar.edu.unsam.ddso.tp.service.PieceService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/pieces")
public class PieceController {

    private final PieceService pieceService;
    private final PieceSearchService pieceSearchService;

    public PieceController(PieceService pieceService, PieceSearchService pieceSearchService) {
        this.pieceService = pieceService;
        this.pieceSearchService = pieceSearchService;
    }

    @GetMapping
    public PageResponseDTO<PieceResponseDTO> search(
            @RequestParam(required = false) @Nullable String name,
            @RequestParam(required = false) @Nullable String description,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nullable
                    LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) @Nullable
                    LocalDate toDate,
            @RequestParam(required = false) @Nullable List<String> tags,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        List<String> tagFilter = tags != null ? tags : List.of();
        PieceSearchCriteriaDTO criteria =
                new PieceSearchCriteriaDTO(name, description, fromDate, toDate, tagFilter);
        return pieceSearchService.search(criteria, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PieceResponseDTO createPiece(@Valid @RequestBody PieceCreateRequestDTO request) {
        return pieceService.createPiece(request);
    }

    @GetMapping("/{id}")
    public PieceResponseDTO getById(@PathVariable Long id) {
        return pieceService.getById(id);
    }

    @GetMapping("/{pieceId}/digitizations")
    public List<DigitizationResponseDTO> listDigitizations(@PathVariable Long pieceId) {
        return pieceService.listDigitizations(pieceId);
    }

    @PostMapping("/{pieceId}/digitizations")
    @ResponseStatus(HttpStatus.CREATED)
    public DigitizationResponseDTO addDigitization(
            @PathVariable Long pieceId, @Valid @RequestBody DigitizationCreateRequestDTO request) {
        return pieceService.addDigitization(pieceId, request);
    }

    @DeleteMapping("/{pieceId}/digitizations/{digitizationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeDigitization(
            @PathVariable Long pieceId, @PathVariable Long digitizationId) {
        pieceService.removeDigitization(pieceId, digitizationId);
    }

    @PostMapping("/{pieceId}/digitizations/{digitizationId}/tags/{tagId}")
    public DigitizationResponseDTO addTagToDigitization(
            @PathVariable Long pieceId,
            @PathVariable Long digitizationId,
            @PathVariable Long tagId) {
        return pieceService.addTagToDigitization(pieceId, digitizationId, tagId);
    }

    @DeleteMapping("/{pieceId}/digitizations/{digitizationId}/tags/{tagId}")
    public DigitizationResponseDTO removeTagFromDigitization(
            @PathVariable Long pieceId,
            @PathVariable Long digitizationId,
            @PathVariable Long tagId) {
        return pieceService.removeTagFromDigitization(pieceId, digitizationId, tagId);
    }
}
