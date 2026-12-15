package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.port.in.ReportesUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.ReportesPort;

import java.util.Map;

@Service
public class ReportesService implements ReportesUseCase {

    private final ReportesPort puerto;

    public ReportesService(ReportesPort puerto) {
        this.puerto = puerto;
    }

    @Override
    public Map<String, Object> reporteGeneral() {
        return puerto.reporteGeneral();
    }
}
