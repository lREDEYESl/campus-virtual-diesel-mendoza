package pe.com.dieselmendoza.campus.domain.exception;

/**
 * El recurso solicitado no existe o no es visible para quien lo pide.
 */
public class RecursoNoEncontradoException extends RuntimeException {

    public RecursoNoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
