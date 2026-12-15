package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pe.com.dieselmendoza.campus.domain.model.EvaluacionEditor;
import pe.com.dieselmendoza.campus.domain.model.FilaCalificacion;
import pe.com.dieselmendoza.campus.domain.model.NotaManual;
import pe.com.dieselmendoza.campus.domain.model.SolicitudCurso;
import pe.com.dieselmendoza.campus.domain.model.SolicitudPregunta;
import pe.com.dieselmendoza.campus.domain.model.TallerVista;
import pe.com.dieselmendoza.campus.domain.port.in.EvaluacionUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.GestionCursosUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.GestionInscripcionesUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.IntentoExamenUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Autoría de cursos: exclusiva del ROLE_INSTRUCTOR (el administrador solo consulta desde /api/admin). */
@RestController
@PreAuthorize("hasAuthority('ROLE_INSTRUCTOR')")
public class InstructorCursoRestController {

    private final GestionCursosUseCase cursos;
    private final EvaluacionUseCase evaluaciones;
    private final GestionInscripcionesUseCase inscripciones;
    private final IntentoExamenUseCase examenes;

    public InstructorCursoRestController(
            GestionCursosUseCase cursos,
            EvaluacionUseCase evaluaciones,
            GestionInscripcionesUseCase inscripciones,
            IntentoExamenUseCase examenes) {
        this.cursos = cursos;
        this.evaluaciones = evaluaciones;
        this.inscripciones = inscripciones;
        this.examenes = examenes;
    }

    @GetMapping("/api/instructor/cursos")
    public TallerVista listar(Authentication authentication) {
        return cursos.cargar(actor(authentication), null, false);
    }

    @GetMapping("/api/instructor/cursos/{id}")
    public TallerVista detalle(@PathVariable long id, Authentication authentication) {
        return cursos.cargar(actor(authentication), id, false);
    }

    @PostMapping("/api/instructor/cursos")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(@Valid @RequestBody CursoRequest body, Authentication authentication) {
        long id = cursos.crear(body.aSolicitud(), actor(authentication));
        return Map.of("id", id, "mensaje", "Curso creado en borrador.");
    }

    @PutMapping("/api/instructor/cursos/{id}")
    public Map<String, String> guardar(@PathVariable long id, @Valid @RequestBody CursoRequest body, Authentication authentication) {
        cursos.guardar(id, body.aSolicitud(), true, actor(authentication));
        return Map.of("mensaje", "Cambios del curso guardados.");
    }

    @PatchMapping("/api/instructor/cursos/{id}/estado")
    public Map<String, String> estado(@PathVariable long id, @Valid @RequestBody EstadoRequest body, Authentication authentication, HttpServletRequest request) {
        cursos.cambiarEstado(id, body.estado(), actor(authentication), request.getRemoteAddr());
        return Map.of("mensaje", "Estado actualizado.");
    }

    @DeleteMapping("/api/instructor/cursos/{id}")
    public Map<String, String> archivar(@PathVariable long id, Authentication authentication, HttpServletRequest request) {
        cursos.cambiarEstado(id, "ARCHIVADO", actor(authentication), request.getRemoteAddr());
        return Map.of("mensaje", "Curso archivado. El historial se conserva.");
    }

    @PostMapping("/api/instructor/cursos/{id}/publicar")
    public Map<String, String> publicar(@PathVariable long id, Authentication authentication, HttpServletRequest request) {
        cursos.publicar(id, actor(authentication), request.getRemoteAddr());
        return Map.of("mensaje", "Curso publicado en el taller.");
    }

    @PostMapping("/api/instructor/cursos/{id}/modulos")
    public Map<String, Long> modulo(@PathVariable long id, @Valid @RequestBody TituloRequest body, Authentication authentication) {
        return Map.of("id", cursos.agregarModulo(id, body.titulo(), actor(authentication)));
    }

    @PostMapping("/api/instructor/modulos/{moduloId}/lecciones")
    public Map<String, Long> leccionPorModulo(
            @PathVariable long moduloId,
            @Valid @RequestBody LeccionRequest body,
            Authentication authentication) {
        long cursoId = cursos.cursoDeModulo(moduloId);
        return Map.of("id", cursos.agregarLeccion(cursoId, moduloId, body.titulo(), body.duracionEstimadaMin(), body.contenidoTeorico(), actor(authentication)));
    }

    @PostMapping("/api/instructor/cursos/{cursoId}/modulos/{moduloId}/lecciones")
    public Map<String, Long> leccion(
            @PathVariable long cursoId,
            @PathVariable long moduloId,
            @Valid @RequestBody LeccionRequest body,
            Authentication authentication) {
        return Map.of("id", cursos.agregarLeccion(cursoId, moduloId, body.titulo(), body.duracionEstimadaMin(), body.contenidoTeorico(), actor(authentication)));
    }

    @PutMapping("/api/instructor/lecciones/{leccionId}")
    public Map<String, String> actualizarLeccion(@PathVariable long leccionId, @Valid @RequestBody LeccionRequest body, Authentication authentication) {
        cursos.actualizarLeccion(leccionId, body.titulo(), body.duracionEstimadaMin(), body.contenidoTeorico(), actor(authentication));
        return Map.of("mensaje", "Lección actualizada.");
    }

    @DeleteMapping("/api/instructor/contenidos/{contenidoId}")
    public Map<String, String> eliminarContenido(@PathVariable long contenidoId, Authentication authentication) {
        cursos.eliminarContenido(contenidoId, actor(authentication));
        return Map.of("mensaje", "Material eliminado.");
    }

    @PostMapping("/api/instructor/lecciones/{leccionId}/contenidos")
    public Map<String, String> contenidoLeccion(
            @PathVariable long leccionId,
            @RequestParam String titulo,
            @RequestParam String tipo,
            @RequestParam(required = false) String descripcion,
            @RequestParam(required = false) String origen,
            @RequestParam(required = false) String enlaceExterno,
            @RequestParam(required = false) MultipartFile archivo,
            Authentication authentication) {
        long cursoId = cursos.cursoDeLeccion(leccionId);
        cursos.agregarContenido(cursoId, leccionId, titulo, normalizarTipo(tipo), descripcion, origen, enlaceExterno, ArchivoMultipart.de(archivo), actor(authentication));
        return Map.of("mensaje", "Contenido agregado.");
    }

    @PostMapping("/api/instructor/cursos/{id}/contenidos")
    public Map<String, String> contenido(
            @PathVariable long id,
            @RequestParam long leccionId,
            @RequestParam String titulo,
            @RequestParam String tipo,
            @RequestParam(required = false) String descripcion,
            @RequestParam(required = false) String origen,
            @RequestParam(required = false) String enlaceExterno,
            @RequestParam(required = false) MultipartFile archivo,
            Authentication authentication) {
        cursos.agregarContenido(id, leccionId, titulo, normalizarTipo(tipo), descripcion, origen, enlaceExterno, ArchivoMultipart.de(archivo), actor(authentication));
        return Map.of("mensaje", "Contenido agregado.");
    }

    @GetMapping("/api/instructor/cursos/{id}/evaluaciones")
    public List<EvaluacionEditor> evaluacionesDelCurso(@PathVariable long id, Authentication authentication) {
        return evaluaciones.deCurso(id, actor(authentication));
    }

    @PostMapping("/api/instructor/cursos/{id}/evaluaciones")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crearEvaluacion(@PathVariable long id, @Valid @RequestBody EvaluacionRequest body, Authentication authentication) {
        long evaluacionId = evaluaciones.crear(id, body.titulo(), body.notaMinima(), body.tiempoLimiteMinutos(), body.maximoIntentos(), actor(authentication));
        return Map.of("id", evaluacionId, "mensaje", "Evaluación creada en borrador.");
    }

    @PutMapping("/api/instructor/evaluaciones/{evaluacionId}")
    public Map<String, String> actualizarEvaluacion(@PathVariable long evaluacionId, @Valid @RequestBody EvaluacionRequest body, Authentication authentication) {
        evaluaciones.actualizar(evaluacionId, body.titulo(), body.notaMinima(), body.tiempoLimiteMinutos(), body.maximoIntentos(), actor(authentication));
        return Map.of("mensaje", "Evaluación guardada.");
    }

    @DeleteMapping("/api/instructor/evaluaciones/{evaluacionId}")
    public Map<String, String> eliminarEvaluacion(@PathVariable long evaluacionId, Authentication authentication) {
        evaluaciones.eliminar(evaluacionId, actor(authentication));
        return Map.of("mensaje", "Evaluación eliminada.");
    }

    @PostMapping("/api/instructor/evaluaciones/{evaluacionId}/publicar")
    public Map<String, String> publicarEvaluacion(@PathVariable long evaluacionId, Authentication authentication) {
        evaluaciones.publicar(evaluacionId, actor(authentication));
        return Map.of("mensaje", "Evaluación publicada.");
    }

    @PostMapping("/api/instructor/evaluaciones/{evaluacionId}/preguntas")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> pregunta(@PathVariable long evaluacionId, @Valid @RequestBody PreguntaRequest body, Authentication authentication) {
        long preguntaId = evaluaciones.agregarPregunta(evaluacionId, body.aSolicitud(), actor(authentication));
        return Map.of("id", preguntaId, "mensaje", "Pregunta agregada.");
    }

    @PutMapping("/api/instructor/evaluaciones/{evaluacionId}/preguntas/{preguntaId}")
    public Map<String, String> editarPregunta(
            @PathVariable long evaluacionId,
            @PathVariable long preguntaId,
            @Valid @RequestBody PreguntaRequest body,
            Authentication authentication) {
        evaluaciones.editarPregunta(evaluacionId, preguntaId, body.aSolicitud(), actor(authentication));
        return Map.of("mensaje", "Pregunta actualizada.");
    }

    @DeleteMapping("/api/instructor/evaluaciones/{evaluacionId}/preguntas/{preguntaId}")
    public Map<String, String> eliminarPregunta(@PathVariable long evaluacionId, @PathVariable long preguntaId, Authentication authentication) {
        evaluaciones.eliminarPregunta(evaluacionId, preguntaId, actor(authentication));
        return Map.of("mensaje", "Pregunta eliminada.");
    }

    @PostMapping("/api/instructor/cursos/{id}/inscripciones")
    public Map<String, String> inscribir(@PathVariable long id, @Valid @RequestBody UsuarioRequest body, Authentication authentication, HttpServletRequest request) {
        inscripciones.individual(id, body.usuarioId(), actor(authentication), request.getRemoteAddr());
        return Map.of("mensaje", "Colaborador inscrito.");
    }

    @PostMapping("/api/instructor/cursos/{id}/inscripciones/rol")
    public Map<String, Object> inscribirRol(@PathVariable long id, @Valid @RequestBody RolRequest body, Authentication authentication, HttpServletRequest request) {
        int creadas = inscripciones.porRol(id, body.rol(), actor(authentication), request.getRemoteAddr());
        return Map.<String, Object>of("creadas", creadas, "mensaje", "Inscripción masiva lista.");
    }

    @GetMapping({"/api/instructor/calificacion", "/api/instructor/calificaciones"})
    public List<FilaCalificacion> calificacion(Authentication authentication) {
        return cursos.bandeja(actor(authentication));
    }

    @GetMapping("/api/instructor/progreso")
    public List<Map<String, Object>> progreso(Authentication authentication) {
        return cursos.progreso(actor(authentication));
    }

    @GetMapping("/api/instructor/intentos/{intentoId}")
    public Map<String, Object> intento(@PathVariable long intentoId, Authentication authentication) {
        return examenes.detalleInstructor(intentoId, actor(authentication));
    }

    @PostMapping("/api/instructor/intentos/{intentoId}/calificar")
    public Map<String, Object> calificar(
            @PathVariable long intentoId,
            @Valid @RequestBody CalificarRequest body,
            Authentication authentication,
            HttpServletRequest request) {
        return examenes.calificar(intentoId, body.respuestas(), actor(authentication), request.getRemoteAddr());
    }

    @GetMapping("/api/instructor/solicitudes-intento")
    public List<Map<String, Object>> solicitudes(Authentication authentication) {
        return examenes.solicitudesPendientes(actor(authentication));
    }

    @PostMapping("/api/instructor/solicitudes-intento/{id}/resolver")
    public Map<String, Object> resolverSolicitud(
            @PathVariable long id,
            @Valid @RequestBody ResolverSolicitudRequest body,
            Authentication authentication) {
        boolean aprobar = "APROBAR".equalsIgnoreCase(body.decision());
        if (!aprobar && !"RECHAZAR".equalsIgnoreCase(body.decision())) {
            throw new pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException("Indica si apruebas o rechazas la solicitud.");
        }
        return examenes.resolverSolicitud(id, aprobar, body.comentario(), actor(authentication));
    }

    private static String normalizarTipo(String tipo) {
        if (tipo == null) return "";
        return tipo.trim().toUpperCase();
    }

    private static CampusUserDetails actor(Authentication authentication) {
        return (CampusUserDetails) authentication.getPrincipal();
    }

    public record CursoRequest(
            @Size(max = 40, message = "El código admite hasta 40 caracteres.") String codigo,
            @NotBlank(message = "Indica el nombre del programa.")
            @Size(max = 200, message = "El nombre admite hasta 200 caracteres.") String nombre,
            @NotBlank(message = "Describe el alcance del curso.")
            @Size(max = 2000, message = "La descripción admite hasta 2000 caracteres.") String descripcion,
            String nivel,
            String audienciaObjetivo,
            @Min(value = 1, message = "La vigencia debe ser de al menos 1 mes.")
            @Max(value = 120, message = "La vigencia no puede superar 120 meses.") Integer vigenciaMeses,
            boolean sinVencimiento,
            String estado,
            @Size(max = 500, message = "La URL de portada admite hasta 500 caracteres.") String imagenPortada,
            Long instructorId,
            List<Long> competencias) {
        SolicitudCurso aSolicitud() {
            return new SolicitudCurso(
                    codigo, nombre, descripcion, nivel, audienciaObjetivo, vigenciaMeses, sinVencimiento,
                    estado, imagenPortada, instructorId, competencias);
        }
    }
    public record EstadoRequest(@NotBlank @Size(max = 30) String estado) {}
    public record TituloRequest(@NotBlank @Size(max = 200) String titulo) {}
    public record LeccionRequest(@Size(max = 200) String titulo, @Min(0) @Max(1000) Integer duracionEstimadaMin, @Size(max = 50000) String contenidoTeorico) {}
    public record EvaluacionRequest(@Size(max = 200) String titulo, @DecimalMin("0") @DecimalMax("100") BigDecimal notaMinima, @Min(0) @Max(1000) Integer tiempoLimiteMinutos, @Min(0) @Max(100) Integer maximoIntentos) {}
    public record PreguntaRequest(
            @Size(max = 30) String tipo,
            @Size(max = 2000) String enunciado,
            @DecimalMin("0") @DecimalMax("1000") BigDecimal puntaje,
            @Size(max = 20) List<@Size(max = 500) String> opciones,
            Integer correcta,
            @Size(max = 20) List<Integer> correctas,
            @Size(max = 4000) String respuestasAceptadas) {
        SolicitudPregunta aSolicitud() {
            return new SolicitudPregunta(tipo, enunciado, puntaje, opciones, correcta, correctas, respuestasAceptadas);
        }
    }
    public record UsuarioRequest(@Positive long usuarioId) {}
    public record RolRequest(@NotBlank @Size(max = 40) String rol) {}
    public record CalificarRequest(@Size(max = 500) List<NotaManual> respuestas) {}
    public record ResolverSolicitudRequest(@NotBlank @Size(max = 20) String decision, @Size(max = 1000) String comentario) {}
}
