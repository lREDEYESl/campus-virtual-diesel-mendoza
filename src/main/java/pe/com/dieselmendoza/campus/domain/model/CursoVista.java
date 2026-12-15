package pe.com.dieselmendoza.campus.domain.model;

public record CursoVista(
        long id,
        String codigo,
        String nivel,
        String nombre,
        String descripcion,
        String instructor,
        String leccionActual,
        int porcentaje,
        int minutosRestantes,
        Long contenidoId,
        boolean enCurso,
        String imagenPortada,
        AvanceCurso avance) {
}
