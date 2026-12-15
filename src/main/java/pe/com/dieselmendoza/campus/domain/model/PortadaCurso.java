package pe.com.dieselmendoza.campus.domain.model;

import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;

import java.text.Normalizer;
import java.util.Locale;

/**
 * Portada de un curso: una URL de imagen. Si el autor no elige una, se asigna una por tema.
 */
public final class PortadaCurso {

    private static final String PARAMS = "?auto=format&fit=crop&w=1200&q=80";
    private static final String BASE = "https://images.unsplash.com/photo-";

    public static final String COMMON_RAIL = BASE + "1486262715619-67b85e0b08d3" + PARAMS;
    public static final String BOMBAS = BASE + "1581092335397-9583eb92d232" + PARAMS;
    public static final String DIAGNOSTICO = BASE + "1518770660439-4636190af475" + PARAMS;
    public static final String ATENCION = BASE + "1521737604893-d14cc237f11d" + PARAMS;
    public static final String GESTION = BASE + "1581092160562-40aa08e78837" + PARAMS;
    public static final String TRANSPORTE = BASE + "1601584115197-04ecc0da31d7" + PARAMS;
    public static final String TALLER = BASE + "1625047509248-ec889cbff17f" + PARAMS;

    private PortadaCurso() {
    }

    public static String normalizar(String url, String codigo, String nombre) {
        String limpia = url == null ? "" : url.trim();
        if (limpia.isEmpty()) {
            return porDefecto(codigo, nombre);
        }
        if (limpia.length() > 500 || !(limpia.startsWith("https://") || limpia.startsWith("http://") || limpia.startsWith("/"))) {
            throw new ReglaNegocioException("La imagen de portada debe ser una URL http(s) de hasta 500 caracteres.");
        }
        return limpia;
    }

    public static String porDefecto(String codigo, String nombre) {
        String texto = sinAcentos(((codigo == null ? "" : codigo) + " " + (nombre == null ? "" : nombre)).toLowerCase(Locale.ROOT));
        if (texto.contains("aten") || texto.contains("recep") || texto.contains("cliente") || texto.contains("protocolo")) {
            return ATENCION;
        }
        if (texto.contains("gest") || texto.contains("sist-") || texto.contains("aplicacion")) {
            return GESTION;
        }
        if (texto.contains("diagn") || texto.contains("electron") || texto.contains("scan") || texto.contains("hpi")) {
            return DIAGNOSTICO;
        }
        if (texto.contains("bomba") || texto.contains("denso") || texto.contains("hp3") || texto.contains("mecanic")) {
            return BOMBAS;
        }
        if (texto.contains("camion") || texto.contains("scania") || texto.contains("volvo") || texto.contains("transporte")) {
            return TRANSPORTE;
        }
        if (texto.contains("crdi") || texto.contains("common") || texto.contains("rail") || texto.contains("bosch") || texto.contains("inyect")) {
            return COMMON_RAIL;
        }
        return TALLER;
    }

    private static String sinAcentos(String texto) {
        return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
    }
}
