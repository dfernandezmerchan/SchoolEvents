package es.safareyes.schoolevents.dto.response.agendausuario;


import java.time.LocalDateTime;

public record agendausuarioresponse(
        String titulo,
        LocalDateTime fechaini,
        String lugarNombre,
        String nombreUsuario
) {
}
