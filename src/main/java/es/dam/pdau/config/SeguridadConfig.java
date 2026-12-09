package es.dam.pdau.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Seguridad inicial de la API:
 * - lecturas (GET) públicas, escrituras solo con usuario y contraseña (HTTP Basic)
 * - usuario y contraseña desde variables de entorno, guardada con BCrypt
 * - CORS limitado a los orígenes configurados
 * - API sin sesión (STATELESS)
 */
@Configuration
public class SeguridadConfig {

    @Bean
    SecurityFilterChain cadenaSeguridad(HttpSecurity http) throws Exception {
        http
                // API REST sin cookies de sesión: el token CSRF no aplica aquí
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/error").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/", "/api/saludo", "/api/tareas",
                                "/api/tareas/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/tareas").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/tareas/*").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/tareas/*/estado").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.DELETE, "/api/tareas/*").hasRole("ADMIN")
                        .anyRequest().denyAll())
                .httpBasic(basic -> basic.authenticationEntryPoint(respuesta401()));
        return http.build();
    }

    // 401 en JSON (mismo formato que el resto de errores) y sin dar pistas de qué ha fallado
    private AuthenticationEntryPoint respuesta401() {
        return (request, response, ex) -> {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setHeader("WWW-Authenticate", "Basic realm=\"pdau-app\"");
            response.setContentType("application/problem+json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"No autorizado\",\"status\":401,"
                    + "\"detail\":\"Esta operación necesita usuario y contraseña válidos\"}");
        };
    }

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

    @Bean
    CorsConfigurationSource corsConfigurationSource(
            @Value("${app.cors.origenes-permitidos}") String origenes) {
        CorsConfiguration cors = new CorsConfiguration();
        cors.setAllowedOrigins(Arrays.stream(origenes.split(",")).map(String::strip).toList());
        cors.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE"));
        cors.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        cors.setExposedHeaders(List.of("Location", "X-Request-Id"));
        cors.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
        fuente.registerCorsConfiguration("/api/**", cors);
        return fuente;
    }
}
