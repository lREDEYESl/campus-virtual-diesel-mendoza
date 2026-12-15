package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import pe.com.dieselmendoza.campus.domain.exception.AccesoDenegadoException;
import pe.com.dieselmendoza.campus.domain.exception.ContrasenaInvalidaException;
import pe.com.dieselmendoza.campus.domain.exception.RecuperacionRechazadaException;
import pe.com.dieselmendoza.campus.domain.exception.RecursoNoEncontradoException;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Toda respuesta de error de la API es JSON con {@code mensaje} legible. Nunca se expone una traza.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final AuditoriaUseCase auditoria;

    public GlobalExceptionHandler(AuditoriaUseCase auditoria) {
        this.auditoria = auditoria;
    }

    @ExceptionHandler({ReglaNegocioException.class, ContrasenaInvalidaException.class, RecuperacionRechazadaException.class})
    public ResponseEntity<Map<String, Object>> rechazo(RuntimeException ex) {
        return respuesta(HttpStatus.BAD_REQUEST, "OPERACION_RECHAZADA", ex.getMessage(), null);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> validacion(MethodArgumentNotValidException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error ->
                errores.putIfAbsent(error.getField(), error.getDefaultMessage() == null ? "Valor no válido." : error.getDefaultMessage()));
        String primero = errores.values().stream().findFirst().orElse("Revisa los datos enviados.");
        return respuesta(HttpStatus.BAD_REQUEST, "VALIDACION", primero, errores);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Map<String, Object>> restricciones(ConstraintViolationException ex) {
        Map<String, String> errores = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(v -> errores.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        String primero = errores.values().stream().findFirst().orElse("Revisa los datos enviados.");
        return respuesta(HttpStatus.BAD_REQUEST, "VALIDACION", primero, errores);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class, MissingServletRequestParameterException.class})
    public ResponseEntity<Map<String, Object>> cuerpoInvalido(Exception ex) {
        return respuesta(HttpStatus.BAD_REQUEST, "SOLICITUD_INVALIDA",
                "No pudimos leer los datos enviados. Revisa que los campos tengan el formato correcto.", null);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, Object>> archivoGrande(MaxUploadSizeExceededException ex) {
        return respuesta(HttpStatus.PAYLOAD_TOO_LARGE, "ARCHIVO_GRANDE", "El archivo supera el tamaño permitido (100 MB).", null);
    }

    @ExceptionHandler(RecursoNoEncontradoException.class)
    public ResponseEntity<Map<String, Object>> recursoNoEncontrado(RecursoNoEncontradoException ex) {
        return respuesta(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", ex.getMessage(), null);
    }

    @ExceptionHandler({AccessDeniedException.class, AccesoDenegadoException.class})
    public ResponseEntity<Map<String, Object>> denegado(RuntimeException ex, HttpServletRequest peticion) {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof CampusUserDetails usuario) {
            auditoria.registrar(usuario.getUsuarioId(), usuario.getUsername(), TipoEventoAuditoria.ACCESO_DENEGADO,
                    "Acceso denegado a un recurso sin permiso.", peticion.getRemoteAddr(), peticion.getRequestURI());
        }
        String mensaje = ex instanceof AccesoDenegadoException ? ex.getMessage() : "Tu rol no permite esta operación.";
        return respuesta(HttpStatus.FORBIDDEN, "ACCESO_DENEGADO", mensaje, null);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> estado(ResponseStatusException ex) {
        HttpStatus estado = HttpStatus.resolve(ex.getStatusCode().value());
        String mensaje = ex.getReason() == null ? "No pudimos completar la operación." : ex.getReason();
        return respuesta(estado == null ? HttpStatus.BAD_REQUEST : estado, "ERROR", mensaje, null);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<Map<String, Object>> noEncontrado(NoResourceFoundException ex) {
        return respuesta(HttpStatus.NOT_FOUND, "NO_ENCONTRADO", "No encontramos lo que buscas.", null);
    }

    @ExceptionHandler({HttpRequestMethodNotSupportedException.class, HttpMediaTypeNotSupportedException.class})
    public ResponseEntity<Map<String, Object>> metodo(Exception ex) {
        return respuesta(HttpStatus.METHOD_NOT_ALLOWED, "METODO_NO_PERMITIDO", "Esa operación no está disponible.", null);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> integridad(DataIntegrityViolationException ex) {
        LOG.warn("Violación de integridad: {}", ex.getMostSpecificCause().getMessage());
        return respuesta(HttpStatus.CONFLICT, "DATOS_DUPLICADOS",
                "Ya existe un registro con esos datos o falta un dato obligatorio. Revisa el código, el correo o el documento.", null);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> inesperado(Exception ex) {
        LOG.error("Error no controlado en la API", ex);
        return respuesta(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_INTERNO",
                "Algo salió mal de nuestro lado. Intenta de nuevo; si persiste, avisa a la administración del campus.", null);
    }

    private static ResponseEntity<Map<String, Object>> respuesta(HttpStatus estado, String codigo, String mensaje, Map<String, String> errores) {
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("codigo", codigo);
        cuerpo.put("mensaje", mensaje);
        if (errores != null && !errores.isEmpty()) {
            cuerpo.put("errores", errores);
        }
        return ResponseEntity.status(estado).body(cuerpo);
    }
}
