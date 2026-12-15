package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.RequisitosConstancia;

import java.math.BigDecimal;
import java.util.Map;

/**
 * Puerto de salida de persistencia: Constancia. La decisión de emitir la toma la capa de aplicación;
 * este puerto solo lee los requisitos y registra la constancia ya autorizada.
 */
public interface ConstanciaPort {

    Map<String, Object> misConstancias(Actor actor);
    Map<String, Object> todas(Actor actor);
    boolean inscrito(long usuarioId, long cursoId);
    /** Constancia ya emitida al participante en ese curso, o {@code null}. */
    Map<String, Object> existente(long usuarioId, long cursoId, boolean conTitular);
    /** Lecciones y evaluaciones publicadas del curso con lo que el participante ya cumplió. */
    RequisitosConstancia requisitos(long usuarioId, long cursoId);
    Map<String, Object> registrar(long usuarioId, long cursoId, Long intentoId, BigDecimal nota, long emisorId, boolean conTitular);
    Map<String, Object> verificar(String codigo);
    byte[] pdf(String codigo);
}
