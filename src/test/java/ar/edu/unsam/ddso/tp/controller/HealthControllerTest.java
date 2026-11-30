package ar.edu.unsam.ddso.tp.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;

import ar.edu.unsam.ddso.tp.dto.HealthResponseDTO;

import org.junit.jupiter.api.Test;

class HealthControllerTest {

    @Test
    void healthReturnsStatusUp() {
        // Given
        HealthController controller = new HealthController();

        // When
        HealthResponseDTO response = controller.health();

        // Then
        assertEquals("UP", response.status());
    }
}
