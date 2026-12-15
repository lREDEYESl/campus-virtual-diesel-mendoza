package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record ModuloEditor(long id, String titulo, int orden, List<LeccionEditor> lecciones) {
    public long getId() { return id; }
    public String getTitulo() { return titulo; }
    public int getOrden() { return orden; }
    public List<LeccionEditor> getLecciones() { return lecciones; }
}
