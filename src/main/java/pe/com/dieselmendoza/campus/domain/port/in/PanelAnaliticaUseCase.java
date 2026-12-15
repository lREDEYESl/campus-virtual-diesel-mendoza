package pe.com.dieselmendoza.campus.domain.port.in;

import pe.com.dieselmendoza.campus.domain.model.Actor;

import java.util.Map;

/**
 * Casos de uso de PanelAnalitica.
 */
public interface PanelAnaliticaUseCase {

    Map<String, Object> panelAdmin();
    Map<String, Object> panelInstructor(Actor actor, boolean admin);
}
