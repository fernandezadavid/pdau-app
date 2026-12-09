package es.dam.pdau.auth;

import es.dam.pdau.auth.dto.LoginRequest;
import es.dam.pdau.auth.dto.LoginResponse;
import es.dam.pdau.auth.dto.UsuarioActual;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Login del cliente web. Comprueba usuario y contraseña (BCrypt) y devuelve un JWT. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthenticationManager authManager;
    private final TokenService tokens;

    public AuthController(AuthenticationManager authManager, TokenService tokens) {
        this.authManager = authManager;
        this.tokens = tokens;
    }

    @Operation(summary = "Iniciar sesión y obtener un token JWT")
    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest datos) {
        // Si la contraseña no cuadra salta BadCredentialsException y el manejador de errores responde 401
        Authentication auth = authManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(datos.usuario(), datos.password()));
        return tokens.generar(auth);
    }

    @Operation(summary = "Datos del usuario del token", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/yo")
    public UsuarioActual yo(@AuthenticationPrincipal Jwt jwt) {
        return new UsuarioActual(jwt.getSubject(), jwt.getClaimAsStringList("roles"), jwt.getExpiresAt());
    }
}
