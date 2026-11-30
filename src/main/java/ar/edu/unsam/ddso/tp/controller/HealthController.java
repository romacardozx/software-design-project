package ar.edu.unsam.ddso.tp.controller;

import ar.edu.unsam.ddso.tp.dto.HealthResponseDTO;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {

    @GetMapping("/health")
    public HealthResponseDTO health() {
        return new HealthResponseDTO("UP");
    }
}
