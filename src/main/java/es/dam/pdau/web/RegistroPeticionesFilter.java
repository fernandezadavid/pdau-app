package es.dam.pdau.web;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

/**
 * Middleware de registro de peticiones.
 * Va el primero de la cadena (antes que Spring Security), así también quedan
 * registradas las peticiones que se rechazan con 401 o 403.
 * A cada petición le pone un id que viaja en la cabecera X-Request-Id.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RegistroPeticionesFilter extends OncePerRequestFilter {

    public static final String CABECERA_ID = "X-Request-Id";
    public static final String ATRIBUTO_ID = "idPeticion";

    private static final Logger log = LoggerFactory.getLogger(RegistroPeticionesFilter.class);

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String id = UUID.randomUUID().toString().substring(0, 8);
        long inicio = System.nanoTime();

        request.setAttribute(ATRIBUTO_ID, id);
        response.setHeader(CABECERA_ID, id);
        MDC.put(ATRIBUTO_ID, id);
        try {
            chain.doFilter(request, response);
        } finally {
            long ms = (System.nanoTime() - inicio) / 1_000_000;
            String ruta = request.getQueryString() == null
                    ? request.getRequestURI()
                    : request.getRequestURI() + "?" + request.getQueryString();
            log.info("[{}] {} {} -> {} ({} ms) desde {}", id, request.getMethod(), ruta,
                    response.getStatus(), ms, request.getRemoteAddr());
            MDC.remove(ATRIBUTO_ID);
        }
    }

    // Los ficheros estáticos de Swagger UI no aportan nada al registro
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getRequestURI().startsWith("/swagger-ui/");
    }
}
