package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import pe.com.dieselmendoza.campus.domain.exception.AccesoDenegadoException;
import pe.com.dieselmendoza.campus.domain.exception.RecursoNoEncontradoException;
import pe.com.dieselmendoza.campus.domain.model.Actor;

@Component
public class CursoAcceso {

    private final JdbcTemplate jdbc;

    public CursoAcceso(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean esAdmin(Actor actor) {
        return actor.tieneRol("ROLE_ADMIN");
    }

    /** Solo el instructor titular del curso puede modificarlo. El administrador nunca edita cursos. */
    public long exigirEdicion(long cursoId, Actor actor) {
        Long instructor = instructorDe(cursoId);
        if (!actor.tieneRol("ROLE_INSTRUCTOR")) {
            throw new AccesoDenegadoException("Solo un instructor puede crear o modificar cursos.");
        }
        if (instructor != actor.getUsuarioId()) {
            throw new AccesoDenegadoException("Solo puedes editar los cursos que dictas.");
        }
        return instructor;
    }

    /** Lectura: el instructor ve sus cursos y el administrador ve todos (solo consulta). */
    public long exigirLectura(long cursoId, Actor actor) {
        Long instructor = instructorDe(cursoId);
        if (!esAdmin(actor) && instructor != actor.getUsuarioId()) {
            throw new AccesoDenegadoException("Solo puedes ver los cursos que dictas.");
        }
        return instructor;
    }

    private Long instructorDe(long cursoId) {
        Long instructor = jdbc.query("""
                SELECT instructor_id FROM cursos WHERE id = ?
                """, rs -> rs.next() ? rs.getLong("instructor_id") : null, cursoId);
        if (instructor == null) {
            throw new RecursoNoEncontradoException("No encontramos el curso.");
        }
        return instructor;
    }
}
