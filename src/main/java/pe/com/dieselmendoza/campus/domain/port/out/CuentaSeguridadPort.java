package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.CuentaAcceso;
import pe.com.dieselmendoza.campus.domain.model.ResultadoIntento;

import java.util.Optional;

public interface CuentaSeguridadPort {

    Optional<CuentaAcceso> buscarParaAutenticacion(String correo);

    Optional<CuentaAcceso> buscarPorId(Long usuarioId);

    Optional<String> documentoDe(Long usuarioId);

    ResultadoIntento registrarIntentoFallido(String correo, int maximo, int minutosBloqueo);

    void registrarIngresoExitoso(Long usuarioId);

    void reemplazarContrasena(Long usuarioId, String hashBcrypt);
}
