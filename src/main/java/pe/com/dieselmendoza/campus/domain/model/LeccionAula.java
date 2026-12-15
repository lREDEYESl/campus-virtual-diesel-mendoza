package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record LeccionAula(long id, String titulo, int orden, boolean completada, String contenidoTeorico, List<ContenidoAula> contenidos) {
    public long getId() { return id; }
    public String getTitulo() { return titulo; }
    public int getOrden() { return orden; }
    public boolean isCompletada() { return completada; }
    public String getContenidoTeorico() { return contenidoTeorico; }
    public List<ContenidoAula> getContenidos() { return contenidos; }
}
