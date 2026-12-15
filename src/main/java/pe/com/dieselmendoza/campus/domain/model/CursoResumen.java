package pe.com.dieselmendoza.campus.domain.model;

public record CursoResumen(
        long id, String codigo, String nombre, String estado, String nivel, String descripcion,
        String imagenPortada, String audienciaObjetivo, String instructor, int modulos, int inscritos) {
}
