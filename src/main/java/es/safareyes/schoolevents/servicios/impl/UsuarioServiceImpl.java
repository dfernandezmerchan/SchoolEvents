package es.safareyes.schoolevents.servicios.impl;

import es.safareyes.schoolevents.Errores.RecursoNoEncontradoException;
import es.safareyes.schoolevents.Errores.ReglaNegocioException;
import es.safareyes.schoolevents.dto.request.LoginRequest;
import es.safareyes.schoolevents.dto.request.UsuarioRequest;
import es.safareyes.schoolevents.dto.response.TokenResponse;
import es.safareyes.schoolevents.dto.response.UsuarioResponse;
import es.safareyes.schoolevents.mapper.UsuarioMapper;
import es.safareyes.schoolevents.modelos.Curso;
import es.safareyes.schoolevents.modelos.Usuario;
import es.safareyes.schoolevents.repositorios.ICursoRepository;
import es.safareyes.schoolevents.repositorios.IUsuarioRepository;
import es.safareyes.schoolevents.security.JWTService;
import es.safareyes.schoolevents.servicios.UsuarioService;
import jakarta.validation.Valid;
import lombok.AllArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@AllArgsConstructor
public class UsuarioServiceImpl implements UsuarioService {

    private final PasswordEncoder passwordEncoder;
    private IUsuarioRepository usuarioRepository;
    private ICursoRepository cursoRepository;
    private UsuarioMapper usuarioMapper;
    private JWTService jwtService;

    //REGISTRAR USUARIO
    public void registrarUsuario(@Valid @RequestBody UsuarioRequest request){

        if(usuarioRepository.existsByUsernameEqualsIgnoreCase(request.username())) {
            throw new ReglaNegocioException("Ya hay un usuario con ese nombre");
        }

        Usuario nuevoUsuario = usuarioMapper.aEntidad(request);

        // Codificamos la contraseña
        nuevoUsuario.setPassword(passwordEncoder.encode(request.password()));

        // Asignamos el rol de estudiante
        nuevoUsuario.setRol(Usuario.Rol.ESTUDIANTE);

        // Asignamos la fecha de inscripción
        nuevoUsuario.setFechains(LocalDateTime.now());

        // Buscamos y asignamos el curso
        if (request.idCurso() != null) {

            Curso cursoEncontrado = cursoRepository.findById(request.idCurso()).orElse(null);

            if (cursoEncontrado == null) {
                throw new RecursoNoEncontradoException(
                        "No existe el curso con ID: " + request.idCurso());
            }

            nuevoUsuario.setCurso(cursoEncontrado);
        }

        usuarioRepository.save(nuevoUsuario);

        usuarioRepository.save(nuevoUsuario);

    }

    //login
    public TokenResponse login(LoginRequest request){

        Usuario usuario = usuarioRepository.findUsuarioByUsernameEqualsIgnoreCase(request.username());

        if(usuario != null){
            //comprobar que las contraseñas coinciden
            if(passwordEncoder.matches(request.password(), usuario.getPassword())){

                String token = jwtService.generar(usuario);

                return new TokenResponse(token);

            } else{
                return new TokenResponse("Las contraseñas no coinciden");
            }

        }

        return new TokenResponse("No se ha podido generar el Token");

    }



    // 1. LISTAR TODOS
    @Override
    @Transactional(readOnly = true)
    public List<UsuarioResponse> listarTodos() {

        List<Usuario> listaEntidades = usuarioRepository.findAll();
        List<UsuarioResponse> listaRespuestas = new ArrayList<>();

        for (Usuario usuario : listaEntidades) {
            UsuarioResponse dto = usuarioMapper.aResponse(usuario);
            listaRespuestas.add(dto);
        }

        return listaRespuestas;
    }

    // 2. BUSCAR POR ID
    @Override
    @Transactional(readOnly = true)
    public UsuarioResponse buscarPorId(Integer id) {

        Usuario usuario = usuarioRepository.findById(id).orElse(null);


        if (usuario == null) {
            throw new RecursoNoEncontradoException("No existe ningún usuario con ID: " + id);
        }

        UsuarioResponse dto = usuarioMapper.aResponse(usuario);
        return dto;
    }

    // 3. CREAR USUARIO
    @Override
    @Transactional
    public UsuarioResponse crear(UsuarioRequest request) {

        // DTO -> Entidad
        Usuario nuevoUsuario = usuarioMapper.aEntidad(request);

        if (request.rol() == null) {
            nuevoUsuario.setRol(Usuario.Rol.ESTUDIANTE);
        }

        // Si la petición viene con idCurso, buscamos la entidad Curso en PostgreSQL
        if (request.idCurso() != null) {
            Curso cursoEncontrado = cursoRepository.findById(request.idCurso()).orElse(null);

            if (cursoEncontrado == null) {
                throw new RecursoNoEncontradoException("No existe el curso con el ID: " + request.idCurso());
            }

            nuevoUsuario.setCurso(cursoEncontrado);
        }

        // Guardamos en la base de datos
        Usuario guardado = usuarioRepository.save(nuevoUsuario);

        // Entidad -> DTO de respuesta
        UsuarioResponse dto = usuarioMapper.aResponse(guardado);
        return dto;
    }

    // 4. ACTUALIZAR USUARIO
    @Override
    @Transactional
    public UsuarioResponse actualizar(Integer id, UsuarioRequest request) {

        // Buscamos si el usuario a modificar existe
        Usuario usuarioExistente = usuarioRepository.findById(id).orElse(null);

        if (usuarioExistente == null) {
            throw new RecursoNoEncontradoException("No se puede actualizar. No existe el usuario con ID: " + id);
        }

        // Actualizamos los campos directos coincidiendo con UsuarioRequest
        usuarioExistente.setNombre(request.nombre());
        usuarioExistente.setApellido1(request.apellido1());
        usuarioExistente.setApellido2(request.apellido2());
        usuarioExistente.setEmail(request.email());
        usuarioExistente.setUsername(request.username());
        usuarioExistente.setPassword(request.password());
        usuarioExistente.setFechanac(request.fechanac());

        // Actualizamos la relación con el Curso
        if (request.idCurso() != null) {
            Curso cursoEncontrado = cursoRepository.findById(request.idCurso()).orElse(null);

            if (cursoEncontrado == null) {
                throw new RecursoNoEncontradoException("No existe el curso con el ID: " + request.idCurso());
            }

            usuarioExistente.setCurso(cursoEncontrado);
        } else {
            // Si viene null, desvinculamos el curso del usuario
            usuarioExistente.setCurso(null);
        }

        // Guardamos los cambios
        Usuario actualizado = usuarioRepository.save(usuarioExistente);

        // Entidad -> DTO de respuesta
        UsuarioResponse dto = usuarioMapper.aResponse(actualizado);
        return dto;
    }

    // 5. ELIMINAR USUARIO
    @Override
    @Transactional
    public void eliminar(Integer id) {

        boolean existe = usuarioRepository.existsById(id);

        if (!existe) {
            throw new RecursoNoEncontradoException("No se puede eliminar. No existe el usuario con ID: " + id);
        }

        usuarioRepository.deleteById(id);
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return usuarioRepository.findUsuarioByUsernameEqualsIgnoreCase(username);
    }

    // ACTUALIZAR PREFERENCIA DE MODO OSCURO
    @Override
    @Transactional
    public UsuarioResponse actualizarModoOscuro(Integer id, boolean modoOscuro) {

        Usuario usuario = usuarioRepository.findById(id).orElse(null);

        if (usuario == null) {
            throw new RecursoNoEncontradoException(
                    "No existe ningún usuario con ID: " + id);
        }

        usuario.setModoOscuro(modoOscuro);

        Usuario actualizado = usuarioRepository.save(usuario);

        return usuarioMapper.aResponse(actualizado);
    }
}