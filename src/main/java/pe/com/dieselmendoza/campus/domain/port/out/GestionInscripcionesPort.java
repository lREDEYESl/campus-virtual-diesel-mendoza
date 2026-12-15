package pe.com.dieselmendoza.campus.domain.port.out;

import java.util.List;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ResultadoInscripcion;

/**
 * Puerto de salida de persistencia: GestionInscripciones.
 */
public interface GestionInscripcionesPort {

    int individual(long cursoId, long usuarioId, Actor actor, String ip);
    int porRol(long cursoId, String rol, Actor actor, String ip);

    ResultadoInscripcion inscribirPersonal(long cursoId, List<Long> usuarioIds, Actor actor, String ip);

    ResultadoInscripcion inscribirPorRol(long cursoId, String rol, Actor actor, String ip);
}
