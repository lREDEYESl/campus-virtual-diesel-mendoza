package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record LeccionEditor(long id, String titulo, int orden, Integer duracionMin, String contenidoTeorico, List<ContenidoEditor> contenidos) {
    public long getId() { return id; }
    public String getTitulo() { return titulo; }
    public int getOrden() { return orden; }
    public Integer getDuracionMin() { return duracionMin; }
    public String getContenidoTeorico() { return contenidoTeorico; }
    public List<ContenidoEditor> getContenidos() { return contenidos; }
}
