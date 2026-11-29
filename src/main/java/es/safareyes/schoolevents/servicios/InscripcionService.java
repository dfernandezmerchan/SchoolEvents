package es.safareyes.schoolevents.servicios;

import es.safareyes.schoolevents.dto.request.InscripcionRequest;
import es.safareyes.schoolevents.dto.response.InformeParticipacion.InformeParticipacionResponse;
import es.safareyes.schoolevents.dto.response.InscripcionResponse;
import es.safareyes.schoolevents.modelos.Evento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

public interface InscripcionService {
    InscripcionResponse inscribirse(InscripcionRequest request);
    void cancelarInscripcion(Integer eventoId, Integer usuarioId);
    List<InscripcionResponse> listarPorEvento(Integer eventoId);

    List<InscripcionResponse> agendaUsuario(
            Integer usuarioId,
            Evento.estadoevento estado
    );
    InscripcionResponse buscarPorId(Integer id);
    List<InformeParticipacionResponse> getInformeParticipacion(
            LocalDateTime desde,
            LocalDateTime hasta
    );

    // para pasar lista
    Page<InscripcionResponse> listarConfirmados(
            Integer eventoId,
            Pageable pageable
    );
    // para ver lista de espera
    Page<InscripcionResponse> listarEnEspera(
            Integer eventoId,
            Pageable pageable
    );
}