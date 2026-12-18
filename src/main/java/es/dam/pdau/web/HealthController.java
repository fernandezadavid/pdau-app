package es.dam.pdau.web;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Endpoint ligero de comprobación de salud para Docker, PaaS y monitorización (UT3.1).
 * No expone datos internos ni de configuración.
 */
@RestController
public class HealthController {

    public record EstadoSalud(String status) {
    }

    @GetMapping("/api/health")
    public EstadoSalud health() {
        return new EstadoSalud("UP");
    }
}
