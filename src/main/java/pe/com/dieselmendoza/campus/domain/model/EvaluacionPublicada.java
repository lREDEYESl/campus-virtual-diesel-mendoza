package pe.com.dieselmendoza.campus.domain.model;

/**
 * Resultado de publicar una evaluación.
 *
 * @param reciente {@code true} si pasó de borrador a publicada en esta operación
 */
public record EvaluacionPublicada(long evaluacionId, long cursoId, String titulo, boolean reciente) {
}
