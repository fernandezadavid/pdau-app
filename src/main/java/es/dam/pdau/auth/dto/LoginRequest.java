package es.dam.pdau.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Cuerpo del POST /api/auth/login. */
public record LoginRequest(
        @NotBlank(message = "El usuario es obligatorio")
        @Size(max = 50, message = "El usuario admite como máximo 50 caracteres")
        String usuario,

        @NotBlank(message = "La contraseña es obligatoria")
        @Size(max = 100, message = "La contraseña admite como máximo 100 caracteres")
        String password
) {
}
