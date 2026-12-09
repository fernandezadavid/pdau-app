package es.dam.pdau.auth.dto;

import java.time.Instant;
import java.util.List;

/** Respuesta de GET /api/auth/yo: quién es el dueño del token y hasta cuándo vale. */
public record UsuarioActual(String usuario, List<String> roles, Instant expiraEn) {
}
