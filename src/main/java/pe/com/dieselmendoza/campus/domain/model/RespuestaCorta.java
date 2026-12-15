package pe.com.dieselmendoza.campus.domain.model;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

/** Comparación de respuestas cortas: ignora mayúsculas, tildes y espacios sobrantes. */
public final class RespuestaCorta {

    private RespuestaCorta() {
    }

    public static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }
        String sinTildes = Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        return sinTildes.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    /** Separa por comas (o saltos de línea) las respuestas que el instructor acepta, sin repetidas. */
    public static List<String> aceptadas(String separadasPorComa) {
        List<String> limpias = new ArrayList<>();
        List<String> vistas = new ArrayList<>();
        if (separadasPorComa == null) {
            return limpias;
        }
        for (String parte : separadasPorComa.split("[,;\\n]")) {
            String valor = parte.replaceAll("\\s+", " ").trim();
            String clave = normalizar(valor);
            if (!clave.isEmpty() && !vistas.contains(clave)) {
                vistas.add(clave);
                limpias.add(valor);
            }
        }
        return limpias;
    }

    public static boolean coincide(String respuesta, Collection<String> aceptadas) {
        String dada = normalizar(respuesta);
        if (dada.isEmpty() || aceptadas == null) {
            return false;
        }
        for (String aceptada : aceptadas) {
            if (dada.equals(normalizar(aceptada))) {
                return true;
            }
        }
        return false;
    }
}
