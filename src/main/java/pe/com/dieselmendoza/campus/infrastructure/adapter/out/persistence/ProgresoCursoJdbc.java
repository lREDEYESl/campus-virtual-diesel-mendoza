package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import pe.com.dieselmendoza.campus.domain.model.AvanceCurso;

import java.util.List;

/**
 * Lee el avance real de un participante (lecciones completadas + evaluaciones publicadas aprobadas)
 * y mantiene al día inscripciones.avance_porcentaje, que usan los reportes.
 */
@Component
public class ProgresoCursoJdbc {

    private final JdbcTemplate jdbc;

    public ProgresoCursoJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public AvanceCurso de(long usuarioId, long cursoId) {
        int totalLecciones = contar("""
                SELECT COUNT(*) FROM lecciones l
                JOIN modulos m ON m.id = l.modulo_id
                WHERE m.curso_id = ? AND l.activo = TRUE AND m.activo = TRUE
                """, cursoId);
        int completadas = contar("""
                SELECT COUNT(*) FROM progreso_lecciones p
                JOIN inscripciones i ON i.id = p.inscripcion_id
                JOIN lecciones l ON l.id = p.leccion_id
                JOIN modulos m ON m.id = l.modulo_id
                WHERE i.usuario_id = ? AND i.curso_id = ? AND i.estado = 'ACTIVA'
                  AND p.completada = TRUE AND m.curso_id = i.curso_id
                  AND l.activo = TRUE AND m.activo = TRUE
                """, usuarioId, cursoId);
        int totalEvaluaciones = contar(
                "SELECT COUNT(*) FROM evaluaciones WHERE curso_id = ? AND estado = 'PUBLICADA'", cursoId);
        int aprobadas = totalEvaluaciones == 0 ? 0 : contar("""
                SELECT COUNT(*) FROM evaluaciones e
                WHERE e.curso_id = ? AND e.estado = 'PUBLICADA'
                  AND EXISTS (
                      SELECT 1 FROM intentos_examen ie
                      WHERE ie.evaluacion_id = e.id AND ie.usuario_id = ?
                        AND ie.estado = 'APROBADO' AND ie.nota_final >= e.nota_minima
                  )
                """, cursoId, usuarioId);
        return AvanceCurso.de(completadas, totalLecciones, aprobadas, totalEvaluaciones);
    }

    /** Recalcula y guarda el avance de un participante en un curso. */
    public AvanceCurso recalcular(long usuarioId, long cursoId) {
        AvanceCurso avance = de(usuarioId, cursoId);
        jdbc.update("UPDATE inscripciones SET avance_porcentaje = ? WHERE usuario_id = ? AND curso_id = ?",
                avance.porcentaje(), usuarioId, cursoId);
        return avance;
    }

    /** Recalcula a todos los inscritos: se usa cuando cambia el temario o las evaluaciones publicadas. */
    public void recalcularCurso(long cursoId) {
        List<Long> inscritos = jdbc.query(
                "SELECT usuario_id FROM inscripciones WHERE curso_id = ?", (rs, row) -> rs.getLong(1), cursoId);
        for (Long usuarioId : inscritos) {
            recalcular(usuarioId, cursoId);
        }
    }

    private int contar(String sql, Object... args) {
        Integer total = jdbc.queryForObject(sql, Integer.class, args);
        return total == null ? 0 : total;
    }
}
