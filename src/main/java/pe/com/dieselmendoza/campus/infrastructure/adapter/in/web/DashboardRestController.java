package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.com.dieselmendoza.campus.domain.model.TableroVista;
import pe.com.dieselmendoza.campus.domain.port.in.TableroUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

@RestController
public class DashboardRestController {

    private final TableroUseCase consulta;

    public DashboardRestController(TableroUseCase consulta) {
        this.consulta = consulta;
    }

    @GetMapping("/api/dashboard")
    public TableroVista dashboard(
            Authentication authentication,
            HttpServletRequest request) {
        CampusUserDetails usuario = (CampusUserDetails) authentication.getPrincipal();
        return consulta.armar(usuario.getUsuarioId(), usuario.getNombreCorto(), usuario.rolPrincipal());
    }
}
