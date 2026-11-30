package ar.edu.unsam.ddso.tp.service;

import ar.edu.unsam.ddso.tp.dto.ArchiveStatsResponseDTO;
import ar.edu.unsam.ddso.tp.repository.DigitizationRepository;
import ar.edu.unsam.ddso.tp.repository.PieceRepository;
import ar.edu.unsam.ddso.tp.repository.TagRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ArchiveStatsService {

    private final PieceRepository pieceRepository;
    private final DigitizationRepository digitizationRepository;
    private final TagRepository tagRepository;

    public ArchiveStatsService(
            PieceRepository pieceRepository,
            DigitizationRepository digitizationRepository,
            TagRepository tagRepository) {
        this.pieceRepository = pieceRepository;
        this.digitizationRepository = digitizationRepository;
        this.tagRepository = tagRepository;
    }

    // ---------- Consultas ----------

    @Transactional(readOnly = true)
    public ArchiveStatsResponseDTO getStats() {
        long totalPieces = pieceRepository.count();
        long totalDigitizations = digitizationRepository.count();
        long totalActiveTags = tagRepository.countByDeletedAtIsNull();
        long piecesWithDigitizations = pieceRepository.countPiecesWithDigitizations();
        long piecesWithoutDigitizations = Math.max(0, totalPieces - piecesWithDigitizations);

        List<Object[]> topUsageRows = tagRepository.findTopTagUsage();
        Map<String, Long> topTagsUsage = new LinkedHashMap<>();
        int limit = 10;
        for (Object[] row : topUsageRows) {
            if (topTagsUsage.size() >= limit) {
                break;
            }
            if (row != null
                    && row.length >= 2
                    && row[0] instanceof String tagName
                    && row[1] instanceof Number count) {
                topTagsUsage.put(tagName, count.longValue());
            }
        }

        return new ArchiveStatsResponseDTO(
                totalPieces,
                totalDigitizations,
                totalActiveTags,
                piecesWithDigitizations,
                piecesWithoutDigitizations,
                topTagsUsage);
    }
}
