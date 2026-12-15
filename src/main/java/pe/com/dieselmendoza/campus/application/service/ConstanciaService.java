package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.AccesoDenegadoException;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.RequisitosConstancia;
import pe.com.dieselmendoza.campus.domain.port.in.ConstanciaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.ConstanciaPort;
import pe.com.dieselmendoza.campus.domain.port.out.NotificacionesPort;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Regla de certificación: una constancia solo se emite cuando el participante completó el 100 % de las
 * lecciones y tiene un intento aprobado en todas las evaluaciones publicadas del curso.
 * Nunca se emite al inscribirse ni tras un intento desaprobado.
 */
@Service
public class ConstanciaService implements ConstanciaUseCase {

    /** Nota de un curso sin evaluaciones publicadas: se certifica por cumplir todas las lecciones. */
    private static final BigDecimal NOTA_SIN_EVALUACIONES = new BigDecimal("20.00");

    private final ConstanciaPort puerto;
    private final NotificacionesPort notificaciones;

    public ConstanciaService(ConstanciaPort puerto, NotificacionesPort notificaciones) {
        this.puerto = puerto;
        this.notificaciones = notificaciones;
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public Map<String, Object> misConstancias(Actor actor) {
        Map<String, Object> cuerpo = puerto.misConstancias(actor);
        if (cuerpo.get("cursos") instanceof List<?> cursos) {
            for (Object item : cursos) {
                Map<String, Object> curso = (Map<String, Object>) item;
                boolean emitida = Boolean.TRUE.equals(curso.get("emitida"));
                RequisitosConstancia requisitos = puerto.requisitos(actor.getUsuarioId(), ((Number) curso.get("id")).longValue());
                curso.put("puedeEmitir", emitida || requisitos.cumple());
                curso.put("requisitoPendiente", emitida ? "" : requisitos.detallePendiente());
                curso.put("leccionesPendientes", emitida ? 0 : requisitos.leccionesPendientes().size());
                curso.put("evaluacionesPendientes", emitida ? 0 : requisitos.evaluacionesPendientes().size());
            }
        }
        return cuerpo;
    }

    @Override
    public Map<String, Object> todas(Actor actor) {
        return puerto.todas(actor);
    }

    @Override
    @Transactional
    public Map<String, Object> emitir(Long usuarioId, long cursoId, Actor actor) {
        boolean admin = actor.tieneRol("ROLE_ADMIN");
        long destino = usuarioId == null ? actor.getUsuarioId() : usuarioId;
        if (!admin && destino != actor.getUsuarioId()) {
            throw new AccesoDenegadoException("Solo la jefatura puede emitir una constancia para otro colaborador.");
        }
        if (!admin && !puerto.inscrito(destino, cursoId)) {
            throw new AccesoDenegadoException("Solo puedes generar el certificado de un curso en el que estás inscrito.");
        }
        Map<String, Object> existente = puerto.existente(destino, cursoId, admin);
        if (existente != null) {
            return existente;
        }
        RequisitosConstancia requisitos = puerto.requisitos(destino, cursoId);
        if (!requisitos.cumple()) {
            throw new ReglaNegocioException("Aún no se puede emitir la constancia. " + requisitos.detallePendiente());
        }
        return registrar(destino, cursoId, requisitos, actor.getUsuarioId(), admin);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> requisitos(long usuarioId, long cursoId, Actor actor) {
        boolean admin = actor.tieneRol("ROLE_ADMIN");
        if (!admin && usuarioId != actor.getUsuarioId()) {
            throw new AccesoDenegadoException("Solo puedes consultar los requisitos de tu propia constancia.");
        }
        RequisitosConstancia requisitos = puerto.requisitos(usuarioId, cursoId);
        Map<String, Object> cuerpo = new java.util.LinkedHashMap<>();
        cuerpo.put("cumple", requisitos.cumple());
        cuerpo.put("detalle", requisitos.detallePendiente());
        cuerpo.put("leccionesPendientes", requisitos.leccionesPendientes().size());
        cuerpo.put("evaluacionesPendientes", requisitos.evaluacionesPendientes().size());
        return cuerpo;
    }

    @Override
    @Transactional
    public Map<String, Object> emitirSiCumple(long usuarioId, long cursoId) {
        if (!puerto.inscrito(usuarioId, cursoId)) {
            return null;
        }
        Map<String, Object> existente = puerto.existente(usuarioId, cursoId, false);
        if (existente != null) {
            return existente;
        }
        RequisitosConstancia requisitos = puerto.requisitos(usuarioId, cursoId);
        if (!requisitos.cumple()) {
            return null;
        }
        return registrar(usuarioId, cursoId, requisitos, usuarioId, false);
    }

    @Override
    public Map<String, Object> verificar(String codigo) {
        return puerto.verificar(codigo);
    }

    @Override
    public byte[] pdf(String codigo) {
        return puerto.pdf(codigo);
    }

    private Map<String, Object> registrar(long usuarioId, long cursoId, RequisitosConstancia requisitos, long emisorId, boolean conTitular) {
        BigDecimal promedio = requisitos.notaPromedio();
        Map<String, Object> creada = puerto.registrar(
                usuarioId, cursoId, requisitos.intentoDeReferencia(),
                promedio == null ? NOTA_SIN_EVALUACIONES : promedio, emisorId, conTitular);
        notificaciones.notificar(usuarioId, "EVALUACION_APROBADA", "Curso aprobado: constancia disponible",
                "Aprobaste el curso " + creada.get("cursoTitulo") + ". Tu constancia " + creada.get("codigoVerificacion")
                        + " ya está en Mis constancias.");
        return creada;
    }
}
