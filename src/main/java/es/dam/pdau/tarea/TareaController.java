package es.dam.pdau.tarea;

import es.dam.pdau.tarea.dto.CambioEstadoRequest;
import es.dam.pdau.tarea.dto.TareaRequest;
import es.dam.pdau.tarea.dto.TareaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/** API REST de la entidad Tarea. Las lecturas son públicas y las escrituras piden usuario. */
@RestController
@RequestMapping("/api/tareas")
public class TareaController {

    private final TareaService servicio;

    public TareaController(TareaService servicio) {
        this.servicio = servicio;
    }

    @Operation(summary = "Listar tareas (opcional: filtrar por estado)")
    @GetMapping
    public List<TareaResponse> listar(@RequestParam(required = false) EstadoTarea estado) {
        return servicio.listar(estado).stream().map(TareaResponse::desde).toList();
    }

    @Operation(summary = "Ver una tarea por id")
    @GetMapping("/{id}")
    public TareaResponse ver(@PathVariable Long id) {
        return TareaResponse.desde(servicio.buscar(id));
    }

    @Operation(summary = "Crear una tarea", security = @SecurityRequirement(name = "bearerAuth"))
    @PostMapping
    public ResponseEntity<TareaResponse> crear(@Valid @RequestBody TareaRequest datos) {
        Tarea creada = servicio.crear(datos);
        URI ubicacion = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(creada.getId()).toUri();
        return ResponseEntity.created(ubicacion).body(TareaResponse.desde(creada));
    }

    @Operation(summary = "Actualizar una tarea completa", security = @SecurityRequirement(name = "bearerAuth"))
    @PutMapping("/{id}")
    public TareaResponse actualizar(@PathVariable Long id, @Valid @RequestBody TareaRequest datos) {
        return TareaResponse.desde(servicio.actualizar(id, datos));
    }

    @Operation(summary = "Cambiar solo el estado", security = @SecurityRequirement(name = "bearerAuth"))
    @PatchMapping("/{id}/estado")
    public TareaResponse cambiarEstado(@PathVariable Long id,
                                       @Valid @RequestBody CambioEstadoRequest cambio) {
        return TareaResponse.desde(servicio.cambiarEstado(id, cambio.estado()));
    }

    @Operation(summary = "Eliminar una tarea", security = @SecurityRequirement(name = "bearerAuth"))
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> eliminar(@PathVariable Long id) {
        servicio.eliminar(id);
        return ResponseEntity.noContent().build();
    }
}
