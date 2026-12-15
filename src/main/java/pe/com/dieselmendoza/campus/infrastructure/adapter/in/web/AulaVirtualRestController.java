package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import pe.com.dieselmendoza.campus.domain.model.AulaVista;
import pe.com.dieselmendoza.campus.domain.model.RecursoAula;
import pe.com.dieselmendoza.campus.domain.model.RespuestaEntrada;
import pe.com.dieselmendoza.campus.domain.port.in.AulaVirtualUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.IntentoExamenUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

@RestController
public class AulaVirtualRestController {

    private final AulaVirtualUseCase aula;
    private final IntentoExamenUseCase examenes;

    public AulaVirtualRestController(AulaVirtualUseCase aula, IntentoExamenUseCase examenes) {
        this.aula = aula;
        this.examenes = examenes;
    }

    @GetMapping("/api/aula/mis-cursos")
    public List<Map<String, Object>> misCursos(Authentication authentication) {
        return aula.misCursos(actor(authentication));
    }

    @GetMapping("/api/aula/cursos/{id}")
    public AulaVista curso(
            @PathVariable long id,
            @RequestParam(name = "leccion", required = false) Long leccionId,
            Authentication authentication) {
        AulaVista vista = aula.abrir(actor(authentication), id, leccionId);
        if (vista == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No encontramos el curso.");
        }
        return vista;
    }

    @PostMapping("/api/aula/cursos/{id}/lecciones/{leccionId}/completar")
    public Map<String, Long> completar(@PathVariable long id, @PathVariable long leccionId, Authentication authentication) {
        long siguiente = aula.completar(actor(authentication), id, leccionId);
        return Map.of("leccionId", siguiente);
    }

    @GetMapping("/api/aula/archivos/{contenidoId}")
    public void archivo(@PathVariable long contenidoId, Authentication authentication, HttpServletResponse response) throws IOException {
        RecursoAula recurso = aula.resolverArchivo(actor(authentication), contenidoId);
        if (recurso == null || recurso.archivo() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay archivo para este contenido.");
        }
        String nombre = recurso.archivo().getFileName().toString().toLowerCase();
        response.setContentType(nombre.endsWith(".pdf") ? "application/pdf" : nombre.endsWith(".mp4") ? "video/mp4" : nombre.endsWith(".png") ? "image/png" : "application/octet-stream");
        response.setHeader("Content-Disposition", "inline; filename=\"" + recurso.archivo().getFileName() + "\"");
        Files.copy(recurso.archivo(), response.getOutputStream());
    }

    @GetMapping("/api/aula/cursos/{id}/evaluaciones")
    public List<Map<String, Object>> evaluacionesCurso(@PathVariable long id, Authentication authentication) {
        return examenes.deCurso(id, actor(authentication));
    }

    @PostMapping("/api/aula/evaluaciones/{id}/iniciar")
    public Map<String, Object> iniciar(@PathVariable long id, Authentication authentication) {
        return examenes.iniciar(id, actor(authentication));
    }

    @PutMapping("/api/aula/intentos/{intentoId}/autoguardar")
    public Map<String, Object> autoguardar(
            @PathVariable long intentoId,
            @Valid @RequestBody AutoguardarRequest body,
            Authentication authentication) {
        return examenes.autoguardar(intentoId, body.respuestas(), actor(authentication));
    }

    @PostMapping("/api/aula/intentos/{intentoId}/adjunto")
    public Map<String, Object> adjunto(
            @PathVariable long intentoId,
            @RequestParam long preguntaId,
            @RequestParam MultipartFile archivo,
            Authentication authentication) {
        return examenes.adjuntar(intentoId, preguntaId, ArchivoMultipart.de(archivo), actor(authentication));
    }

    @PostMapping("/api/aula/intentos/{intentoId}/enviar")
    public Map<String, Object> enviar(@PathVariable long intentoId, Authentication authentication, HttpServletRequest request) {
        return examenes.enviar(intentoId, actor(authentication), request.getRemoteAddr());
    }

    @PostMapping("/api/aula/evaluaciones/{id}/solicitar-intento")
    public Map<String, Object> solicitarIntento(
            @PathVariable long id,
            @RequestBody(required = false) MotivoRequest body,
            Authentication authentication) {
        return examenes.solicitarIntento(id, body == null ? null : body.motivo(), actor(authentication));
    }

    private static CampusUserDetails actor(Authentication authentication) {
        return (CampusUserDetails) authentication.getPrincipal();
    }

    public record AutoguardarRequest(@Size(max = 500) List<RespuestaEntrada> respuestas) {
    }

    public record MotivoRequest(@Size(max = 1000) String motivo) {
    }
}
