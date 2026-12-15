package pe.com.dieselmendoza.campus.domain.port.in;

import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;

/**
 * Casos de uso de Auditoria.
 */
public interface AuditoriaUseCase {

    void registrar(Long actorId, String correoAfectado, TipoEventoAuditoria tipo, String descripcion, String direccionIp, String recurso);
}
