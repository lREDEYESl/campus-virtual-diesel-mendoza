package pe.com.dieselmendoza.campus.domain.model;

public record ContenidoEditor(long id, String titulo, String tipo, String enlace) {
    public long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getTipo() { return tipo; }
    public String getEnlace() { return enlace; }
}
