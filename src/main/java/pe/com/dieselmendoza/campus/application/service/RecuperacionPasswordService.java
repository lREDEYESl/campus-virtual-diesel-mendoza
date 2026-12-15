package pe.com.dieselmendoza.campus.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.ContrasenaInvalidaException;
import pe.com.dieselmendoza.campus.domain.exception.RecuperacionRechazadaException;
import pe.com.dieselmendoza.campus.domain.model.CuentaAcceso;
import pe.com.dieselmendoza.campus.domain.model.PoliticaPasswordValidator;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.model.TokenEmitido;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.RecuperacionPasswordUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.CifradoPasswordPort;
import pe.com.dieselmendoza.campus.domain.port.out.CorreoRecuperacionPort;
import pe.com.dieselmendoza.campus.domain.port.out.CuentaSeguridadPort;
import pe.com.dieselmendoza.campus.domain.port.out.PoliticaSeguridadPort;
import pe.com.dieselmendoza.campus.domain.port.out.TokenRecuperacionPort;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class RecuperacionPasswordService implements RecuperacionPasswordUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(RecuperacionPasswordService.class);
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final CuentaSeguridadPort cuentas;
    private final TokenRecuperacionPort tokens;
    private final CorreoRecuperacionPort correo;
    private final AuditoriaUseCase auditoria;
    private final CifradoPasswordPort cifrado;
    private final PoliticaPasswordValidator politicaPassword;
    private final PoliticaSeguridadPort seguridad;

    public RecuperacionPasswordService(
            CuentaSeguridadPort cuentas,
            TokenRecuperacionPort tokens,
            CorreoRecuperacionPort correo,
            AuditoriaUseCase auditoria,
            CifradoPasswordPort cifrado,
            PoliticaPasswordValidator politicaPassword,
            PoliticaSeguridadPort seguridad) {
        this.cuentas = cuentas;
        this.tokens = tokens;
        this.correo = correo;
        this.auditoria = auditoria;
        this.cifrado = cifrado;
        this.politicaPassword = politicaPassword;
        this.seguridad = seguridad;
    }

    @Transactional
    public void solicitar(String correoSolicitado, String enlaceBase, String ip) {
        String normalizado = correoSolicitado == null ? "" : correoSolicitado.trim();
        if (normalizado.isEmpty() || normalizado.length() > 180) {
            return;
        }
        Optional<CuentaAcceso> cuenta = cuentas.buscarParaAutenticacion(normalizado).filter(CuentaAcceso::activo);
        if (cuenta.isEmpty()) {
            return;
        }
        CuentaAcceso activa = cuenta.get();
        String token = nuevoToken();
        tokens.invalidarPendientes(activa.id());
        tokens.guardar(activa.id(), huella(token), RelojCampus.ahora().plusMinutes(seguridad.getRecuperacionMinutos()));
        String enlace = enlaceBase + "/recuperar-password/confirmar?token=" + URLEncoder.encode(token, StandardCharsets.UTF_8);
        try {
            correo.enviarEnlace(activa.correo(), enlace, token);
        } catch (RuntimeException ex) {
            LOG.warn("No se pudo entregar el enlace de recuperación. La solicitud queda registrada.");
        }
        auditoria.registrar(
                activa.id(),
                activa.correo(),
                TipoEventoAuditoria.SOLICITUD_RECUPERACION,
                "Se emitió un enlace de recuperación de un solo uso con vigencia de 60 minutos.",
                ip,
                "/recuperar-password/solicitar");
    }

    @Transactional
    public void confirmar(String tokenPlano, String contrasena, String confirmacion, String ip) {
        if (tokenPlano == null || tokenPlano.isBlank()) {
            throw new RecuperacionRechazadaException("El enlace no es válido o ya venció.");
        }
        TokenEmitido emitido = tokens.buscarVigente(huella(tokenPlano.trim()))
                .orElseThrow(() -> new RecuperacionRechazadaException("El enlace no es válido o ya venció."));
        if (contrasena == null || !contrasena.equals(confirmacion)) {
            throw new ContrasenaInvalidaException("coincidencia", "La confirmación no coincide con la nueva contraseña.");
        }
        politicaPassword.validar(contrasena);
        cuentas.reemplazarContrasena(emitido.usuarioId(), cifrado.cifrar(contrasena));
        tokens.marcarUsado(emitido.id());
        auditoria.registrar(
                emitido.usuarioId(),
                emitido.correo(),
                TipoEventoAuditoria.RESTABLECIMIENTO_PASSWORD,
                "La contraseña se restableció con un enlace vigente y el enlace quedó invalidado.",
                ip,
                "/recuperar-password/confirmar");
    }

    private static String nuevoToken() {
        byte[] aleatorio = new byte[16];
        ALEATORIO.nextBytes(aleatorio);
        return UUID.randomUUID() + "." + Base64.getUrlEncoder().withoutPadding().encodeToString(aleatorio);
    }

    static String huella(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no está disponible.", ex);
        }
    }
}
