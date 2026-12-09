package es.dam.pdau;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controlador REST inicial del proyecto PDAU (UT1.2). GET / es la ruta principal.
 * Spring convierte automáticamente los records devueltos a JSON.
 */
@RestController
public class SaludoController {

    // Respuesta de la raíz: confirma que la aplicación está en marcha
    public record Estado(String aplicacion, String mensaje, String estado) {
    }

    // Respuesta del endpoint de saludo
    public record Saludo(String mensaje, String autor, String framework, String estado) {
    }

    @GetMapping("/")
    public Estado inicio() {
        return new Estado("pdau-app", "Aplicación en marcha. API de tareas en /api/tareas y documentación en /swagger-ui.html", "ok");
    }

    @GetMapping("/api/saludo")
    public Saludo saludo() {
        return new Saludo(
                "Hola, soy David Fernández Amesnaou y este es mi primer proyecto con Spring Boot",
                "David Fernández Amesnaou",
                "Spring Boot",
                "ok");
    }
}
