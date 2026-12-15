package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record ModuloAula(long id, String titulo, List<LeccionAula> lecciones) {
    public long getId() { return id; }
    public String getTitulo() { return titulo; }
    public List<LeccionAula> getLecciones() { return lecciones; }
}
