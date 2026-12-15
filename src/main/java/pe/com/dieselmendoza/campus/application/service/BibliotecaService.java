package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ArchivoBiblioteca;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.model.OrigenContenido;
import pe.com.dieselmendoza.campus.domain.port.in.BibliotecaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.BibliotecaPort;

import java.util.Map;

/**
 * Orquesta el caso de uso sobre el puerto de salida; las reglas viven en el dominio y en el adaptador.
 */
@Service
public class BibliotecaService implements BibliotecaUseCase {

    private final BibliotecaPort puerto;

    public BibliotecaService(BibliotecaPort puerto) {
        this.puerto = puerto;
    }

    @Override
    public Map<String, Object> listar(String q, String tipo, String marca, String categoria) {
        return puerto.listar(q, tipo, marca, categoria);
    }

    @Override
    public long crear(String titulo, String tipo, String categoria, String marca, String descripcion, String origen, String enlace, String texto, ArchivoSubido archivo, Actor actor) {
        boolean nota = "NOTA_TECNICA".equalsIgnoreCase(tipo == null ? "" : tipo.trim());
        OrigenContenido elegido = nota ? null : OrigenContenido.resolver(origen, tipo, enlace, archivo);
        return puerto.crear(titulo, tipo, categoria, marca, descripcion, elegido, enlace, texto, archivo, actor);
    }

    @Override
    public void eliminar(long id, Actor actor) {
        puerto.eliminar(id, actor);
    }

    @Override
    public ArchivoBiblioteca archivo(long id) {
        return puerto.archivo(id);
    }
}
