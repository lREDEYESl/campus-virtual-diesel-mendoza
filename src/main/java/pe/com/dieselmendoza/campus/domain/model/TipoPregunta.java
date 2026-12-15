package pe.com.dieselmendoza.campus.domain.model;

import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;

import java.util.Locale;

/** Tipos de pregunta del banco. El nombre coincide con el valor guardado en preguntas.tipo. */
public enum TipoPregunta {
    /** Opción única: el participante marca una sola alternativa. */
    SELECCION_MULTIPLE,
    /** Casillas: el puntaje se obtiene solo si marca exactamente el conjunto correcto. */
    CASILLAS_VERIFICACION,
    VERDADERO_FALSO,
    /** Texto libre que se compara con las respuestas aceptadas. */
    RESPUESTA_CORTA,
    /** Caso de estudio: el alumno redacta y el instructor califica. */
    CASO_ESTUDIO,
    /** Desarrollo libre: el alumno redacta y el instructor califica. */
    RESPUESTA_LARGA;

    public static TipoPregunta de(String valor) {
        String limpio = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        for (TipoPregunta tipo : values()) {
            if (tipo.name().equals(limpio)) {
                return tipo;
            }
        }
        throw new ReglaNegocioException("El tipo de pregunta no es válido.");
    }

    /** Una sola alternativa correcta. */
    public boolean opcionUnica() {
        return this == SELECCION_MULTIPLE || this == VERDADERO_FALSO;
    }

    /** El instructor asigna el puntaje; no hay alternativas. */
    public boolean calificacionManual() {
        return this == CASO_ESTUDIO || this == RESPUESTA_LARGA;
    }
}
