package pe.com.dieselmendoza.campus.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.AulaVista;
import pe.com.dieselmendoza.campus.domain.model.RecursoAula;
import pe.com.dieselmendoza.campus.domain.port.in.AulaVirtualUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.ConstanciaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.AulaVirtualPort;

import java.util.List;
import java.util.Map;

/**
 * Aula Virtual del participante. Al completar una lección revisa si con ella cierra el curso
 * (todas las lecciones y todas las evaluaciones publicadas aprobadas) para emitir la constancia.
 */
@Service
public class AulaVirtualService implements AulaVirtualUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(AulaVirtualService.class);

    private final AulaVirtualPort puerto;
    private final ConstanciaUseCase constancias;

    public AulaVirtualService(AulaVirtualPort puerto, ConstanciaUseCase constancias) {
        this.puerto = puerto;
        this.constancias = constancias;
    }

    @Override
    public List<Map<String, Object>> misCursos(Actor actor) {
        return puerto.misCursos(actor);
    }

    @Override
    public AulaVista abrir(Actor actor, long cursoId, Long leccionId) {
        return puerto.abrir(actor, cursoId, leccionId);
    }

    @Override
    public long completar(Actor actor, long cursoId, long leccionId) {
        long siguiente = puerto.completar(actor, cursoId, leccionId);
        try {
            constancias.emitirSiCumple(actor.getUsuarioId(), cursoId);
        } catch (RuntimeException ex) {
            // La lección ya quedó completada; la constancia se puede generar después desde Mis constancias.
            LOG.warn("No se pudo emitir la constancia del curso {} para el usuario {}.", cursoId, actor.getUsuarioId(), ex);
        }
        return siguiente;
    }

    @Override
    public RecursoAula resolverArchivo(Actor actor, long contenidoId) {
        return puerto.resolverArchivo(actor, contenidoId);
    }
}
