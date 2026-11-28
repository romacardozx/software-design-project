package ar.edu.unsam.ddso.tp.service;

import ar.edu.unsam.ddso.tp.dto.PageResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceSearchCriteriaDTO;
import ar.edu.unsam.ddso.tp.model.Piece;
import ar.edu.unsam.ddso.tp.model.exceptions.DomainException;
import ar.edu.unsam.ddso.tp.repository.PieceRepository;
import ar.edu.unsam.ddso.tp.repository.PieceSpecifications;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PieceSearchService {

    public static final int DEFAULT_PAGE_SIZE = 20;
    public static final int MAX_PAGE_SIZE = 100;

    private final PieceRepository pieceRepository;

    public PieceSearchService(PieceRepository pieceRepository) {
        this.pieceRepository = pieceRepository;
    }

    // ---------- Queries ----------

    @Transactional(readOnly = true)
    public PageResponseDTO<PieceResponseDTO> search(
            PieceSearchCriteriaDTO criteria, int page, int size) {
        validatePagination(page, size);
        validateDateRange(criteria);

        Pageable pageable =
                PageRequest.of(
                        page,
                        size,
                        Sort.by(Sort.Order.desc("pieceDate"), Sort.Order.desc("id")));
        Page<Piece> result =
                pieceRepository.findAll(PieceSpecifications.withFilters(criteria), pageable);
        return DtoMapper.toPiecePageResponse(result);
    }

    // ---------- Private ----------

    private void validatePagination(int page, int size) {
        if (page < 0) {
            throw new DomainException("Page index must not be negative");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new DomainException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
    }

    private void validateDateRange(PieceSearchCriteriaDTO criteria) {
        if (criteria.fromDate() != null
                && criteria.toDate() != null
                && criteria.fromDate().isAfter(criteria.toDate())) {
            throw new DomainException("fromDate must not be after toDate");
        }
    }
}
