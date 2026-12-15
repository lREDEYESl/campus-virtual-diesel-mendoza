package pe.com.dieselmendoza.campus.domain.port.in;

import pe.com.dieselmendoza.campus.domain.model.TableroVista;

/**
 * Casos de uso de Tablero.
 */
public interface TableroUseCase {

    TableroVista armar(long usuarioId, String nombreCorto, String vista);
}
