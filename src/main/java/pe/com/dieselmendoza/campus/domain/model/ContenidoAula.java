package pe.com.dieselmendoza.campus.domain.model;

public record ContenidoAula(
        long id, String titulo, String tipo, String descripcion, String enlace, String embed, boolean archivo, String recurso,
        String nombreArchivo, Long tamanoBytes) {
    public long getId() { return id; }
    public String getTitulo() { return titulo; }
    public String getTipo() { return tipo; }
    public String getDescripcion() { return descripcion; }
    public String getEnlace() { return enlace; }
    public String getEmbed() { return embed; }
    public boolean isArchivo() { return archivo; }
    public String getRecurso() { return recurso; }
    public String getNombreArchivo() { return nombreArchivo; }
    public Long getTamanoBytes() { return tamanoBytes; }
}
