package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.TableroVista;

/**
 * Puerto de salida de persistencia: Tablero.
 */
public interface TableroPort {

    TableroVista armar(long usuarioId, String nombreCorto, String vista);
}
