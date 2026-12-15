package pe.com.dieselmendoza.campus.domain.model;

import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Pregunta tal como la envía el instructor. {@link #validar()} aplica las reglas del banco
 * y devuelve la pregunta lista para guardar.
 *
 * @param correcta            posición (desde 1) de la alternativa correcta en preguntas de opción única
 * @param correctas           posiciones (desde 1) de las casillas correctas
 * @param respuestasAceptadas respuestas cortas válidas separadas por comas
 */
public record SolicitudPregunta(
        String tipo,
        String enunciado,
        BigDecimal puntaje,
        List<String> opciones,
        Integer correcta,
        List<Integer> correctas,
        String respuestasAceptadas) {

    private static final BigDecimal PUNTAJE_MAXIMO = new BigDecimal("20");
    private static final int MINIMO_OPCIONES = 2;
    private static final int MAXIMO_OPCIONES = 10;

    public PreguntaValida validar() {
        TipoPregunta tipoOk = TipoPregunta.de(tipo);
        String texto = enunciado == null ? "" : enunciado.trim();
        if (texto.isEmpty() || texto.length() > 2000) {
            throw new ReglaNegocioException("Escribe el enunciado de la pregunta (hasta 2000 caracteres).");
        }
        if (puntaje == null || puntaje.compareTo(BigDecimal.ZERO) <= 0 || puntaje.compareTo(PUNTAJE_MAXIMO) > 0) {
            throw new ReglaNegocioException("El puntaje de la pregunta va de más de 0 hasta 20.");
        }
        List<PreguntaValida.Opcion> finales = switch (tipoOk) {
            case VERDADERO_FALSO -> verdaderoFalso();
            case RESPUESTA_CORTA -> respuestaCorta();
            case CASILLAS_VERIFICACION -> casillas();
            case SELECCION_MULTIPLE -> opcionUnica();
            case CASO_ESTUDIO, RESPUESTA_LARGA -> abierta();
        };
        return new PreguntaValida(tipoOk, texto, puntaje, finales);
    }

    private List<PreguntaValida.Opcion> abierta() {
        if (opciones != null && opciones.stream().anyMatch(opcion -> opcion != null && !opcion.isBlank())) {
            throw new ReglaNegocioException("Las preguntas de desarrollo no llevan opciones: el alumno redacta la respuesta.");
        }
        return List.of();
    }

    private List<PreguntaValida.Opcion> verdaderoFalso() {
        if (correcta == null || correcta < 1 || correcta > 2) {
            throw new ReglaNegocioException("Indica si la respuesta correcta es Verdadero o Falso.");
        }
        return List.of(
                new PreguntaValida.Opcion("Verdadero", correcta == 1),
                new PreguntaValida.Opcion("Falso", correcta == 2));
    }

    private List<PreguntaValida.Opcion> respuestaCorta() {
        List<String> aceptadas = RespuestaCorta.aceptadas(respuestasAceptadas);
        if (aceptadas.isEmpty()) {
            throw new ReglaNegocioException("Indica al menos una respuesta aceptada (sepáralas con comas).");
        }
        if (aceptadas.size() > 20) {
            throw new ReglaNegocioException("La respuesta corta admite hasta 20 respuestas aceptadas.");
        }
        List<PreguntaValida.Opcion> finales = new ArrayList<>();
        for (String aceptada : aceptadas) {
            if (aceptada.length() > 500) {
                throw new ReglaNegocioException("Cada respuesta aceptada admite hasta 500 caracteres.");
            }
            finales.add(new PreguntaValida.Opcion(aceptada, true));
        }
        return finales;
    }

    private List<PreguntaValida.Opcion> opcionUnica() {
        List<String> textos = textosDeOpciones();
        if (correcta == null || correcta < 1 || correcta > textos.size()) {
            throw new ReglaNegocioException("Marca la opción correcta de la pregunta.");
        }
        List<PreguntaValida.Opcion> finales = new ArrayList<>();
        for (int i = 0; i < textos.size(); i++) {
            finales.add(new PreguntaValida.Opcion(textos.get(i), i + 1 == correcta));
        }
        return finales;
    }

    private List<PreguntaValida.Opcion> casillas() {
        List<String> textos = textosDeOpciones();
        Set<Integer> marcadas = new LinkedHashSet<>();
        if (correctas != null) {
            for (Integer posicion : correctas) {
                if (posicion == null || posicion < 1 || posicion > textos.size()) {
                    throw new ReglaNegocioException("Una de las casillas correctas no existe entre las opciones.");
                }
                marcadas.add(posicion);
            }
        }
        if (marcadas.isEmpty()) {
            throw new ReglaNegocioException("Marca al menos una casilla correcta.");
        }
        List<PreguntaValida.Opcion> finales = new ArrayList<>();
        for (int i = 0; i < textos.size(); i++) {
            finales.add(new PreguntaValida.Opcion(textos.get(i), marcadas.contains(i + 1)));
        }
        return finales;
    }

    private List<String> textosDeOpciones() {
        if (opciones == null || opciones.size() < MINIMO_OPCIONES) {
            throw new ReglaNegocioException("La pregunta necesita al menos 2 opciones.");
        }
        if (opciones.size() > MAXIMO_OPCIONES) {
            throw new ReglaNegocioException("La pregunta admite hasta 10 opciones.");
        }
        List<String> textos = new ArrayList<>();
        for (String opcion : opciones) {
            String limpia = opcion == null ? "" : opcion.trim();
            if (limpia.isEmpty()) {
                throw new ReglaNegocioException("Completa todas las opciones de respuesta o quita las vacías.");
            }
            if (limpia.length() > 500) {
                throw new ReglaNegocioException("Cada opción admite hasta 500 caracteres.");
            }
            textos.add(limpia);
        }
        return textos;
    }
}
