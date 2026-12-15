package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.TableroVista;
import pe.com.dieselmendoza.campus.domain.port.in.TableroUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.TableroPort;

/**
 * Orquesta el caso de uso sobre el puerto de salida; las reglas viven en el dominio y en el adaptador.
 */
@Service
public class TableroService implements TableroUseCase {

    private final TableroPort puerto;

    public TableroService(TableroPort puerto) {
        this.puerto = puerto;
    }

    @Override
    public TableroVista armar(long usuarioId, String nombreCorto, String vista) {
        return puerto.armar(usuarioId, nombreCorto, vista);
    }
}
