package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record AulaVista(
        long cursoId,
        String codigo,
        String nombre,
        String estado,
        int porcentaje,
        AvanceCurso avance,
        List<ModuloAula> modulos,
        LeccionAula leccion) {
    public long getCursoId() { return cursoId; }
    public String getCodigo() { return codigo; }
    public String getNombre() { return nombre; }
    public String getEstado() { return estado; }
    public int getPorcentaje() { return porcentaje; }
    public AvanceCurso getAvance() { return avance; }
    public List<ModuloAula> getModulos() { return modulos; }
    public LeccionAula getLeccion() { return leccion; }
}
