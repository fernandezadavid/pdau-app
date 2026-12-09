package es.dam.pdau.tarea;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/** Repositorio JPA. Spring Data genera las consultas a partir del nombre de los métodos. */
public interface TareaRepository extends JpaRepository<Tarea, Long> {

    List<Tarea> findAllByOrderByFechaEntregaAscIdAsc();

    List<Tarea> findByEstadoOrderByFechaEntregaAscIdAsc(EstadoTarea estado);
}
