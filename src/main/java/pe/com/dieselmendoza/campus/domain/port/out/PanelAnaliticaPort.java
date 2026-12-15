package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.Actor;

import java.util.Map;

/**
 * Puerto de salida de persistencia: PanelAnalitica.
 */
public interface PanelAnaliticaPort {

    Map<String, Object> panelAdmin();
    Map<String, Object> panelInstructor(Actor actor, boolean admin);
}
