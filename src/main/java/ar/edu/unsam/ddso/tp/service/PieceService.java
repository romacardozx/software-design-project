package ar.edu.unsam.ddso.tp.service;

import ar.edu.unsam.ddso.tp.dto.DigitizationCreateRequestDTO;
import ar.edu.unsam.ddso.tp.dto.DigitizationResponseDTO;
import ar.edu.unsam.ddso.tp.dto.PieceCreateRequestDTO;
import ar.edu.unsam.ddso.tp.dto.PieceResponseDTO;
import ar.edu.unsam.ddso.tp.exception.ResourceNotFoundException;
import ar.edu.unsam.ddso.tp.model.Digitization;
import ar.edu.unsam.ddso.tp.model.Piece;
import ar.edu.unsam.ddso.tp.model.Tag;
import ar.edu.unsam.ddso.tp.repository.DigitizationRepository;
import ar.edu.unsam.ddso.tp.repository.PieceRepository;
import ar.edu.unsam.ddso.tp.repository.TagRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PieceService {

    private final PieceRepository pieceRepository;
    private final DigitizationRepository digitizationRepository;
    private final TagRepository tagRepository;

    public PieceService(
            PieceRepository pieceRepository,
            DigitizationRepository digitizationRepository,
            TagRepository tagRepository) {
        this.pieceRepository = pieceRepository;
        this.digitizationRepository = digitizationRepository;
        this.tagRepository = tagRepository;
    }

    // ---------- Queries ----------

    @Transactional(readOnly = true)
    public PieceResponseDTO getById(Long id) {
        return DtoMapper.toPieceResponse(findPieceOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<DigitizationResponseDTO> listDigitizations(Long pieceId) {
        findPieceOrThrow(pieceId);
        return digitizationRepository.findByPieceIdOrderByIdAsc(pieceId).stream()
                .map(DtoMapper::toDigitizationResponse)
                .toList();
    }

    // ---------- Operations ----------

    @Transactional
    public PieceResponseDTO createPiece(PieceCreateRequestDTO request) {
        Piece piece = Piece.create(request.name(), request.description(), request.pieceDate());
        Piece saved = pieceRepository.save(piece);
        return DtoMapper.toPieceResponse(saved);
    }

    @Transactional
    public DigitizationResponseDTO addDigitization(
            Long pieceId, DigitizationCreateRequestDTO request) {
        Piece piece = findPieceOrThrow(pieceId);
        Digitization digitization = piece.addDigitization(request.url(), request.description());
        Digitization saved = digitizationRepository.save(digitization);
        return DtoMapper.toDigitizationResponse(saved);
    }

    @Transactional
    public void removeDigitization(Long pieceId, Long digitizationId) {
        Piece piece = findPieceOrThrow(pieceId);
        Digitization digitization = findDigitizationOrThrow(pieceId, digitizationId);
        piece.removeDigitization(digitizationId);
        digitizationRepository.delete(digitization);
    }

    @Transactional
    public DigitizationResponseDTO addTagToDigitization(
            Long pieceId, Long digitizationId, Long tagId) {
        findPieceOrThrow(pieceId);
        Digitization digitization = findDigitizationOrThrow(pieceId, digitizationId);
        Tag tag = findTagOrThrow(tagId);
        digitization.addTag(tag);
        Digitization saved = digitizationRepository.save(digitization);
        return DtoMapper.toDigitizationResponse(saved);
    }

    @Transactional
    public DigitizationResponseDTO removeTagFromDigitization(
            Long pieceId, Long digitizationId, Long tagId) {
        findPieceOrThrow(pieceId);
        Digitization digitization = findDigitizationOrThrow(pieceId, digitizationId);
        Tag tag = findTagOrThrow(tagId);
        digitization.removeTag(tag);
        Digitization saved = digitizationRepository.save(digitization);
        return DtoMapper.toDigitizationResponse(saved);
    }

    // ---------- Private ----------

    private Piece findPieceOrThrow(Long id) {
        return pieceRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Piece not found with id: " + id));
    }

    private Digitization findDigitizationOrThrow(Long pieceId, Long digitizationId) {
        return digitizationRepository
                .findByIdAndPieceId(digitizationId, pieceId)
                .orElseThrow(
                        () ->
                                new ResourceNotFoundException(
                                        "Digitization "
                                                + digitizationId
                                                + " not found for piece "
                                                + pieceId));
    }

    private Tag findTagOrThrow(Long tagId) {
        return tagRepository
                .findById(tagId)
                .orElseThrow(
                        () -> new ResourceNotFoundException("Tag not found with id: " + tagId));
    }
}
