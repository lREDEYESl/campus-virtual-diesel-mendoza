package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;

public interface BitacoraPort {

    void append(Long actorId, String correoAfectado, TipoEventoAuditoria tipo, String descripcion, String direccionIp, String recurso);
}
