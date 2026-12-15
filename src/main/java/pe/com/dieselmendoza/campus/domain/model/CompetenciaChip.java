package pe.com.dieselmendoza.campus.domain.model;

public record CompetenciaChip(long id, String grupo, String etiqueta, boolean seleccionada) {
    public long getId() { return id; }
    public String getGrupo() { return grupo; }
    public String getEtiqueta() { return etiqueta; }
    public boolean isSeleccionada() { return seleccionada; }
}
