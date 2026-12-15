package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.AccesoDenegadoException;
import pe.com.dieselmendoza.campus.domain.exception.RecursoNoEncontradoException;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.model.NotaManual;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.RespuestaCorta;
import pe.com.dieselmendoza.campus.domain.model.RespuestaEntrada;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.AlmacenArchivosPort;
import pe.com.dieselmendoza.campus.domain.port.out.IntentoExamenPort;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.CursoAcceso;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.SqlDialecto;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

@Service
public class IntentoExamenPersistenceAdapter implements IntentoExamenPort {

    /**
     * Preguntas que califica el instructor: casos de estudio antiguos, guardados sin alternativas.
     * El resto de tipos se califica de forma automática. Requiere el alias {@code p} de preguntas.
     */
    private static final String MANUAL =
            " p.tipo IN ('CASO_ESTUDIO', 'RESPUESTA_LARGA') ";

    private final JdbcTemplate jdbc;
    private final CursoAcceso acceso;
    private final ProgresoCursoJdbc progreso;
    private final AuditoriaUseCase auditoria;
    private final AlmacenArchivosPort almacenamiento;

    public IntentoExamenPersistenceAdapter(
            JdbcTemplate jdbc,
            CursoAcceso acceso,
            ProgresoCursoJdbc progreso,
            AuditoriaUseCase auditoria,
            AlmacenArchivosPort almacenamiento) {
        this.jdbc = jdbc;
        this.acceso = acceso;
        this.progreso = progreso;
        this.auditoria = auditoria;
        this.almacenamiento = almacenamiento;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> deCurso(long cursoId, Actor actor) {
        exigirInscripcion(cursoId, actor.getUsuarioId());
        long alumno = actor.getUsuarioId();
        return jdbc.query("""
                SELECT e.id AS id, e.titulo AS titulo, e.nota_minima AS nota_minima,
                       e.tiempo_limite_minutos AS tiempo, e.maximo_intentos AS maximo, e.estado AS estado,
                       (SELECT COALESCE(SUM(p.puntaje), 0) FROM preguntas p WHERE p.evaluacion_id = e.id) AS total,
                       (SELECT COUNT(*) FROM intentos_examen ie WHERE ie.evaluacion_id = e.id AND ie.usuario_id = ? AND ie.estado <> 'EN_CURSO') AS usados,
                       (SELECT COUNT(*) FROM intentos_examen ie3 WHERE ie3.evaluacion_id = e.id AND ie3.usuario_id = ? AND ie3.estado = 'PENDIENTE_CALIFICACION_MANUAL') AS en_revision,
                       (SELECT MAX(ie4.nota_final) FROM intentos_examen ie4 WHERE ie4.evaluacion_id = e.id AND ie4.usuario_id = ?
                           AND ie4.estado = 'APROBADO' AND ie4.nota_final >= e.nota_minima) AS nota_aprobada,
                       (SELECT ie2.id FROM intentos_examen ie2 WHERE ie2.evaluacion_id = e.id AND ie2.usuario_id = ? AND ie2.estado = 'EN_CURSO' ORDER BY ie2.id DESC"""
                + SqlDialecto.limite(1) + """
                ) AS activo,
                       (SELECT COUNT(*) FROM solicitudes_intento s WHERE s.evaluacion_id = e.id AND s.usuario_id = ? AND s.estado = 'APROBADA') AS extras,
                       (SELECT s3.estado FROM solicitudes_intento s3 WHERE s3.evaluacion_id = e.id AND s3.usuario_id = ? ORDER BY s3.id DESC"""
                + SqlDialecto.limite(1) + """
                ) AS solicitud_estado,
                       (SELECT s4.respuesta_instructor FROM solicitudes_intento s4 WHERE s4.evaluacion_id = e.id AND s4.usuario_id = ? ORDER BY s4.id DESC"""
                + SqlDialecto.limite(1) + """
                ) AS solicitud_respuesta
                FROM evaluaciones e
                WHERE e.curso_id = ? AND e.estado = 'PUBLICADA'
                ORDER BY e.id
                """, (rs, row) -> {
            Map<String, Object> fila = new LinkedHashMap<>();
            int usados = rs.getInt("usados");
            int maximo = rs.getInt("maximo");
            int extras = rs.getInt("extras");
            int permitidos = maximo + extras;
            int restantes = Math.max(0, permitidos - usados);
            BigDecimal notaAprobada = rs.getBigDecimal("nota_aprobada");
            boolean enRevision = rs.getInt("en_revision") > 0;
            long activo = rs.getLong("activo");
            boolean sinActivo = rs.wasNull();
            String solicitudEstado = rs.getString("solicitud_estado");
            String solicitudRespuesta = rs.getString("solicitud_respuesta");
            fila.put("id", rs.getLong("id"));
            fila.put("titulo", rs.getString("titulo"));
            fila.put("notaMinima", rs.getBigDecimal("nota_minima"));
            fila.put("tiempoLimiteMin", rs.getInt("tiempo"));
            fila.put("maxIntentos", maximo);
            fila.put("intentosPermitidos", permitidos);
            fila.put("puntajeTotal", rs.getBigDecimal("total"));
            fila.put("intentosUsados", usados);
            fila.put("intentosRestantes", restantes);
            fila.put("intentoActivoId", sinActivo ? null : activo);
            fila.put("puedeIniciar", !enRevision && (restantes > 0 || !sinActivo));
            fila.put("aprobada", notaAprobada != null);
            fila.put("mejorNota", notaAprobada);
            boolean pendienteSolicitud = "PENDIENTE".equals(solicitudEstado);
            fila.put("puedeSolicitarIntentoExtra", notaAprobada == null && sinActivo && !enRevision && !pendienteSolicitud && usados >= permitidos);
            if (solicitudEstado != null) {
                Map<String, Object> solicitud = new LinkedHashMap<>();
                solicitud.put("estado", solicitudEstado);
                solicitud.put("respuestaInstructor", solicitudRespuesta);
                fila.put("solicitudActiva", solicitud);
            } else {
                fila.put("solicitudActiva", null);
            }
            String estado;
            String etiqueta;
            if (notaAprobada != null) {
                estado = "APROBADA";
                etiqueta = "Aprobada · Nota " + notaAprobada.stripTrailingZeros().toPlainString();
            } else if (enRevision) {
                estado = "EN_REVISION";
                etiqueta = "En revisión del instructor";
            } else if (usados > 0) {
                estado = "DESAPROBADA";
                etiqueta = "Desaprobada · Te " + (restantes == 1 ? "queda 1 intento" : "quedan " + restantes + " intentos");
            } else {
                estado = "PENDIENTE";
                etiqueta = "Pendiente";
            }
            fila.put("estado", estado);
            fila.put("etiqueta", etiqueta);
            return fila;
        }, alumno, alumno, alumno, alumno, alumno, alumno, alumno, cursoId);
    }

    @Transactional
    public Map<String, Object> iniciar(long evaluacionId, Actor actor) {
        EvalFila eval = exigirEvaluacion(evaluacionId);
        exigirInscripcion(eval.cursoId(), actor.getUsuarioId());
        if (!"PUBLICADO".equals(eval.cursoEstado()) || !"PUBLICADA".equals(eval.estado())) {
            throw new ReglaNegocioException("La evaluación no está publicada.");
        }
        Long activo = jdbc.query("""
                SELECT id FROM intentos_examen
                WHERE evaluacion_id = ? AND usuario_id = ? AND estado = 'EN_CURSO'
                ORDER BY id DESC""" + SqlDialecto.limite(1),
                rs -> rs.next() ? rs.getLong(1) : null, evaluacionId, actor.getUsuarioId());
        if (activo != null) {
            cerrarSiVencio(activo);
            String estado = estadoDe(activo);
            if ("EN_CURSO".equals(estado)) {
                return vista(activo, true);
            }
        }
        Integer usados = jdbc.queryForObject("""
                SELECT COUNT(*) FROM intentos_examen
                WHERE evaluacion_id = ? AND usuario_id = ? AND estado <> 'EN_CURSO'
                """, Integer.class, evaluacionId, actor.getUsuarioId());
        Integer enRevision = jdbc.queryForObject("""
                SELECT COUNT(*) FROM intentos_examen
                WHERE evaluacion_id = ? AND usuario_id = ? AND estado = 'PENDIENTE_CALIFICACION_MANUAL'
                """, Integer.class, evaluacionId, actor.getUsuarioId());
        if (enRevision != null && enRevision > 0) {
            throw new ReglaNegocioException("Tu intento anterior está en revisión del instructor.");
        }
        int permitidos = eval.maximo() + intentosExtra(evaluacionId, actor.getUsuarioId());
        if (usados != null && usados >= permitidos) {
            throw new ReglaNegocioException("Ya no te quedan intentos para esta evaluación.");
        }
        LocalDateTime ahora = RelojCampus.ahora();
        LocalDateTime limite = ahora.plusMinutes(eval.tiempo());
        int numero = (usados == null ? 0 : usados) + 1;
        long intentoId = insertar("""
                INSERT INTO intentos_examen (
                    evaluacion_id, usuario_id, numero_intento, estado, iniciado_en, limite_en
                ) VALUES (?, ?, ?, 'EN_CURSO', ?, ?)
                """, ps -> {
            ps.setLong(1, evaluacionId);
            ps.setLong(2, actor.getUsuarioId());
            ps.setInt(3, numero);
            ps.setTimestamp(4, Timestamp.valueOf(ahora));
            ps.setTimestamp(5, Timestamp.valueOf(limite));
        });
        return vista(intentoId, false);
    }

    @Transactional
    public Map<String, Object> solicitarIntento(long evaluacionId, String motivo, Actor actor) {
        EvalFila eval = exigirEvaluacion(evaluacionId);
        exigirInscripcion(eval.cursoId(), actor.getUsuarioId());
        long alumno = actor.getUsuarioId();
        if (cuentaEstado(evaluacionId, alumno, "EN_CURSO") > 0) {
            throw new ReglaNegocioException("Termina el intento en curso antes de solicitar otro.");
        }
        if (cuentaEstado(evaluacionId, alumno, "PENDIENTE_CALIFICACION_MANUAL") > 0) {
            throw new ReglaNegocioException("Tu intento anterior está en revisión del instructor.");
        }
        if (intentosCerrados(evaluacionId, alumno) < eval.maximo() + intentosExtra(evaluacionId, alumno)) {
            throw new ReglaNegocioException("Aún tienes intentos disponibles.");
        }
        if (aprobada(evaluacionId, alumno)) {
            throw new ReglaNegocioException("Ya aprobaste esta evaluación.");
        }
        if (solicitudPendiente(evaluacionId, alumno)) {
            throw new ReglaNegocioException("Ya tienes una solicitud pendiente de aprobación.");
        }
        String texto = motivo == null ? null : motivo.trim();
        if (texto != null && texto.length() > 1000) {
            throw new ReglaNegocioException("El motivo admite hasta 1000 caracteres.");
        }
        if (texto != null && texto.isEmpty()) {
            texto = null;
        }
        jdbc.update("""
                INSERT INTO solicitudes_intento (evaluacion_id, usuario_id, motivo, estado, creada_en)
                VALUES (?, ?, ?, 'PENDIENTE', ?)
                """, evaluacionId, alumno, texto, Timestamp.valueOf(RelojCampus.ahora()));
        Map<String, Object> cuerpo = datosCurso(evaluacionId);
        cuerpo.put("mensaje", "Solicitud enviada. El instructor la revisará.");
        cuerpo.put("estado", "PENDIENTE");
        cuerpo.put("textoInstructor", actor.getUsername() + " solicita un intento adicional en " + cuerpo.get("evaluacion")
                + " (" + cuerpo.get("curso") + ")." + (texto == null ? "" : " Motivo: " + texto));
        return cuerpo;
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> solicitudesPendientes(Actor actor) {
        boolean admin = acceso.esAdmin(actor);
        return jdbc.query("""
                SELECT s.id AS id, s.motivo AS motivo, s.creada_en AS creada_en,
                       u.nombre_completo AS alumno, c.nombre AS curso, c.codigo AS codigo, e.titulo AS evaluacion,
                       (SELECT COUNT(*) FROM intentos_examen ie WHERE ie.evaluacion_id = e.id AND ie.usuario_id = s.usuario_id AND ie.estado <> 'EN_CURSO') AS usados,
                       (SELECT ie2.nota_final FROM intentos_examen ie2 WHERE ie2.evaluacion_id = e.id AND ie2.usuario_id = s.usuario_id AND ie2.nota_final IS NOT NULL ORDER BY ie2.id DESC"""
                + SqlDialecto.limite(1) + """
                ) AS ultima_nota
                FROM solicitudes_intento s
                JOIN evaluaciones e ON e.id = s.evaluacion_id
                JOIN cursos c ON c.id = e.curso_id
                JOIN usuarios u ON u.id = s.usuario_id
                WHERE s.estado = 'PENDIENTE' AND (? = 1 OR c.instructor_id = ?)
                ORDER BY s.creada_en
                """, (rs, row) -> {
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("id", rs.getLong("id"));
            fila.put("alumno", rs.getString("alumno"));
            fila.put("curso", rs.getString("curso"));
            fila.put("codigo", rs.getString("codigo"));
            fila.put("evaluacion", rs.getString("evaluacion"));
            fila.put("motivo", rs.getString("motivo"));
            fila.put("intentosUsados", rs.getInt("usados"));
            fila.put("ultimaNota", rs.getBigDecimal("ultima_nota"));
            Timestamp creada = rs.getTimestamp("creada_en");
            fila.put("creadaEn", creada == null ? null : creada.toLocalDateTime().toString());
            return fila;
        }, admin ? 1 : 0, actor.getUsuarioId());
    }

    @Transactional
    public Map<String, Object> resolverSolicitud(long solicitudId, boolean aprobar, String comentario, Actor actor) {
        Map<String, Object> actual = jdbc.query("""
                SELECT s.id, s.usuario_id, s.estado, e.curso_id, e.titulo, c.nombre AS curso
                FROM solicitudes_intento s
                JOIN evaluaciones e ON e.id = s.evaluacion_id
                JOIN cursos c ON c.id = e.curso_id
                WHERE s.id = ?
                """, rs -> {
            if (!rs.next()) {
                return null;
            }
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("usuarioId", rs.getLong("usuario_id"));
            fila.put("estado", rs.getString("estado"));
            fila.put("cursoId", rs.getLong("curso_id"));
            fila.put("evaluacion", rs.getString("titulo"));
            fila.put("curso", rs.getString("curso"));
            return fila;
        }, solicitudId);
        if (actual == null) {
            throw new RecursoNoEncontradoException("No encontramos la solicitud.");
        }
        acceso.exigirEdicion(((Number) actual.get("cursoId")).longValue(), actor);
        if (!"PENDIENTE".equals(actual.get("estado"))) {
            throw new ReglaNegocioException("Esta solicitud ya fue resuelta.");
        }
        String nota = comentario == null ? null : comentario.trim();
        if (nota != null && nota.length() > 1000) {
            throw new ReglaNegocioException("El comentario admite hasta 1000 caracteres.");
        }
        if (nota != null && nota.isEmpty()) {
            nota = null;
        }
        jdbc.update("""
                UPDATE solicitudes_intento
                SET estado = ?, respuesta_instructor = ?, revisado_por = ?, resuelta_en = ?
                WHERE id = ? AND estado = 'PENDIENTE'
                """, aprobar ? "APROBADA" : "RECHAZADA", nota, actor.getUsuarioId(),
                Timestamp.valueOf(RelojCampus.ahora()), solicitudId);
        actual.put("aprobada", aprobar);
        actual.put("comentario", nota);
        actual.put("mensaje", aprobar ? "Solicitud aprobada. El alumno tiene un intento más." : "Solicitud rechazada.");
        return actual;
    }

    private int intentosExtra(long evaluacionId, long usuarioId) {
        Integer total = jdbc.queryForObject("""
                SELECT COUNT(*) FROM solicitudes_intento
                WHERE evaluacion_id = ? AND usuario_id = ? AND estado = 'APROBADA'
                """, Integer.class, evaluacionId, usuarioId);
        return total == null ? 0 : total;
    }

    private int intentosCerrados(long evaluacionId, long usuarioId) {
        Integer total = jdbc.queryForObject("""
                SELECT COUNT(*) FROM intentos_examen
                WHERE evaluacion_id = ? AND usuario_id = ? AND estado <> 'EN_CURSO'
                """, Integer.class, evaluacionId, usuarioId);
        return total == null ? 0 : total;
    }

    private int cuentaEstado(long evaluacionId, long usuarioId, String estado) {
        Integer total = jdbc.queryForObject("""
                SELECT COUNT(*) FROM intentos_examen
                WHERE evaluacion_id = ? AND usuario_id = ? AND estado = ?
                """, Integer.class, evaluacionId, usuarioId, estado);
        return total == null ? 0 : total;
    }

    private boolean aprobada(long evaluacionId, long usuarioId) {
        Integer total = jdbc.queryForObject("""
                SELECT COUNT(*) FROM intentos_examen ie
                JOIN evaluaciones e ON e.id = ie.evaluacion_id
                WHERE ie.evaluacion_id = ? AND ie.usuario_id = ? AND ie.estado = 'APROBADO' AND ie.nota_final >= e.nota_minima
                """, Integer.class, evaluacionId, usuarioId);
        return total != null && total > 0;
    }

    private boolean solicitudPendiente(long evaluacionId, long usuarioId) {
        Integer total = jdbc.queryForObject("""
                SELECT COUNT(*) FROM solicitudes_intento
                WHERE evaluacion_id = ? AND usuario_id = ? AND estado = 'PENDIENTE'
                """, Integer.class, evaluacionId, usuarioId);
        return total != null && total > 0;
    }

    private Map<String, Object> datosCurso(long evaluacionId) {
        return jdbc.query("""
                SELECT e.titulo AS evaluacion, c.nombre AS curso, c.instructor_id AS instructor
                FROM evaluaciones e JOIN cursos c ON c.id = e.curso_id WHERE e.id = ?
                """, rs -> {
            Map<String, Object> fila = new LinkedHashMap<>();
            if (rs.next()) {
                fila.put("evaluacion", rs.getString("evaluacion"));
                fila.put("curso", rs.getString("curso"));
                fila.put("instructorId", rs.getLong("instructor"));
            }
            return fila;
        }, evaluacionId);
    }

    @Transactional
    public Map<String, Object> autoguardar(long intentoId, List<RespuestaEntrada> respuestas, Actor actor) {
        exigirDueno(intentoId, actor.getUsuarioId());
        if (!"EN_CURSO".equals(estadoDe(intentoId))) {
            throw new ReglaNegocioException("Este intento ya fue enviado.");
        }
        if (respuestas != null) {
            Map<Long, String> tipos = tiposDePreguntas(intentoId);
            for (RespuestaEntrada entrada : respuestas) {
                String tipo = tipos.get(entrada.preguntaId());
                if (tipo == null) {
                    continue;
                }
                List<Long> validas = opcionesDe(entrada.preguntaId());
                if ("CASILLAS_VERIFICACION".equals(tipo)) {
                    guardarCasillas(intentoId, entrada.preguntaId(), entrada.opcionIds(), validas);
                } else if ("RESPUESTA_CORTA".equals(tipo)) {
                    guardarRespuesta(intentoId, entrada.preguntaId(), null, recortar(entrada.texto()), null);
                } else if (abierta(tipo)) {
                    guardarTextoLibre(intentoId, entrada.preguntaId(), recortar(entrada.texto()));
                } else {
                    Long opcion = entrada.opcionId() != null && validas.contains(entrada.opcionId()) ? entrada.opcionId() : null;
                    guardarRespuesta(intentoId, entrada.preguntaId(), opcion, recortar(entrada.texto()), null);
                }
            }
        }
        if (segundosRestantes(intentoId) <= 0) {
            return enviar(intentoId, actor, null);
        }
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("intentoId", intentoId);
        cuerpo.put("guardadoEn", RelojCampus.ahora().toString());
        cuerpo.put("segundosRestantes", segundosRestantes(intentoId));
        return cuerpo;
    }

    @Transactional
    public Map<String, Object> adjuntar(long intentoId, long preguntaId, ArchivoSubido archivo, Actor actor) {
        exigirDueno(intentoId, actor.getUsuarioId());
        if (!"EN_CURSO".equals(estadoDe(intentoId))) {
            throw new ReglaNegocioException("Este intento ya fue enviado.");
        }
        if (!esManual(intentoId, preguntaId)) {
            throw new ReglaNegocioException("Solo el caso de estudio de desarrollo admite un archivo.");
        }
        String ruta = almacenamiento.guardar(archivo).ruta();
        guardarRespuesta(intentoId, preguntaId, null, null, ruta);
        return Map.of("mensaje", "Archivo adjuntado.", "preguntaId", preguntaId);
    }

    @Transactional
    public Map<String, Object> enviar(long intentoId, Actor actor, String ip) {
        exigirDueno(intentoId, actor.getUsuarioId());
        String estado = estadoDe(intentoId);
        if (!"EN_CURSO".equals(estado)) {
            return resultado(intentoId, false);
        }
        calificarAutomaticas(intentoId);
        auditoria.registrar(actor.getUsuarioId(), actor.getUsername(), TipoEventoAuditoria.EVALUACION_ENVIADA,
                "Evaluación enviada (intento " + intentoId + ").", ip, "/api/aula/intentos/" + intentoId + "/enviar");
        LocalDateTime ahora = RelojCampus.ahora();
        if (preguntasManuales(intentoId) > 0) {
            jdbc.update("""
                    UPDATE intentos_examen
                    SET estado = 'PENDIENTE_CALIFICACION_MANUAL', enviado_en = ?, nota_final = NULL
                    WHERE id = ?
                    """, Timestamp.valueOf(ahora), intentoId);
            return resultado(intentoId, false);
        }
        return cerrar(intentoId, ahora);
    }

    @Transactional
    public Map<String, Object> detalleInstructor(long intentoId, Actor actor) {
        long cursoId = cursoDeIntento(intentoId);
        acceso.exigirEdicion(cursoId, actor);
        return armarDetalle(intentoId, true);
    }

    @Transactional
    public Map<String, Object> calificar(long intentoId, List<NotaManual> notas, Actor actor, String ip) {
        long cursoId = cursoDeIntento(intentoId);
        acceso.exigirEdicion(cursoId, actor);
        if (!"PENDIENTE_CALIFICACION_MANUAL".equals(estadoDe(intentoId))) {
            throw new ReglaNegocioException("Este intento no está pendiente de calificación.");
        }
        if (notas == null || notas.isEmpty()) {
            throw new ReglaNegocioException("Asigna el puntaje de cada caso de estudio.");
        }
        for (NotaManual nota : notas) {
            BigDecimal maximo = jdbc.query("""
                    SELECT p.puntaje FROM preguntas p
                    JOIN intentos_examen ie ON ie.evaluacion_id = p.evaluacion_id
                    WHERE ie.id = ? AND p.id = ? AND""" + MANUAL,
                    rs -> rs.next() ? rs.getBigDecimal(1) : null, intentoId, nota.preguntaId());
            if (maximo == null) {
                throw new ReglaNegocioException("La pregunta no es un caso de estudio de este intento.");
            }
            if (nota.puntaje() == null || nota.puntaje().compareTo(BigDecimal.ZERO) < 0 || nota.puntaje().compareTo(maximo) > 0) {
                throw new ReglaNegocioException("El puntaje debe estar entre 0 y " + maximo + ".");
            }
            guardarRespuesta(intentoId, nota.preguntaId(), null, null, null);
            jdbc.update("""
                    UPDATE respuestas_intento
                    SET puntaje_obtenido = ?, retroalimentacion = ?, calificada = TRUE, autoguardado_en = ?
                    WHERE intento_id = ? AND pregunta_id = ?
                    """, nota.puntaje(), nota.retroalimentacion() == null ? "" : nota.retroalimentacion().trim(),
                    Timestamp.valueOf(RelojCampus.ahora()), intentoId, nota.preguntaId());
        }
        Integer pendientes = jdbc.queryForObject("""
                SELECT COUNT(*) FROM preguntas p
                JOIN intentos_examen ie ON ie.evaluacion_id = p.evaluacion_id
                LEFT JOIN respuestas_intento r ON r.intento_id = ie.id AND r.pregunta_id = p.id AND r.calificada = TRUE
                WHERE ie.id = ? AND r.id IS NULL AND""" + MANUAL, Integer.class, intentoId);
        if (pendientes != null && pendientes > 0) {
            throw new ReglaNegocioException("Falta calificar un caso de estudio.");
        }
        Map<String, Object> cerrado = cerrar(intentoId, RelojCampus.ahora());
        auditoria.registrar(actor.getUsuarioId(), actor.getUsername(), TipoEventoAuditoria.CALIFICACION,
                "Calificación manual del intento " + intentoId + ".", ip, "/api/instructor/intentos/" + intentoId);
        return cerrado;
    }

    /** Cierra el intento con su nota. Aprobar una evaluación no emite constancia: eso lo decide la capa de aplicación. */
    private Map<String, Object> cerrar(long intentoId, LocalDateTime ahora) {
        BigDecimal nota = jdbc.queryForObject(
                "SELECT COALESCE(SUM(puntaje_obtenido), 0) FROM respuestas_intento WHERE intento_id = ? AND calificada = TRUE",
                BigDecimal.class, intentoId);
        if (nota == null) {
            nota = BigDecimal.ZERO;
        }
        if (nota.compareTo(new BigDecimal("20")) > 0) {
            nota = new BigDecimal("20.00");
        }
        BigDecimal minima = jdbc.queryForObject("""
                SELECT e.nota_minima FROM evaluaciones e
                JOIN intentos_examen ie ON ie.evaluacion_id = e.id
                WHERE ie.id = ?
                """, BigDecimal.class, intentoId);
        boolean aprobado = minima != null && nota.compareTo(minima) >= 0;
        jdbc.update("""
                UPDATE intentos_examen
                SET estado = ?, nota_final = ?, enviado_en = COALESCE(enviado_en, ?), calificado_en = ?
                WHERE id = ?
                """, aprobado ? "APROBADO" : "DESAPROBADO", nota, Timestamp.valueOf(ahora), Timestamp.valueOf(ahora), intentoId);
        progreso.recalcular(alumnoDe(intentoId), cursoDeIntento(intentoId));
        return resultado(intentoId, true);
    }

    /** Califica todo lo que no requiere al instructor: opción única, casillas, verdadero/falso, respuesta corta y casos con alternativas. */
    private void calificarAutomaticas(long intentoId) {
        List<PreguntaFila> preguntas = jdbc.query("""
                SELECT p.id, p.tipo, p.puntaje FROM preguntas p
                JOIN intentos_examen ie ON ie.evaluacion_id = p.evaluacion_id
                WHERE ie.id = ?
                """, (rs, row) -> new PreguntaFila(rs.getLong(1), rs.getString(2), rs.getBigDecimal(3)), intentoId);
        for (PreguntaFila pregunta : preguntas) {
            List<OpcionFila> opciones = jdbc.query(
                    "SELECT id, texto, es_correcta FROM opciones_respuesta WHERE pregunta_id = ?",
                    (rs, row) -> new OpcionFila(rs.getLong(1), rs.getString(2), rs.getBoolean(3)), pregunta.id());
            if (abierta(pregunta.tipo())) {
                continue;
            }
            RespuestaFila respuesta = jdbc.query("""
                    SELECT opcion_id, respuesta_texto FROM respuestas_intento WHERE intento_id = ? AND pregunta_id = ?
                    """, rs -> {
                if (!rs.next()) {
                    return new RespuestaFila(null, null);
                }
                long opcion = rs.getLong(1);
                return new RespuestaFila(rs.wasNull() ? null : opcion, rs.getString(2));
            }, intentoId, pregunta.id());
            boolean acierto;
            if ("CASILLAS_VERIFICACION".equals(pregunta.tipo())) {
                Set<Long> correctas = new TreeSet<>();
                opciones.stream().filter(OpcionFila::correcta).forEach(opcion -> correctas.add(opcion.id()));
                acierto = !correctas.isEmpty() && correctas.equals(new TreeSet<>(casillasGuardadas(intentoId, pregunta.id(), respuesta.texto())));
            } else if ("RESPUESTA_CORTA".equals(pregunta.tipo())) {
                acierto = RespuestaCorta.coincide(respuesta.texto(),
                        opciones.stream().filter(OpcionFila::correcta).map(OpcionFila::texto).toList());
            } else {
                acierto = respuesta.opcionId() != null && opciones.stream()
                        .anyMatch(opcion -> opcion.correcta() && opcion.id() == respuesta.opcionId());
            }
            guardarRespuesta(intentoId, pregunta.id(), null, null, null);
            jdbc.update("""
                    UPDATE respuestas_intento
                    SET puntaje_obtenido = ?, calificada = TRUE, autoguardado_en = ?
                    WHERE intento_id = ? AND pregunta_id = ?
                    """, acierto ? pregunta.puntaje() : BigDecimal.ZERO, Timestamp.valueOf(RelojCampus.ahora()), intentoId, pregunta.id());
        }
    }

    private Map<Long, String> tiposDePreguntas(long intentoId) {
        Map<Long, String> tipos = new LinkedHashMap<>();
        jdbc.query("""
                SELECT p.id, p.tipo FROM preguntas p
                JOIN intentos_examen ie ON ie.evaluacion_id = p.evaluacion_id
                WHERE ie.id = ?
                """, rs -> {
            tipos.put(rs.getLong(1), rs.getString(2));
        }, intentoId);
        return tipos;
    }

    private List<Long> opcionesDe(long preguntaId) {
        return jdbc.query("SELECT id FROM opciones_respuesta WHERE pregunta_id = ?", (rs, row) -> rs.getLong(1), preguntaId);
    }

    /** Casillas marcadas como texto "id,id" en orden. {@code null} si el cliente no envió casillas (no cambia lo guardado). */
    private static String casillas(List<Long> marcadas, List<Long> validas) {
        if (marcadas == null) {
            return null;
        }
        Set<Long> limpias = new TreeSet<>();
        for (Long id : marcadas) {
            if (id != null && validas.contains(id)) {
                limpias.add(id);
            }
        }
        return String.join(",", limpias.stream().map(String::valueOf).toList());
    }

    private static List<Long> ids(String texto) {
        List<Long> lista = new ArrayList<>();
        if (texto == null || texto.isBlank()) {
            return lista;
        }
        for (String parte : texto.split(",")) {
            try {
                lista.add(Long.parseLong(parte.trim()));
            } catch (NumberFormatException ex) {
                return new ArrayList<>();
            }
        }
        return lista;
    }

    private static String recortar(String texto) {
        return texto != null && texto.length() > 4000 ? texto.substring(0, 4000) : texto;
    }

    /** Persiste las casillas en la tabla puente y deja el mismo conjunto en el texto por compatibilidad. */
    private void guardarCasillas(long intentoId, long preguntaId, List<Long> marcadas, List<Long> validas) {
        if (marcadas == null) {
            return;
        }
        String texto = casillas(marcadas, validas);
        guardarRespuesta(intentoId, preguntaId, null, texto, null);
        Long respuestaId = jdbc.queryForObject(
                "SELECT id FROM respuestas_intento WHERE intento_id = ? AND pregunta_id = ?",
                Long.class, intentoId, preguntaId);
        jdbc.update("DELETE FROM respuestas_intento_opciones WHERE respuesta_intento_id = ?", respuestaId);
        for (Long opcionId : ids(texto)) {
            jdbc.update(
                    "INSERT INTO respuestas_intento_opciones (respuesta_intento_id, opcion_id) VALUES (?, ?)",
                    respuestaId, opcionId);
        }
    }

    /** Lee las casillas de la tabla puente. Si aún no hay filas, usa el texto histórico "id,id". */
    private List<Long> casillasGuardadas(long intentoId, long preguntaId, String texto) {
        List<Long> marcadas = jdbc.query("""
                SELECT o.opcion_id
                FROM respuestas_intento_opciones o
                JOIN respuestas_intento r ON r.id = o.respuesta_intento_id
                WHERE r.intento_id = ? AND r.pregunta_id = ?
                ORDER BY o.opcion_id
                """, (rs, row) -> rs.getLong(1), intentoId, preguntaId);
        return marcadas.isEmpty() ? ids(texto) : marcadas;
    }

    private void guardarTextoLibre(long intentoId, long preguntaId, String texto) {
        Integer existe = jdbc.queryForObject(
                "SELECT COUNT(*) FROM respuestas_intento WHERE intento_id = ? AND pregunta_id = ?",
                Integer.class, intentoId, preguntaId);
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        if (existe != null && existe > 0) {
            jdbc.update("""
                    UPDATE respuestas_intento
                    SET opcion_id = NULL, respuesta_texto = ?, autoguardado_en = ?
                    WHERE intento_id = ? AND pregunta_id = ?
                    """, texto, ahora, intentoId, preguntaId);
            return;
        }
        jdbc.update("""
                INSERT INTO respuestas_intento (intento_id, pregunta_id, opcion_id, respuesta_texto, calificada, autoguardado_en)
                VALUES (?, ?, NULL, ?, FALSE, ?)
                """, intentoId, preguntaId, texto, ahora);
    }

    private void guardarRespuesta(long intentoId, long preguntaId, Long opcionId, String texto, String ruta) {
        Integer existe = jdbc.queryForObject(
                "SELECT COUNT(*) FROM respuestas_intento WHERE intento_id = ? AND pregunta_id = ?",
                Integer.class, intentoId, preguntaId);
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        if (existe != null && existe > 0) {
            jdbc.update("""
                    UPDATE respuestas_intento
                    SET opcion_id = COALESCE(?, opcion_id),
                        respuesta_texto = COALESCE(?, respuesta_texto),
                        ruta_adjunto = COALESCE(?, ruta_adjunto),
                        autoguardado_en = ?
                    WHERE intento_id = ? AND pregunta_id = ?
                    """, opcionId, texto, ruta, ahora, intentoId, preguntaId);
            return;
        }
        jdbc.update("""
                INSERT INTO respuestas_intento (intento_id, pregunta_id, opcion_id, respuesta_texto, calificada, autoguardado_en, ruta_adjunto)
                VALUES (?, ?, ?, ?, FALSE, ?, ?)
                """, intentoId, preguntaId, opcionId, texto, ahora, ruta);
    }

    private Map<String, Object> vista(long intentoId, boolean reanudado) {
        Map<String, Object> cuerpo = armarDetalle(intentoId, false);
        cuerpo.put("reanudado", reanudado);
        cuerpo.put("segundosRestantes", segundosRestantes(intentoId));
        return cuerpo;
    }

    private Map<String, Object> armarDetalle(long intentoId, boolean instructor) {
        Map<String, Object> cuerpo = jdbc.query("""
                SELECT ie.id AS id, ie.estado AS estado, ie.nota_final AS nota, e.id AS evaluacion_id,
                       e.titulo AS titulo, e.nota_minima AS minima, e.tiempo_limite_minutos AS tiempo,
                       c.nombre AS curso, c.id AS curso_id, ie.usuario_id AS usuario_id
                FROM intentos_examen ie
                JOIN evaluaciones e ON e.id = ie.evaluacion_id
                JOIN cursos c ON c.id = e.curso_id
                WHERE ie.id = ?
                """, rs -> {
            if (!rs.next()) {
                throw new RecursoNoEncontradoException("No encontramos el intento.");
            }
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("intentoId", rs.getLong("id"));
            fila.put("evaluacionId", rs.getLong("evaluacion_id"));
            fila.put("cursoId", rs.getLong("curso_id"));
            fila.put("usuarioId", rs.getLong("usuario_id"));
            fila.put("titulo", rs.getString("titulo"));
            fila.put("curso", rs.getString("curso"));
            fila.put("estado", rs.getString("estado"));
            fila.put("notaMinima", rs.getBigDecimal("minima"));
            fila.put("notaFinal", rs.getBigDecimal("nota"));
            fila.put("tiempoLimiteMin", rs.getInt("tiempo"));
            return fila;
        }, intentoId);
        List<Map<String, Object>> preguntas = jdbc.query("""
                SELECT p.id AS id, p.enunciado AS enunciado, p.tipo AS tipo, p.puntaje AS puntaje, p.orden AS orden
                FROM preguntas p
                JOIN intentos_examen ie ON ie.evaluacion_id = p.evaluacion_id
                WHERE ie.id = ?
                ORDER BY p.orden
                """, (rs, row) -> {
            Map<String, Object> pregunta = new LinkedHashMap<>();
            long preguntaId = rs.getLong("id");
            pregunta.put("id", preguntaId);
            pregunta.put("enunciado", rs.getString("enunciado"));
            pregunta.put("tipo", rs.getString("tipo"));
            pregunta.put("puntaje", rs.getBigDecimal("puntaje"));
            pregunta.put("orden", rs.getInt("orden"));
            String tipo = rs.getString("tipo");
            List<Map<String, Object>> opciones = jdbc.query("""
                    SELECT id, texto, orden, es_correcta FROM opciones_respuesta WHERE pregunta_id = ? ORDER BY orden
                    """, (op, n) -> {
                Map<String, Object> opcion = new LinkedHashMap<>();
                opcion.put("id", op.getLong("id"));
                opcion.put("texto", op.getString("texto"));
                opcion.put("orden", op.getInt("orden"));
                if (instructor) {
                    opcion.put("esCorrecta", op.getBoolean("es_correcta"));
                }
                return opcion;
            }, preguntaId);
            boolean corta = "RESPUESTA_CORTA".equals(tipo);
            pregunta.put("manual", abierta(tipo));
            if (corta) {
                // Las respuestas aceptadas nunca viajan al participante.
                if (instructor) {
                    pregunta.put("respuestasAceptadas", opciones.stream().map(opcion -> opcion.get("texto")).toList());
                }
            } else if (!opciones.isEmpty()) {
                pregunta.put("opciones", opciones);
            }
            Map<String, Object> respuesta = jdbc.query("""
                    SELECT opcion_id, respuesta_texto, puntaje_obtenido, retroalimentacion, ruta_adjunto, autoguardado_en
                    FROM respuestas_intento WHERE intento_id = ? AND pregunta_id = ?
                    """, rs2 -> {
                if (!rs2.next()) {
                    return null;
                }
                Map<String, Object> item = new LinkedHashMap<>();
                long opcion = rs2.getLong("opcion_id");
                item.put("opcionId", rs2.wasNull() ? null : opcion);
                String escrito = rs2.getString("respuesta_texto");
                boolean casillas = "CASILLAS_VERIFICACION".equals(tipo);
                item.put("opcionIds", casillas ? casillasGuardadas(intentoId, preguntaId, escrito) : List.of());
                item.put("texto", casillas ? null : escrito);
                item.put("puntajeObtenido", rs2.getBigDecimal("puntaje_obtenido"));
                item.put("retroalimentacion", rs2.getString("retroalimentacion"));
                item.put("tieneAdjunto", rs2.getString("ruta_adjunto") != null);
                Timestamp marca = rs2.getTimestamp("autoguardado_en");
                item.put("guardadoEn", marca == null ? null : marca.toLocalDateTime().toString());
                return item;
            }, intentoId, preguntaId);
            pregunta.put("respuesta", respuesta);
            return pregunta;
        }, intentoId);
        cuerpo.put("preguntas", preguntas);
        BigDecimal total = preguntas.stream()
                .map(p -> (BigDecimal) p.get("puntaje"))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        cuerpo.put("puntajeTotal", total);
        BigDecimal automatico = jdbc.queryForObject("""
                SELECT COALESCE(SUM(r.puntaje_obtenido), 0)
                FROM respuestas_intento r
                JOIN preguntas p ON p.id = r.pregunta_id
                WHERE r.intento_id = ? AND r.calificada = TRUE AND NOT (""" + MANUAL + ")", BigDecimal.class, intentoId);
        cuerpo.put("puntajeAutomatico", automatico);
        return cuerpo;
    }

    private Map<String, Object> resultado(long intentoId, boolean cerradoAhora) {
        Map<String, Object> cuerpo = armarDetalle(intentoId, false);
        String estado = String.valueOf(cuerpo.get("estado"));
        cuerpo.put("aprobado", "APROBADO".equals(estado));
        cuerpo.put("pendienteManual", "PENDIENTE_CALIFICACION_MANUAL".equals(estado));
        cuerpo.put("cerradoAhora", cerradoAhora);
        return cuerpo;
    }

    private List<String> retroalimentacion(long intentoId) {
        return jdbc.query("""
                SELECT retroalimentacion FROM respuestas_intento
                WHERE intento_id = ? AND retroalimentacion IS NOT NULL AND retroalimentacion <> ''
                """, (rs, row) -> rs.getString(1), intentoId);
    }

    private void cerrarSiVencio(long intentoId) {
        if (segundosRestantes(intentoId) > 0 || !"EN_CURSO".equals(estadoDe(intentoId))) {
            return;
        }
        calificarAutomaticas(intentoId);
        LocalDateTime ahora = RelojCampus.ahora();
        if (preguntasManuales(intentoId) > 0) {
            jdbc.update("""
                    UPDATE intentos_examen
                    SET estado = 'PENDIENTE_CALIFICACION_MANUAL', enviado_en = ?
                    WHERE id = ? AND estado = 'EN_CURSO'
                    """, Timestamp.valueOf(ahora), intentoId);
            return;
        }
        cerrar(intentoId, ahora);
    }

    private int preguntasManuales(long intentoId) {
        Integer total = jdbc.queryForObject("""
                SELECT COUNT(*) FROM preguntas p
                JOIN intentos_examen ie ON ie.evaluacion_id = p.evaluacion_id
                WHERE ie.id = ? AND""" + MANUAL, Integer.class, intentoId);
        return total == null ? 0 : total;
    }

    private static boolean abierta(String tipo) {
        return "CASO_ESTUDIO".equals(tipo) || "RESPUESTA_LARGA".equals(tipo);
    }

    private boolean esManual(long intentoId, long preguntaId) {
        Integer total = jdbc.queryForObject("""
                SELECT COUNT(*) FROM preguntas p
                JOIN intentos_examen ie ON ie.evaluacion_id = p.evaluacion_id
                WHERE ie.id = ? AND p.id = ? AND""" + MANUAL, Integer.class, intentoId, preguntaId);
        return total != null && total > 0;
    }

    private long alumnoDe(long intentoId) {
        Long alumno = jdbc.queryForObject("SELECT usuario_id FROM intentos_examen WHERE id = ?", Long.class, intentoId);
        if (alumno == null) {
            throw new RecursoNoEncontradoException("No encontramos el intento.");
        }
        return alumno;
    }

    private long segundosRestantes(long intentoId) {
        Timestamp limite = jdbc.queryForObject("SELECT limite_en FROM intentos_examen WHERE id = ?", Timestamp.class, intentoId);
        if (limite == null) {
            return 0;
        }
        return Math.max(0, Duration.between(RelojCampus.ahora(), limite.toLocalDateTime()).getSeconds());
    }

    private void exigirInscripcion(long cursoId, long usuarioId) {
        Integer n = jdbc.queryForObject("""
                SELECT COUNT(*) FROM inscripciones
                WHERE curso_id = ? AND usuario_id = ? AND estado = 'ACTIVA'
                """, Integer.class, cursoId, usuarioId);
        if (n == null || n == 0) {
            throw new AccesoDenegadoException("Solo puedes rendir evaluaciones de cursos en los que estás inscrito.");
        }
    }

    private void exigirDueno(long intentoId, long usuarioId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM intentos_examen WHERE id = ? AND usuario_id = ?", Integer.class, intentoId, usuarioId);
        if (n == null || n == 0) {
            throw new AccesoDenegadoException("Este intento no te pertenece.");
        }
    }

    private String estadoDe(long intentoId) {
        return jdbc.queryForObject("SELECT estado FROM intentos_examen WHERE id = ?", String.class, intentoId);
    }

    private long cursoDeIntento(long intentoId) {
        Long id = jdbc.queryForObject("""
                SELECT e.curso_id FROM intentos_examen ie
                JOIN evaluaciones e ON e.id = ie.evaluacion_id
                WHERE ie.id = ?
                """, Long.class, intentoId);
        if (id == null) {
            throw new RecursoNoEncontradoException("No encontramos el intento.");
        }
        return id;
    }

    private EvalFila exigirEvaluacion(long evaluacionId) {
        EvalFila fila = jdbc.query("""
                SELECT e.id, e.curso_id, e.estado, e.maximo_intentos, e.tiempo_limite_minutos, c.estado AS curso_estado
                FROM evaluaciones e JOIN cursos c ON c.id = e.curso_id
                WHERE e.id = ?
                """, rs -> {
            if (!rs.next()) {
                return null;
            }
            return new EvalFila(rs.getLong("curso_id"), rs.getString("estado"), rs.getString("curso_estado"),
                    rs.getInt("maximo_intentos"), rs.getInt("tiempo_limite_minutos"));
        }, evaluacionId);
        if (fila == null) {
            throw new RecursoNoEncontradoException("No encontramos la evaluación.");
        }
        return fila;
    }

    private long insertar(String sql, org.springframework.jdbc.core.PreparedStatementSetter valores) {
        KeyHolder holder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"id"});
            valores.setValues(ps);
            return ps;
        }, holder);
        Number key = null;
        try {
            key = holder.getKey();
        } catch (RuntimeException ex) {
            if (holder.getKeys() != null && holder.getKeys().get("id") instanceof Number id) {
                key = id;
            }
        }
        if (key != null) {
            return key.longValue();
        }
        throw new IllegalStateException("No se obtuvo el identificador del intento.");
    }

    private record EvalFila(long cursoId, String estado, String cursoEstado, int maximo, int tiempo) {
    }

    private record PreguntaFila(long id, String tipo, BigDecimal puntaje) {
    }

    private record OpcionFila(long id, String texto, boolean correcta) {
    }

    private record RespuestaFila(Long opcionId, String texto) {
    }

}
