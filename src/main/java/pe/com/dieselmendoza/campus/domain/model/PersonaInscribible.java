package pe.com.dieselmendoza.campus.domain.model;

public record PersonaInscribible(long id, String nombre, String correo, String puesto) {
    public long getId() { return id; }
    public String getNombre() { return nombre; }
    public String getCorreo() { return correo; }
    public String getPuesto() { return puesto; }
}
