package pe.com.dieselmendoza.campus.domain.port.in;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ArchivoBiblioteca;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;

import java.util.Map;

/**
 * Casos de uso de Biblioteca.
 */
public interface BibliotecaUseCase {

    Map<String, Object> listar(String q, String tipo, String marca, String categoria);
    long crear(String titulo, String tipo, String categoria, String marca, String descripcion, String origen, String enlace, String texto, ArchivoSubido archivo, Actor actor);
    void eliminar(long id, Actor actor);
    ArchivoBiblioteca archivo(long id);
}
