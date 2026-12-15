package pe.com.dieselmendoza.campus.domain.model;

import java.math.BigDecimal;
import java.util.List;

/**
 * Pregunta que ya cumple las reglas del banco. En {@link TipoPregunta#RESPUESTA_CORTA}
 * las opciones son las respuestas aceptadas (todas correctas) y nunca se muestran al participante.
 */
public record PreguntaValida(TipoPregunta tipo, String enunciado, BigDecimal puntaje, List<Opcion> opciones) {

    public record Opcion(String texto, boolean correcta) {
    }

    /** Lo que decide la nota: si cambia, los intentos ya enviados dejarían de ser coherentes. */
    public String firmaDeCalificacion() {
        StringBuilder firma = new StringBuilder(tipo.name()).append('|').append(puntaje.stripTrailingZeros().toPlainString());
        for (Opcion opcion : opciones) {
            firma.append('|').append(opcion.correcta() ? '1' : '0');
            if (tipo == TipoPregunta.RESPUESTA_CORTA) {
                firma.append(RespuestaCorta.normalizar(opcion.texto()));
            }
        }
        return firma.toString();
    }
}
