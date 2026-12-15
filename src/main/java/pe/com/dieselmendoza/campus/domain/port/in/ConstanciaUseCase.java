package pe.com.dieselmendoza.campus.domain.port.in;

import pe.com.dieselmendoza.campus.domain.model.Actor;

import java.util.Map;

/**
 * Casos de uso de Constancia.
 */
public interface ConstanciaUseCase {

    Map<String, Object> misConstancias(Actor actor);
    Map<String, Object> todas(Actor actor);
    /** Emite solo si el participante completó todas las lecciones y aprobó todas las evaluaciones publicadas. */
    Map<String, Object> emitir(Long usuarioId, long cursoId, Actor actor);
    /** Indica si ya se puede emitir y qué falta, sin crear la constancia. */
    Map<String, Object> requisitos(long usuarioId, long cursoId, Actor actor);
    /** Emite la constancia si el participante ya cumple todo; devuelve {@code null} si aún le falta algo. */
    Map<String, Object> emitirSiCumple(long usuarioId, long cursoId);
    Map<String, Object> verificar(String codigo);
    byte[] pdf(String codigo);
}
