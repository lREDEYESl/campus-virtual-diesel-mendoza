package pe.com.dieselmendoza.campus.domain.port.in;

/**
 * Casos de uso de RecuperacionPassword.
 */
public interface RecuperacionPasswordUseCase {

    void solicitar(String correoSolicitado, String enlaceBase, String ip);
    void confirmar(String tokenPlano, String contrasena, String confirmacion, String ip);
}
