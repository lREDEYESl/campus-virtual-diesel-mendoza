package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ArchivoBiblioteca;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.model.OrigenContenido;

import java.util.Map;

/**
 * Puerto de salida de persistencia: Biblioteca.
 */
public interface BibliotecaPort {

    Map<String, Object> listar(String q, String tipo, String marca, String categoria);
    /** {@code origen} es {@code null} en las notas técnicas, que solo llevan texto. */
    long crear(String titulo, String tipo, String categoria, String marca, String descripcion, OrigenContenido origen, String enlace, String texto, ArchivoSubido archivo, Actor actor);
    void eliminar(long id, Actor actor);
    ArchivoBiblioteca archivo(long id);
}
