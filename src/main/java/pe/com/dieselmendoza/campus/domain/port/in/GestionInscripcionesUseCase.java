package pe.com.dieselmendoza.campus.domain.port.in;

import java.util.List;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ResultadoInscripcion;

/**
 * Casos de uso de GestionInscripciones.
 */
public interface GestionInscripcionesUseCase {

    int individual(long cursoId, long usuarioId, Actor actor, String ip);
    int porRol(long cursoId, String rol, Actor actor, String ip);

    /** Inscripción del administrador: uno o varios técnicos o recepcionistas activos. */
    ResultadoInscripcion inscribirPersonal(long cursoId, List<Long> usuarioIds, Actor actor, String ip);

    /** Inscripción del administrador de todo el personal activo de un rol operativo. */
    ResultadoInscripcion inscribirPorRol(long cursoId, String rol, Actor actor, String ip);
}
