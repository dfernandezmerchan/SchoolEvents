package es.safareyes.schoolevents.servicios.impl;

import es.safareyes.schoolevents.Errores.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Errores.ReglaNegocio1Exception;
import es.safareyes.schoolevents.Errores.ReglaNegocioException;
import es.safareyes.schoolevents.dto.request.EventoRequest;
import es.safareyes.schoolevents.dto.response.EventoResponse;
import es.safareyes.schoolevents.mapper.EventoMapper;
import es.safareyes.schoolevents.modelos.*;
import es.safareyes.schoolevents.repositorios.*;
import es.safareyes.schoolevents.servicios.CambioEventoService;
import es.safareyes.schoolevents.servicios.EventoService;
import es.safareyes.schoolevents.servicios.NotificacionService;
import lombok.AllArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
@AllArgsConstructor
public class EventoServiceImpl implements EventoService {

    private EventoMapper eventoMapper;

    private IEventoRepository eventoRepository;
    private ICategoriaRepository categoriaRepository;
    private ILugarRepository lugarRepository;
    private IUsuarioRepository usuarioRepository;
    private ICursoRepository cursoRepository;
    private CambioEventoService cambioEventoService;
    private NotificacionService notificacionService;
    private IInscripcionRepository inscripcionRepository;

    // 2. LISTAR EVENTOS CON FILTRO D CATEGORIA Y/O ESTADO
    @Override
    @Transactional(readOnly = true)
    public Page<EventoResponse> listarConFiltros(
            Integer idcategoria,
            Evento.estadoevento estado,
            String titulo,
            Pageable pageable) {

        Page<Evento> pagina;

        if (idcategoria != null && estado != null && titulo != null) {

//            pagina = eventoRepository.findByCategoria_IdAndEstadoOrderByFechainiAsc(
//                    idcategoria, estado, pageable);

            pagina = eventoRepository.findByCategoria_IdAndEstadoAndTituloContainingIgnoreCase(
                    idcategoria,estado,titulo,pageable
            );

        } else if (idcategoria != null && estado != null) {

            pagina = eventoRepository.findByCategoria_IdAndEstadoOrderByFechainiAsc(
                    idcategoria, estado, pageable);

        } else if (idcategoria != null) {

            pagina = eventoRepository.findByCategoria_IdOrderByFechainiAsc(
                    idcategoria, pageable);

        } else if (estado != null) {

            pagina = eventoRepository.findByEstadoOrderByFechainiAsc(
                    estado, pageable);

        } else if (titulo != null) {
            pagina = eventoRepository.findByTituloContainingIgnoreCase(titulo, pageable);
        } else {

            pagina = eventoRepository.findAllByOrderByFechainiAsc(pageable);

        }

        return pagina.map(evento -> eventoMapper.aResponse(evento));
    }

    // 3. BUSCAR EVENTOS POR TÍTULO
    @Override
    @Transactional(readOnly = true)
    public List<EventoResponse> buscarPorTitulo(String titulo) {

        List<Evento> listaEntidades = eventoRepository.findByTituloContainingIgnoreCaseOrderByFechainiAsc(titulo);
        List<EventoResponse> listaRespuestas = new ArrayList<>();

        for (Evento evento : listaEntidades) {
            EventoResponse dto = eventoMapper.aResponse(evento);
            listaRespuestas.add(dto);
        }

        return listaRespuestas;
    }

    // 4. BUSCAR EVENTOS ENTRE FECHAS
    @Override
    @Transactional(readOnly = true)
    public List<EventoResponse> buscarEntreFechas(LocalDateTime desde, LocalDateTime hasta) {

        List<Evento> listaEntidades = eventoRepository.findByFechainiBetweenOrderByFechainiAsc(desde, hasta);
        List<EventoResponse> listaRespuestas = new ArrayList<>();

        for (Evento evento : listaEntidades) {
            EventoResponse dto = eventoMapper.aResponse(evento);
            listaRespuestas.add(dto);
        }

        return listaRespuestas;
    }

    // 5. OBTENER EVENTOS DEL MES Y AÑO (CALENDARIO)
    @Override
    @Transactional(readOnly = true)
    public List<EventoResponse> listarPorMesYAnio(int mes, int anio) {

        LocalDateTime inicioMes = LocalDateTime.of(anio, mes, 1, 0, 0, 0);
        LocalDateTime finMes = inicioMes.plusMonths(1).minusNanos(1);

        List<Evento> listaEntidades = eventoRepository.findByFechainiBetweenOrderByFechainiAsc(inicioMes, finMes);
        List<EventoResponse> listaRespuestas = new ArrayList<>();

        for (Evento evento : listaEntidades) {
            EventoResponse dto = eventoMapper.aResponse(evento);
            listaRespuestas.add(dto);
        }

        return listaRespuestas;
    }

    // 6. BUSCAR UN EVENTO POR SU ID
    @Override
    @Transactional(readOnly = true)
    public EventoResponse buscarPorId(Integer id) {

        Evento evento = eventoRepository.findById(id).orElse(null);

        if (evento == null) {
            throw new RecursoNoEncontradoException(
                    "No existe ningún evento con el ID: " + id);
        }

        // Obtener el aforo máximo del lugar
        int aforoMaximo = evento.getLugar().getAforomaximo();

        // Contar las inscripciones confirmadas
        long confirmadas = inscripcionRepository.countByEventoIdAndEstado(
                id,
                Inscripcion.estadoinscripcion.CONFIRMADA
        );

        // Calcular las plazas libres (int convierte las confirmadas de long a int)
        int plazasLibres = aforoMaximo - (int) confirmadas;

        // Convertir el evento a DTO
        EventoResponse dto = eventoMapper.aResponse(evento);

        // Devolver el DTO incluyendo las plazas libres
        return new EventoResponse(
                dto.id(),
                dto.titulo(),
                dto.descripcion(),
                dto.fechaini(),
                dto.fechafin(),
                dto.fechalimite(),
                dto.estado(),
                dto.lugar(),
                dto.categoria(),
                dto.organizador(),
                dto.cursos(),
                plazasLibres
        );
    }

    // 7. CREAR UN NUEVO EVENTO
    @Override
    @Transactional
    public EventoResponse crear(EventoRequest request) {

        Evento nuevoEvento = eventoMapper.aEntidad(request);

        nuevoEvento.setEstado(Evento.estadoevento.BORRADOR);

        Lugar lugarEncontrado = lugarRepository.findById(request.idLugar())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el lugar con el ID: " + request.idLugar()));

        nuevoEvento.setLugar(lugarEncontrado);

        Usuario organizadorEncontrado = usuarioRepository.findById(request.idOrganizador())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el usuario con el ID: " + request.idOrganizador()));

        nuevoEvento.setOrganizador(organizadorEncontrado);

        if (request.idsCursos() != null) {

            Set<Curso> cursosEncontrados = new HashSet<>();

            for (Integer idCurso : request.idsCursos()) {

                Curso curso = cursoRepository.findById(idCurso)
                        .orElseThrow(() -> new RecursoNoEncontradoException(
                                "No existe el curso con el ID: " + idCurso));

                cursosEncontrados.add(curso);
            }

            nuevoEvento.setCursos(cursosEncontrados);
        }

        if (request.idCategoria() != null) {
            Categoria categoriaEncontrada = categoriaRepository.findById(request.idCategoria()).orElse(null);

            if (categoriaEncontrada == null) {
                throw new RecursoNoEncontradoException("No existe la categoría con el ID: " + request.idCategoria());
            }

            nuevoEvento.setCategoria(categoriaEncontrada);
        }

        //fechafin debe ser posterior a la fecha de inicio
        if (!request.fechafin().isAfter(request.fechaini())) {

            throw new ReglaNegocio1Exception(
                    "la fecha de fin no puede ser antes que la fecha de inicio"
            );
        }

        //fechalimite debe ser igual o anterior al inicio del evento
        if (request.fechalimite() != null && request.fechalimite().isAfter(request.fechaini())) {
            throw new ReglaNegocio1Exception(
                    "La fecha límite de inscripción debe ser anterior o igual a la fecha de inicio"
            );
        }

        //crea una lista con eventos solapados
        List<Evento> eventosSolapados = eventoRepository.buscarEventosSolapados(
                request.idLugar(),
                request.fechaini(),
                request.fechafin()
        );

        //si la lista NO esta vacia osea que este evento creado se solapa con otro lanza excepcion
        if (!eventosSolapados.isEmpty()) {
            throw new ReglaNegocio1Exception(
                    "Ya existe otro evento en ese lugar que se solapa con las fechas indicadas"
            );
        }

        Evento guardado = eventoRepository.save(nuevoEvento);

        EventoResponse dto = eventoMapper.aResponse(guardado);
        return dto;
    }

    // 8. modificar UN EVENTO EXISTENTE
    @Override
    @Transactional
    public EventoResponse actualizar(Integer id, EventoRequest request) {

        Evento eventoExistente = eventoRepository.findById(id).orElse(null);

        if (eventoExistente == null) {
            throw new RecursoNoEncontradoException(
                    "No se puede actualizar. No existe el evento con ID: " + id
            );
        }

        if (!request.fechafin().isAfter(request.fechaini())) {
            throw new ReglaNegocioException(
                    "La fecha de fin debe ser posterior a la fecha de inicio"
            );
        }

        if (request.fechalimite() != null && request.fechalimite().isAfter(request.fechaini())) {
            throw new ReglaNegocioException(
                    "La fecha límite de inscripción debe ser anterior o igual a la fecha de inicio"
            );
        }

        // Guardamos los valores anteriores
        String tituloAnterior = eventoExistente.getTitulo();
        String descripcionAnterior = eventoExistente.getDescripcion();
        LocalDateTime fechainiAnterior = eventoExistente.getFechaini();
        LocalDateTime fechafinAnterior = eventoExistente.getFechafin();
        Evento.estadoevento estadoAnterior = eventoExistente.getEstado();
        Integer categoriaAnterior = eventoExistente.getCategoria() != null
                ? eventoExistente.getCategoria().getId()
                : null;
        Integer lugarAnterior = eventoExistente.getLugar() != null
                ? eventoExistente.getLugar().getId()
                : null;
        Integer organizadorAnterior = eventoExistente.getOrganizador() != null
                ? eventoExistente.getOrganizador().getId()
                : null;
        Set<Integer> cursosAnteriores = new HashSet<>();

        for (Curso curso : eventoExistente.getCursos()) {
            cursosAnteriores.add(curso.getId());
        }

        // Actualizamos los valores
        eventoExistente.setTitulo(request.titulo());
        eventoExistente.setDescripcion(request.descripcion());
        eventoExistente.setFechaini(request.fechaini());
        eventoExistente.setFechafin(request.fechafin());
        eventoExistente.setEstado(request.estado());

        Usuario organizador = usuarioRepository.findById(request.idOrganizador())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el organizador indicado"
                ));

        eventoExistente.setOrganizador(organizador);

        // Actualizar cursos
        Set<Curso> cursos = new HashSet<>();



        if (request.idsCursos() != null) {
            for (Integer idCurso : request.idsCursos()) {
                Curso curso = cursoRepository.findById(idCurso)
                        .orElseThrow(() -> new RecursoNoEncontradoException(
                                "No existe el curso con ID: " + idCurso
                        ));

                cursos.add(curso);
            }
        }

        eventoExistente.setCursos(cursos);



        if (request.idCategoria() != null) {

            Categoria categoriaEncontrada =
                    categoriaRepository.findById(request.idCategoria()).orElse(null);

            if (categoriaEncontrada == null) {
                throw new RecursoNoEncontradoException(
                        "No existe la categoría con el ID: " + request.idCategoria()
                );
            }

            eventoExistente.setCategoria(categoriaEncontrada);
        }

        if (request.idLugar() != null) {

            Lugar lugarEncontrado =
                    lugarRepository.findById(request.idLugar()).orElse(null);

            if (lugarEncontrado == null) {
                throw new RecursoNoEncontradoException(
                        "No existe el lugar con el ID: " + request.idLugar()
                );
            }

            eventoExistente.setLugar(lugarEncontrado);
        }



        Evento guardado = eventoRepository.save(eventoExistente);

        // Registrar automáticamente los cambios en cambioevento

        if (!Objects.equals(cursosAnteriores, request.idsCursos())) {
            cambioEventoService.registrarCambio(
                    id,
                    "cursos",
                    String.valueOf(cursosAnteriores),
                    String.valueOf(request.idsCursos())
            );
        }

        if (!Objects.equals(organizadorAnterior, request.idOrganizador())) {
            cambioEventoService.registrarCambio(
                    id,
                    "organizador",
                    String.valueOf(organizadorAnterior),
                    String.valueOf(request.idOrganizador())
            );
        }

        if (!Objects.equals(tituloAnterior, request.titulo())) {
            cambioEventoService.registrarCambio(
                    id,
                    "titulo",
                    tituloAnterior,
                    request.titulo()
            );
        }

        if (!Objects.equals(descripcionAnterior, request.descripcion())) {
            cambioEventoService.registrarCambio(
                    id,
                    "descripcion",
                    descripcionAnterior,
                    request.descripcion()
            );
        }

        if (!Objects.equals(fechainiAnterior, request.fechaini())) {
            cambioEventoService.registrarCambio(
                    id,
                    "fechaini",
                    String.valueOf(fechainiAnterior),
                    String.valueOf(request.fechaini())
            );
        }

        if (!Objects.equals(fechafinAnterior, request.fechafin())) {
            cambioEventoService.registrarCambio(
                    id,
                    "fechafin",
                    String.valueOf(fechafinAnterior),
                    String.valueOf(request.fechafin())
            );
        }

        if (!Objects.equals(estadoAnterior, request.estado())) {
            cambioEventoService.registrarCambio(
                    id,
                    "estado",
                    estadoAnterior != null ? estadoAnterior.name() : null,
                    request.estado() != null ? request.estado().name() : null
            );
        }

        if (!Objects.equals(categoriaAnterior, request.idCategoria())) {
            cambioEventoService.registrarCambio(
                    id,
                    "categoria",
                    String.valueOf(categoriaAnterior),
                    String.valueOf(request.idCategoria())
            );
        }

        if (!Objects.equals(lugarAnterior, request.idLugar())) {
            cambioEventoService.registrarCambio(
                    id,
                    "lugar",
                    String.valueOf(lugarAnterior),
                    String.valueOf(request.idLugar())
            );
        }

        //bloque para notificar
        if (estadoAnterior == Evento.estadoevento.PUBLICADO) {

            if (!Objects.equals(fechainiAnterior, request.fechaini())
                    || !Objects.equals(fechafinAnterior, request.fechafin())) {

                notificacionService.notificarInscritos(
                        id,
                        "Se ha modificado la fecha del evento: " + eventoExistente.getTitulo(),
                        Notificacion.tiponotificacion.CAMBIO
                );
            }

            if (request.idLugar() != null
                    && !Objects.equals(lugarAnterior, request.idLugar())) {

                notificacionService.notificarInscritos(
                        id,
                        "Se ha modificado el lugar del evento: " + eventoExistente.getTitulo(),
                        Notificacion.tiponotificacion.CAMBIO
                );
            }
        }

        // Notificar cuando se cancela un evento
        if (estadoAnterior != Evento.estadoevento.CANCELADO
                && request.estado() == Evento.estadoevento.CANCELADO) {

            notificacionService.notificarInscritos(
                    id,
                    "Se ha cancelado el evento: " + eventoExistente.getTitulo(),
                    Notificacion.tiponotificacion.CANCELACION
            );
        }

        return eventoMapper.aResponse(guardado);
    }

    // 9. CAMBIAR ESTADO DE UN EVENTO (BORRADOR, PUBLICADO, CANCELADO)
    @Override
    @Transactional
    public EventoResponse cambiarEstado(Integer id, String nuevoEstado) {

        Evento evento = eventoRepository.findById(id).orElse(null);

        if (evento == null) {
            throw new RecursoNoEncontradoException("No existe el evento con ID: " + id);
        }

        String estadoAnterior = (evento.getEstado() != null) ? evento.getEstado().name() : null;
        evento.setEstado(Evento.estadoevento.valueOf(nuevoEstado.toUpperCase()));

        Evento guardado = eventoRepository.save(evento);

        // Registro automático en el historial de auditoría CambioEvento
        cambioEventoService.registrarCambio(id, "estado", estadoAnterior, nuevoEstado);

        EventoResponse dto = eventoMapper.aResponse(guardado);
        return dto;
    }

    // 11. ELIMINAR EVENTO POR ID
    @Override
    @Transactional
    public void eliminar(Integer id) {

        boolean existe = eventoRepository.existsById(id);

        if (!existe) {
            throw new RuntimeException("No se puede eliminar. No existe el evento con ID: " + id);
        }

        eventoRepository.deleteById(id);
    }

    @Override
    @Scheduled(fixedRate = 60000)
    @Transactional
    public void finalizarEventos() {

        List<Evento> eventos = eventoRepository.findAll();

        LocalDateTime ahora = LocalDateTime.now();

        for (Evento evento : eventos) {

            if (evento.getEstado() == Evento.estadoevento.PUBLICADO
                    && evento.getFechafin().isBefore(ahora)) {

                evento.setEstado(Evento.estadoevento.FINALIZADO);
            }
        }
    }

}