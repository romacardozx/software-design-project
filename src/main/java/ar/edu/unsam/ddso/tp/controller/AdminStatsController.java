package ar.edu.unsam.ddso.tp.controller;

import ar.edu.unsam.ddso.tp.dto.ArchiveStatsResponseDTO;
import ar.edu.unsam.ddso.tp.service.ArchiveStatsService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/stats")
public class AdminStatsController {

    private final ArchiveStatsService statsService;

    public AdminStatsController(ArchiveStatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping
    public ArchiveStatsResponseDTO getStats() {
        return statsService.getStats();
    }
}
