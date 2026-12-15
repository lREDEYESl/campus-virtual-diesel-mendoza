package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pe.com.dieselmendoza.campus.domain.model.AvanceCurso;
import pe.com.dieselmendoza.campus.domain.model.AvisoVista;
import pe.com.dieselmendoza.campus.domain.model.CursoVista;
import pe.com.dieselmendoza.campus.domain.model.EtiquetaRol;
import pe.com.dieselmendoza.campus.domain.model.PortadaCurso;
import pe.com.dieselmendoza.campus.domain.model.TableroVista;
import pe.com.dieselmendoza.campus.domain.port.out.TableroPort;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.SqlDialecto;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;

@Repository
public class TableroPersistenceAdapter implements TableroPort {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM HH:mm");

    private final JdbcTemplate jdbc;
    private final ProgresoCursoJdbc progreso;

    public TableroPersistenceAdapter(JdbcTemplate jdbc, ProgresoCursoJdbc progreso) {
        this.jdbc = jdbc;
        this.progreso = progreso;
    }

    public TableroVista armar(long usuarioId, String nombreCorto, String vista) {
        List<CursoVista> cursos = cursosDe(usuarioId);
        CursoVista principal = cursos.stream()
                .filter(curso -> curso.porcentaje() > 0 && curso.porcentaje() < 100)
                .max(Comparator.comparingInt(CursoVista::porcentaje))
                .orElse(cursos.isEmpty() ? null : cursos.get(0));
        List<CursoVista> otros = cursos.stream()
                .filter(curso -> principal == null || curso.id() != principal.id())
                .toList();
        List<EvaluacionPendiente> pendientes = evaluacionesPendientes(usuarioId);
        String detalle = pendientes.isEmpty() ? null : pendientes.get(0).titulo();
        return new TableroVista(
                "Bienvenido, " + EtiquetaRol.saludo(vista) + " " + nombreCorto,
                principal == null ? null : "/aula/cursos/" + principal.id(),
                contar("SELECT COUNT(*) FROM inscripciones WHERE usuario_id = ? AND estado = 'ACTIVA'", usuarioId),
                inscritosDesdeInicioDeMes(usuarioId),
                constanciasVigentes(usuarioId),
                avancePromedio(cursos),
                pendientes.size(),
                detalle,
                principal,
                otros,
                avisos(usuarioId));
    }

    private List<CursoVista> cursosDe(long usuarioId) {
        List<FilaCurso> filas = jdbc.query("""
                SELECT c.id AS curso_id,
                       c.codigo AS codigo,
                       c.nombre AS nombre,
                       c.descripcion AS descripcion,
                       c.nivel AS nivel,
                       c.imagen_portada AS portada,
                       inst.nombre_completo AS instructor,
                       m.orden AS modulo_orden,
                       l.orden AS leccion_orden,
                       l.titulo AS leccion,
                       COALESCE(l.duracion_estimada_min, 0) AS minutos,
                       COALESCE(p.porcentaje, 0) AS porcentaje,
                       COALESCE(p.completada, FALSE) AS completada,
                       ct.id AS contenido_id
                FROM inscripciones i
                JOIN cursos c ON c.id = i.curso_id
                JOIN usuarios inst ON inst.id = c.instructor_id
                JOIN modulos m ON m.curso_id = c.id
                JOIN lecciones l ON l.modulo_id = m.id
                LEFT JOIN progreso_lecciones p ON p.inscripcion_id = i.id AND p.leccion_id = l.id
                LEFT JOIN contenidos ct ON ct.leccion_id = l.id AND ct.tipo = 'PDF' AND ct.estado = 'PUBLICADO'
                WHERE i.usuario_id = ? AND i.estado = 'ACTIVA' AND c.estado = 'PUBLICADO'
                ORDER BY c.codigo, m.orden, l.orden
                """, (rs, row) -> new FilaCurso(
                rs.getLong("curso_id"),
                rs.getString("codigo"),
                rs.getString("nombre"),
                rs.getString("descripcion"),
                rs.getString("nivel"),
                rs.getString("instructor"),
                rs.getInt("modulo_orden"),
                rs.getInt("leccion_orden"),
                rs.getString("leccion"),
                rs.getInt("minutos"),
                rs.getInt("porcentaje"),
                rs.getBoolean("completada"),
                rs.getObject("contenido_id") == null ? null : rs.getLong("contenido_id"),
                rs.getString("portada")), usuarioId);

        LinkedHashMap<Long, List<FilaCurso>> grupos = new LinkedHashMap<>();
        for (FilaCurso fila : filas) {
            grupos.computeIfAbsent(fila.cursoId(), id -> new ArrayList<>()).add(fila);
        }
        List<CursoVista> cursos = new ArrayList<>();
        for (List<FilaCurso> grupo : grupos.values()) {
            FilaCurso base = grupo.get(0);
            FilaCurso actual = grupo.stream()
                    .filter(fila -> !fila.completada())
                    .max(Comparator.comparingInt(FilaCurso::modulo).thenComparingInt(FilaCurso::leccion))
                    .orElse(grupo.get(grupo.size() - 1));
            Long pdf = grupo.stream().map(FilaCurso::contenidoId).filter(Objects::nonNull).findFirst().orElse(null);
            AvanceCurso avance = progreso.de(usuarioId, base.cursoId());
            int porcentajeCurso = avance.porcentaje();
            int minutos = grupo.stream().filter(fila -> !fila.completada()).mapToInt(FilaCurso::minutos).sum();
            cursos.add(new CursoVista(
                    base.cursoId(),
                    base.codigo(),
                    base.nivel(),
                    base.nombre(),
                    base.descripcion(),
                    base.instructor(),
                    actual.tituloLeccion(),
                    porcentajeCurso,
                    minutos,
                    pdf,
                    !avance.completo(),
                    portadaDe(base.portada(), base.codigo(), base.nombre()),
                    avance));
        }
        return cursos;
    }

    private List<EvaluacionPendiente> evaluacionesPendientes(long usuarioId) {
        return jdbc.query("""
                SELECT e.titulo AS titulo, e.publicado_en AS publicado_en
                FROM evaluaciones e
                JOIN inscripciones i ON i.curso_id = e.curso_id
                WHERE i.usuario_id = ? AND i.estado = 'ACTIVA' AND e.estado = 'PUBLICADA'
                  AND NOT EXISTS (
                      SELECT 1 FROM intentos_examen ie
                      WHERE ie.evaluacion_id = e.id
                        AND ie.usuario_id = i.usuario_id
                        AND ie.estado = 'APROBADO' AND ie.nota_final >= e.nota_minima
                  )
                ORDER BY e.publicado_en
                """, (rs, row) -> new EvaluacionPendiente(rs.getString("titulo"), leer(rs.getTimestamp("publicado_en"))), usuarioId);
    }

    private long constanciasVigentes(long usuarioId) {
        return contar("""
                SELECT COUNT(*)
                FROM constancias co
                WHERE co.usuario_id = ?
                  AND (co.vence_en IS NULL OR co.vence_en > CURRENT_TIMESTAMP)
                """, usuarioId);
    }

    private static int avancePromedio(List<CursoVista> cursos) {
        return (int) Math.round(cursos.stream().mapToInt(CursoVista::porcentaje).average().orElse(0));
    }

    private List<AvisoVista> avisos(long usuarioId) {
        LocalDateTime ahora = LocalDateTime.now();
        return jdbc.query("""
                SELECT tipo, titulo, mensaje, creada_en
                FROM notificaciones
                WHERE usuario_id = ?
                ORDER BY creada_en DESC
                """ + SqlDialecto.limite(3), (rs, row) -> {
            String tipo = rs.getString("tipo");
            boolean accion = "CONSTANCIA_POR_VENCER".equals(tipo);
            return new AvisoVista(tipo, rs.getString("titulo"), rs.getString("mensaje"), relativo(leer(rs.getTimestamp("creada_en")), ahora), accion);
        }, usuarioId);
    }

    /** Inscripciones activas del mes en curso; el corte se calcula en Java para no depender del dialecto SQL. */
    private long inscritosDesdeInicioDeMes(long usuarioId) {
        LocalDateTime inicioDeMes = pe.com.dieselmendoza.campus.domain.model.RelojCampus.ahora()
                .toLocalDate().withDayOfMonth(1).atStartOfDay();
        Long total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM inscripciones WHERE usuario_id = ? AND estado = 'ACTIVA' AND inscrito_en >= ?",
                Long.class, usuarioId, Timestamp.valueOf(inicioDeMes));
        return total == null ? 0L : total;
    }

    private long contar(String sql, long usuarioId) {
        Long total = jdbc.queryForObject(sql, Long.class, usuarioId);
        return total == null ? 0L : total;
    }

    static String relativo(LocalDateTime momento, LocalDateTime ahora) {
        if (momento == null) {
            return "";
        }
        long minutos = Duration.between(momento, ahora).toMinutes();
        if (minutos >= 0 && minutos < 60) {
            long cantidad = Math.max(1, minutos);
            return "Hace " + cantidad + (cantidad == 1 ? " minuto" : " minutos");
        }
        if (momento.toLocalDate().equals(ahora.toLocalDate().minusDays(1))) {
            return "Ayer " + momento.format(HORA);
        }
        if (momento.toLocalDate().equals(ahora.toLocalDate())) {
            return "Hoy " + momento.format(HORA);
        }
        return momento.format(FECHA);
    }

    private static LocalDateTime leer(Timestamp marca) {
        return marca == null ? null : marca.toLocalDateTime();
    }

    private record FilaCurso(
            long cursoId,
            String codigo,
            String nombre,
            String descripcion,
            String nivel,
            String instructor,
            int modulo,
            int leccion,
            String tituloLeccion,
            int minutos,
            int porcentaje,
            boolean completada,
            Long contenidoId,
            String portada) {
    }

    private static String portadaDe(String guardada, String codigo, String nombre) {
        return guardada == null || guardada.isBlank() ? PortadaCurso.porDefecto(codigo, nombre) : guardada;
    }

    private record EvaluacionPendiente(String titulo, LocalDateTime publicadoEn) {
    }
}
