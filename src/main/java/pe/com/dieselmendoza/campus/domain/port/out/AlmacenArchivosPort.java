package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.ArchivoGuardado;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;

import java.nio.file.Path;

/**
 * Almacenamiento seguro de archivos subidos.
 */
public interface AlmacenArchivosPort {

    ArchivoGuardado guardar(ArchivoSubido archivo);

    Path resolver(String ruta);
}
