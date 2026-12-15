package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record EvaluacionEditor(
        Long id,
        String titulo,
        java.math.BigDecimal notaMinima,
        int tiempo,
        int intentos,
        String estado,
        List<PreguntaEditor> preguntas,
        java.math.BigDecimal puntajeTotal,
        int intentosEnviados) {
    public Long getId() { return id; }
    public String getTitulo() { return titulo; }
    public java.math.BigDecimal getNotaMinima() { return notaMinima; }
    public int getTiempo() { return tiempo; }
    public int getIntentos() { return intentos; }
    public String getEstado() { return estado; }
    public List<PreguntaEditor> getPreguntas() { return preguntas; }
    public java.math.BigDecimal getPuntajeTotal() { return puntajeTotal; }
    public int getIntentosEnviados() { return intentosEnviados; }
}
