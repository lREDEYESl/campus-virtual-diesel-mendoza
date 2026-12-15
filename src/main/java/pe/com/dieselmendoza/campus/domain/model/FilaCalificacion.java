package pe.com.dieselmendoza.campus.domain.model;

public record FilaCalificacion(
        String codigo, String titulo, String alumno, String estado, Long intentoId,
        java.math.BigDecimal puntajeAutomatico, String curso, String enviadoEn) {
    public String getCodigo() { return codigo; }
    public String getTitulo() { return titulo; }
    public String getAlumno() { return alumno; }
    public String getEstado() { return estado; }
    public Long getIntentoId() { return intentoId; }
    public java.math.BigDecimal getPuntajeAutomatico() { return puntajeAutomatico; }
    public String getCurso() { return curso; }
    public String getEnviadoEn() { return enviadoEn; }
}
