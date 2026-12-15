package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.RecursoNoEncontradoException;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.DatosCertificado;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.RequisitosConstancia;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.ConstanciaPort;
import pe.com.dieselmendoza.campus.domain.port.out.GeneradorCertificadoPort;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Constancia;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.ConstanciaRepository;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Curso;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.CursoRepository;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.SqlDialecto;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Usuario;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.UsuarioRepository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ConstanciaPersistenceAdapter implements ConstanciaPort {

    private final ConstanciaRepository constancias;
    private final UsuarioRepository usuarios;
    private final CursoRepository cursos;
    private final GeneradorCertificadoPort pdf;
    private final JdbcTemplate jdbc;
    private final AuditoriaUseCase auditoria;

    public ConstanciaPersistenceAdapter(
            ConstanciaRepository constancias,
            UsuarioRepository usuarios,
            CursoRepository cursos,
            GeneradorCertificadoPort pdf,
            JdbcTemplate jdbc,
            AuditoriaUseCase auditoria) {
        this.constancias = constancias;
        this.usuarios = usuarios;
        this.cursos = cursos;
        this.pdf = pdf;
        this.jdbc = jdbc;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> misConstancias(Actor actor) {
        List<Map<String, Object>> emitidas = constancias.listarDeUsuario(actor.getUsuarioId()).stream()
                .map(constancia -> ficha(constancia, false))
                .toList();
        List<Map<String, Object>> inscritos = jdbc.query("""
                SELECT c.id AS id, c.codigo AS codigo, c.nombre AS nombre, c.nivel AS nivel
                FROM inscripciones i
                JOIN cursos c ON c.id = i.curso_id
                WHERE i.usuario_id = ? AND i.estado = 'ACTIVA'
                ORDER BY c.codigo
                """, (rs, row) -> {
            String codigo = rs.getString("codigo");
            Map<String, Object> curso = new LinkedHashMap<>();
            curso.put("id", rs.getLong("id"));
            curso.put("codigo", codigo);
            curso.put("nombre", rs.getString("nombre"));
            curso.put("nivel", rs.getString("nivel"));
            curso.put("emitida", emitidas.stream().anyMatch(item -> codigo.equals(item.get("cursoCodigo"))));
            return curso;
        }, actor.getUsuarioId());
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("constancias", emitidas);
        cuerpo.put("cursos", inscritos);
        return cuerpo;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> todas(Actor actor) {
        exigirAdmin(actor);
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("constancias", constancias.listarTodas().stream().map(constancia -> ficha(constancia, true)).toList());
        cuerpo.put("personas", usuarios.listarConRoles().stream().map(usuario -> Map.<String, Object>of(
                "id", usuario.getId(),
                "nombre", usuario.getNombreCompleto(),
                "correo", usuario.getCorreo(),
                "puesto", usuario.getPuesto())).toList());
        cuerpo.put("cursos", cursos.publicados().stream().map(curso -> Map.<String, Object>of(
                "id", curso.getId(),
                "codigo", curso.getCodigo(),
                "nombre", curso.getNombre(),
                "nivel", curso.getNivel())).toList());
        return cuerpo;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean inscrito(long usuarioId, long cursoId) {
        Integer total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM inscripciones WHERE usuario_id = ? AND curso_id = ? AND estado = 'ACTIVA'",
                Integer.class, usuarioId, cursoId);
        return total != null && total > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> existente(long usuarioId, long cursoId, boolean conTitular) {
        return constancias.buscarPorUsuarioYCurso(usuarioId, cursoId)
                .map(constancia -> ficha(constancia, conTitular))
                .orElse(null);
    }

    @Override
    @Transactional(readOnly = true)
    public RequisitosConstancia requisitos(long usuarioId, long cursoId) {
        Integer existe = jdbc.queryForObject("SELECT COUNT(*) FROM cursos WHERE id = ?", Integer.class, cursoId);
        if (existe == null || existe == 0) {
            throw new RecursoNoEncontradoException("No encontramos el curso.");
        }
        Integer totalLecciones = jdbc.queryForObject("""
                SELECT COUNT(*) FROM lecciones l
                JOIN modulos m ON m.id = l.modulo_id
                WHERE m.curso_id = ? AND l.activo = TRUE AND m.activo = TRUE
                """, Integer.class, cursoId);
        List<String> pendientes = jdbc.query("""
                SELECT l.titulo FROM lecciones l
                JOIN modulos m ON m.id = l.modulo_id
                WHERE m.curso_id = ? AND l.activo = TRUE AND m.activo = TRUE
                  AND NOT EXISTS (
                      SELECT 1 FROM progreso_lecciones p
                      JOIN inscripciones i ON i.id = p.inscripcion_id
                      WHERE p.leccion_id = l.id AND p.completada = TRUE
                        AND i.usuario_id = ? AND i.curso_id = m.curso_id AND i.estado = 'ACTIVA'
                  )
                ORDER BY m.orden, l.orden
                """, (rs, row) -> rs.getString(1), cursoId, usuarioId);
        List<RequisitosConstancia.EvaluacionRequerida> publicadas = jdbc.query("""
                SELECT id, titulo, nota_minima FROM evaluaciones
                WHERE curso_id = ? AND estado = 'PUBLICADA'
                ORDER BY id
                """, (rs, row) -> new RequisitosConstancia.EvaluacionRequerida(
                rs.getLong("id"), rs.getString("titulo"), rs.getBigDecimal("nota_minima"), null, null), cursoId);
        List<RequisitosConstancia.EvaluacionRequerida> evaluaciones = new java.util.ArrayList<>();
        for (RequisitosConstancia.EvaluacionRequerida evaluacion : publicadas) {
            // Solo cuenta un intento cerrado como APROBADO cuya nota alcanza la mínima vigente.
            evaluaciones.add(jdbc.query("""
                    SELECT id, nota_final FROM intentos_examen
                    WHERE evaluacion_id = ? AND usuario_id = ? AND estado = 'APROBADO' AND nota_final >= ?
                    ORDER BY nota_final DESC, id DESC
                    """ + SqlDialecto.limite(1), rs -> rs.next()
                    ? new RequisitosConstancia.EvaluacionRequerida(
                            evaluacion.id(), evaluacion.titulo(), evaluacion.notaMinima(), rs.getBigDecimal("nota_final"), rs.getLong("id"))
                    : evaluacion, evaluacion.id(), usuarioId, evaluacion.notaMinima()));
        }
        return new RequisitosConstancia(totalLecciones == null ? 0 : totalLecciones, pendientes, evaluaciones);
    }

    @Override
    @Transactional
    public Map<String, Object> registrar(long usuarioId, long cursoId, Long intentoId, BigDecimal nota, long emisorId, boolean conTitular) {
        Usuario usuario = usuarios.findById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos al colaborador."));
        Curso curso = cursos.findById(cursoId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos el curso."));
        Constancia guardada = constancias.save(
                Constancia.emitir(usuario, curso, intentoId, nota, RelojCampus.ahora(), codigoLibre()));
        auditoria.registrar(emisorId, usuario.getCorreo(), TipoEventoAuditoria.CONSTANCIA_EMITIDA,
                "Constancia emitida para " + usuario.getNombreCompleto() + " en el curso " + curso.getCodigo()
                        + " con nota " + nota + ".",
                null, "/api/constancias/emitir");
        return ficha(guardada, conTitular);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> verificar(String codigo) {
        Constancia constancia = exigir(codigo);
        return ficha(constancia, true);
    }

    @Transactional(readOnly = true)
    public byte[] pdf(String codigo) {
        Constancia c = exigir(codigo);
        return pdf.generar(new DatosCertificado(
                c.getCodigoVerificacion(), c.getUsuario().getNombreCompleto(), c.getUsuario().getDni(),
                c.getUsuario().getPuesto(), c.getCurso().getNombre(), c.getCurso().getCodigo(),
                c.getCurso().getNivel(), c.getFechaEmision(), c.getFechaVencimiento(),
                c.vigente(RelojCampus.ahora())));
    }

    private Constancia exigir(String codigo) {
        String limpio = codigo == null ? "" : codigo.trim().toUpperCase();
        return constancias.buscarPorCodigo(limpio)
                .orElseThrow(() -> new RecursoNoEncontradoException("No existe una constancia con ese código."));
    }

    private Map<String, Object> ficha(Constancia constancia, boolean conTitular) {
        LocalDateTime ahora = RelojCampus.ahora();
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("id", constancia.getId());
        cuerpo.put("codigoVerificacion", constancia.getCodigoVerificacion());
        if (conTitular) {
            cuerpo.put("nombreCompleto", constancia.getUsuario().getNombreCompleto());
            cuerpo.put("dniCe", constancia.getUsuario().getDni());
            cuerpo.put("puestoArea", constancia.getUsuario().getPuesto());
        }
        cuerpo.put("cursoId", constancia.getCurso().getId());
        cuerpo.put("cursoCodigo", constancia.getCurso().getCodigo());
        cuerpo.put("cursoTitulo", constancia.getCurso().getNombre());
        cuerpo.put("cursoNivel", constancia.getCurso().getNivel());
        cuerpo.put("notaObtenida", constancia.getNotaObtenida());
        cuerpo.put("fechaEmision", constancia.getFechaEmision());
        cuerpo.put("fechaVencimiento", constancia.getFechaVencimiento());
        boolean vigente = constancia.vigente(ahora);
        cuerpo.put("vigente", vigente);
        cuerpo.put("estado", vigente ? "VIGENTE" : "VENCIDA");
        cuerpo.put("urlDescargaPdf", "/api/constancias/public/" + constancia.getCodigoVerificacion() + "/pdf");
        cuerpo.put("urlVerificacion", "/verificar/" + constancia.getCodigoVerificacion());
        return cuerpo;
    }

    private String codigoLibre() {
        for (int intento = 0; intento < 8; intento++) {
            String codigo = Constancia.nuevoCodigo();
            if (!constancias.existsByCodigoVerificacion(codigo)) {
                return codigo;
            }
        }
        throw new ReglaNegocioException("No se pudo reservar un código de verificación.");
    }

    private static void exigirAdmin(Actor actor) {
        if (!esAdmin(actor)) {
            throw new ReglaNegocioException("Solo la jefatura puede ver todas las constancias.");
        }
    }

    private static boolean esAdmin(Actor actor) {
        return actor.tieneRol("ROLE_ADMIN") || actor.tieneRol("ADMIN");
    }

}
