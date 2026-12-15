package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.RecursoNoEncontradoException;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.AltaColaborador;
import pe.com.dieselmendoza.campus.domain.model.FilaPersonal;
import pe.com.dieselmendoza.campus.domain.model.GeneradorClaveTemporal;
import pe.com.dieselmendoza.campus.domain.model.PanelPersonal;
import pe.com.dieselmendoza.campus.domain.model.PoliticaPasswordValidator;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.GestionUsuariosPort;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Credencial;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.CredencialRepository;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Rol;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.RolRepository;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Usuario;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.UsuarioRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * CU-06: alta, matriz de roles, clave temporal y baja lógica (RF01, RF02, RF05, RF07, RN10).
 */
@Service
public class GestionUsuariosPersistenceAdapter implements GestionUsuariosPort {

    private final UsuarioRepository usuarios;
    private final RolRepository roles;
    private final CredencialRepository credenciales;
    private final PasswordEncoder passwordEncoder;
    private final PoliticaPasswordValidator politicaPassword;
    private final AuditoriaUseCase auditoria;
    private final GeneradorClaveTemporal generador = new GeneradorClaveTemporal();

    @PersistenceContext
    private EntityManager em;

    public GestionUsuariosPersistenceAdapter(
            UsuarioRepository usuarios,
            RolRepository roles,
            CredencialRepository credenciales,
            PasswordEncoder passwordEncoder,
            PoliticaPasswordValidator politicaPassword,
            AuditoriaUseCase auditoria) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.credenciales = credenciales;
        this.passwordEncoder = passwordEncoder;
        this.politicaPassword = politicaPassword;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public PanelPersonal listar() {
        List<FilaPersonal> filas = new ArrayList<>();
        for (Usuario usuario : usuarios.listarConRoles()) {
            List<String> codigos = usuario.getRoles().stream()
                    .sorted(Comparator.comparingInt(Rol::getNivel).reversed())
                    .map(Rol::getCodigo)
                    .toList();
            filas.add(new FilaPersonal(
                    usuario.getId(),
                    usuario.getDni(),
                    usuario.getNombreCompleto(),
                    usuario.getCorreo(),
                    usuario.getPuesto(),
                    codigos,
                    usuario.isActivo()));
        }
        return new PanelPersonal(filas, usuarios.contarActivos());
    }

    @Transactional
    public String registrar(
            String nombre,
            String documento,
            String correo,
            String puesto,
            String clave,
            List<String> rolesPedidos,
            boolean cambioObligatorio,
            long actorId,
            String ip) {
        String nombreOk = AltaColaborador.nombre(nombre);
        String documentoOk = AltaColaborador.documento(documento);
        String correoOk = AltaColaborador.correo(correo);
        String puestoOk = AltaColaborador.puesto(puesto);
        List<String> rolesOk = AltaColaborador.roles(rolesPedidos);
        politicaPassword.validar(clave);
        if (usuarios.findByCorreo(correoOk).isPresent()) {
            throw new ReglaNegocioException("Ese correo de taller ya está registrado.");
        }
        if (usuarios.findByDni(documentoOk).isPresent()) {
            throw new ReglaNegocioException("Ese documento ya está registrado.");
        }
        Usuario usuario = Usuario.registrar(
                correoOk,
                nombreOk,
                documentoOk,
                puestoOk,
                cambioObligatorio,
                RelojCampus.ahora());
        usuario.reemplazarRoles(resolver(rolesOk));
        usuarios.save(usuario);
        credenciales.save(Credencial.emitir(
                usuario.getId(),
                passwordEncoder.encode(clave),
                cambioObligatorio,
                RelojCampus.ahora()));
        auditoria.registrar(
                actorId,
                correoOk,
                TipoEventoAuditoria.USUARIO_CREADO,
                "Alta de colaborador " + nombreOk + " (" + puestoOk + ").",
                ip,
                "/admin/usuarios/registrar");
        auditoria.registrar(
                actorId,
                correoOk,
                TipoEventoAuditoria.ROL_ASIGNADO,
                "Roles asignados al alta: " + String.join(", ", rolesOk) + ".",
                ip,
                "/admin/usuarios/registrar");
        em.flush();
        return clave;
    }

    @Transactional
    public void actualizarRoles(long usuarioId, List<String> rolesPedidos, long actorId, String ip) {
        List<String> rolesOk = AltaColaborador.roles(rolesPedidos);
        Usuario usuario = exigir(usuarioId);
        usuario.reemplazarRoles(resolver(rolesOk));
        auditoria.registrar(
                actorId,
                usuario.getCorreo(),
                TipoEventoAuditoria.ROL_ASIGNADO,
                "Roles actualizados: " + String.join(", ", rolesOk) + ".",
                ip,
                "/admin/usuarios/" + usuarioId + "/roles");
        em.flush();
    }

    @Transactional
    public void actualizarDatos(long usuarioId, String nombre, String puesto, long actorId, String ip) {
        String nombreOk = AltaColaborador.nombre(nombre);
        String puestoOk = AltaColaborador.puesto(puesto);
        Usuario usuario = exigir(usuarioId);
        usuario.actualizarDatos(nombreOk, puestoOk, RelojCampus.ahora());
        auditoria.registrar(
                actorId,
                usuario.getCorreo(),
                TipoEventoAuditoria.USUARIO_ACTUALIZADO,
                "Datos del colaborador actualizados: " + nombreOk + " · " + puestoOk + ".",
                ip,
                "/admin/usuarios/" + usuarioId);
        em.flush();
    }

    @Transactional
    public String restablecerClave(long usuarioId, long actorId, String ip) {
        Usuario usuario = exigir(usuarioId);
        String clave = generador.generar();
        politicaPassword.validar(clave);
        usuario.exigirCambioDeClave(RelojCampus.ahora());
        Credencial credencial = credenciales.findByUsuarioId(usuarioId)
                .orElseThrow(() -> new ReglaNegocioException("El colaborador no tiene credencial."));
        credencial.asignarTemporal(passwordEncoder.encode(clave), RelojCampus.ahora());
        auditoria.registrar(
                actorId,
                usuario.getCorreo(),
                TipoEventoAuditoria.RESTABLECIMIENTO_CONTRASENA,
                "Se asignó una clave temporal y el cambio quedó obligatorio en el próximo ingreso.",
                ip,
                "/admin/usuarios/" + usuarioId + "/reset-password");
        em.flush();
        return clave;
    }

    @Transactional
    public boolean cambiarEstado(long usuarioId, long actorId, String ip) {
        Usuario usuario = exigir(usuarioId);
        if (usuario.getId().equals(actorId)) {
            throw new ReglaNegocioException("No puedes desactivar tu propia cuenta.");
        }
        boolean activar = !usuario.isActivo();
        if (activar) {
            usuario.reactivar(RelojCampus.ahora());
        } else {
            usuario.desactivar(RelojCampus.ahora());
        }
        auditoria.registrar(
                actorId,
                usuario.getCorreo(),
                activar ? TipoEventoAuditoria.REACTIVACION_USUARIO : TipoEventoAuditoria.DESACTIVACION_USUARIO,
                activar ? "Colaborador reactivado. El historial se conserva." : "Soft-lock aplicado. El registro no se borra.",
                ip,
                "/admin/usuarios/" + usuarioId + "/cambiar-estado");
        em.flush();
        return activar;
    }

    private Usuario exigir(long usuarioId) {
        return usuarios.findConRolesById(usuarioId)
                .orElseThrow(() -> new RecursoNoEncontradoException("No encontramos a ese colaborador."));
    }

    private Set<Rol> resolver(List<String> codigos) {
        Set<Rol> asignados = new HashSet<>();
        for (String codigo : codigos) {
            asignados.add(roles.findByCodigo(codigo)
                    .orElseThrow(() -> new ReglaNegocioException("El rol " + codigo + " no está en el catálogo.")));
        }
        return asignados;
    }

}
