package es.dam.pdau.auth.dto;

import java.time.Instant;
import java.util.List;

/** Respuesta del login: el token y los datos que necesita el cliente para pintar la sesión. */
public record LoginResponse(
        String token,
        String tipo,
        Instant expiraEn,
        String usuario,
        List<String> roles
) {
}
