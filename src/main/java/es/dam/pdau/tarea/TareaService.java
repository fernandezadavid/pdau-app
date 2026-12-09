package es.dam.pdau.tarea;

import es.dam.pdau.tarea.dto.TareaRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** Lógica de negocio de las tareas. El controlador solo recibe y responde. */
@Service
@Transactional
public class TareaService {

    private final TareaRepository repositorio;

    public TareaService(TareaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @Transactional(readOnly = true)
    public List<Tarea> listar(EstadoTarea estado) {
        return estado == null
                ? repositorio.findAllByOrderByFechaEntregaAscIdAsc()
                : repositorio.findByEstadoOrderByFechaEntregaAscIdAsc(estado);
    }

    @Transactional(readOnly = true)
    public Tarea buscar(Long id) {
        return repositorio.findById(id).orElseThrow(() -> new TareaNoEncontradaException(id));
    }

    public Tarea crear(TareaRequest datos) {
        Tarea tarea = new Tarea();
        copiar(datos, tarea);
        return repositorio.save(tarea);
    }

    public Tarea actualizar(Long id, TareaRequest datos) {
        Tarea tarea = buscar(id);
        copiar(datos, tarea);
        return repositorio.saveAndFlush(tarea);
    }

    public Tarea cambiarEstado(Long id, EstadoTarea estado) {
        Tarea tarea = buscar(id);
        tarea.setEstado(estado);
        return repositorio.saveAndFlush(tarea);
    }

    public void eliminar(Long id) {
        Tarea tarea = buscar(id);
        repositorio.delete(tarea);
    }

    private void copiar(TareaRequest datos, Tarea tarea) {
        tarea.setTitulo(datos.titulo().strip());
        tarea.setDescripcion(datos.descripcion());
        tarea.setModulo(datos.modulo());
        tarea.setFechaEntrega(datos.fechaEntrega());
        tarea.setEstado(datos.estado() == null ? EstadoTarea.PENDIENTE : datos.estado());
        tarea.setNota(datos.nota());
    }
}
