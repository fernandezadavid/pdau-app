package es.dam.pdau.tarea;

/** Se lanza cuando se pide una tarea con un id que no existe. La traduce a 404 el ManejadorErrores. */
public class TareaNoEncontradaException extends RuntimeException {

    public TareaNoEncontradaException(Long id) {
        super("No existe ninguna tarea con id " + id);
    }
}
