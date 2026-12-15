package pe.com.dieselmendoza.campus.domain.port.in;

import pe.com.dieselmendoza.campus.domain.model.ResultadoIntento;

/**
 * Casos de uso de Auth.
 */
public interface AuthUseCase {

    ResultadoIntento registrarFallo(String correo, String ip);
    void registrarBloqueoVigente(String correo, String ip);
    void registrarAccesoDenegado(String correo, String ip, String recurso);
    void registrarExito(Long usuarioId, String correo, String ip);
    void registrarCierreDeSesion(Long usuarioId, String correo, String ip);
    void cambiarObligatoria(Long usuarioId, String actual, String nueva, String confirmacion, String ip);

    String documentoDe(Long usuarioId);
}
