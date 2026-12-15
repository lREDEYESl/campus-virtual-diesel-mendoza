package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.EvaluacionEditor;
import pe.com.dieselmendoza.campus.domain.model.EvaluacionPublicada;
import pe.com.dieselmendoza.campus.domain.model.SolicitudPregunta;
import pe.com.dieselmendoza.campus.domain.port.in.EvaluacionUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.EvaluacionPort;
import pe.com.dieselmendoza.campus.domain.port.out.NotificacionesPort;

import java.math.BigDecimal;
import java.util.List;

/**
 * Evaluaciones de un curso: valida la configuración y las preguntas con las reglas del dominio
 * y avisa a los inscritos cuando una evaluación queda publicada.
 */
@Service
public class EvaluacionService implements EvaluacionUseCase {

    private static final BigDecimal NOTA_MAXIMA = new BigDecimal("20");

    private final EvaluacionPort puerto;
    private final NotificacionesPort notificaciones;

    public EvaluacionService(EvaluacionPort puerto, NotificacionesPort notificaciones) {
        this.puerto = puerto;
        this.notificaciones = notificaciones;
    }

    @Override
    public List<EvaluacionEditor> deCurso(long cursoId, Actor actor) {
        return puerto.deCurso(cursoId, actor);
    }

    @Override
    public long crear(long cursoId, String titulo, BigDecimal notaMinima, Integer tiempo, Integer intentos, Actor actor) {
        return puerto.crear(cursoId, tituloValido(titulo), notaValida(notaMinima), tiempoValido(tiempo), intentosValidos(intentos), actor);
    }

    @Override
    public void actualizar(long evaluacionId, String titulo, BigDecimal notaMinima, Integer tiempo, Integer intentos, Actor actor) {
        puerto.actualizar(evaluacionId, tituloValido(titulo), notaValida(notaMinima), tiempoValido(tiempo), intentosValidos(intentos), actor);
    }

    @Override
    public void eliminar(long evaluacionId, Actor actor) {
        puerto.eliminar(evaluacionId, actor);
    }

    @Override
    public void publicar(long evaluacionId, Actor actor) {
        EvaluacionPublicada publicada = puerto.publicar(evaluacionId, actor);
        if (publicada.reciente()) {
            notificaciones.notificarInscritos(publicada.cursoId(), "EVALUACION_PENDIENTE",
                    "Nueva evaluación disponible",
                    "Se publicó la evaluación «" + publicada.titulo() + "» en el curso {curso}. Ríndela desde el Aula Virtual.");
        }
    }

    @Override
    public long agregarPregunta(long evaluacionId, SolicitudPregunta pregunta, Actor actor) {
        return puerto.agregarPregunta(evaluacionId, exigir(pregunta).validar(), actor);
    }

    @Override
    public void editarPregunta(long evaluacionId, long preguntaId, SolicitudPregunta pregunta, Actor actor) {
        puerto.editarPregunta(evaluacionId, preguntaId, exigir(pregunta).validar(), actor);
    }

    @Override
    public void eliminarPregunta(long evaluacionId, long preguntaId, Actor actor) {
        puerto.eliminarPregunta(evaluacionId, preguntaId, actor);
    }

    private static SolicitudPregunta exigir(SolicitudPregunta pregunta) {
        if (pregunta == null) {
            throw new ReglaNegocioException("Envía los datos de la pregunta.");
        }
        return pregunta;
    }

    private static String tituloValido(String titulo) {
        String limpio = titulo == null ? "" : titulo.trim();
        if (limpio.isEmpty() || limpio.length() > 200) {
            throw new ReglaNegocioException("Indica el título de la evaluación (hasta 200 caracteres).");
        }
        return limpio;
    }

    private static BigDecimal notaValida(BigDecimal notaMinima) {
        if (notaMinima == null || notaMinima.compareTo(BigDecimal.ZERO) < 0 || notaMinima.compareTo(NOTA_MAXIMA) > 0) {
            throw new ReglaNegocioException("La nota aprobatoria va de 0 a 20.");
        }
        return notaMinima;
    }

    private static int tiempoValido(Integer tiempo) {
        if (tiempo == null || tiempo <= 0 || tiempo > 1000) {
            throw new ReglaNegocioException("Indica el tiempo límite en minutos (entre 1 y 1000).");
        }
        return tiempo;
    }

    private static int intentosValidos(Integer intentos) {
        if (intentos == null || intentos <= 0 || intentos > 100) {
            throw new ReglaNegocioException("Indica el máximo de intentos (entre 1 y 100).");
        }
        return intentos;
    }
}
