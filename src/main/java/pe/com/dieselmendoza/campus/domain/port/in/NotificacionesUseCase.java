package pe.com.dieselmendoza.campus.domain.port.in;

import java.util.Map;

public interface NotificacionesUseCase {

    Map<String, Object> listar(long usuarioId);

    void marcarLeida(long notificacionId, long usuarioId);

    int marcarTodas(long usuarioId);
}
