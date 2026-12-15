package pe.com.dieselmendoza.campus.domain.exception;

/**
 * El actor no es dueño del recurso o no tiene permiso para operarlo.
 */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
