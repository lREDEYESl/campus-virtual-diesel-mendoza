package pe.com.dieselmendoza.campus.domain.model;

import java.nio.file.Path;

public record RecursoAula(String titulo, String tipo, String descripcion, String codigoCurso, String nombreCurso, Path archivo) {
}
