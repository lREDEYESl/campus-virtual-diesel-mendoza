package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.AulaVista;
import pe.com.dieselmendoza.campus.domain.model.RecursoAula;

import java.util.List;
import java.util.Map;

/**
 * Puerto de salida de persistencia: AulaVirtual.
 */
public interface AulaVirtualPort {

    List<Map<String, Object>> misCursos(Actor actor);
    AulaVista abrir(Actor actor, long cursoId, Long leccionId);
    long completar(Actor actor, long cursoId, long leccionId);
    RecursoAula resolverArchivo(Actor actor, long contenidoId);
}
