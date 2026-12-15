package pe.com.dieselmendoza.campus.domain.port.in;

import pe.com.dieselmendoza.campus.domain.model.BitacoraFiltro;
import pe.com.dieselmendoza.campus.domain.model.BitacoraListado;
import pe.com.dieselmendoza.campus.domain.model.BitacoraResumen;

import java.util.List;

/**
 * Casos de uso de ConsultaAuditoria.
 */
public interface ConsultaAuditoriaUseCase {

    BitacoraListado buscar(BitacoraFiltro filtro);
    BitacoraResumen resumen(int dias);
    List<String> tipos();
}
