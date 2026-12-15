package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.RecursoNoEncontradoException;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.AulaVista;
import pe.com.dieselmendoza.campus.domain.model.AvanceCurso;
import pe.com.dieselmendoza.campus.domain.model.ContenidoAula;
import pe.com.dieselmendoza.campus.domain.model.LeccionAula;
import pe.com.dieselmendoza.campus.domain.model.ModuloAula;
import pe.com.dieselmendoza.campus.domain.model.PortadaCurso;
import pe.com.dieselmendoza.campus.domain.model.RecursoAula;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.port.out.AlmacenArchivosPort;
import pe.com.dieselmendoza.campus.domain.port.out.AulaVirtualPort;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.SqlDialecto;

import java.nio.file.Path;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AulaVirtualPersistenceAdapter implements AulaVirtualPort {

    private static final Pattern YOUTUBE = Pattern.compile("(?:v=|youtu\\.be/|embed/|shorts/)([A-Za-z0-9_-]{6,})");

    private final JdbcTemplate jdbc;
    private final AlmacenArchivosPort almacenamiento;
    private final ProgresoCursoJdbc progreso;

    public AulaVirtualPersistenceAdapter(JdbcTemplate jdbc, AlmacenArchivosPort almacenamiento, ProgresoCursoJdbc progreso) {
        this.jdbc = jdbc;
        this.almacenamiento = almacenamiento;
        this.progreso = progreso;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> misCursos(Actor actor) {
        List<Map<String, Object>> cursos = jdbc.query("""
                SELECT c.id AS id, c.codigo AS codigo, c.nombre AS nombre, c.descripcion AS descripcion,
                       c.estado AS estado, c.nivel AS nivel, c.imagen_portada AS portada,
                       u.nombre_completo AS instructor,
                       (SELECT COUNT(*) FROM lecciones l JOIN modulos m ON m.id = l.modulo_id
                         WHERE m.curso_id = c.id AND l.activo = TRUE) AS lecciones
                FROM inscripciones i
                JOIN cursos c ON c.id = i.curso_id
                JOIN usuarios u ON u.id = c.instructor_id
                WHERE i.usuario_id = ? AND i.estado = 'ACTIVA' AND c.estado = 'PUBLICADO'
                ORDER BY c.codigo
                """, (rs, row) -> {
            Map<String, Object> curso = new LinkedHashMap<>();
            curso.put("id", rs.getLong("id"));
            curso.put("codigo", rs.getString("codigo"));
            curso.put("nombre", rs.getString("nombre"));
            curso.put("descripcion", rs.getString("descripcion"));
            curso.put("estado", rs.getString("estado"));
            curso.put("nivel", rs.getString("nivel"));
            curso.put("instructor", rs.getString("instructor"));
            curso.put("lecciones", rs.getInt("lecciones"));
            String portada = rs.getString("portada");
            curso.put("imagenPortada", portada == null || portada.isBlank()
                    ? PortadaCurso.porDefecto(rs.getString("codigo"), rs.getString("nombre")) : portada);
            return curso;
        }, actor.getUsuarioId());
        for (Map<String, Object> curso : cursos) {
            AvanceCurso avance = progreso.de(actor.getUsuarioId(), (Long) curso.get("id"));
            curso.put("avance", avance.porcentaje());
            curso.put("progreso", avance);
        }
        return cursos;
    }

    @Transactional(readOnly = true)
    public AulaVista abrir(Actor actor, long cursoId, Long leccionId) {
        CursoAula curso = curso(cursoId);
        if (curso == null) {
            return null;
        }
        boolean staff = curso.instructorId() == actor.getUsuarioId();
        Long inscripcionId = inscripcionActiva(cursoId, actor.getUsuarioId());
        if (!staff && (inscripcionId == null || !"PUBLICADO".equals(curso.estado()))) {
            throw new AccessDeniedException("No estás inscrito en este curso.");
        }
        List<ModuloAula> modulos = temario(cursoId, inscripcionId);
        LeccionAula leccion = elegir(modulos, leccionId);
        AvanceCurso avance = inscripcionId == null ? AvanceCurso.vacio() : progreso.de(actor.getUsuarioId(), cursoId);
        return new AulaVista(curso.id(), curso.codigo(), curso.nombre(), curso.estado(), avance.porcentaje(), avance, modulos, leccion);
    }

    @Transactional
    public long completar(Actor actor, long cursoId, long leccionId) {
        if (curso(cursoId) == null) {
            throw new RecursoNoEncontradoException("No encontramos el curso.");
        }
        Long inscripcionId = inscripcionActiva(cursoId, actor.getUsuarioId());
        if (inscripcionId == null) {
            throw new AccessDeniedException("Solo el participante inscrito puede marcar la lección.");
        }
        Integer pertenece = jdbc.queryForObject("""
                SELECT COUNT(*) FROM lecciones l
                JOIN modulos m ON m.id = l.modulo_id
                WHERE l.id = ? AND m.curso_id = ? AND l.activo = TRUE
                """, Integer.class, leccionId, cursoId);
        if (pertenece == null || pertenece == 0) {
            throw new ReglaNegocioException("La lección no pertenece a este curso.");
        }
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        Integer ya = jdbc.queryForObject(
                "SELECT COUNT(*) FROM progreso_lecciones WHERE inscripcion_id = ? AND leccion_id = ?",
                Integer.class, inscripcionId, leccionId);
        if (ya != null && ya > 0) {
            jdbc.update("""
                    UPDATE progreso_lecciones
                    SET completada = TRUE, porcentaje = 100, completada_en = COALESCE(completada_en, ?), actualizado_en = ?
                    WHERE inscripcion_id = ? AND leccion_id = ?
                    """, ahora, ahora, inscripcionId, leccionId);
        } else {
            jdbc.update("""
                    INSERT INTO progreso_lecciones (inscripcion_id, leccion_id, completada, porcentaje, completada_en, actualizado_en)
                    VALUES (?, ?, TRUE, 100, ?, ?)
                    """, inscripcionId, leccionId, ahora, ahora);
        }
        progreso.recalcular(actor.getUsuarioId(), cursoId);
        Long siguiente = jdbc.query("""
                SELECT l.id AS id
                FROM lecciones l
                JOIN modulos m ON m.id = l.modulo_id
                WHERE m.curso_id = ? AND l.activo = TRUE
                  AND NOT EXISTS (
                      SELECT 1 FROM progreso_lecciones p
                      WHERE p.inscripcion_id = ? AND p.leccion_id = l.id AND p.completada = TRUE
                  )
                ORDER BY m.orden, l.orden
                """ + SqlDialecto.limite(1), rs -> rs.next() ? rs.getLong("id") : null, cursoId, inscripcionId);
        return siguiente == null ? leccionId : siguiente;
    }

    @Transactional(readOnly = true)
    public RecursoAula resolverArchivo(Actor actor, long contenidoId) {
        RecursoFila fila = jdbc.query("""
                SELECT ct.titulo AS titulo, ct.tipo AS tipo, ct.ruta_archivo AS ruta, ct.descripcion AS descripcion,
                       c.id AS curso_id, c.estado AS estado, c.codigo AS codigo, c.nombre AS curso,
                       c.instructor_id AS instructor_id
                FROM contenidos ct
                JOIN lecciones l ON l.id = ct.leccion_id
                JOIN modulos m ON m.id = l.modulo_id
                JOIN cursos c ON c.id = m.curso_id
                WHERE ct.id = ?
                """, rs -> {
            if (!rs.next()) {
                return null;
            }
            return new RecursoFila(
                    rs.getString("titulo"),
                    rs.getString("tipo"),
                    rs.getString("ruta"),
                    rs.getString("descripcion"),
                    rs.getLong("curso_id"),
                    rs.getString("estado"),
                    rs.getString("codigo"),
                    rs.getString("curso"),
                    rs.getLong("instructor_id"));
        }, contenidoId);
        if (fila == null) {
            return null;
        }
        boolean staff = fila.instructorId() == actor.getUsuarioId();
        Long inscripcion = inscripcionActiva(fila.cursoId(), actor.getUsuarioId());
        if (!staff && (inscripcion == null || !"PUBLICADO".equals(fila.estado()))) {
            throw new AccessDeniedException("No puedes abrir este recurso.");
        }
        Path archivo = almacenamiento.resolver(fila.ruta());
        return new RecursoAula(fila.titulo(), fila.tipo(), fila.descripcion(), fila.codigo(), fila.curso(), archivo);
    }

    private CursoAula curso(long cursoId) {
        return jdbc.query("""
                SELECT id, codigo, nombre, estado, instructor_id FROM cursos WHERE id = ?
                """, rs -> rs.next()
                ? new CursoAula(rs.getLong("id"), rs.getString("codigo"), rs.getString("nombre"), rs.getString("estado"), rs.getLong("instructor_id"))
                : null, cursoId);
    }

    private Long inscripcionActiva(long cursoId, long usuarioId) {
        return jdbc.query("""
                SELECT id FROM inscripciones WHERE curso_id = ? AND usuario_id = ? AND estado = 'ACTIVA'
                """, rs -> rs.next() ? rs.getLong("id") : null, cursoId, usuarioId);
    }

    private List<ModuloAula> temario(long cursoId, Long inscripcionId) {
        List<ModuloAula> modulos = new ArrayList<>();
        List<long[]> pares = jdbc.query("""
                SELECT id, titulo, orden FROM modulos WHERE curso_id = ? AND activo = TRUE ORDER BY orden
                """, (rs, row) -> new long[]{rs.getLong("id"), rs.getInt("orden")}, cursoId);
        List<String> titulos = jdbc.query(
                "SELECT titulo FROM modulos WHERE curso_id = ? AND activo = TRUE ORDER BY orden",
                (rs, row) -> rs.getString("titulo"), cursoId);
        for (int i = 0; i < pares.size(); i++) {
            long moduloId = pares.get(i)[0];
            List<LeccionAula> lecciones = jdbc.query("""
                    SELECT l.id AS id, l.titulo AS titulo, l.orden AS orden, l.contenido_teorico AS teoria,
                           COALESCE(p.completada, FALSE) AS completada
                    FROM lecciones l
                    LEFT JOIN progreso_lecciones p ON p.leccion_id = l.id AND p.inscripcion_id = ?
                    WHERE l.modulo_id = ? AND l.activo = TRUE
                    ORDER BY l.orden
                    """, (rs, row) -> new LeccionAula(
                    rs.getLong("id"),
                    rs.getString("titulo"),
                    rs.getInt("orden"),
                    rs.getBoolean("completada"),
                    rs.getString("teoria"),
                    List.of()), inscripcionId == null ? -1L : inscripcionId, moduloId);
            List<LeccionAula> conContenido = new ArrayList<>();
            for (LeccionAula leccion : lecciones) {
                conContenido.add(new LeccionAula(
                        leccion.id(), leccion.titulo(), leccion.orden(), leccion.completada(), leccion.contenidoTeorico(), contenidos(leccion.id())));
            }
            modulos.add(new ModuloAula(moduloId, titulos.get(i), conContenido));
        }
        return modulos;
    }

    private List<ContenidoAula> contenidos(long leccionId) {
        return jdbc.query("""
                SELECT id, titulo, tipo, descripcion, descripcion_recurso, enlace_externo, ruta_archivo,
                       nombre_archivo_original, tamanio_bytes
                FROM contenidos WHERE leccion_id = ? ORDER BY orden
                """, (rs, row) -> {
            String enlace = rs.getString("enlace_externo");
            String tipo = rs.getString("tipo");
            String ruta = rs.getString("ruta_archivo");
            long contenidoId = rs.getLong("id");
            long bytes = rs.getLong("tamanio_bytes");
            boolean sinPeso = rs.wasNull();
            String nombre = rs.getString("nombre_archivo_original");
            return new ContenidoAula(
                    contenidoId,
                    rs.getString("titulo"),
                    tipo,
                    rs.getString("descripcion_recurso") == null ? rs.getString("descripcion") : rs.getString("descripcion_recurso"),
                    enlace,
                    embed(enlace),
                    ruta != null,
                    ruta == null ? null : "/api/aula/archivos/" + contenidoId,
                    nombre,
                    sinPeso ? null : bytes);
        }, leccionId);
    }

    private LeccionAula elegir(List<ModuloAula> modulos, Long leccionId) {
        LeccionAula primera = null;
        LeccionAula pendiente = null;
        for (ModuloAula modulo : modulos) {
            for (LeccionAula leccion : modulo.lecciones()) {
                if (primera == null) {
                    primera = leccion;
                }
                if (leccionId != null && leccion.id() == leccionId) {
                    return leccion;
                }
                if (pendiente == null && !leccion.completada()) {
                    pendiente = leccion;
                }
            }
        }
        return pendiente != null ? pendiente : primera;
    }

    static String embed(String enlace) {
        if (enlace == null) {
            return null;
        }
        Matcher matcher = YOUTUBE.matcher(enlace);
        return matcher.find() ? "https://www.youtube.com/embed/" + matcher.group(1) : null;
    }

    private record CursoAula(long id, String codigo, String nombre, String estado, long instructorId) {
    }

    private record RecursoFila(
            String titulo, String tipo, String ruta, String descripcion,
            long cursoId, String estado, String codigo, String curso, long instructorId) {
    }

}
