package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.com.dieselmendoza.campus.domain.port.in.ConstanciaUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.util.Map;

@RestController
public class ConstanciaRestController {

    private final ConstanciaUseCase constancias;

    public ConstanciaRestController(ConstanciaUseCase constancias) {
        this.constancias = constancias;
    }

    @GetMapping({"/api/constancias/mis-constancias", "/api/certificacion/mis-constancias"})
    public Map<String, Object> mis(Authentication authentication) {
        return constancias.misConstancias(actor(authentication));
    }

    @GetMapping("/api/constancias/todas")
    public Map<String, Object> todas(Authentication authentication) {
        return constancias.todas(actor(authentication));
    }

    @GetMapping("/api/constancias/requisitos")
    public Map<String, Object> requisitos(@RequestParam @Positive long usuarioId, @RequestParam @Positive long cursoId, Authentication authentication) {
        return constancias.requisitos(usuarioId, cursoId, actor(authentication));
    }

    @PostMapping("/api/constancias/emitir")
    public Map<String, Object> emitir(@Valid @RequestBody EmitirRequest body, Authentication authentication) {
        return constancias.emitir(body.usuarioId(), body.cursoId(), actor(authentication));
    }

    @GetMapping("/api/constancias/public/{codigo}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable String codigo) {
        byte[] archivo = constancias.pdf(codigo);
        String nombre = "certificado-" + codigo.replaceAll("[^A-Za-z0-9-]", "") + ".pdf";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + nombre + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(archivo);
    }

    @GetMapping({"/api/public/verificar/{codigo}", "/api/certificacion/verificar/{codigo}"})
    public Map<String, Object> verificar(@PathVariable String codigo) {
        return constancias.verificar(codigo);
    }

    private static CampusUserDetails actor(Authentication authentication) {
        return (CampusUserDetails) authentication.getPrincipal();
    }

    public record EmitirRequest(Long usuarioId, @Positive long cursoId) {
    }
}
