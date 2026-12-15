package pe.com.dieselmendoza.campus.infrastructure.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.stereotype.Component;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.infrastructure.config.SecurityConfig;

import java.io.IOException;

@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {

    private final AuditoriaUseCase auditoria;

    public CustomAccessDeniedHandler(AuditoriaUseCase auditoria) {
        this.auditoria = auditoria;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException denied) throws IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof CampusUserDetails usuario) {
            auditoria.registrar(
                    usuario.getUsuarioId(),
                    usuario.getUsername(),
                    TipoEventoAuditoria.ACCESO_DENEGADO,
                    "EAC-03 Acceso denegado a una ruta no autorizada para el rol.",
                    request.getRemoteAddr(),
                    request.getRequestURI());
        }
        if (denied instanceof CsrfException) {
            SecurityConfig.escribir(response, HttpServletResponse.SC_FORBIDDEN, "CSRF_INVALIDO",
                    "Token de seguridad ausente o vencido. Recarga la página e inténtalo de nuevo.");
            return;
        }
        SecurityConfig.escribir(response, HttpServletResponse.SC_FORBIDDEN, "ACCESO_DENEGADO", "Tu rol no permite esta operación.");
    }
}
