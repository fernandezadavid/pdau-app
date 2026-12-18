package es.dam.pdau.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import es.dam.pdau.auth.TokenService;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Seguridad de la API (UT2.2 y endurecimiento de producción UT3.1):
 * - lecturas (GET) públicas, escrituras solo con un token JWT válido de un usuario ADMIN
 * - GET /api/health público para health checks de contenedores y PaaS
 * - POST /api/auth/login comprueba usuario y contraseña (BCrypt) y devuelve el token
 * - el token va firmado con HS256 con una clave que llega por variable de entorno
 * - CORS limitado a los orígenes configurados en APP_CORS_ORIGINS
 * - cabeceras de seguridad (X-Content-Type-Options, X-Frame-Options, Referrer-Policy, HSTS en HTTPS)
 * - API sin sesión (STATELESS): el servidor no guarda nada, todo va en el token
 */
@Configuration
public class SeguridadConfig {

    @Bean
    SecurityFilterChain cadenaSeguridad(HttpSecurity http, JwtAuthenticationConverter conversor) throws Exception {
        http
                // API REST sin cookies: el token va en la cabecera Authorization, así que CSRF no aplica
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .headers(headers -> headers
                        .contentTypeOptions(Customizer.withDefaults())
                        .frameOptions(frame -> frame.deny())
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                        .httpStrictTransportSecurity(hsts -> hsts
                                .includeSubDomains(true)
                                .maxAgeInSeconds(31536000)))
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/yo").authenticated()
                        .requestMatchers(HttpMethod.GET, "/", "/api/saludo", "/api/health",
                                "/api/tareas", "/api/tareas/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/tareas").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/tareas/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/tareas/*/estado").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/tareas/*").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .oauth2ResourceServer(rs -> rs
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(conversor))
                        .authenticationEntryPoint(respuesta401()))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(respuesta401())
                        .accessDeniedHandler(respuesta403()));
        return http.build();
    }

    // 401 en JSON, con el mismo formato que el resto de errores de la API
    private AuthenticationEntryPoint respuesta401() {
        return (request, response, ex) -> {
            String detalle = esTokenMalo(ex)
                    ? "El token no es válido o ha caducado. Vuelve a iniciar sesión"
                    : "Esta operación necesita iniciar sesión";
            // Bearer y no Basic: con Basic el navegador sacaría su ventana de login encima del cliente
            response.setHeader("WWW-Authenticate", "Bearer realm=\"pdau-app\"");
            escribir(response, HttpServletResponse.SC_UNAUTHORIZED, "No autorizado", detalle);
        };
    }

    private AccessDeniedHandler respuesta403() {
        return (request, response, ex) -> escribir(response, HttpServletResponse.SC_FORBIDDEN,
                "Prohibido", "Tu usuario no tiene permiso para esta operación");
    }

    private static boolean esTokenMalo(AuthenticationException ex) {
        return ex instanceof InvalidBearerTokenException;
    }

    private static void escribir(HttpServletResponse response, int estado, String titulo, String detalle)
            throws IOException {
        response.setStatus(estado);
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"" + titulo + "\",\"status\":"
                + estado + ",\"detail\":\"" + detalle + "\"}");
    }

    // ----- Usuarios y login -----

    @Bean
    UserDetailsService usuarios(@Value("${app.seguridad.usuario}") String usuario,
                                @Value("${app.seguridad.password}") String password,
                                PasswordEncoder encoder) {
        return new InMemoryUserDetailsManager(
                User.withUsername(usuario).password(encoder.encode(password)).roles("ADMIN").build());
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // Lo usa AuthController para comprobar usuario y contraseña en el login
    @Bean
    AuthenticationManager authenticationManager(UserDetailsService usuarios, PasswordEncoder encoder) {
        DaoAuthenticationProvider proveedor = new DaoAuthenticationProvider(usuarios);
        proveedor.setPasswordEncoder(encoder);
        return new ProviderManager(proveedor);
    }

    // ----- JWT -----

    @Bean
    SecretKey claveJwt(@Value("${app.jwt.secreto}") String secreto) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        // HS256 necesita una clave de al menos 256 bits. Si es más corta, la aplicación no arranca
        if (bytes.length < 32) {
            throw new IllegalStateException("APP_JWT_SECRET tiene que tener al menos 32 caracteres");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey clave) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(clave));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey clave) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(clave)
                .macAlgorithm(MacAlgorithm.HS256).build();
        // Además de la firma comprueba la caducidad (exp) y que el emisor sea esta API
        decoder.setJwtValidator(JwtValidators.createDefaultWithIssuer(TokenService.EMISOR));
        return decoder;
    }

    // Los roles van en el claim "roles" del token. Spring los necesita como ROLE_ADMIN
    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter conversor = new JwtAuthenticationConverter();
        conversor.setJwtGrantedAuthoritiesConverter(roles);
        return conversor;
    }

    // ----- CORS -----

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.origenes-permitidos}") String origenes) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(origenes.split(","))
                .map(String::strip)
                .filter(o -> !o.isEmpty())
                .toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Location", "X-Request-Id"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", cors);
        return fuente;
    }
}
