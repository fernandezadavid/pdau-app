package es.dam.pdau.tarea.dto;

import es.dam.pdau.tarea.EstadoTarea;
import es.dam.pdau.tarea.Tarea;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Lo que devuelve la API. Así no expongo la entidad JPA directamente. */
public record TareaResponse(
        Long id,
        String titulo,
        String descripcion,
        String modulo,
        LocalDate fechaEntrega,
        EstadoTarea estado,
        BigDecimal nota,
        Instant creadaEn,
        Instant actualizadaEn
) {
    public static TareaResponse desde(Tarea t) {
        return new TareaResponse(t.getId(), t.getTitulo(), t.getDescripcion(), t.getModulo(),
                t.getFechaEntrega(), t.getEstado(), t.getNota(), t.getCreadaEn(), t.getActualizadaEn());
    }
}
