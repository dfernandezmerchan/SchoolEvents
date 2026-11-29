package es.safareyes.schoolevents.dto.response.agendausuario;

import java.time.LocalDateTime;

public interface agendausuarioproyeccion {

    String getTitulo();

    LocalDateTime getFechaini();

    String getLugarNombre();

    String getNombreUsuario();
}
