package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record EditorCurso(
        long id,
        String codigo,
        String nombre,
        String descripcion,
        String nivel,
        String audienciaObjetivo,
        String estado,
        Integer vigenciaMeses,
        List<ModuloEditor> modulos,
        List<String> inscritos,
        List<EvaluacionEditor> evaluaciones,
        String imagenPortada,
        long instructorId) {
    public long getId() { return id; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getDescripcion() { return descripcion; }
    public String getNivel() { return nivel; }
    public String getAudienciaObjetivo() { return audienciaObjetivo; }
    public String getEstado() { return estado; }
    public Integer getVigenciaMeses() { return vigenciaMeses; }
    public List<ModuloEditor> getModulos() { return modulos; }
    public List<String> getInscritos() { return inscritos; }
    public List<EvaluacionEditor> getEvaluaciones() { return evaluaciones; }
    public String getImagenPortada() { return imagenPortada; }
    public long getInstructorId() { return instructorId; }
}
