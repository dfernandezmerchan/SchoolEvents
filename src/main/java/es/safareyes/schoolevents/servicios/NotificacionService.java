package es.safareyes.schoolevents.servicios;

import es.safareyes.schoolevents.dto.request.NotificacionRequest;
import es.safareyes.schoolevents.dto.response.NotificacionResponse;
import es.safareyes.schoolevents.modelos.Notificacion;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface NotificacionService {
    List<NotificacionResponse> listarTodas();
    Page<NotificacionResponse> listarPorUsuario(
            Integer usuarioId,
            Boolean leida,
            Pageable pageable
    );    NotificacionResponse buscarPorId(Integer id);
    NotificacionResponse crear(NotificacionRequest request);
    NotificacionResponse actualizar(Integer id, NotificacionRequest request);
    void eliminar(Integer id);
    void marcarComoLeida(Integer id); // Nuevo método
    void crearNotificacionesRecordatorio();

    void notificarUsuario(
            Integer usuarioId,
            Integer eventoId,
            String mensaje,
            Notificacion.tiponotificacion tipo
    );
    void notificarInscritos(Integer eventoId, String mensaje, Notificacion.tiponotificacion tipo);
}