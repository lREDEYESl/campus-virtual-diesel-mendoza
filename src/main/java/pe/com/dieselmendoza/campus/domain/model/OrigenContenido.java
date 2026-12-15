package pe.com.dieselmendoza.campus.domain.model;

import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/** De dónde sale un recurso: de un enlace externo o de un archivo subido. Nunca de ambos a la vez. */
public enum OrigenContenido {
    ENLACE,
    ARCHIVO;

    /**
     * Resuelve y valida el origen elegido. Si el cliente no lo indica se deduce del único campo enviado.
     *
     * @param tipo tipo de recurso; el tipo ENLACE solo admite un enlace externo
     */
    public static OrigenContenido resolver(String origen, String tipo, String enlace, ArchivoSubido archivo) {
        boolean hayEnlace = enlace != null && !enlace.isBlank();
        boolean hayArchivo = archivo != null && !archivo.isEmpty();
        String elegido = origen == null ? "" : origen.trim().toUpperCase(Locale.ROOT);
        OrigenContenido resultado;
        if (elegido.isEmpty()) {
            if (hayEnlace && hayArchivo) {
                throw new ReglaNegocioException("Elige un solo origen: enlace externo o archivo, no ambos.");
            }
            if (!hayEnlace && !hayArchivo) {
                throw new ReglaNegocioException("Elige el origen del contenido: un enlace externo o un archivo.");
            }
            resultado = hayEnlace ? ENLACE : ARCHIVO;
        } else if ("ENLACE".equals(elegido)) {
            resultado = ENLACE;
        } else if ("ARCHIVO".equals(elegido)) {
            resultado = ARCHIVO;
        } else {
            throw new ReglaNegocioException("El origen del contenido debe ser un enlace externo o un archivo.");
        }
        if ("ENLACE".equalsIgnoreCase(tipo == null ? "" : tipo.trim()) && resultado != ENLACE) {
            throw new ReglaNegocioException("El tipo Enlace solo admite un enlace externo.");
        }
        if (resultado == ENLACE) {
            if (hayArchivo) {
                throw new ReglaNegocioException("Elegiste enlace externo: quita el archivo adjunto.");
            }
            validarEnlace(enlace);
        } else {
            if (hayEnlace) {
                throw new ReglaNegocioException("Elegiste subir archivo: quita el enlace externo.");
            }
            if (!hayArchivo) {
                throw new ReglaNegocioException("Selecciona el archivo que vas a subir.");
            }
        }
        return resultado;
    }

    /** Exige una URL http o https con dominio, de hasta 600 caracteres. */
    public static String validarEnlace(String enlace) {
        String url = enlace == null ? "" : enlace.trim();
        if (url.isEmpty()) {
            throw new ReglaNegocioException("Escribe el enlace externo del contenido.");
        }
        if (url.length() > 600) {
            throw new ReglaNegocioException("El enlace admite hasta 600 caracteres.");
        }
        try {
            URI uri = new URI(url);
            String esquema = uri.getScheme() == null ? "" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!("http".equals(esquema) || "https".equals(esquema)) || uri.getHost() == null || uri.getHost().isBlank()) {
                throw new ReglaNegocioException("El enlace debe ser una URL válida que empiece con http:// o https://.");
            }
        } catch (URISyntaxException ex) {
            throw new ReglaNegocioException("El enlace debe ser una URL válida que empiece con http:// o https://.");
        }
        return url;
    }
}
