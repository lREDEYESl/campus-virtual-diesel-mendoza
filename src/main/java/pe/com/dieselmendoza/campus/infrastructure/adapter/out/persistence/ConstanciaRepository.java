package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConstanciaRepository extends JpaRepository<Constancia, Long> {

    @Query("""
            select c from Constancia c
            join fetch c.usuario
            join fetch c.curso
            where c.codigoVerificacion = :codigo
            """)
    Optional<Constancia> buscarPorCodigo(@Param("codigo") String codigo);

    @Query("""
            select c from Constancia c
            join fetch c.usuario
            join fetch c.curso
            where c.usuario.id = :usuarioId and c.curso.id = :cursoId
            """)
    Optional<Constancia> buscarPorUsuarioYCurso(@Param("usuarioId") long usuarioId, @Param("cursoId") long cursoId);

    @Query("""
            select c from Constancia c
            join fetch c.usuario
            join fetch c.curso
            where c.usuario.id = :usuarioId
            order by c.fechaEmision desc
            """)
    List<Constancia> listarDeUsuario(@Param("usuarioId") long usuarioId);

    @Query("""
            select c from Constancia c
            join fetch c.usuario
            join fetch c.curso
            order by c.fechaEmision desc
            """)
    List<Constancia> listarTodas();

    boolean existsByCodigoVerificacion(String codigoVerificacion);
}
