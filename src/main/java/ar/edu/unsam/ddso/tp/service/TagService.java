package ar.edu.unsam.ddso.tp.service;

import ar.edu.unsam.ddso.tp.dto.TagRequestDTO;
import ar.edu.unsam.ddso.tp.dto.TagResponseDTO;
import ar.edu.unsam.ddso.tp.exception.ResourceNotFoundException;
import ar.edu.unsam.ddso.tp.model.Tag;
import ar.edu.unsam.ddso.tp.model.exceptions.DuplicateTagNameException;
import ar.edu.unsam.ddso.tp.repository.TagRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TagService {

    private final TagRepository tagRepository;

    public TagService(TagRepository tagRepository) {
        this.tagRepository = tagRepository;
    }

    // ---------- Queries ----------

    @Transactional(readOnly = true)
    public List<TagResponseDTO> listActive() {
        return tagRepository.findByDeletedAtIsNullOrderByNameAsc().stream()
                .map(DtoMapper::toTagResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<TagResponseDTO> listAll() {
        return tagRepository.findAllByOrderByNameAsc().stream()
                .map(DtoMapper::toTagResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public TagResponseDTO getById(Long id) {
        return DtoMapper.toTagResponse(findTagOrThrow(id));
    }

    // ---------- Operations ----------

    @Transactional
    public TagResponseDTO create(TagRequestDTO request) {
        String normalized = Tag.normalizeName(request.name());
        if (tagRepository.existsByName(normalized)) {
            throw new DuplicateTagNameException(normalized);
        }
        Tag saved = tagRepository.save(Tag.create(normalized));
        return DtoMapper.toTagResponse(saved);
    }

    @Transactional
    public TagResponseDTO rename(Long id, TagRequestDTO request) {
        Tag tag = findTagOrThrow(id);
        String normalized = Tag.normalizeName(request.name());
        if (tagRepository.existsByNameAndIdNot(normalized, id)) {
            throw new DuplicateTagNameException(normalized);
        }
        tag.rename(normalized);
        Tag saved = tagRepository.save(tag);
        return DtoMapper.toTagResponse(saved);
    }

    @Transactional
    public TagResponseDTO deactivate(Long id) {
        Tag tag = findTagOrThrow(id);
        tag.deactivate();
        Tag saved = tagRepository.save(tag);
        return DtoMapper.toTagResponse(saved);
    }

    @Transactional
    public TagResponseDTO activate(Long id) {
        Tag tag = findTagOrThrow(id);
        tag.activate();
        Tag saved = tagRepository.save(tag);
        return DtoMapper.toTagResponse(saved);
    }

    // ---------- Private ----------

    private Tag findTagOrThrow(Long id) {
        return tagRepository
                .findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tag not found with id: " + id));
    }
}
