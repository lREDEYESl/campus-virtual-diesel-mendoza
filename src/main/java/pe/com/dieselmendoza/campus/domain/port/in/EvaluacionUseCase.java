package pe.com.dieselmendoza.campus.domain.port.in;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.EvaluacionEditor;
import pe.com.dieselmendoza.campus.domain.model.SolicitudPregunta;

import java.math.BigDecimal;
import java.util.List;

/**
 * Casos de uso de las evaluaciones de un curso y su banco de preguntas.
 */
public interface EvaluacionUseCase {

    List<EvaluacionEditor> deCurso(long cursoId, Actor actor);
    long crear(long cursoId, String titulo, BigDecimal notaMinima, Integer tiempo, Integer intentos, Actor actor);
    void actualizar(long evaluacionId, String titulo, BigDecimal notaMinima, Integer tiempo, Integer intentos, Actor actor);
    void eliminar(long evaluacionId, Actor actor);
    void publicar(long evaluacionId, Actor actor);
    long agregarPregunta(long evaluacionId, SolicitudPregunta pregunta, Actor actor);
    void editarPregunta(long evaluacionId, long preguntaId, SolicitudPregunta pregunta, Actor actor);
    void eliminarPregunta(long evaluacionId, long preguntaId, Actor actor);
}
