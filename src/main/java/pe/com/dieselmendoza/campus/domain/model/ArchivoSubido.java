package pe.com.dieselmendoza.campus.domain.model;

import java.io.IOException;
import java.io.InputStream;

/**
 * Archivo recibido desde el exterior, sin depender del framework web.
 */
public interface ArchivoSubido {

    boolean isEmpty();

    String getOriginalFilename();

    String getContentType();

    long getSize();

    InputStream getInputStream() throws IOException;
}
