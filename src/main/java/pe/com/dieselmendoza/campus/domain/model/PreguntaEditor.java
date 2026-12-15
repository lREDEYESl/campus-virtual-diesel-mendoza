package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record PreguntaEditor(
        long id,
        String tipo,
        String enunciado,
        java.math.BigDecimal puntaje,
        List<String> opciones,
        Integer correcta,
        List<Integer> correctas,
        String respuestasAceptadas) {
    public long getId() { return id; }
    public String getTipo() { return tipo; }
    public String getEnunciado() { return enunciado; }
    public java.math.BigDecimal getPuntaje() { return puntaje; }
    public List<String> getOpciones() { return opciones; }
    public Integer getCorrecta() { return correcta; }
    public List<Integer> getCorrectas() { return correctas; }
    public String getRespuestasAceptadas() { return respuestasAceptadas; }
}
