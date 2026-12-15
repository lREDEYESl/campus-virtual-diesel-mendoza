package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.BitacoraFiltro;
import pe.com.dieselmendoza.campus.domain.model.BitacoraListado;
import pe.com.dieselmendoza.campus.domain.model.BitacoraResumen;

import java.util.List;

/**
 * Puerto de salida de persistencia: ConsultaAuditoria.
 */
public interface ConsultaAuditoriaPort {

    BitacoraListado buscar(BitacoraFiltro filtro);
    BitacoraResumen resumen(int dias);
    List<String> tipos();
}
