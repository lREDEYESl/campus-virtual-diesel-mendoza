package pe.com.dieselmendoza.campus.domain.exception;

public class ContrasenaInvalidaException extends RuntimeException {

    private final String codigo;

    public ContrasenaInvalidaException(String mensaje) {
        this("politica", mensaje);
    }

    public ContrasenaInvalidaException(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    public String getCodigo() {
        return codigo;
    }
}
