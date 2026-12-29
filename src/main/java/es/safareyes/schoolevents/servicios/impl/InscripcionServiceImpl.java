package es.safareyes.schoolevents.servicios.impl;

import es.safareyes.schoolevents.Errores.*;
import es.safareyes.schoolevents.dto.request.InscripcionRequest;
import es.safareyes.schoolevents.dto.response.InformeParticipacion.InformeParticipacionResponse;
import es.safareyes.schoolevents.dto.response.InscripcionResponse;
import es.safareyes.schoolevents.mapper.InscripcionMapper;
import es.safareyes.schoolevents.modelos.Evento;
import es.safareyes.schoolevents.modelos.Inscripcion;
import es.safareyes.schoolevents.modelos.Notificacion;
import es.safareyes.schoolevents.modelos.Usuario;
import es.safareyes.schoolevents.repositorios.*;
import es.safareyes.schoolevents.servicios.InscripcionService;
import es.safareyes.schoolevents.servicios.NotificacionService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@AllArgsConstructor
public class InscripcionServiceImpl implements InscripcionService {

    private IInscripcionRepository inscripcionRepository;
    private IUsuarioRepository usuarioRepository;
    private IEventoRepository eventoRepository;
    private InscripcionMapper inscripcionMapper;
    private NotificacionService notificacionService;

    //INSCRIBIR A UN USUARIO EN UN EVENTO
    @Override
    @Transactional
    public InscripcionResponse inscribirse(InscripcionRequest request) {

        //Comprobar si el usuario existe en la bd
        Usuario usuario = usuarioRepository.findById(request.idUsuario()).orElse(null);

        if (usuario == null) {
            throw new RecursoNoEncontradoException(
                    "No existe ningún usuario con el ID: " + request.idUsuario()
            );
        }

        //Comprobar si el evento existe en PostgreSQL
        Evento evento = eventoRepository.findById(request.idEvento()).orElse(null);

        if (evento == null) {
            throw new RecursoNoEncontradoException(
                    "No existe ningún evento con el ID: " + request.idEvento()
            );
        }

        // Comprobar si el usuario puede inscribirse en el evento comprobando el curso
        if (!evento.getCursos().isEmpty()) {

            boolean perteneceAlCurso = evento.getCursos().stream()
                    .anyMatch(curso -> curso.getId().equals(usuario.getCurso().getId()));

            if (!perteneceAlCurso) {
                throw new ReglaNegocio3Exception(
                        "No puedes inscribirte en este evento porque no perteneces a ninguno de los cursos asignados"
                );
            }
        }

        // Comprobar estado del evento
        if (evento.getEstado() == Evento.estadoevento.CANCELADO ||
                evento.getEstado() == Evento.estadoevento.FINALIZADO) {

            throw new ReglaNegocio4Exception(
                    "No se puede inscribir en un evento cancelado o finalizado"
            );
        }

        // Comprobar fecha límite
        if (evento.getFechalimite() != null &&
                LocalDateTime.now().isAfter(evento.getFechalimite())) {

            throw new ReglaNegocio4Exception(
                    "La fecha límite de inscripción ya ha pasado"
            );
        }

        // Comprobar si el usuario ya está inscrito en el evento
        Optional<Inscripcion> inscripcionExistente =
                inscripcionRepository.findByEventoIdAndUsuarioId(
                        evento.getId(),
                        usuario.getId()
                );

        if (inscripcionExistente.isPresent()) {

            Inscripcion existente = inscripcionExistente.get();

            if (existente.getEstado() != Inscripcion.estadoinscripcion.CANCELADA) {
                return inscripcionMapper.aResponse(existente);
            }

            inscripcionRepository.delete(existente);
        }

        //Convertir el DTO Request a la entidad Inscripcion
        Inscripcion nuevaInscripcion = inscripcionMapper.aEntidad(request);

        //Asignar usuario y evento
        nuevaInscripcion.setUsuario(usuario);
        nuevaInscripcion.setEvento(evento);

        // comprobar cuántas plazas están ocupadas
        long confirmadas = inscripcionRepository.countByEventoIdAndEstado(
                evento.getId(),
                Inscripcion.estadoinscripcion.CONFIRMADA
        );

        // Si hay plazas disponibles, se confirma.
        // Si el aforo está lleno, queda en espera.
        if (confirmadas < evento.getLugar().getAforomaximo()) {
            nuevaInscripcion.setEstado(
                    Inscripcion.estadoinscripcion.CONFIRMADA
            );
        } else {
            nuevaInscripcion.setEstado(
                    Inscripcion.estadoinscripcion.EN_ESPERA
            );
        }

        // Fecha de la inscripción
        nuevaInscripcion.setFecha(LocalDateTime.now());

        //Guardar la inscripción
        Inscripcion guardada = inscripcionRepository.save(nuevaInscripcion);

        //Convertir a DTO de respuesta
        InscripcionResponse respuestaDto = inscripcionMapper.aResponse(guardada);

        return respuestaDto;
    }

    // CANCELAR INCRIPCIÓN POR EVENTO Y USUARIO
    @Override
    @Transactional
    public void cancelarInscripcion(Integer eventoId, Integer usuarioId) {

        // Buscar la inscripción del usuario en el evento
        Inscripcion inscripcion = inscripcionRepository
                .findByEventoIdAndUsuarioId(eventoId, usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe una inscripción para este usuario en el evento"
                ));

        // Comprobar que no esté ya cancelada
        if (inscripcion.getEstado() == Inscripcion.estadoinscripcion.CANCELADA) {
            throw new ReglaNegocioException(
                    "La inscripción ya está cancelada"
            );
        }

        // Cancelar la inscripción
        inscripcion.setEstado(Inscripcion.estadoinscripcion.CANCELADA);
        inscripcionRepository.save(inscripcion);

        // Buscar a la primera persona de la lista de espera
        Optional<Inscripcion> siguiente = inscripcionRepository
                .findFirstByEventoIdAndEstadoOrderByFechaAsc(
                        eventoId,
                        Inscripcion.estadoinscripcion.EN_ESPERA
                );

        // Si hay alguien esperando, pasa a estar confirmado
        if (siguiente.isPresent()) {

            Inscripcion inscripcionSiguiente = siguiente.get();

            inscripcionSiguiente.setEstado(
                    Inscripcion.estadoinscripcion.CONFIRMADA
            );

            inscripcionRepository.save(inscripcionSiguiente);

            // Notificar al usuario que ha conseguido plaza
            notificacionService.notificarUsuario(
                    inscripcionSiguiente.getUsuario().getId(),
                    eventoId,
                    "Tu inscripción al evento ha sido confirmada. Ya tienes una plaza.",
                    Notificacion.tiponotificacion.CAMBIO
            );
        }
    }

    // 3. LISTAR INSCRIPCIONES DE UN EVENTO
    @Override
    @Transactional(readOnly = true)
    public List<InscripcionResponse> listarPorEvento(Integer idEvento) {

        List<Inscripcion> listaEntidades = inscripcionRepository.findByEventoId(idEvento);

        List<InscripcionResponse> listaRespuestas = new ArrayList<>();

        for (Inscripcion inscripcion : listaEntidades) {
            InscripcionResponse dto = inscripcionMapper.aResponse(inscripcion);
            listaRespuestas.add(dto);
        }

        return listaRespuestas;
    }

    // 4. agenda usuario
    @Override
    @Transactional(readOnly = true)
    public List<InscripcionResponse> agendaUsuario(
            Integer idUsuario,
            Evento.estadoevento estado) {

        if (!usuarioRepository.existsById(idUsuario)) {
            throw new RecursoNoEncontradoException(
                    "No se ha encontrado ningún usuario con id " + idUsuario
            );
        }

        List<Inscripcion> listaEntidades;

        // Si no se indica estado, mostramos todos los eventos
        if (estado == null) {
            listaEntidades = inscripcionRepository.findByUsuarioId(idUsuario);
        } else {
            // Si se indica estado, filtramos por el estado del evento
            listaEntidades =
                    inscripcionRepository.findByUsuarioIdAndEventoEstado(
                            idUsuario,
                            estado
                    );
        }

        List<InscripcionResponse> listaRespuestas = new ArrayList<>();

        for (Inscripcion inscripcion : listaEntidades) {
            InscripcionResponse dto = inscripcionMapper.aResponse(inscripcion);
            listaRespuestas.add(dto);
        }

        return listaRespuestas;
    }

    // 5. BUSCAR UNA INSCRIPCIÓN POR SU ID
    @Override
    @Transactional(readOnly = true)
    public InscripcionResponse buscarPorId(Integer id) {

        Inscripcion inscripcion = inscripcionRepository.findById(id).orElse(null);

        if (inscripcion == null) {
            throw new RecursoNoEncontradoException("No existe ninguna inscripción con el ID: " + id);
        }

        InscripcionResponse dto = inscripcionMapper.aResponse(inscripcion);
        return dto;
    }

    //informe de participación de un evento concreto
    @Override
    @Transactional(readOnly = true)
    public List<InformeParticipacionResponse> getInformeParticipacion(
            LocalDateTime desde,
            LocalDateTime hasta) {

        return inscripcionRepository.getInformeParticipacion(desde, hasta);
    }


    @Override
    @Transactional(readOnly = true)
    public Page<InscripcionResponse> listarConfirmados(
            Integer eventoId,
            Pageable pageable) {

        Page<Inscripcion> inscripciones =
                inscripcionRepository.findByEventoIdAndEstado(
                        eventoId,
                        Inscripcion.estadoinscripcion.CONFIRMADA,
                        pageable
                );

        return inscripciones.map(inscripcionMapper::aResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<InscripcionResponse> listarEnEspera(
            Integer eventoId,
            Pageable pageable) {

        Page<Inscripcion> inscripciones =
                inscripcionRepository.findByEventoIdAndEstado(
                        eventoId,
                        Inscripcion.estadoinscripcion.EN_ESPERA,
                        pageable
                );

        return inscripciones.map(inscripcionMapper::aResponse);
    }

}