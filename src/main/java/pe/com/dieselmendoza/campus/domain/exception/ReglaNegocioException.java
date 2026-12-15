package pe.com.dieselmendoza.campus.domain.exception;

/**
 * Regla de negocio que el caso de uso rechaza con un mensaje para la pantalla.
 */
public class ReglaNegocioException extends RuntimeException {

    public ReglaNegocioException(String mensaje) {
        super(mensaje);
    }
}
