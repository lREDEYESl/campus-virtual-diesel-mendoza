package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record SolicitudCurso(
        String codigo, String nombre, String descripcion, String nivel, String audienciaObjetivo,
        Integer vigenciaMeses, boolean sinVencimiento, String estado, String imagenPortada,
        Long instructorId, List<Long> competencias) {
}
