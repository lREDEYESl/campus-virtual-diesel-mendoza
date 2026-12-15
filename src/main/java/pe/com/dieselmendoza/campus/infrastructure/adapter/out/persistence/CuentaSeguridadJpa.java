package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.model.CuentaAcceso;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.ResultadoIntento;
import pe.com.dieselmendoza.campus.domain.model.RolCuenta;
import pe.com.dieselmendoza.campus.domain.port.out.CuentaSeguridadPort;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
@Transactional
public class CuentaSeguridadJpa implements CuentaSeguridadPort {

    private final UsuarioRepository usuarios;
    private final CredencialRepository credenciales;

    public CuentaSeguridadJpa(UsuarioRepository usuarios, CredencialRepository credenciales) {
        this.usuarios = usuarios;
        this.credenciales = credenciales;
    }

    @Override
    public Optional<CuentaAcceso> buscarParaAutenticacion(String correo) {
        String normalizado = normalizar(correo);
        if (normalizado.isEmpty()) {
            return Optional.empty();
        }
        return usuarios.findConRolesByCorreo(normalizado).map(usuario -> {
            LocalDateTime ahora = RelojCampus.ahora();
            if (usuario.getBloqueadoHasta() != null && !usuario.estaBloqueado(ahora)) {
                usuario.limpiarBloqueoExpirado(ahora);
            }
            return mapear(usuario);
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CuentaAcceso> buscarPorId(Long usuarioId) {
        return usuarios.findById(usuarioId).map(this::mapear);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> documentoDe(Long usuarioId) {
        return usuarios.findById(usuarioId).map(Usuario::getDni);
    }

    @Override
    public ResultadoIntento registrarIntentoFallido(String correo, int maximo, int minutosBloqueo) {
        String normalizado = normalizar(correo);
        Optional<Usuario> encontrado = usuarios.findByCorreo(normalizado);
        if (encontrado.isEmpty()) {
            return ResultadoIntento.sinCuenta();
        }
        Usuario usuario = encontrado.get();
        LocalDateTime ahora = RelojCampus.ahora();
        if (usuario.estaBloqueado(ahora)) {
            return new ResultadoIntento(usuario.getId(), usuario.getCorreo(), usuario.getIntentosFallidos(), true, false);
        }
        usuario.registrarIntentoFallido(ahora, maximo, minutosBloqueo);
        return new ResultadoIntento(
                usuario.getId(),
                usuario.getCorreo(),
                usuario.getIntentosFallidos(),
                usuario.estaBloqueado(ahora),
                false);
    }

    @Override
    public void registrarIngresoExitoso(Long usuarioId) {
        Usuario usuario = usuarios.findById(usuarioId).orElseThrow();
        usuario.registrarAccesoExitoso(RelojCampus.ahora());
    }

    @Override
    public void reemplazarContrasena(Long usuarioId, String hashBcrypt) {
        LocalDateTime ahora = RelojCampus.ahora();
        Usuario usuario = usuarios.findById(usuarioId).orElseThrow();
        usuario.marcarPasswordActualizada(ahora);
        Credencial credencial = credenciales.findByUsuarioId(usuarioId).orElseThrow();
        credencial.actualizarHash(hashBcrypt, ahora);
    }

    private CuentaAcceso mapear(Usuario usuario) {
        String hash = credenciales.findByUsuarioId(usuario.getId())
                .map(Credencial::getHashContrasena)
                .orElse("");
        return new CuentaAcceso(
                usuario.getId(),
                usuario.getCorreo(),
                usuario.getNombreCompleto(),
                usuario.getPuesto(),
                usuario.isActivo(),
                usuario.isCambioObligatorio(),
                usuario.getIntentosFallidos(),
                usuario.getBloqueadoHasta(),
                hash,
                usuario.getRoles().stream()
                        .map(rol -> new RolCuenta(rol.getCodigo(), rol.getNombre(), rol.getNivel()))
                        .toList());
    }

    private static String normalizar(String correo) {
        return correo == null ? "" : correo.trim();
    }
}
