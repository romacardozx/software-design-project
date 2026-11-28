package ar.edu.unsam.ddso.tp.controller;

import ar.edu.unsam.ddso.tp.dto.TagRequestDTO;
import ar.edu.unsam.ddso.tp.dto.TagResponseDTO;
import ar.edu.unsam.ddso.tp.service.TagService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/admin/tags")
public class AdminTagController {

    private final TagService tagService;

    public AdminTagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public List<TagResponseDTO> list(
            @RequestParam(defaultValue = "false") boolean includeInactive) {
        return includeInactive ? tagService.listAll() : tagService.listActive();
    }

    @GetMapping("/{id}")
    public TagResponseDTO getById(@PathVariable Long id) {
        return tagService.getById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TagResponseDTO create(@Valid @RequestBody TagRequestDTO request) {
        return tagService.create(request);
    }

    @PutMapping("/{id}")
    public TagResponseDTO rename(@PathVariable Long id, @Valid @RequestBody TagRequestDTO request) {
        return tagService.rename(id, request);
    }

    @DeleteMapping("/{id}")
    public TagResponseDTO deactivate(@PathVariable Long id) {
        return tagService.deactivate(id);
    }

    @PatchMapping("/{id}/activate")
    public TagResponseDTO activate(@PathVariable Long id) {
        return tagService.activate(id);
    }
}
