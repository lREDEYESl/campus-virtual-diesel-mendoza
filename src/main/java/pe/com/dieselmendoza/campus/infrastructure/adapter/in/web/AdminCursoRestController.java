package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import pe.com.dieselmendoza.campus.domain.model.ResultadoInscripcion;
import pe.com.dieselmendoza.campus.domain.model.TallerVista;
import pe.com.dieselmendoza.campus.domain.port.in.GestionCursosUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.GestionInscripcionesUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.util.List;
import java.util.Map;

/** Consulta de cursos y alta de inscripciones. El administrador no edita el contenido. */
@RestController
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class AdminCursoRestController {

    private final GestionCursosUseCase cursos;
    private final GestionInscripcionesUseCase inscripciones;

    public AdminCursoRestController(GestionCursosUseCase cursos, GestionInscripcionesUseCase inscripciones) {
        this.cursos = cursos;
        this.inscripciones = inscripciones;
    }

    @GetMapping("/api/admin/cursos")
    public TallerVista listar(Authentication authentication) {
        return cursos.cargar(actor(authentication), null, false);
    }

    @GetMapping("/api/admin/cursos/{id}")
    public TallerVista detalle(@PathVariable long id, Authentication authentication) {
        return cursos.cargar(actor(authentication), id, false);
    }

    @PostMapping("/api/admin/cursos/{cursoId}/inscripciones/individual")
    public Map<String, Object> individual(
            @PathVariable long cursoId,
            @Valid @RequestBody IndividualRequest body,
            Authentication authentication,
            HttpServletRequest request) {
        ResultadoInscripcion resultado = inscripciones.inscribirPersonal(
                cursoId, body.usuarioIds(), actor(authentication), request.getRemoteAddr());
        return resumen(resultado);
    }

    @PostMapping("/api/admin/cursos/{cursoId}/inscripciones/por-rol")
    public Map<String, Object> porRol(
            @PathVariable long cursoId,
            @Valid @RequestBody PorRolRequest body,
            Authentication authentication,
            HttpServletRequest request) {
        ResultadoInscripcion resultado = inscripciones.inscribirPorRol(
                cursoId, body.rol(), actor(authentication), request.getRemoteAddr());
        return resumen(resultado);
    }

    private static Map<String, Object> resumen(ResultadoInscripcion resultado) {
        return Map.of(
                "inscritos", resultado.inscritos(),
                "yaInscritos", resultado.yaInscritos(),
                "mensaje", resultado.inscritos() + " colaborador(es) inscrito(s).");
    }

    private static CampusUserDetails actor(Authentication authentication) {
        return (CampusUserDetails) authentication.getPrincipal();
    }

    public record IndividualRequest(@NotEmpty @Valid List<@Positive Long> usuarioIds) {}

    public record PorRolRequest(@NotBlank @Size(max = 40) String rol) {}
}
