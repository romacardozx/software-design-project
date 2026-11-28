package ar.edu.unsam.ddso.tp.repository;

import ar.edu.unsam.ddso.tp.model.Digitization;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DigitizationRepository extends JpaRepository<Digitization, Long> {

    List<Digitization> findByPieceIdOrderByIdAsc(Long pieceId);

    Optional<Digitization> findByIdAndPieceId(Long id, Long pieceId);
}
