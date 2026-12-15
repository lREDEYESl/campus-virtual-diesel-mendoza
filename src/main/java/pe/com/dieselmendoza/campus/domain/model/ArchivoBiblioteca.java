package pe.com.dieselmendoza.campus.domain.model;

import java.nio.file.Path;

public record ArchivoBiblioteca(String titulo, Path archivo, String nombre, String mime) {
}
