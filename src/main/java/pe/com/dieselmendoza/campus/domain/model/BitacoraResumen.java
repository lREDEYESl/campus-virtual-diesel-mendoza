package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record BitacoraResumen(
        long totalHistorico,
        long totalVentana,
        long hoy,
        long criticos,
        long advertencias,
        long actoresActivos,
        int dias,
        List<PuntoDia> actividad,
        List<PuntoTipo> porTipo) {
}
