package es.safareyes.schoolevents.servicios;

import es.safareyes.schoolevents.dto.request.LoginRequest;
import es.safareyes.schoolevents.dto.request.UsuarioRequest;
import es.safareyes.schoolevents.dto.response.TokenResponse;
import es.safareyes.schoolevents.dto.response.UsuarioResponse;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.util.List;

public interface UsuarioService extends UserDetailsService {

    List<UsuarioResponse> listarTodos();
    UsuarioResponse buscarPorId(Integer id);
    UsuarioResponse crear(UsuarioRequest request);
    UsuarioResponse actualizar(Integer id, UsuarioRequest request);
    void eliminar(Integer id);
    void registrarUsuario(UsuarioRequest request);
    UsuarioResponse actualizarModoOscuro(Integer id, boolean modoOscuro);


    TokenResponse login(LoginRequest request);
    UserDetails loadUserByUsername(@Nullable String subject);
}
