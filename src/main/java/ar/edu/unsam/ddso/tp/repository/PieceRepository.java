package ar.edu.unsam.ddso.tp.repository;

import ar.edu.unsam.ddso.tp.model.Piece;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface PieceRepository
        extends JpaRepository<Piece, Long>, JpaSpecificationExecutor<Piece> {

    @Query("SELECT COUNT(DISTINCT p.id) FROM Piece p JOIN p.digitizations d")
    long countPiecesWithDigitizations();
}

