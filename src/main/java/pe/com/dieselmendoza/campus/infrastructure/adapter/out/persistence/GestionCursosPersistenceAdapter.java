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
import pe.com.dieselmendoza.campus.domain.model.ArchivoGuardado;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.model.CompetenciaChip;
import pe.com.dieselmendoza.campus.domain.model.ContenidoEditor;
import pe.com.dieselmendoza.campus.domain.model.CursoResumen;
import pe.com.dieselmendoza.campus.domain.model.EditorCurso;
import pe.com.dieselmendoza.campus.domain.model.FilaCalificacion;
import pe.com.dieselmendoza.campus.domain.model.LeccionEditor;
import pe.com.dieselmendoza.campus.domain.model.ModuloEditor;
import pe.com.dieselmendoza.campus.domain.model.OrigenContenido;
import pe.com.dieselmendoza.campus.domain.model.PersonaInscribible;
import pe.com.dieselmendoza.campus.domain.model.PortadaCurso;
import pe.com.dieselmendoza.campus.domain.model.ReglaPublicacionCurso;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.SolicitudCurso;
import pe.com.dieselmendoza.campus.domain.model.TallerVista;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.AlmacenArchivosPort;
import pe.com.dieselmendoza.campus.domain.port.out.GestionCursosPort;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.SqlDialecto;

import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class GestionCursosPersistenceAdapter implements GestionCursosPort {

    private static final Set<String> NIVELES = Set.of("NIVEL BASICO", "NIVEL INTERMEDIO", "NIVEL AVANZADO");
    private static final Set<String> ESTADOS = Set.of("BORRADOR", "PUBLICADO", "ARCHIVADO");
    private static final Set<String> AUDIENCIAS = Set.of("TECNICO", "RECEPCIONISTA", "TODOS");
    private static final Set<String> TIPOS = Set.of(
            "PDF", "VIDEO", "DOCUMENTO", "IMAGEN", "DIAGRAMA", "PRESENTACION", "ENLACE", "SIMULADOR");

    private final JdbcTemplate jdbc;
    private final CursoAcceso acceso;
    private final AlmacenArchivosPort almacenamiento;
    private final AuditoriaUseCase auditoria;
    private final EvaluacionPersistenceAdapter evaluaciones;
    private final ProgresoCursoJdbc progreso;

    public GestionCursosPersistenceAdapter(
            JdbcTemplate jdbc,
            CursoAcceso acceso,
            AlmacenArchivosPort almacenamiento,
            AuditoriaUseCase auditoria,
            EvaluacionPersistenceAdapter evaluaciones,
            ProgresoCursoJdbc progreso) {
        this.jdbc = jdbc;
        this.acceso = acceso;
        this.almacenamiento = almacenamiento;
        this.auditoria = auditoria;
        this.evaluaciones = evaluaciones;
        this.progreso = progreso;
    }

    @Transactional(readOnly = true)
    public TallerVista cargar(Actor actor, Long cursoId, boolean formularioNuevo) {
        List<CursoResumen> cursos = listar(actor);
        EditorCurso editor = cursoId == null ? null : editor(cursoId, actor);
        List<Long> seleccionadas = editor == null ? List.of() : competenciasDe(cursoId);
        return new TallerVista(cursos, editor, formularioNuevo, chips(seleccionadas), editor == null ? List.of() : personas());
    }

    @Transactional
    public long crear(SolicitudCurso solicitud, Actor actor) {
        DatosCurso datos = validarDatos(solicitud);
        String codigo = datos.codigo() == null ? generarCodigo(datos.nombre()) : datos.codigo();
        if (existeCodigo(codigo, null)) {
            throw new ReglaNegocioException("Ese código de curso ya existe. Elige otro o déjalo vacío para generarlo.");
        }
        long instructorId = exigirInstructor(actor);
        String portada = PortadaCurso.normalizar(solicitud.imagenPortada(), codigo, datos.nombre());
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        long id = insertar("""
                INSERT INTO cursos (codigo, nombre, descripcion, estado, vigencia_meses, nivel, audiencia_objetivo, instructor_id, imagen_portada, actualizado_en, creado_en)
                VALUES (?, ?, ?, 'BORRADOR', ?, ?, ?, ?, ?, ?, ?)
                """, ps -> {
            ps.setString(1, codigo);
            ps.setString(2, datos.nombre());
            ps.setString(3, datos.descripcion());
            if (datos.vigencia() == null) {
                ps.setNull(4, Types.INTEGER);
            } else {
                ps.setInt(4, datos.vigencia());
            }
            ps.setString(5, datos.nivel());
            ps.setString(6, datos.audiencia());
            ps.setLong(7, instructorId);
            ps.setString(8, portada);
            ps.setTimestamp(9, ahora);
            ps.setTimestamp(10, ahora);
        });
        reemplazarCompetencias(id, solicitud.competencias());
        auditar(actor, TipoEventoAuditoria.CURSO_CREADO, "Curso " + codigo + " creado en borrador: " + datos.nombre() + ".", "/instructor/cursos/" + id);
        return id;
    }

    @Transactional
    public void guardar(long cursoId, SolicitudCurso solicitud, boolean competenciasPresentes, Actor actor) {
        acceso.exigirEdicion(cursoId, actor);
        DatosCurso datos = validarDatos(solicitud);
        String codigo = datos.codigo() == null ? codigoActual(cursoId) : datos.codigo();
        if (existeCodigo(codigo, cursoId)) {
            throw new ReglaNegocioException("Ese código de curso ya existe.");
        }
        String portada = PortadaCurso.normalizar(solicitud.imagenPortada(), codigo, datos.nombre());
        jdbc.update("""
                UPDATE cursos
                SET codigo = ?, nombre = ?, descripcion = ?, nivel = ?, audiencia_objetivo = ?, vigencia_meses = ?,
                    imagen_portada = ?, actualizado_en = ?
                WHERE id = ?
                """, codigo, datos.nombre(), datos.descripcion(), datos.nivel(), datos.audiencia(), datos.vigencia(),
                portada, Timestamp.valueOf(RelojCampus.ahora()), cursoId);
        if (competenciasPresentes) {
            reemplazarCompetencias(cursoId, solicitud.competencias());
        }
        auditar(actor, TipoEventoAuditoria.CURSO_ACTUALIZADO, "Curso " + codigo + " actualizado.", "/instructor/cursos/" + cursoId);
        if (solicitud.estado() != null && !solicitud.estado().isBlank()) {
            aplicarEstado(cursoId, solicitud.estado(), actor);
        }
    }

    @Transactional
    public void publicar(long cursoId, Actor actor, String ip) {
        acceso.exigirEdicion(cursoId, actor);
        ReglaPublicacionCurso.validar(contarModulos(cursoId), contarLecciones(cursoId));
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        jdbc.update("""
                UPDATE cursos
                SET estado = 'PUBLICADO',
                    publicado_en = COALESCE(publicado_en, ?),
                    actualizado_en = ?
                WHERE id = ?
                """, ahora, ahora, cursoId);
        auditoria.registrar(
                actor.getUsuarioId(),
                actor.getUsername(),
                TipoEventoAuditoria.CURSO_PUBLICADO,
                "Curso " + codigoActual(cursoId) + " publicado en el taller.",
                ip,
                "/instructor/cursos/" + cursoId + "/publicar");
    }

    @Transactional
    public long agregarModulo(long cursoId, String titulo, Actor actor) {
        acceso.exigirEdicion(cursoId, actor);
        String limpio = exigirTexto(titulo, 200, "Indica el título del módulo.");
        int orden = siguiente("SELECT COALESCE(MAX(orden), 0) + 1 FROM modulos WHERE curso_id = ?", cursoId);
        long id = insertar("""
                INSERT INTO modulos (curso_id, titulo, descripcion, orden, activo)
                VALUES (?, ?, ?, ?, ?)
                """, ps -> {
            ps.setLong(1, cursoId);
            ps.setString(2, limpio);
            ps.setString(3, limpio);
            ps.setInt(4, orden);
            ps.setBoolean(5, true);
        });
        auditar(actor, TipoEventoAuditoria.CURSO_ACTUALIZADO, "Módulo agregado al curso " + codigoActual(cursoId) + ": " + limpio + ".", "/instructor/cursos/" + cursoId + "/modulos");
        return id;
    }

    @Transactional
    public long agregarLeccion(long cursoId, long moduloId, String titulo, Integer duracion, String teoria, Actor actor) {
        acceso.exigirEdicion(cursoId, actor);
        exigirModulo(cursoId, moduloId);
        String limpio = exigirTexto(titulo, 200, "Indica el título de la lección.");
        if (duracion != null && duracion <= 0) {
            throw new ReglaNegocioException("La duración estimada debe ser mayor que cero.");
        }
        int orden = siguiente("SELECT COALESCE(MAX(orden), 0) + 1 FROM lecciones WHERE modulo_id = ?", moduloId);
        int minutos = duracion == null ? 20 : duracion;
        String teorico = teoriaLimpia(teoria);
        long id = insertar("""
                INSERT INTO lecciones (modulo_id, titulo, descripcion, orden, duracion_estimada_min, contenido_teorico, activo)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, ps -> {
            ps.setLong(1, moduloId);
            ps.setString(2, limpio);
            ps.setString(3, "Lección del programa técnico.");
            ps.setInt(4, orden);
            ps.setInt(5, minutos);
            if (teorico == null) {
                ps.setNull(6, Types.VARCHAR);
            } else {
                ps.setString(6, teorico);
            }
            ps.setBoolean(7, true);
        });
        auditar(actor, TipoEventoAuditoria.CURSO_ACTUALIZADO, "Lección agregada al curso " + codigoActual(cursoId) + ": " + limpio + ".", "/instructor/cursos/" + cursoId + "/lecciones");
        progreso.recalcularCurso(cursoId);
        return id;
    }

    @Transactional
    public void actualizarLeccion(long leccionId, String titulo, Integer duracion, String teoria, Actor actor) {
        long cursoId = cursoDeLeccion(leccionId);
        acceso.exigirEdicion(cursoId, actor);
        String limpio = exigirTexto(titulo, 200, "Indica el título de la lección.");
        if (duracion != null && duracion <= 0) {
            throw new ReglaNegocioException("La duración estimada debe ser mayor que cero.");
        }
        jdbc.update("""
                UPDATE lecciones SET titulo = ?, duracion_estimada_min = COALESCE(?, duracion_estimada_min), contenido_teorico = ?
                WHERE id = ?
                """, limpio, duracion, teoriaLimpia(teoria), leccionId);
        auditar(actor, TipoEventoAuditoria.CURSO_ACTUALIZADO, "Lección «" + limpio + "» actualizada en el curso " + codigoActual(cursoId) + ".",
                "/instructor/lecciones/" + leccionId);
    }

    @Transactional
    public void eliminarContenido(long contenidoId, Actor actor) {
        Long cursoId = jdbc.query("""
                SELECT m.curso_id FROM contenidos ct
                JOIN lecciones l ON l.id = ct.leccion_id
                JOIN modulos m ON m.id = l.modulo_id
                WHERE ct.id = ?
                """, rs -> rs.next() ? rs.getLong(1) : null, contenidoId);
        if (cursoId == null) {
            throw new RecursoNoEncontradoException("No encontramos el material del curso.");
        }
        acceso.exigirEdicion(cursoId, actor);
        jdbc.update("DELETE FROM contenidos WHERE id = ?", contenidoId);
        auditar(actor, TipoEventoAuditoria.CURSO_ACTUALIZADO, "Material eliminado del curso " + codigoActual(cursoId) + ".",
                "/instructor/contenidos/" + contenidoId);
    }

    private static String teoriaLimpia(String teoria) {
        if (teoria == null || teoria.isBlank()) {
            return null;
        }
        String limpio = teoria.trim();
        if (limpio.length() > 60000) {
            throw new ReglaNegocioException("El texto teórico admite hasta 60 000 caracteres.");
        }
        return limpio;
    }

    @Transactional
    public void agregarContenido(
            long cursoId,
            long leccionId,
            String titulo,
            String tipo,
            String descripcion,
            OrigenContenido origen,
            String enlace,
            ArchivoSubido archivo,
            Actor actor) {
        acceso.exigirEdicion(cursoId, actor);
        exigirLeccion(cursoId, leccionId);
        String tipoOk = tipo == null ? "" : tipo.trim().toUpperCase(Locale.ROOT);
        if (!TIPOS.contains(tipoOk)) {
            throw new ReglaNegocioException("Selecciona un tipo de recurso válido.");
        }
        String tituloOk = exigirTexto(titulo, 200, "Indica el título del contenido.");
        String texto = descripcion == null || descripcion.isBlank() ? tituloOk : descripcion.trim();
        if (texto.length() > 2000) {
            texto = texto.substring(0, 2000);
        }
        // Se guarda solo el campo del origen elegido: nunca enlace y archivo a la vez.
        String url = null;
        String ruta = null;
        Long bytes = null;
        String nombre = null;
        String mime = null;
        if (origen == OrigenContenido.ENLACE) {
            url = OrigenContenido.validarEnlace(enlace);
        } else {
            if (archivo == null || archivo.isEmpty()) {
                throw new ReglaNegocioException("Selecciona el archivo que vas a subir.");
            }
            ArchivoGuardado guardado = almacenamiento.guardar(archivo);
            ruta = guardado.ruta();
            bytes = guardado.bytes();
            nombre = archivo.getOriginalFilename() == null || archivo.getOriginalFilename().isBlank() ? "recurso" : archivo.getOriginalFilename();
            mime = archivo.getContentType() == null || archivo.getContentType().isBlank() ? "application/octet-stream" : archivo.getContentType();
        }
        int orden = siguiente("SELECT COALESCE(MAX(orden), 0) + 1 FROM contenidos WHERE leccion_id = ?", leccionId);
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        String finalUrl = url;
        String finalRuta = ruta;
        Long finalBytes = bytes;
        String finalNombre = nombre;
        String finalMime = mime;
        String finalTexto = texto;
        jdbc.update("""
                INSERT INTO contenidos (
                    leccion_id, titulo, tipo, estado, ruta_archivo, enlace_externo,
                    descripcion, descripcion_recurso, palabras_clave, orden, tamanio_bytes,
                    nombre_archivo_original, mime_type, url_archivo, es_biblioteca_tecnica, creado_en, actualizado_en
                ) VALUES (?, ?, ?, 'PUBLICADO', ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """, ps -> {
            ps.setLong(1, leccionId);
            ps.setString(2, tituloOk);
            ps.setString(3, tipoOk);
            textoONulo(ps, 4, finalRuta);
            textoONulo(ps, 5, finalUrl);
            ps.setString(6, finalTexto);
            ps.setString(7, finalTexto);
            ps.setString(8, tipoOk.toLowerCase(Locale.ROOT));
            ps.setInt(9, orden);
            if (finalBytes == null) {
                ps.setNull(10, Types.BIGINT);
            } else {
                ps.setLong(10, finalBytes);
            }
            textoONulo(ps, 11, finalNombre);
            textoONulo(ps, 12, finalMime);
            textoONulo(ps, 13, finalRuta);
            ps.setBoolean(14, false);
            ps.setTimestamp(15, ahora);
            ps.setTimestamp(16, ahora);
        });
        auditar(actor, TipoEventoAuditoria.CONTENIDO_AGREGADO,
                "Contenido " + tipoOk + " «" + tituloOk + "» agregado al curso " + codigoActual(cursoId) + ".",
                "/instructor/cursos/" + cursoId + "/contenidos");
    }

    private static void textoONulo(PreparedStatement ps, int indice, String valor) throws java.sql.SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.VARCHAR);
        } else {
            ps.setString(indice, valor);
        }
    }

    @Transactional(readOnly = true)
    public List<FilaCalificacion> bandeja(Actor actor) {
        boolean admin = acceso.esAdmin(actor);
        return jdbc.query("""
                SELECT e.titulo AS titulo,
                       u.nombre_completo AS alumno,
                       ie.estado AS estado,
                       c.codigo AS codigo,
                       ie.id AS intento_id,
                       c.nombre AS curso,
                       ie.enviado_en AS enviado_en,
                       (SELECT COALESCE(SUM(r.puntaje_obtenido), 0) FROM respuestas_intento r
                         JOIN preguntas p ON p.id = r.pregunta_id
                         WHERE r.intento_id = ie.id AND r.calificada = TRUE
                           AND p.tipo NOT IN ('CASO_ESTUDIO', 'RESPUESTA_LARGA')) AS automatico
                FROM intentos_examen ie
                JOIN evaluaciones e ON e.id = ie.evaluacion_id
                JOIN cursos c ON c.id = e.curso_id
                JOIN usuarios u ON u.id = ie.usuario_id
                WHERE ie.estado = 'PENDIENTE_CALIFICACION_MANUAL'
                  AND (? = 1 OR c.instructor_id = ?)
                ORDER BY ie.enviado_en
                """, (rs, row) -> {
            Timestamp enviado = rs.getTimestamp("enviado_en");
            return new FilaCalificacion(
                rs.getString("codigo"),
                rs.getString("titulo"),
                rs.getString("alumno"),
                rs.getString("estado"),
                rs.getLong("intento_id"),
                rs.getBigDecimal("automatico"),
                rs.getString("curso"),
                enviado == null ? null : enviado.toLocalDateTime().toString());
        }, admin ? 1 : 0, actor.getUsuarioId());
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> progreso(Actor actor) {
        boolean admin = acceso.esAdmin(actor);
        return jdbc.query("""
                SELECT u.nombre_completo AS alumno, u.correo AS correo, c.codigo AS codigo, c.nombre AS curso,
                       i.avance_porcentaje AS avance, i.estado AS estado
                FROM inscripciones i
                JOIN usuarios u ON u.id = i.usuario_id
                JOIN cursos c ON c.id = i.curso_id
                WHERE ? = 1 OR c.instructor_id = ?
                ORDER BY c.codigo, u.nombre_completo
                """, (rs, row) -> {
            Map<String, Object> fila = new java.util.LinkedHashMap<>();
            fila.put("alumno", rs.getString("alumno"));
            fila.put("correo", rs.getString("correo"));
            fila.put("codigo", rs.getString("codigo"));
            fila.put("curso", rs.getString("curso"));
            fila.put("avance", rs.getInt("avance"));
            fila.put("estado", rs.getString("estado"));
            return fila;
        }, admin ? 1 : 0, actor.getUsuarioId());
    }

    private void aplicarEstado(long cursoId, String estado, Actor actor) {
        String destino = estado.trim().toUpperCase(Locale.ROOT);
        if (!ESTADOS.contains(destino)) {
            throw new ReglaNegocioException("El estado del curso no es válido.");
        }
        if ("PUBLICADO".equals(destino)) {
            publicar(cursoId, actor, null);
            return;
        }
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        if ("ARCHIVADO".equals(destino)) {
            jdbc.update("""
                    UPDATE cursos
                    SET estado = 'ARCHIVADO', archivado_en = COALESCE(archivado_en, ?), actualizado_en = ?
                    WHERE id = ?
                    """, ahora, ahora, cursoId);
            auditar(actor, TipoEventoAuditoria.CURSO_ARCHIVADO, "Curso " + codigoActual(cursoId) + " archivado. El historial se conserva.", "/instructor/cursos/" + cursoId + "/estado");
            return;
        }
        jdbc.update("UPDATE cursos SET estado = 'BORRADOR', actualizado_en = ? WHERE id = ?", ahora, cursoId);
        auditar(actor, TipoEventoAuditoria.CURSO_ACTUALIZADO, "Curso " + codigoActual(cursoId) + " regresó a borrador.", "/instructor/cursos/" + cursoId + "/estado");
    }

    private List<CursoResumen> listar(Actor actor) {
        boolean admin = acceso.esAdmin(actor);
        return jdbc.query("""
                SELECT c.id AS id, c.codigo AS codigo, c.nombre AS nombre, c.estado AS estado, c.nivel AS nivel,
                       c.descripcion AS descripcion, c.imagen_portada AS portada, c.audiencia_objetivo AS audiencia,
                       u.nombre_completo AS instructor,
                       (SELECT COUNT(*) FROM modulos m WHERE m.curso_id = c.id AND m.activo = TRUE) AS modulos,
                       (SELECT COUNT(*) FROM inscripciones i WHERE i.curso_id = c.id AND i.estado = 'ACTIVA') AS inscritos
                FROM cursos c
                JOIN usuarios u ON u.id = c.instructor_id
                WHERE ? = 1 OR c.instructor_id = ?
                ORDER BY c.actualizado_en DESC, c.codigo
                """, (rs, row) -> new CursoResumen(
                rs.getLong("id"),
                rs.getString("codigo"),
                rs.getString("nombre"),
                rs.getString("estado"),
                rs.getString("nivel"),
                rs.getString("descripcion"),
                portadaDe(rs.getString("portada"), rs.getString("codigo"), rs.getString("nombre")),
                rs.getString("audiencia"),
                rs.getString("instructor"),
                rs.getInt("modulos"),
                rs.getInt("inscritos")), admin ? 1 : 0, actor.getUsuarioId());
    }

    private static String portadaDe(String guardada, String codigo, String nombre) {
        return guardada == null || guardada.isBlank() ? PortadaCurso.porDefecto(codigo, nombre) : guardada;
    }

    private EditorCurso editor(long cursoId, Actor actor) {
        acceso.exigirLectura(cursoId, actor);
        DatosCursoLeidos base = jdbc.query("""
                SELECT codigo, nombre, descripcion, nivel, audiencia_objetivo, estado, vigencia_meses, imagen_portada, instructor_id
                FROM cursos WHERE id = ?
                """, rs -> {
            if (!rs.next()) {
                return null;
            }
            int vigencia = rs.getInt("vigencia_meses");
            boolean sinVigencia = rs.wasNull();
            return new DatosCursoLeidos(
                    rs.getString("codigo"),
                    rs.getString("nombre"),
                    rs.getString("descripcion"),
                    rs.getString("nivel"),
                    rs.getString("audiencia_objetivo"),
                    rs.getString("estado"),
                    sinVigencia ? null : vigencia,
                    portadaDe(rs.getString("imagen_portada"), rs.getString("codigo"), rs.getString("nombre")),
                    rs.getLong("instructor_id"));
        }, cursoId);
        if (base == null) {
            throw new RecursoNoEncontradoException("No encontramos el curso.");
        }
        return new EditorCurso(
                cursoId,
                base.codigo(),
                base.nombre(),
                base.descripcion(),
                base.nivel(),
                base.audiencia(),
                base.estado(),
                base.vigencia(),
                modulos(cursoId),
                inscritos(cursoId),
                evaluaciones.listar(cursoId),
                base.imagenPortada(),
                base.instructorId());
    }

    private List<ModuloEditor> modulos(long cursoId) {
        List<ModuloEditor> modulos = jdbc.query("""
                SELECT id, titulo, orden FROM modulos WHERE curso_id = ? AND activo = TRUE ORDER BY orden
                """, (rs, row) -> new ModuloEditor(rs.getLong("id"), rs.getString("titulo"), rs.getInt("orden"), List.of()), cursoId);
        List<ModuloEditor> completos = new ArrayList<>();
        for (ModuloEditor modulo : modulos) {
            completos.add(new ModuloEditor(modulo.id(), modulo.titulo(), modulo.orden(), lecciones(modulo.id())));
        }
        return completos;
    }

    private List<LeccionEditor> lecciones(long moduloId) {
        List<LeccionEditor> lecciones = jdbc.query("""
                SELECT id, titulo, orden, duracion_estimada_min, contenido_teorico
                FROM lecciones WHERE modulo_id = ? AND activo = TRUE ORDER BY orden
                """, (rs, row) -> {
            int duracion = rs.getInt("duracion_estimada_min");
            return new LeccionEditor(
                    rs.getLong("id"),
                    rs.getString("titulo"),
                    rs.getInt("orden"),
                    rs.wasNull() ? null : duracion,
                    rs.getString("contenido_teorico"),
                    List.of());
        }, moduloId);
        List<LeccionEditor> completas = new ArrayList<>();
        for (LeccionEditor leccion : lecciones) {
            completas.add(new LeccionEditor(
                    leccion.id(), leccion.titulo(), leccion.orden(), leccion.duracionMin(), leccion.contenidoTeorico(), contenidos(leccion.id())));
        }
        return completas;
    }

    private List<ContenidoEditor> contenidos(long leccionId) {
        return jdbc.query("""
                SELECT id, titulo, tipo, enlace_externo
                FROM contenidos WHERE leccion_id = ? ORDER BY orden
                """, (rs, row) -> new ContenidoEditor(
                rs.getLong("id"),
                rs.getString("titulo"),
                rs.getString("tipo"),
                rs.getString("enlace_externo")), leccionId);
    }

    private List<String> inscritos(long cursoId) {
        return jdbc.query("""
                SELECT u.nombre_completo
                FROM inscripciones i
                JOIN usuarios u ON u.id = i.usuario_id
                WHERE i.curso_id = ? AND i.estado = 'ACTIVA'
                ORDER BY u.nombre_completo
                """, (rs, row) -> rs.getString("nombre_completo"), cursoId);
    }

    private List<PersonaInscribible> personas() {
        return jdbc.query("""
                SELECT id, nombre_completo, correo, puesto
                FROM usuarios WHERE activo = TRUE ORDER BY nombre_completo
                """, (rs, row) -> new PersonaInscribible(
                rs.getLong("id"),
                rs.getString("nombre_completo"),
                rs.getString("correo"),
                rs.getString("puesto")));
    }

    private List<CompetenciaChip> chips(List<Long> seleccionadas) {
        return jdbc.query("""
                SELECT k.id AS id, k.codigo AS codigo, k.nombre AS nombre, k.tipo AS tipo, m.nombre AS marca
                FROM competencias k
                LEFT JOIN marcas m ON m.id = k.marca_id
                WHERE k.activa = TRUE
                ORDER BY k.tipo, COALESCE(m.nombre, k.nombre)
                """, (rs, row) -> {
            String tipo = rs.getString("tipo");
            String grupo = switch (tipo) {
                case "SISTEMA_INYECCION" -> "FABRICANTE";
                case "MARCA_VEHICULAR" -> "APLICACION";
                default -> "GESTION";
            };
            String codigo = rs.getString("codigo");
            String etiqueta = rs.getString("marca");
            if (etiqueta == null) {
                etiqueta = switch (codigo) {
                    case "COMP_PROTOCOLO_RECEPCION" -> "Protocolo de Atención y Recepción";
                    case "COMP_APP_GESTION" -> "Aplicación Web de Gestión y Repuestos";
                    default -> rs.getString("nombre");
                };
            }
            long id = rs.getLong("id");
            return new CompetenciaChip(id, grupo, etiqueta, seleccionadas.contains(id));
        });
    }

    private List<Long> competenciasDe(long cursoId) {
        return jdbc.query("SELECT competencia_id FROM cursos_competencias WHERE curso_id = ?",
                (rs, row) -> rs.getLong("competencia_id"), cursoId);
    }

    private void reemplazarCompetencias(long cursoId, List<Long> competencias) {
        jdbc.update("DELETE FROM cursos_competencias WHERE curso_id = ?", cursoId);
        if (competencias == null) {
            return;
        }
        for (Long competenciaId : competencias.stream().distinct().toList()) {
            if (competenciaId == null) {
                continue;
            }
            Integer existe = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM competencias WHERE id = ? AND activa = TRUE", Integer.class, competenciaId);
            if (existe == null || existe == 0) {
                throw new ReglaNegocioException("Hay una competencia que no está activa.");
            }
            jdbc.update("INSERT INTO cursos_competencias (curso_id, competencia_id) VALUES (?, ?)", cursoId, competenciaId);
        }
    }

    private void exigirModulo(long cursoId, long moduloId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM modulos WHERE id = ? AND curso_id = ?", Integer.class, moduloId, cursoId);
        if (n == null || n == 0) {
            throw new ReglaNegocioException("El módulo no pertenece a este curso.");
        }
    }

    private void exigirLeccion(long cursoId, long leccionId) {
        Integer n = jdbc.queryForObject("""
                SELECT COUNT(*) FROM lecciones l
                JOIN modulos m ON m.id = l.modulo_id
                WHERE l.id = ? AND m.curso_id = ?
                """, Integer.class, leccionId, cursoId);
        if (n == null || n == 0) {
            throw new ReglaNegocioException("La lección no pertenece a este curso.");
        }
    }

    private int contarModulos(long cursoId) {
        Integer n = jdbc.queryForObject(
                "SELECT COUNT(*) FROM modulos WHERE curso_id = ? AND activo = TRUE", Integer.class, cursoId);
        return n == null ? 0 : n;
    }

    private int contarLecciones(long cursoId) {
        Integer n = jdbc.queryForObject("""
                SELECT COUNT(*) FROM lecciones l
                JOIN modulos m ON m.id = l.modulo_id
                WHERE m.curso_id = ? AND l.activo = TRUE AND m.activo = TRUE
                """, Integer.class, cursoId);
        return n == null ? 0 : n;
    }

    private int siguiente(String sql, long padre) {
        Integer n = jdbc.queryForObject(sql, Integer.class, padre);
        return n == null ? 1 : n;
    }

    private boolean existeCodigo(String codigo, Long excepto) {
        Integer n = excepto == null
                ? jdbc.queryForObject("SELECT COUNT(*) FROM cursos WHERE codigo = ?", Integer.class, codigo)
                : jdbc.queryForObject("SELECT COUNT(*) FROM cursos WHERE codigo = ? AND id <> ?", Integer.class, codigo, excepto);
        return n != null && n > 0;
    }

    private String codigoActual(long cursoId) {
        String codigo = jdbc.query("SELECT codigo FROM cursos WHERE id = ?", rs -> rs.next() ? rs.getString(1) : null, cursoId);
        return codigo == null ? "#" + cursoId : codigo;
    }

    private String generarCodigo(String nombre) {
        String normalizado = java.text.Normalizer.normalize(nombre, java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase(Locale.ROOT);
        StringBuilder prefijo = new StringBuilder();
        for (String palabra : normalizado.split("[^A-Z0-9]+")) {
            if (palabra.length() >= 3 && prefijo.length() < 4) {
                prefijo.append(palabra, 0, Math.min(4 - prefijo.length(), palabra.length()));
            }
        }
        String base = prefijo.length() == 0 ? "CURSO" : prefijo.toString();
        Integer siguiente = jdbc.queryForObject("SELECT COALESCE(MAX(id), 0) + 1 FROM cursos", Integer.class);
        int numero = siguiente == null ? 1 : siguiente;
        String codigo = String.format("%s-%03d", base, numero);
        while (existeCodigo(codigo, null)) {
            numero++;
            codigo = String.format("%s-%03d", base, numero);
        }
        return codigo;
    }

    private long exigirInstructor(Actor actor) {
        if (!actor.tieneRol("ROLE_INSTRUCTOR")) {
            throw new AccesoDenegadoException("Solo un instructor puede crear cursos.");
        }
        return actor.getUsuarioId();
    }

    private void auditar(Actor actor, TipoEventoAuditoria tipo, String descripcion, String recurso) {
        auditoria.registrar(actor.getUsuarioId(), actor.getUsername(), tipo, descripcion, null, recurso);
    }

    @Transactional
    public void cambiarEstado(long cursoId, String estado, Actor actor, String ip) {
        acceso.exigirEdicion(cursoId, actor);
        if ("PUBLICADO".equalsIgnoreCase(estado)) {
            publicar(cursoId, actor, ip);
            return;
        }
        aplicarEstado(cursoId, estado, actor);
    }

    public long cursoDeModulo(long moduloId) {
        Long cursoId = jdbc.query("SELECT curso_id FROM modulos WHERE id = ?",
                rs -> rs.next() ? rs.getLong(1) : null, moduloId);
        if (cursoId == null) {
            throw new RecursoNoEncontradoException("No encontramos el módulo.");
        }
        return cursoId;
    }

    public long cursoDeLeccion(long leccionId) {
        Long cursoId = jdbc.query("""
                SELECT m.curso_id FROM lecciones l
                JOIN modulos m ON m.id = l.modulo_id
                WHERE l.id = ?
                """, rs -> rs.next() ? rs.getLong(1) : null, leccionId);
        if (cursoId == null) {
            throw new RecursoNoEncontradoException("No encontramos la lección.");
        }
        return cursoId;
    }

    private static DatosCurso validarDatos(SolicitudCurso solicitud) {
        String codigoLimpio = solicitud.codigo() == null ? "" : solicitud.codigo().trim().toUpperCase(Locale.ROOT);
        String codigoOk = codigoLimpio.isEmpty() ? null : codigoLimpio;
        if (codigoOk != null && !codigoOk.matches("[A-Z0-9-]{3,40}")) {
            throw new ReglaNegocioException("El código del curso usa de 3 a 40 letras, números o guiones, sin espacios.");
        }
        String nombreLimpio = solicitud.nombre() == null ? "" : solicitud.nombre().trim();
        if (nombreLimpio.length() < 3 || nombreLimpio.length() > 200) {
            throw new ReglaNegocioException("Indica el nombre del programa (entre 3 y 200 caracteres).");
        }
        String descripcionLimpia = solicitud.descripcion() == null ? "" : solicitud.descripcion().trim();
        if (descripcionLimpia.length() < 10 || descripcionLimpia.length() > 2000) {
            throw new ReglaNegocioException("Describe el alcance del curso (entre 10 y 2000 caracteres).");
        }
        String nivelOk = solicitud.nivel() == null || solicitud.nivel().isBlank()
                ? "NIVEL INTERMEDIO"
                : solicitud.nivel().trim().toUpperCase(Locale.ROOT);
        if (!nivelOk.startsWith("NIVEL ")) {
            nivelOk = "NIVEL " + nivelOk;
        }
        nivelOk = nivelOk.replace("BÁSICO", "BASICO");
        if (!NIVELES.contains(nivelOk)) {
            throw new ReglaNegocioException("Selecciona un nivel válido: básico, intermedio o avanzado.");
        }
        String audienciaOk = solicitud.audienciaObjetivo() == null || solicitud.audienciaObjetivo().isBlank()
                ? "TODOS"
                : solicitud.audienciaObjetivo().trim().toUpperCase(Locale.ROOT);
        if (!AUDIENCIAS.contains(audienciaOk)) {
            throw new ReglaNegocioException("Selecciona una audiencia válida: técnicos, recepción o todos.");
        }
        Integer meses = solicitud.sinVencimiento() ? null : (solicitud.vigenciaMeses() == null ? Integer.valueOf(12) : solicitud.vigenciaMeses());
        if (meses != null && (meses <= 0 || meses > 120)) {
            throw new ReglaNegocioException("La vigencia debe estar entre 1 y 120 meses, o marca el curso sin vencimiento.");
        }
        return new DatosCurso(codigoOk, nombreLimpio, descripcionLimpia, nivelOk, audienciaOk, meses);
    }

    private static String exigirTexto(String valor, int maximo, String mensaje) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.isEmpty() || limpio.length() > maximo) {
            throw new ReglaNegocioException(mensaje);
        }
        return limpio;
    }

    private long insertar(String sql, org.springframework.jdbc.core.PreparedStatementSetter valores) {
        KeyHolder holder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"id"});
            valores.setValues(ps);
            return ps;
        }, holder);
        return idDe(holder);
    }

    private static long idDe(KeyHolder holder) {
        try {
            Number key = holder.getKey();
            if (key != null) {
                return key.longValue();
            }
        } catch (RuntimeException ignored) {
            Map<String, Object> claves = holder.getKeyList().isEmpty() ? Map.of() : holder.getKeyList().get(0);
            for (Object valor : claves.values()) {
                if (valor instanceof Number numero) {
                    return numero.longValue();
                }
            }
        }
        if (!holder.getKeyList().isEmpty()) {
            for (Object valor : holder.getKeyList().get(0).values()) {
                if (valor instanceof Number numero) {
                    return numero.longValue();
                }
            }
        }
        throw new IllegalStateException("No se obtuvo el identificador generado.");
    }

    private record DatosCurso(String codigo, String nombre, String descripcion, String nivel, String audiencia, Integer vigencia) {
    }

    private record DatosCursoLeidos(
            String codigo, String nombre, String descripcion, String nivel, String audiencia, String estado,
            Integer vigencia, String imagenPortada, long instructorId) {
    }

}
