package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.com.dieselmendoza.campus.domain.port.in.PanelAnaliticaUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.util.Map;

@RestController
public class PanelRestController {

    private final PanelAnaliticaUseCase panel;

    public PanelRestController(PanelAnaliticaUseCase panel) {
        this.panel = panel;
    }

    @GetMapping("/api/admin/panel")
    public Map<String, Object> admin() {
        return panel.panelAdmin();
    }

    @GetMapping("/api/instructor/panel")
    public Map<String, Object> instructor(Authentication authentication) {
        CampusUserDetails actor = (CampusUserDetails) authentication.getPrincipal();
        return panel.panelInstructor(actor, false);
    }
}
