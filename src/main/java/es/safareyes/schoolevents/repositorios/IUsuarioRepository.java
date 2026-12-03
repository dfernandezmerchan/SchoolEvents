package es.safareyes.schoolevents.repositorios;

import es.safareyes.schoolevents.modelos.Evento;
import es.safareyes.schoolevents.modelos.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface IUsuarioRepository extends JpaRepository<Usuario, Integer> {

    Boolean existsByUsernameEqualsIgnoreCase(String nombreusuario);
    Usuario findUsuarioByUsernameEqualsIgnoreCase(String username);

    List<Usuario> username(String username);
}
