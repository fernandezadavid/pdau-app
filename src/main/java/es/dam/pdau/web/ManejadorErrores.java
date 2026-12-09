package es.dam.pdau.web;

import es.dam.pdau.tarea.TareaNoEncontradaException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Manejo de errores centralizado para toda la API.
 * Todas las respuestas de error usan el mismo formato (ProblemDetail, RFC 9457)
 * y nunca llevan trazas ni mensajes internos de Java o de la base de datos.
 */
@RestControllerAdvice
public class ManejadorErrores extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ManejadorErrores.class);

    @ExceptionHandler(TareaNoEncontradaException.class)
    public ProblemDetail noEncontrada(TareaNoEncontradaException ex, WebRequest req) {
        return problema(HttpStatus.NOT_FOUND, "Tarea no encontrada", ex.getMessage(), req);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail tipoIncorrecto(MethodArgumentTypeMismatchException ex, WebRequest req) {
        return problema(HttpStatus.BAD_REQUEST, "Parámetro no válido",
                "El valor '" + ex.getValue() + "' no es válido para '" + ex.getName() + "'", req);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail integridad(DataIntegrityViolationException ex, WebRequest req) {
        log.warn("Restricción de la BD incumplida: {}", ex.getMostSpecificCause().getMessage());
        return problema(HttpStatus.CONFLICT, "Datos incompatibles",
                "Los datos no cumplen las restricciones de la base de datos", req);
    }

    // Login con usuario o contraseña incorrectos. No digo cuál de los dos falla
    @ExceptionHandler(AuthenticationException.class)
    public ProblemDetail credenciales(AuthenticationException ex, WebRequest req) {
        log.warn("Login fallido: {}", ex.getClass().getSimpleName());
        return problema(HttpStatus.UNAUTHORIZED, "No autorizado", "Usuario o contraseña incorrectos", req);
    }

    // Cualquier error no previsto: el detalle se queda en el log
    // y el cliente solo ve un mensaje genérico
    @ExceptionHandler(Exception.class)
    public ProblemDetail inesperado(Exception ex, WebRequest req) {
        log.error("Error no controlado", ex);
        return problema(HttpStatus.INTERNAL_SERVER_ERROR, "Error interno",
                "Ha ocurrido un error inesperado. Indica el idPeticion si lo notificas", req);
    }

    // Errores de Bean Validation (@Valid): devuelvo qué campo falla y por qué
    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest req) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(e -> errores.putIfAbsent(e.getField(), e.getDefaultMessage()));
        ProblemDetail pd = problema(HttpStatus.BAD_REQUEST, "Datos no válidos",
                "Revisa los campos indicados en 'errores'", req);
        pd.setProperty("errores", errores);
        return ResponseEntity.badRequest().body(pd);
    }

    // JSON mal formado o con un valor que no encaja (por ejemplo un estado que no existe)
    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException ex,
            HttpHeaders headers, HttpStatusCode status, WebRequest req) {
        return ResponseEntity.badRequest().body(problema(HttpStatus.BAD_REQUEST, "Cuerpo no válido",
                "El JSON no se puede leer o algún valor no es válido (fechas AAAA-MM-DD, estado PENDIENTE, EN_CURSO o ENTREGADA)", req));
    }

    // Añade el idPeticion también a los errores estándar de Spring MVC (404 de ruta, 405...)
    @Override
    protected ResponseEntity<Object> createResponseEntity(Object body, HttpHeaders headers,
            HttpStatusCode status, WebRequest req) {
        if (body instanceof ProblemDetail pd) {
            pd.setProperty(RegistroPeticionesFilter.ATRIBUTO_ID, idPeticion(req));
        }
        return super.createResponseEntity(body, headers, status, req);
    }

    private ProblemDetail problema(HttpStatus estado, String titulo, String detalle, WebRequest req) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(estado, detalle);
        pd.setTitle(titulo);
        pd.setProperty(RegistroPeticionesFilter.ATRIBUTO_ID, idPeticion(req));
        return pd;
    }

    private Object idPeticion(WebRequest req) {
        return req.getAttribute(RegistroPeticionesFilter.ATRIBUTO_ID, RequestAttributes.SCOPE_REQUEST);
    }
}
