package pe.com.dieselmendoza.campus.domain.model;

public class AvisoVista {

    private final String tipo;
    private final String titulo;
    private final String mensaje;
    private final String tiempo;
    private final boolean accionRequerida;

    public AvisoVista(String tipo, String titulo, String mensaje, String tiempo, boolean accionRequerida) {
        this.tipo = tipo;
        this.titulo = titulo;
        this.mensaje = mensaje;
        this.tiempo = tiempo;
        this.accionRequerida = accionRequerida;
    }

    public String getTipo() { return tipo; }
    public String getTitulo() { return titulo; }
    public String getMensaje() { return mensaje; }
    public String getTiempo() { return tiempo; }
    public boolean isAccionRequerida() { return accionRequerida; }
}
