package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.port.in.NotificacionesUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.NotificacionesPort;

import java.util.Map;

@Service
public class NotificacionesService implements NotificacionesUseCase {

    private final NotificacionesPort puerto;

    public NotificacionesService(NotificacionesPort puerto) {
        this.puerto = puerto;
    }

    @Override
    public Map<String, Object> listar(long usuarioId) {
        return puerto.listar(usuarioId);
    }

    @Override
    public void marcarLeida(long notificacionId, long usuarioId) {
        puerto.marcarLeida(notificacionId, usuarioId);
    }

    @Override
    public int marcarTodas(long usuarioId) {
        return puerto.marcarTodas(usuarioId);
    }
}
