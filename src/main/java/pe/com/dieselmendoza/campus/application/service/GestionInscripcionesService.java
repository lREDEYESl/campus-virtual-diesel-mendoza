package pe.com.dieselmendoza.campus.application.service;

import java.util.List;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ResultadoInscripcion;
import pe.com.dieselmendoza.campus.domain.port.in.GestionInscripcionesUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.GestionInscripcionesPort;

/**
 * Orquesta el caso de uso sobre el puerto de salida; las reglas viven en el dominio y en el adaptador.
 */
@Service
public class GestionInscripcionesService implements GestionInscripcionesUseCase {

    private final GestionInscripcionesPort puerto;

    public GestionInscripcionesService(GestionInscripcionesPort puerto) {
        this.puerto = puerto;
    }

    @Override
    public int individual(long cursoId, long usuarioId, Actor actor, String ip) {
        return puerto.individual(cursoId, usuarioId, actor, ip);
    }

    @Override
    public int porRol(long cursoId, String rol, Actor actor, String ip) {
        return puerto.porRol(cursoId, rol, actor, ip);
    }

    @Override
    public ResultadoInscripcion inscribirPersonal(long cursoId, List<Long> usuarioIds, Actor actor, String ip) {
        return puerto.inscribirPersonal(cursoId, usuarioIds, actor, ip);
    }

    @Override
    public ResultadoInscripcion inscribirPorRol(long cursoId, String rol, Actor actor, String ip) {
        return puerto.inscribirPorRol(cursoId, rol, actor, ip);
    }
}
