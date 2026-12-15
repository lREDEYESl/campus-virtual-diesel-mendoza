package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pe.com.dieselmendoza.campus.domain.port.out.ReportesPort;

import java.util.LinkedHashMap;
import java.util.Map;

@Repository
public class ReportesPersistenceAdapter implements ReportesPort {

    private final JdbcTemplate jdbc;

    public ReportesPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<String, Object> reporteGeneral() {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("usuariosActivos", contar("SELECT COUNT(*) FROM usuarios WHERE activo = TRUE"));
        cuerpo.put("cursosPublicados", contar("SELECT COUNT(*) FROM cursos WHERE estado = 'PUBLICADO'"));
        cuerpo.put("inscripcionesActivas", contar("SELECT COUNT(*) FROM inscripciones WHERE estado = 'ACTIVA'"));
        cuerpo.put("constanciasVigentes", contar("SELECT COUNT(*) FROM constancias WHERE vence_en IS NULL OR vence_en > CURRENT_TIMESTAMP"));
        cuerpo.put("constanciasVencidas", contar("SELECT COUNT(*) FROM constancias WHERE vence_en IS NOT NULL AND vence_en <= CURRENT_TIMESTAMP"));
        cuerpo.put("competencias", jdbc.query("""
                SELECT u.nombre_completo AS tecnico, comp.nombre AS competencia, c.codigo AS curso,
                       CASE WHEN co.vence_en IS NULL OR co.vence_en > CURRENT_TIMESTAMP THEN 'VIGENTE' ELSE 'VENCIDA' END AS estado
                FROM constancias co
                JOIN usuarios u ON u.id = co.usuario_id
                JOIN cursos c ON c.id = co.curso_id
                JOIN cursos_competencias cc ON cc.curso_id = c.id
                JOIN competencias comp ON comp.id = cc.competencia_id
                ORDER BY u.nombre_completo, comp.nombre
                """, (rs, row) -> {
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("tecnico", rs.getString("tecnico"));
            fila.put("competencia", rs.getString("competencia"));
            fila.put("curso", rs.getString("curso"));
            fila.put("estado", rs.getString("estado"));
            return fila;
        }));
        return cuerpo;
    }

    private int contar(String sql) {
        Integer total = jdbc.queryForObject(sql, Integer.class);
        return total == null ? 0 : total;
    }
}
