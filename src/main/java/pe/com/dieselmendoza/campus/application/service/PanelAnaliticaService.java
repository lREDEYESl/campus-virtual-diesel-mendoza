package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.port.in.PanelAnaliticaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.PanelAnaliticaPort;

import java.util.Map;

/**
 * Orquesta el caso de uso sobre el puerto de salida; las reglas viven en el dominio y en el adaptador.
 */
@Service
public class PanelAnaliticaService implements PanelAnaliticaUseCase {

    private final PanelAnaliticaPort puerto;

    public PanelAnaliticaService(PanelAnaliticaPort puerto) {
        this.puerto = puerto;
    }

    @Override
    public Map<String, Object> panelAdmin() {
        return puerto.panelAdmin();
    }

    @Override
    public Map<String, Object> panelInstructor(Actor actor, boolean admin) {
        return puerto.panelInstructor(actor, admin);
    }
}
