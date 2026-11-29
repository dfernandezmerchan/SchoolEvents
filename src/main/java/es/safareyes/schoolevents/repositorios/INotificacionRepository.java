package es.safareyes.schoolevents.repositorios;

import es.safareyes.schoolevents.modelos.Evento;
import es.safareyes.schoolevents.modelos.Notificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface INotificacionRepository extends JpaRepository<Notificacion, Integer> {

    List<Notificacion> findByUsuarioId(Integer usuarioId);

    boolean existsByEventoIdAndUsuarioIdAndTipo(
            Integer eventoId,
            Integer usuarioId,
            Notificacion.tiponotificacion tipo
    );

    Page<Notificacion> findByUsuarioId(
            Integer usuarioId,
            Pageable pageable
    );

    Page<Notificacion> findByUsuarioIdAndLeida(
            Integer usuarioId,
            boolean leida,
            Pageable pageable
    );
}
