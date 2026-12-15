package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import org.springframework.web.multipart.MultipartFile;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;

import java.io.IOException;
import java.io.InputStream;

/**
 * Adapta el archivo multipart de Spring al tipo del dominio.
 */
final class ArchivoMultipart implements ArchivoSubido {

    private final MultipartFile archivo;

    private ArchivoMultipart(MultipartFile archivo) {
        this.archivo = archivo;
    }

    static ArchivoSubido de(MultipartFile archivo) {
        return archivo == null ? null : new ArchivoMultipart(archivo);
    }

    @Override
    public boolean isEmpty() {
        return archivo.isEmpty();
    }

    @Override
    public String getOriginalFilename() {
        return archivo.getOriginalFilename();
    }

    @Override
    public String getContentType() {
        return archivo.getContentType();
    }

    @Override
    public long getSize() {
        return archivo.getSize();
    }

    @Override
    public InputStream getInputStream() throws IOException {
        return archivo.getInputStream();
    }
}
