package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import org.springframework.core.io.FileSystemResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import pe.com.dieselmendoza.campus.domain.model.ArchivoBiblioteca;
import pe.com.dieselmendoza.campus.domain.port.in.BibliotecaUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Map;

@RestController
public class BibliotecaRestController {

    private final BibliotecaUseCase biblioteca;

    public BibliotecaRestController(BibliotecaUseCase biblioteca) {
        this.biblioteca = biblioteca;
    }

    /** Lectura para todo usuario autenticado. */
    @GetMapping("/api/biblioteca")
    public Map<String, Object> listar(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String tipo,
            @RequestParam(required = false) String marca,
            @RequestParam(required = false) String categoria) {
        return biblioteca.listar(q, tipo, marca, categoria);
    }

    @GetMapping("/api/biblioteca/{id}/archivo")
    public ResponseEntity<FileSystemResource> archivo(@PathVariable long id, @RequestParam(required = false) boolean descargar) throws IOException {
        ArchivoBiblioteca recurso = biblioteca.archivo(id);
        if (recurso == null || recurso.archivo() == null) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "No hay archivo para este recurso.");
        }
        String nombre = recurso.nombre() == null || recurso.nombre().isBlank() ? recurso.archivo().getFileName().toString() : recurso.nombre();
        String mime = recurso.mime();
        if (mime == null || mime.isBlank() || "application/octet-stream".equals(mime)) {
            String sondeado = Files.probeContentType(recurso.archivo());
            mime = sondeado == null ? "application/octet-stream" : sondeado;
        }
        ContentDisposition disposicion = (descargar ? ContentDisposition.attachment() : ContentDisposition.inline())
                .filename(nombre, StandardCharsets.UTF_8).build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(mime))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposicion.toString())
                .body(new FileSystemResource(recurso.archivo()));
    }

    @PostMapping("/api/instructor/biblioteca")
    @PreAuthorize("hasAuthority('ROLE_INSTRUCTOR')")
    @ResponseStatus(HttpStatus.CREATED)
    public Map<String, Object> crear(
            @RequestParam String titulo,
            @RequestParam String tipo,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String marca,
            @RequestParam(required = false) String descripcion,
            @RequestParam(required = false) String origen,
            @RequestParam(required = false) String enlaceExterno,
            @RequestParam(required = false) String texto,
            @RequestParam(required = false) MultipartFile archivo,
            Authentication authentication) {
        long id = biblioteca.crear(titulo, tipo, categoria, marca, descripcion, origen, enlaceExterno, texto, ArchivoMultipart.de(archivo), actor(authentication));
        return Map.of("id", id, "mensaje", "Recurso agregado a la Biblioteca Técnica.");
    }

    @DeleteMapping("/api/instructor/biblioteca/{id}")
    @PreAuthorize("hasAuthority('ROLE_INSTRUCTOR')")
    public Map<String, String> eliminar(@PathVariable long id, Authentication authentication) {
        biblioteca.eliminar(id, actor(authentication));
        return Map.of("mensaje", "Recurso eliminado de la Biblioteca Técnica.");
    }

    private static CampusUserDetails actor(Authentication authentication) {
        return (CampusUserDetails) authentication.getPrincipal();
    }
}
