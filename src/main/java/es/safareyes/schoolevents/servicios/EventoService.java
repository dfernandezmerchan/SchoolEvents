package es.safareyes.schoolevents.servicios;

import es.safareyes.schoolevents.dto.request.EventoRequest;
import es.safareyes.schoolevents.dto.response.EventoResponse;
import es.safareyes.schoolevents.modelos.Evento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;

public interface EventoService {

    // 1. Consultas y lecturas
    Page<EventoResponse> listarTodas(Pageable pageable);
    EventoResponse buscarPorId(Integer id);

    Page<EventoResponse> listarConFiltros(Integer categoria, Evento.estadoevento estado, Pageable pageable);

    List<EventoResponse> buscarPorTitulo(String titulo);
    List<EventoResponse> buscarEntreFechas(LocalDateTime desde, LocalDateTime hasta);

    // 2. (Rutas 1 a 6 y 11)
    List<EventoResponse> listarPorMesYAnio(int mes, int anio);
    EventoResponse crear(EventoRequest request);
    EventoResponse actualizar(Integer id, EventoRequest request);
    EventoResponse cambiarEstado(Integer id, String nuevoEstado);
    void eliminar(Integer id);

    void finalizarEventos();

}