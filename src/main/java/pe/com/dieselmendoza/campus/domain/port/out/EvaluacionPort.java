package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.EvaluacionEditor;
import pe.com.dieselmendoza.campus.domain.model.EvaluacionPublicada;
import pe.com.dieselmendoza.campus.domain.model.PreguntaValida;

import java.math.BigDecimal;
import java.util.List;

/**
 * Puerto de salida de persistencia: evaluaciones de un curso (un curso tiene muchas) y su banco de preguntas.
 */
public interface EvaluacionPort {

    List<EvaluacionEditor> deCurso(long cursoId, Actor actor);
    long crear(long cursoId, String titulo, BigDecimal notaMinima, Integer tiempo, Integer intentos, Actor actor);
    void actualizar(long evaluacionId, String titulo, BigDecimal notaMinima, Integer tiempo, Integer intentos, Actor actor);
    /** Borra la evaluación; si ya tiene intentos la archiva para conservar el historial. */
    void eliminar(long evaluacionId, Actor actor);
    EvaluacionPublicada publicar(long evaluacionId, Actor actor);
    long agregarPregunta(long evaluacionId, PreguntaValida pregunta, Actor actor);
    void editarPregunta(long evaluacionId, long preguntaId, PreguntaValida pregunta, Actor actor);
    void eliminarPregunta(long evaluacionId, long preguntaId, Actor actor);
}
