package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.PortadaCurso;
import pe.com.dieselmendoza.campus.domain.port.out.PanelAnaliticaPort;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Indicadores para los paneles de administración e instructor (solo lectura). */
@Service
public class PanelAnaliticaPersistenceAdapter implements PanelAnaliticaPort {

    private static final String[] MESES = {"ene", "feb", "mar", "abr", "may", "jun", "jul", "ago", "sep", "oct", "nov", "dic"};

    private final JdbcTemplate jdbc;

    public PanelAnaliticaPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> panelAdmin() {
        Map<String, Object> panel = new LinkedHashMap<>();
        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("usuariosActivos", contar("SELECT COUNT(*) FROM usuarios WHERE activo = TRUE"));
        kpis.put("cursosPublicados", contar("SELECT COUNT(*) FROM cursos WHERE estado = 'PUBLICADO'"));
        kpis.put("inscripcionesActivas", contar("SELECT COUNT(*) FROM inscripciones WHERE estado = 'ACTIVA'"));
        kpis.put("constanciasEmitidas", contar("SELECT COUNT(*) FROM constancias"));
        panel.put("kpis", kpis);

        panel.put("progresoPorArea", jdbc.query("""
                SELECT c.audiencia_objetivo AS area, COALESCE(AVG(i.avance_porcentaje), 0) AS promedio, COUNT(i.id) AS inscritos
                FROM cursos c
                LEFT JOIN inscripciones i ON i.curso_id = c.id AND i.estado = 'ACTIVA'
                WHERE c.estado = 'PUBLICADO'
                GROUP BY c.audiencia_objetivo
                ORDER BY c.audiencia_objetivo
                """, (rs, row) -> Map.<String, Object>of(
                "area", etiquetaArea(rs.getString("area")),
                "promedio", Math.round(rs.getDouble("promedio")),
                "inscritos", rs.getInt("inscritos"))));

        panel.put("usuariosPorRol", jdbc.query("""
                SELECT r.nombre AS rol, COUNT(ur.usuario_id) AS total
                FROM roles r
                LEFT JOIN usuarios_roles ur ON ur.rol_id = r.id
                GROUP BY r.id, r.nombre
                ORDER BY r.nombre
                """, (rs, row) -> Map.<String, Object>of("rol", rs.getString("rol"), "total", rs.getInt("total"))));

        panel.put("constanciasPorMes", constanciasPorMes());

        panel.put("cursosRecientes", jdbc.query("""
                SELECT c.id AS id, c.codigo AS codigo, c.nombre AS nombre, c.estado AS estado, c.nivel AS nivel,
                       c.imagen_portada AS portada, u.nombre_completo AS instructor,
                       (SELECT COUNT(*) FROM inscripciones i WHERE i.curso_id = c.id AND i.estado = 'ACTIVA') AS inscritos
                FROM cursos c JOIN usuarios u ON u.id = c.instructor_id
                ORDER BY c.actualizado_en DESC, c.id DESC
                """ + pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.SqlDialecto.limite(4),
                (rs, row) -> cursoTarjeta(rs)));
        return panel;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> panelInstructor(Actor actor, boolean admin) {
        long dueno = actor.getUsuarioId();
        int todos = admin ? 1 : 0;
        Map<String, Object> panel = new LinkedHashMap<>();
        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("cursos", contar("SELECT COUNT(*) FROM cursos WHERE ? = 1 OR instructor_id = ?", todos, dueno));
        kpis.put("publicados", contar("SELECT COUNT(*) FROM cursos WHERE estado = 'PUBLICADO' AND (? = 1 OR instructor_id = ?)", todos, dueno));
        kpis.put("borradores", contar("SELECT COUNT(*) FROM cursos WHERE estado = 'BORRADOR' AND (? = 1 OR instructor_id = ?)", todos, dueno));
        kpis.put("inscritos", contar("""
                SELECT COUNT(*) FROM inscripciones i JOIN cursos c ON c.id = i.curso_id
                WHERE i.estado = 'ACTIVA' AND (? = 1 OR c.instructor_id = ?)
                """, todos, dueno));
        long aprobados = contar("""
                SELECT COUNT(*) FROM intentos_examen ie
                JOIN evaluaciones e ON e.id = ie.evaluacion_id JOIN cursos c ON c.id = e.curso_id
                WHERE ie.estado = 'APROBADO' AND (? = 1 OR c.instructor_id = ?)
                """, todos, dueno);
        long evaluados = contar("""
                SELECT COUNT(*) FROM intentos_examen ie
                JOIN evaluaciones e ON e.id = ie.evaluacion_id JOIN cursos c ON c.id = e.curso_id
                WHERE ie.estado IN ('APROBADO', 'DESAPROBADO') AND (? = 1 OR c.instructor_id = ?)
                """, todos, dueno);
        kpis.put("tasaAprobacion", evaluados == 0 ? 0 : Math.round(aprobados * 100.0 / evaluados));
        panel.put("kpis", kpis);

        panel.put("inscripcionesPorCurso", jdbc.query("""
                SELECT c.codigo AS codigo, c.nombre AS nombre,
                       (SELECT COUNT(*) FROM inscripciones i WHERE i.curso_id = c.id AND i.estado = 'ACTIVA') AS inscritos,
                       (SELECT COUNT(*) FROM intentos_examen ie JOIN evaluaciones e ON e.id = ie.evaluacion_id
                         WHERE e.curso_id = c.id AND ie.estado = 'APROBADO') AS aprobados
                FROM cursos c
                WHERE ? = 1 OR c.instructor_id = ?
                ORDER BY c.codigo
                """, (rs, row) -> Map.<String, Object>of(
                "codigo", rs.getString("codigo"),
                "nombre", rs.getString("nombre"),
                "inscritos", rs.getInt("inscritos"),
                "aprobados", rs.getInt("aprobados")), todos, dueno));
        panel.put("cursosRecientes", jdbc.query("""
                SELECT c.id AS id, c.codigo AS codigo, c.nombre AS nombre, c.estado AS estado, c.nivel AS nivel,
                       c.imagen_portada AS portada, u.nombre_completo AS instructor,
                       (SELECT COUNT(*) FROM inscripciones i WHERE i.curso_id = c.id AND i.estado = 'ACTIVA') AS inscritos
                FROM cursos c JOIN usuarios u ON u.id = c.instructor_id
                WHERE ? = 1 OR c.instructor_id = ?
                ORDER BY c.actualizado_en DESC, c.id DESC
                """ + pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.SqlDialecto.limite(4),
                (rs, row) -> cursoTarjeta(rs), todos, dueno));
        return panel;
    }

    private List<Map<String, Object>> constanciasPorMes() {
        YearMonth actual = YearMonth.now();
        LocalDateTime desde = actual.minusMonths(5).atDay(1).atStartOfDay();
        Map<YearMonth, Integer> conteo = new LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            conteo.put(actual.minusMonths(i), 0);
        }
        jdbc.query("SELECT emitida_en FROM constancias WHERE emitida_en >= ?", rs -> {
            YearMonth mes = YearMonth.from(rs.getTimestamp(1).toLocalDateTime());
            conteo.computeIfPresent(mes, (k, v) -> v + 1);
        }, Timestamp.valueOf(desde));
        List<Map<String, Object>> serie = new ArrayList<>();
        conteo.forEach((mes, total) -> serie.add(Map.of(
                "mes", MESES[mes.getMonthValue() - 1] + " " + String.valueOf(mes.getYear()).substring(2),
                "total", total)));
        return serie;
    }

    private Map<String, Object> cursoTarjeta(java.sql.ResultSet rs) throws java.sql.SQLException {
        Map<String, Object> curso = new LinkedHashMap<>();
        curso.put("id", rs.getLong("id"));
        curso.put("codigo", rs.getString("codigo"));
        curso.put("nombre", rs.getString("nombre"));
        curso.put("estado", rs.getString("estado"));
        curso.put("nivel", rs.getString("nivel"));
        curso.put("instructor", rs.getString("instructor"));
        curso.put("inscritos", rs.getInt("inscritos"));
        String portada = rs.getString("portada");
        curso.put("imagenPortada", portada == null || portada.isBlank()
                ? PortadaCurso.porDefecto(rs.getString("codigo"), rs.getString("nombre")) : portada);
        return curso;
    }

    private static String etiquetaArea(String audiencia) {
        return switch (audiencia == null ? "" : audiencia.toUpperCase(Locale.ROOT)) {
            case "TECNICO" -> "Técnicos";
            case "RECEPCIONISTA" -> "Recepción";
            default -> "Todos";
        };
    }

    private long contar(String sql, Object... args) {
        Long total = jdbc.queryForObject(sql, Long.class, args);
        return total == null ? 0 : total;
    }
}
