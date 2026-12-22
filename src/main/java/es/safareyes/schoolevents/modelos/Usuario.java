package es.safareyes.schoolevents.modelos;

import jakarta.persistence.*;
import lombok.*;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Date;
import java.util.List;

@Entity
@Table(name = "usuario")

@Getter @Setter
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
@ToString

public class Usuario implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @Column (name = "nombre", nullable = false)
    private String nombre;

    @Column (name = "apellido1", nullable = false)
    private String apellido1;

    @Column (name = "apellido2")
    private String apellido2;

    @Column (name = "email", unique = true, nullable = false)
    private String email;

    @Column (name = "username", unique = true, nullable = false)
    private String username;

    @Column (name = "password", nullable = false)
    private String password;

    @Column (name = "fechanac")
    private LocalDate fechanac;

    @Column (name = "fechains")
    private LocalDateTime fechains;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of();
    }

    @Override
    public boolean isAccountNonExpired() {
        return UserDetails.super.isAccountNonExpired();
    }

    @Override
    public boolean isAccountNonLocked() {
        return UserDetails.super.isAccountNonLocked();
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return UserDetails.super.isCredentialsNonExpired();
    }

    @Override
    public boolean isEnabled() {
        return UserDetails.super.isEnabled();
    }

    @Column(name = "modo_oscuro", nullable = false)
    private boolean modoOscuro = false;

    public enum Rol{ESTUDIANTE, ORGANIZADOR , ADMINISTRADOR};
    @Enumerated(EnumType.ORDINAL)
    @Column(name = "rol")
    private Usuario.Rol rol;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "curso_id") //esta es la columna que une
    private Curso curso; //establecer relacion con otra tabla

}
