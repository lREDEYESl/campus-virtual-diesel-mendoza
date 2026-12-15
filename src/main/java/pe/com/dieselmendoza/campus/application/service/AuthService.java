package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.ContrasenaInvalidaException;
import pe.com.dieselmendoza.campus.domain.model.CuentaAcceso;
import pe.com.dieselmendoza.campus.domain.model.PoliticaPasswordValidator;
import pe.com.dieselmendoza.campus.domain.model.ResultadoIntento;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.AuthUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.CifradoPasswordPort;
import pe.com.dieselmendoza.campus.domain.port.out.CuentaSeguridadPort;
import pe.com.dieselmendoza.campus.domain.port.out.PoliticaSeguridadPort;

@Service
public class AuthService implements AuthUseCase {

    private static final String MENSAJE_RECHAZO = "Ingreso rechazado por credenciales inválidas.";

    private final CuentaSeguridadPort cuentas;
    private final AuditoriaUseCase auditoria;
    private final CifradoPasswordPort cifrado;
    private final PoliticaPasswordValidator politicaPassword;
    private final PoliticaSeguridadPort seguridad;

    public AuthService(
            CuentaSeguridadPort cuentas,
            AuditoriaUseCase auditoria,
            CifradoPasswordPort cifrado,
            PoliticaPasswordValidator politicaPassword,
            PoliticaSeguridadPort seguridad) {
        this.cuentas = cuentas;
        this.auditoria = auditoria;
        this.cifrado = cifrado;
        this.politicaPassword = politicaPassword;
        this.seguridad = seguridad;
    }

    @Transactional
    public ResultadoIntento registrarFallo(String correo, String ip) {
        ResultadoIntento resultado = cuentas.registrarIntentoFallido(
                correo, seguridad.getMaxIntentosFallidos(), seguridad.getBloqueoMinutos());
        if (resultado.desconocido()) {
            auditoria.registrar(null, correo, TipoEventoAuditoria.LOGIN_FALLIDO, MENSAJE_RECHAZO, ip, "/login");
            return resultado;
        }
        auditoria.registrar(resultado.usuarioId(), resultado.correo(), TipoEventoAuditoria.LOGIN_FALLIDO, MENSAJE_RECHAZO, ip, "/login");
        if (resultado.bloqueada() && resultado.intentos() >= seguridad.getMaxIntentosFallidos()) {
            auditoria.registrar(
                    resultado.usuarioId(),
                    resultado.correo(),
                    TipoEventoAuditoria.CUENTA_BLOQUEADA,
                    "Cuenta bloqueada 15 minutos tras 5 intentos fallidos consecutivos.",
                    ip,
                    "/login");
        }
        return resultado;
    }

    public void registrarBloqueoVigente(String correo, String ip) {
        cuentas.buscarParaAutenticacion(correo).ifPresent(cuenta -> auditoria.registrar(
                cuenta.id(),
                cuenta.correo(),
                TipoEventoAuditoria.ACCESO_DENEGADO,
                "Ingreso rechazado: la cuenta sigue bloqueada.",
                ip,
                "/login"));
    }

    public void registrarAccesoDenegado(String correo, String ip, String recurso) {
        Long actor = null;
        String afectado = correo;
        var cuenta = cuentas.buscarParaAutenticacion(correo);
        if (cuenta.isPresent()) {
            actor = cuenta.get().id();
            afectado = cuenta.get().correo();
        }
        auditoria.registrar(actor, afectado, TipoEventoAuditoria.ACCESO_DENEGADO, "Acceso rechazado.", ip, recurso);
    }

    @Transactional
    public void registrarExito(Long usuarioId, String correo, String ip) {
        cuentas.registrarIngresoExitoso(usuarioId);
        auditoria.registrar(usuarioId, correo, TipoEventoAuditoria.LOGIN_EXITOSO, "Ingreso aceptado en el campus.", ip, "/login");
    }

    public void registrarCierreDeSesion(Long usuarioId, String correo, String ip) {
        auditoria.registrar(usuarioId, correo, TipoEventoAuditoria.LOGOUT, "Cierre de sesión del campus.", ip, "/logout");
    }

    @Transactional
    public void cambiarObligatoria(Long usuarioId, String actual, String nueva, String confirmacion, String ip) {
        CuentaAcceso cuenta = cuentas.buscarPorId(usuarioId).orElseThrow();
        if (actual == null || !cifrado.coincide(actual, cuenta.hashContrasena())) {
            throw new ContrasenaInvalidaException("actual", "La contraseña actual no coincide.");
        }
        if (nueva == null || !nueva.equals(confirmacion)) {
            throw new ContrasenaInvalidaException("coincidencia", "La confirmación no coincide con la nueva contraseña.");
        }
        politicaPassword.validar(nueva);
        cuentas.reemplazarContrasena(usuarioId, cifrado.cifrar(nueva));
        auditoria.registrar(
                usuarioId,
                cuenta.correo(),
                TipoEventoAuditoria.CAMBIO_PASSWORD,
                "Se actualizó la contraseña obligatoria.",
                ip,
                "/cambiar-password-obligatorio");
    }

    @Override
    public String documentoDe(Long usuarioId) {
        return cuentas.documentoDe(usuarioId).orElse("");
    }
}
