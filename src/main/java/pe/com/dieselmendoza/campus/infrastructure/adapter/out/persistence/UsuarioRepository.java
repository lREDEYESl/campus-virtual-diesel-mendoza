package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends Repository<Usuario, Long> {

    Usuario save(Usuario usuario);

    Optional<Usuario> findById(Long id);

    @Query("select u from Usuario u where lower(u.correo) = lower(:correo)")
    Optional<Usuario> findByCorreo(@Param("correo") String correo);

    @Query("select u from Usuario u where upper(u.dni) = upper(:dni)")
    Optional<Usuario> findByDni(@Param("dni") String dni);

    @Query("select distinct u from Usuario u left join fetch u.roles where lower(u.correo) = lower(:correo)")
    Optional<Usuario> findConRolesByCorreo(@Param("correo") String correo);

    @Query("select distinct u from Usuario u left join fetch u.roles where u.id = :id")
    Optional<Usuario> findConRolesById(@Param("id") Long id);

    @Query("select distinct u from Usuario u left join fetch u.roles order by u.nombreCompleto")
    List<Usuario> listarConRoles();

    @Query("select count(u) from Usuario u where u.activo = true")
    long contarActivos();
}
