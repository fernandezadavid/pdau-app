package es.dam.pdau.auth;

import es.dam.pdau.auth.dto.LoginResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/** Crea los tokens JWT que entrega el login. Van firmados con HS256 y caducan solos. */
@Service
public class TokenService {

    public static final String EMISOR = "pdau-app";

    private final JwtEncoder encoder;
    private final long minutos;

    public TokenService(JwtEncoder encoder, @Value("${app.jwt.minutos}") long minutos) {
        this.encoder = encoder;
        this.minutos = minutos;
    }

    public LoginResponse generar(Authentication auth) {
        Instant ahora = Instant.now().truncatedTo(ChronoUnit.SECONDS);
        Instant expira = ahora.plus(minutos, ChronoUnit.MINUTES);
        // Solo meto los roles (ROLE_...). Spring Security 7 añade otras autoridades, como
        // FACTOR_PASSWORD, que no pintan nada en el token. Y quito el prefijo: "ADMIN" y no "ROLE_ADMIN"
        List<String> roles = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .filter(r -> r.startsWith("ROLE_"))
                .map(r -> r.substring("ROLE_".length()))
                .toList();

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(EMISOR)
                .subject(auth.getName())
                .issuedAt(ahora)
                .expiresAt(expira)
                .claim("roles", roles)
                .build();
        JwsHeader cabecera = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(cabecera, claims)).getTokenValue();
        return new LoginResponse(token, "Bearer", expira, auth.getName(), roles);
    }
}
