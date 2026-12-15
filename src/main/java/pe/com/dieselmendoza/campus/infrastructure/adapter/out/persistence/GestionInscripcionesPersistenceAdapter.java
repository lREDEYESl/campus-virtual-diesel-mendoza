package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.AccesoDenegadoException;
import pe.com.dieselmendoza.campus.domain.exception.RecursoNoEncontradoException;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.AltaColaborador;
import pe.com.dieselmendoza.campus.domain.model.ResultadoInscripcion;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.GestionInscripcionesPort;
import pe.com.dieselmendoza.campus.domain.port.out.NotificacionesPort;

@Service
public class GestionInscripcionesPersistenceAdapter implements GestionInscripcionesPort {

    private static final Set<String> ROLES_OPERATIVOS = Set.of("ROLE_TECNICO", "ROLE_RECEPCIONISTA");

    private final JdbcTemplate jdbc;
    private final CursoAcceso acceso;
    private final AuditoriaUseCase auditoria;
    private final NotificacionesPort notificaciones;

    public GestionInscripcionesPersistenceAdapter(
            JdbcTemplate jdbc,
            CursoAcceso acceso,
            AuditoriaUseCase auditoria,
            NotificacionesPort notificaciones) {
        this.jdbc = jdbc;
        this.acceso = acceso;
        this.auditoria = auditoria;
        this.notificaciones = notificaciones;
    }

    @Transactional
    public int individual(long cursoId, long usuarioId, Actor actor, String ip) {
        acceso.exigirEdicion(cursoId, actor);
        Integer activo = jdbc.queryForObject(
                "SELECT COUNT(*) FROM usuarios WHERE id = ? AND activo = TRUE", Integer.class, usuarioId);
        if (activo == null || activo == 0) {
            throw new ReglaNegocioException("Selecciona un colaborador activo.");
        }
        int creadas = insertarSiFalta(cursoId, usuarioId, actor.getUsuarioId(), "INDIVIDUAL", null);
        if (creadas == 0) {
            throw new ReglaNegocioException("Ese colaborador ya está inscrito en el curso.");
        }
        auditar(cursoId, actor, ip, "Inscripción individual.");
        return creadas;
    }

    @Transactional
    public int porRol(long cursoId, String rol, Actor actor, String ip) {
        acceso.exigirEdicion(cursoId, actor);
        if (rol == null || !AltaColaborador.ROLES.contains(rol)) {
            throw new ReglaNegocioException("Selecciona un rol del taller para la inscripción masiva.");
        }
        Long rolId = jdbc.query("SELECT id FROM roles WHERE codigo = ?", rs -> rs.next() ? rs.getLong("id") : null, rol);
        if (rolId == null) {
            throw new RecursoNoEncontradoException("No encontramos ese rol.");
        }
        int creadas = jdbc.update("""
                INSERT INTO inscripciones (curso_id, usuario_id, inscrito_por, origen, rol_origen_id, estado, avance_porcentaje, inscrito_en)
                SELECT ?, u.id, ?, 'POR_ROL', ?, 'ACTIVA', 0, CURRENT_TIMESTAMP
                FROM usuarios u
                JOIN usuarios_roles ur ON ur.usuario_id = u.id
                WHERE ur.rol_id = ? AND u.activo = TRUE
                  AND NOT EXISTS (
                      SELECT 1 FROM inscripciones i WHERE i.curso_id = ? AND i.usuario_id = u.id
                  )
                """, cursoId, actor.getUsuarioId(), rolId, rolId, cursoId);
        auditar(cursoId, actor, ip, "Inscripción masiva por rol " + rol + " (" + creadas + ").");
        return creadas;
    }

    @Override
    @Transactional
    public ResultadoInscripcion inscribirPersonal(long cursoId, List<Long> usuarioIds, Actor actor, String ip) {
        exigirAdministrador(actor);
        String curso = cursoPublicado(cursoId);
        if (usuarioIds == null || usuarioIds.isEmpty()) {
            throw new ReglaNegocioException("Selecciona al menos un colaborador.");
        }
        Set<Long> unicos = new LinkedHashSet<>(usuarioIds);
        int inscritos = 0;
        int yaInscritos = 0;
        for (Long usuarioId : unicos) {
            if (usuarioId == null || !esOperativoActivo(usuarioId)) {
                throw new ReglaNegocioException("Solo puedes inscribir personal activo con rol de técnico o recepción.");
            }
            if (aplicar(cursoId, usuarioId, actor.getUsuarioId(), "INDIVIDUAL", null)) {
                avisarAsignacion(usuarioId, curso);
                inscritos++;
            } else {
                yaInscritos++;
            }
        }
        auditarAdmin(cursoId, actor, ip, curso, inscritos, yaInscritos);
        return new ResultadoInscripcion(inscritos, yaInscritos);
    }

    @Override
    @Transactional
    public ResultadoInscripcion inscribirPorRol(long cursoId, String rol, Actor actor, String ip) {
        exigirAdministrador(actor);
        String curso = cursoPublicado(cursoId);
        if (rol == null || !ROLES_OPERATIVOS.contains(rol)) {
            throw new ReglaNegocioException("Selecciona el rol Técnico o Recepción.");
        }
        Long rolId = jdbc.query("SELECT id FROM roles WHERE codigo = ?", rs -> rs.next() ? rs.getLong("id") : null, rol);
        if (rolId == null) {
            throw new RecursoNoEncontradoException("No encontramos ese rol.");
        }
        List<Long> usuarios = jdbc.query("""
                SELECT DISTINCT u.id
                FROM usuarios u
                JOIN usuarios_roles ur ON ur.usuario_id = u.id
                WHERE ur.rol_id = ? AND u.activo = TRUE
                ORDER BY u.id
                """, (rs, row) -> rs.getLong("id"), rolId);
        int inscritos = 0;
        int yaInscritos = 0;
        for (Long usuarioId : usuarios) {
            if (aplicar(cursoId, usuarioId, actor.getUsuarioId(), "POR_ROL", rolId)) {
                avisarAsignacion(usuarioId, curso);
                inscritos++;
            } else {
                yaInscritos++;
            }
        }
        auditarAdmin(cursoId, actor, ip, curso, inscritos, yaInscritos);
        return new ResultadoInscripcion(inscritos, yaInscritos);
    }

    private int insertarSiFalta(long cursoId, long usuarioId, long actorId, String origen, Long rolId) {
        Integer ya = jdbc.queryForObject(
                "SELECT COUNT(*) FROM inscripciones WHERE curso_id = ? AND usuario_id = ?",
                Integer.class, cursoId, usuarioId);
        if (ya != null && ya > 0) {
            return 0;
        }
        jdbc.update("""
                INSERT INTO inscripciones (curso_id, usuario_id, inscrito_por, origen, rol_origen_id, estado, avance_porcentaje, inscrito_en)
                VALUES (?, ?, ?, ?, ?, 'ACTIVA', 0, CURRENT_TIMESTAMP)
                """, ps -> {
            ps.setLong(1, cursoId);
            ps.setLong(2, usuarioId);
            ps.setLong(3, actorId);
            ps.setString(4, origen);
            if (rolId == null) {
                ps.setNull(5, java.sql.Types.BIGINT);
            } else {
                ps.setLong(5, rolId);
            }
        });
        return 1;
    }

    /** @return true si quedó inscrito (alta o reactivación); false si ya tenía inscripción activa. */
    private boolean aplicar(long cursoId, long usuarioId, long actorId, String origen, Long rolId) {
        String estado = jdbc.query(
                "SELECT estado FROM inscripciones WHERE curso_id = ? AND usuario_id = ?",
                rs -> rs.next() ? rs.getString("estado") : null, cursoId, usuarioId);
        if ("ACTIVA".equals(estado)) {
            return false;
        }
        if ("RETIRADA".equals(estado)) {
            jdbc.update("""
                    UPDATE inscripciones
                    SET estado = 'ACTIVA', inscrito_por = ?, origen = ?, rol_origen_id = ?, inscrito_en = CURRENT_TIMESTAMP
                    WHERE curso_id = ? AND usuario_id = ? AND estado = 'RETIRADA'
                    """, ps -> {
                ps.setLong(1, actorId);
                ps.setString(2, origen);
                if (rolId == null) {
                    ps.setNull(3, java.sql.Types.BIGINT);
                } else {
                    ps.setLong(3, rolId);
                }
                ps.setLong(4, cursoId);
                ps.setLong(5, usuarioId);
            });
            return true;
        }
        insertarSiFalta(cursoId, usuarioId, actorId, origen, rolId);
        return true;
    }

    private void exigirAdministrador(Actor actor) {
        if (!acceso.esAdmin(actor)) {
            throw new AccesoDenegadoException("Solo el administrador puede inscribir personal desde este panel.");
        }
    }

    private String cursoPublicado(long cursoId) {
        String fila = jdbc.query("""
                SELECT nombre, estado FROM cursos WHERE id = ?
                """, rs -> rs.next() ? rs.getString("estado") + "\n" + rs.getString("nombre") : null, cursoId);
        if (fila == null) {
            throw new RecursoNoEncontradoException("No encontramos el curso.");
        }
        int corte = fila.indexOf('\n');
        String estado = fila.substring(0, corte);
        if (!"PUBLICADO".equals(estado)) {
            throw new ReglaNegocioException("Solo se puede inscribir personal en cursos publicados.");
        }
        return fila.substring(corte + 1);
    }

    private boolean esOperativoActivo(long usuarioId) {
        Integer ok = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM usuarios u
                JOIN usuarios_roles ur ON ur.usuario_id = u.id
                JOIN roles r ON r.id = ur.rol_id
                WHERE u.id = ? AND u.activo = TRUE AND r.codigo IN ('ROLE_TECNICO', 'ROLE_RECEPCIONISTA')
                """, Integer.class, usuarioId);
        return ok != null && ok > 0;
    }

    private void avisarAsignacion(long usuarioId, String curso) {
        notificaciones.notificar(usuarioId, "CURSO_ASIGNADO", "Curso asignado",
                "Te inscribieron en el curso " + curso + ".");
    }

    private void auditarAdmin(long cursoId, Actor actor, String ip, String curso, int inscritos, int yaInscritos) {
        auditoria.registrar(
                actor.getUsuarioId(),
                actor.getUsername(),
                TipoEventoAuditoria.INSCRIPCION_CURSO,
                "Inscripción administrativa en «" + curso + "»: " + inscritos + " inscritos, " + yaInscritos + " ya inscritos.",
                ip,
                "/admin/cursos/" + cursoId + "/inscripciones");
    }

    private void auditar(long cursoId, Actor actor, String ip, String detalle) {
        auditoria.registrar(
                actor.getUsuarioId(),
                actor.getUsername(),
                TipoEventoAuditoria.INSCRIPCION_CURSO,
                detalle,
                ip,
                "/instructor/cursos/" + cursoId + "/inscripciones");
    }
}
