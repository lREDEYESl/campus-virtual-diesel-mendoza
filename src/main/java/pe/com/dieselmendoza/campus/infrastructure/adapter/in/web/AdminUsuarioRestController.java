package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import pe.com.dieselmendoza.campus.domain.model.AltaColaborador;
import pe.com.dieselmendoza.campus.domain.model.PanelPersonal;
import pe.com.dieselmendoza.campus.domain.port.in.GestionUsuariosUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.ReportesUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.util.List;
import java.util.Map;

@RestController
public class AdminUsuarioRestController {

    private final GestionUsuariosUseCase personal;
    private final ReportesUseCase reportes;

    public AdminUsuarioRestController(GestionUsuariosUseCase personal, ReportesUseCase reportes) {
        this.personal = personal;
        this.reportes = reportes;
    }

    @GetMapping("/api/admin/usuarios")
    public Map<String, Object> listar() {
        PanelPersonal panel = personal.listar();
        return Map.of("panel", panel, "puestos", AltaColaborador.PUESTOS, "roles", AltaColaborador.ROLES);
    }

    @PostMapping("/api/admin/usuarios")
    public Map<String, String> registrar(@Valid @RequestBody AltaRequest body, Authentication authentication, HttpServletRequest request) {
        CampusUserDetails actor = actor(authentication);
        String clave = personal.registrar(
                body.nombre(), body.documento(), body.correo(), body.puesto(), body.clave(),
                body.roles(), body.cambioObligatorio(), actor.getUsuarioId(), request.getRemoteAddr());
        return Map.of("claveTemporal", clave, "mensaje", "Credencial emitida.");
    }

    @PutMapping("/api/admin/usuarios/{id}")
    public Map<String, String> datos(@PathVariable long id, @Valid @RequestBody DatosRequest body, Authentication authentication, HttpServletRequest request) {
        personal.actualizarDatos(id, body.nombre(), body.puesto(), actor(authentication).getUsuarioId(), request.getRemoteAddr());
        return Map.of("mensaje", "Datos del colaborador actualizados.");
    }

    @PutMapping("/api/admin/usuarios/{id}/roles")
    public Map<String, String> roles(@PathVariable long id, @Valid @RequestBody RolesRequest body, Authentication authentication, HttpServletRequest request) {
        personal.actualizarRoles(id, body.roles(), actor(authentication).getUsuarioId(), request.getRemoteAddr());
        return Map.of("mensaje", "Roles actualizados.");
    }

    @PostMapping("/api/admin/usuarios/{id}/reset-password")
    public Map<String, String> reset(@PathVariable long id, Authentication authentication, HttpServletRequest request) {
        String clave = personal.restablecerClave(id, actor(authentication).getUsuarioId(), request.getRemoteAddr());
        return Map.of("claveTemporal", clave, "mensaje", "Clave temporal generada.");
    }

    @PatchMapping("/api/admin/usuarios/{id}/estado")
    public Map<String, Object> estado(@PathVariable long id, Authentication authentication, HttpServletRequest request) {
        boolean activo = personal.cambiarEstado(id, actor(authentication).getUsuarioId(), request.getRemoteAddr());
        return Map.<String, Object>of("activo", activo, "mensaje", activo ? "Colaborador reactivado." : "Soft-lock aplicado.");
    }

    @GetMapping("/api/admin/reportes")
    public Map<String, Object> reportes() {
        return reportes.reporteGeneral();
    }

    private static CampusUserDetails actor(Authentication authentication) {
        return (CampusUserDetails) authentication.getPrincipal();
    }

    public record AltaRequest(@NotBlank @Size(max = 150) String nombre, @NotBlank @Size(max = 20) String documento, @NotBlank @Email @Size(max = 160) String correo, @Size(max = 100) String puesto, @Size(max = 128) String clave, @Size(max = 6) List<String> roles, boolean cambioObligatorio) {}
    public record RolesRequest(@NotEmpty @Size(max = 6) List<String> roles) {}
    public record DatosRequest(@NotBlank @Size(max = 150) String nombre, @Size(max = 100) String puesto) {}
}
