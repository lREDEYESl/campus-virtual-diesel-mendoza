package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import pe.com.dieselmendoza.campus.domain.port.in.NotificacionesUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.util.Map;

@RestController
public class NotificacionRestController {

    private final NotificacionesUseCase notificaciones;

    public NotificacionRestController(NotificacionesUseCase notificaciones) {
        this.notificaciones = notificaciones;
    }

    @GetMapping("/api/notificaciones")
    public Map<String, Object> listar(Authentication authentication) {
        return notificaciones.listar(actor(authentication).getUsuarioId());
    }

    /** PATCH es la ruta vigente; POST se conserva para clientes anteriores. */
    @RequestMapping(path = "/api/notificaciones/{id}/leer", method = {RequestMethod.PATCH, RequestMethod.POST})
    public Map<String, Object> leer(@PathVariable long id, Authentication authentication) {
        long usuarioId = actor(authentication).getUsuarioId();
        notificaciones.marcarLeida(id, usuarioId);
        return notificaciones.listar(usuarioId);
    }

    @RequestMapping(path = "/api/notificaciones/leer-todas", method = RequestMethod.PATCH)
    public Map<String, Object> leerTodas(Authentication authentication) {
        long usuarioId = actor(authentication).getUsuarioId();
        notificaciones.marcarTodas(usuarioId);
        return notificaciones.listar(usuarioId);
    }

    private static CampusUserDetails actor(Authentication authentication) {
        return (CampusUserDetails) authentication.getPrincipal();
    }
}
