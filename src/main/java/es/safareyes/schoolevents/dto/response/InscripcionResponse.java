package es.safareyes.schoolevents.dto.response;

import es.safareyes.schoolevents.modelos.Inscripcion.estadoinscripcion;
import java.time.LocalDateTime;

public record InscripcionResponse(
        Integer id,
        Integer idEvento,
        estadoinscripcion estado,
        LocalDateTime fecha,
        String tituloEvento,
        String nombreUsuario
) {}