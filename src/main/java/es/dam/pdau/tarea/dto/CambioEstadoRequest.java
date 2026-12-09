package es.dam.pdau.tarea.dto;

import es.dam.pdau.tarea.EstadoTarea;
import jakarta.validation.constraints.NotNull;

/** Cuerpo del PATCH: solo cambia el estado de la tarea. */
public record CambioEstadoRequest(
        @NotNull(message = "El estado es obligatorio (PENDIENTE, EN_CURSO o ENTREGADA)")
        EstadoTarea estado
) {
}
