package ar.edu.unsam.ddso.tp.repository;

import ar.edu.unsam.ddso.tp.dto.PieceSearchCriteriaDTO;
import ar.edu.unsam.ddso.tp.model.Digitization;
import ar.edu.unsam.ddso.tp.model.Piece;
import ar.edu.unsam.ddso.tp.model.Tag;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;

import org.jspecify.annotations.Nullable;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class PieceSpecifications {

    private PieceSpecifications() {}

    public static Specification<Piece> withFilters(PieceSearchCriteriaDTO criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            addLikePredicate(predicates, root, cb, "name", criteria.name());
            addLikePredicate(predicates, root, cb, "description", criteria.description());
            addDateRangePredicates(predicates, root, cb, criteria);
            if (query != null) {
                addAllTagsPredicates(predicates, root, query, cb, criteria.tags());
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static void addLikePredicate(
            List<Predicate> predicates,
            Root<Piece> root,
            CriteriaBuilder cb,
            String field,
            @Nullable String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        String pattern = "%" + value.trim().toLowerCase(Locale.ROOT) + "%";
        predicates.add(cb.like(cb.lower(root.get(field)), pattern));
    }

    private static void addDateRangePredicates(
            List<Predicate> predicates,
            Root<Piece> root,
            CriteriaBuilder cb,
            PieceSearchCriteriaDTO criteria) {
        if (criteria.fromDate() != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("pieceDate"), criteria.fromDate()));
        }
        if (criteria.toDate() != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("pieceDate"), criteria.toDate()));
        }
    }

    private static void addAllTagsPredicates(
            List<Predicate> predicates,
            Root<Piece> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            List<String> tagNames) {
        for (String rawTag : tagNames) {
            String normalized = rawTag.trim().toLowerCase(Locale.ROOT);
            if (normalized.isEmpty()) {
                continue;
            }
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<Digitization> digitizationRoot = subquery.from(Digitization.class);
            Join<Digitization, Tag> tagJoin = digitizationRoot.join("tags");
            subquery.select(cb.literal(1L))
                    .where(
                            cb.equal(digitizationRoot.get("piece"), root),
                            cb.equal(tagJoin.get("name"), normalized));
            predicates.add(cb.exists(subquery));
        }
    }
}
