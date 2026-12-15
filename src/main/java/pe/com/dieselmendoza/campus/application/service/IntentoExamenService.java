package pe.com.dieselmendoza.campus.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.model.NotaManual;
import pe.com.dieselmendoza.campus.domain.model.RespuestaEntrada;
import pe.com.dieselmendoza.campus.domain.port.in.ConstanciaUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.IntentoExamenUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.IntentoExamenPort;
import pe.com.dieselmendoza.campus.domain.port.out.NotificacionesPort;

import java.util.List;
import java.util.Map;

/**
 * Intentos de evaluación. Cuando un intento queda aprobado revisa si el participante ya cumple todo el curso;
 * solo entonces se emite la constancia. Un intento desaprobado nunca la emite.
 */
@Service
public class IntentoExamenService implements IntentoExamenUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(IntentoExamenService.class);

    private final IntentoExamenPort puerto;
    private final ConstanciaUseCase constancias;
    private final NotificacionesPort notificaciones;

    public IntentoExamenService(IntentoExamenPort puerto, ConstanciaUseCase constancias, NotificacionesPort notificaciones) {
        this.puerto = puerto;
        this.constancias = constancias;
        this.notificaciones = notificaciones;
    }

    @Override
    public List<Map<String, Object>> deCurso(long cursoId, Actor actor) {
        return puerto.deCurso(cursoId, actor);
    }

    @Override
    public Map<String, Object> iniciar(long evaluacionId, Actor actor) {
        return puerto.iniciar(evaluacionId, actor);
    }

    @Override
    public Map<String, Object> autoguardar(long intentoId, List<RespuestaEntrada> respuestas, Actor actor) {
        return trasCierre(puerto.autoguardar(intentoId, respuestas, actor));
    }

    @Override
    public Map<String, Object> adjuntar(long intentoId, long preguntaId, ArchivoSubido archivo, Actor actor) {
        return puerto.adjuntar(intentoId, preguntaId, archivo, actor);
    }

    @Override
    public Map<String, Object> enviar(long intentoId, Actor actor, String ip) {
        return trasCierre(puerto.enviar(intentoId, actor, ip));
    }

    @Override
    public Map<String, Object> detalleInstructor(long intentoId, Actor actor) {
        return puerto.detalleInstructor(intentoId, actor);
    }

    @Override
    public Map<String, Object> calificar(long intentoId, List<NotaManual> notas, Actor actor, String ip) {
        Map<String, Object> cuerpo = trasCierre(puerto.calificar(intentoId, notas, actor, ip));
        avisarCalificacion(cuerpo);
        return cuerpo;
    }

    @Override
    public Map<String, Object> solicitarIntento(long evaluacionId, String motivo, Actor actor) {
        Map<String, Object> cuerpo = puerto.solicitarIntento(evaluacionId, motivo, actor);
        if (cuerpo.get("instructorId") instanceof Number instructor) {
            notificaciones.notificar(instructor.longValue(), "SOLICITUD_INTENTO",
                    "Solicitud de intento adicional",
                    String.valueOf(cuerpo.getOrDefault("textoInstructor", "Un alumno solicita un intento adicional.")));
        }
        cuerpo.remove("instructorId");
        cuerpo.remove("textoInstructor");
        return cuerpo;
    }

    @Override
    public List<Map<String, Object>> solicitudesPendientes(Actor actor) {
        return puerto.solicitudesPendientes(actor);
    }

    @Override
    public Map<String, Object> resolverSolicitud(long solicitudId, boolean aprobar, String comentario, Actor actor) {
        Map<String, Object> cuerpo = puerto.resolverSolicitud(solicitudId, aprobar, comentario, actor);
        if (cuerpo.get("usuarioId") instanceof Number alumno) {
            String curso = String.valueOf(cuerpo.getOrDefault("curso", "tu curso"));
            String evaluacion = String.valueOf(cuerpo.getOrDefault("evaluacion", "la evaluación"));
            String nota = cuerpo.get("comentario") == null ? "" : " Comentario: " + cuerpo.get("comentario");
            notificaciones.notificar(alumno.longValue(), "SOLICITUD_INTENTO_RESUELTA",
                    aprobar ? "Intento adicional aprobado" : "Solicitud de intento rechazada",
                    (aprobar
                            ? "El instructor aprobó un intento adicional en " + evaluacion + " (" + curso + ")."
                            : "El instructor rechazó tu solicitud de intento en " + evaluacion + " (" + curso + ").")
                            + nota);
        }
        return cuerpo;
    }

    private void avisarCalificacion(Map<String, Object> cuerpo) {
        if (!(cuerpo.get("usuarioId") instanceof Number alumno)) {
            return;
        }
        String estado = String.valueOf(cuerpo.get("estado"));
        if (!"APROBADO".equals(estado) && !"DESAPROBADO".equals(estado)) {
            return;
        }
        String curso = cuerpo.get("curso") == null ? "tu curso" : String.valueOf(cuerpo.get("curso"));
        String nota = cuerpo.get("notaFinal") == null ? "" : String.valueOf(cuerpo.get("notaFinal"));
        String resultado = "APROBADO".equals(estado) ? "aprobada" : "desaprobada";
        notificaciones.notificar(alumno.longValue(), "EVALUACION_CALIFICADA",
                "Tu evaluación fue calificada",
                "El instructor calificó tu evaluación de " + curso + ". Resultado: " + resultado
                        + (nota.isBlank() ? "." : " · nota " + nota + "."));
    }

    /** Solo un intento aprobado puede completar el curso; la constancia se emite si además no queda nada pendiente. */
    private Map<String, Object> trasCierre(Map<String, Object> cuerpo) {
        if (!Boolean.TRUE.equals(cuerpo.get("aprobado"))
                || !(cuerpo.get("cursoId") instanceof Number curso)
                || !(cuerpo.get("usuarioId") instanceof Number alumno)) {
            return cuerpo;
        }
        try {
            Map<String, Object> constancia = constancias.emitirSiCumple(alumno.longValue(), curso.longValue());
            if (constancia != null) {
                cuerpo.put("constancia", constancia);
            }
        } catch (RuntimeException ex) {
            // El intento ya quedó aprobado y guardado; la constancia se puede generar después desde Mis constancias.
            LOG.warn("No se pudo emitir la constancia del curso {} para el usuario {}.", curso, alumno, ex);
        }
        return cuerpo;
    }
}
