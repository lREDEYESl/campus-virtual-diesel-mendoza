package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.BitacoraFiltro;
import pe.com.dieselmendoza.campus.domain.model.BitacoraListado;
import pe.com.dieselmendoza.campus.domain.model.BitacoraResumen;
import pe.com.dieselmendoza.campus.domain.port.in.ConsultaAuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.ConsultaAuditoriaPort;

import java.util.List;

/**
 * Orquesta el caso de uso sobre el puerto de salida; las reglas viven en el dominio y en el adaptador.
 */
@Service
public class ConsultaAuditoriaService implements ConsultaAuditoriaUseCase {

    private final ConsultaAuditoriaPort puerto;

    public ConsultaAuditoriaService(ConsultaAuditoriaPort puerto) {
        this.puerto = puerto;
    }

    @Override
    public BitacoraListado buscar(BitacoraFiltro filtro) {
        return puerto.buscar(filtro);
    }

    @Override
    public BitacoraResumen resumen(int dias) {
        return puerto.resumen(dias);
    }

    @Override
    public List<String> tipos() {
        return puerto.tipos();
    }
}
