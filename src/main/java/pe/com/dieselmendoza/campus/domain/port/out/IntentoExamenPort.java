package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.model.NotaManual;
import pe.com.dieselmendoza.campus.domain.model.RespuestaEntrada;

import java.util.List;
import java.util.Map;

/**
 * Puerto de salida de persistencia: IntentoExamen.
 */
public interface IntentoExamenPort {

    List<Map<String, Object>> deCurso(long cursoId, Actor actor);
    Map<String, Object> iniciar(long evaluacionId, Actor actor);
    Map<String, Object> autoguardar(long intentoId, List<RespuestaEntrada> respuestas, Actor actor);
    Map<String, Object> adjuntar(long intentoId, long preguntaId, ArchivoSubido archivo, Actor actor);
    Map<String, Object> enviar(long intentoId, Actor actor, String ip);
    Map<String, Object> detalleInstructor(long intentoId, Actor actor);
    Map<String, Object> calificar(long intentoId, List<NotaManual> notas, Actor actor, String ip);
    Map<String, Object> solicitarIntento(long evaluacionId, String motivo, Actor actor);
    List<Map<String, Object>> solicitudesPendientes(Actor actor);
    Map<String, Object> resolverSolicitud(long solicitudId, boolean aprobar, String comentario, Actor actor);
}
