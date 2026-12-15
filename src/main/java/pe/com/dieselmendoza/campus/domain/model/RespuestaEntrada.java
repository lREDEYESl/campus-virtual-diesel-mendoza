package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

/**
 * Respuesta que el participante guarda en un intento.
 *
 * @param opcionId  alternativa elegida en preguntas de opción única
 * @param opcionIds casillas marcadas en preguntas de casillas de verificación
 * @param texto     respuesta corta o desarrollo del caso de estudio
 */
public record RespuestaEntrada(long preguntaId, Long opcionId, List<Long> opcionIds, String texto) {
}
