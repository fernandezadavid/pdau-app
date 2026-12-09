package es.dam.pdau.tarea.dto;

import es.dam.pdau.tarea.EstadoTarea;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Datos que acepta la API para crear (POST) o reemplazar (PUT) una tarea. */
public record TareaRequest(

        @NotBlank(message = "El título es obligatorio")
        @Size(max = 120, message = "El título admite como máximo 120 caracteres")
        String titulo,

        @Size(max = 1000, message = "La descripción admite como máximo 1000 caracteres")
        String descripcion,

        @NotBlank(message = "El módulo es obligatorio")
        @Pattern(regexp = "[A-Z0-9]{2,10}",
                 message = "El módulo va en mayúsculas, de 2 a 10 caracteres (por ejemplo PDAU)")
        String modulo,

        @NotNull(message = "La fecha de entrega es obligatoria (formato AAAA-MM-DD)")
        LocalDate fechaEntrega,

        EstadoTarea estado,

        @DecimalMin(value = "0.0", message = "La nota mínima es 0")
        @DecimalMax(value = "10.0", message = "La nota máxima es 10")
        @Digits(integer = 2, fraction = 2, message = "La nota admite como mucho 2 decimales")
        BigDecimal nota
) {
}
