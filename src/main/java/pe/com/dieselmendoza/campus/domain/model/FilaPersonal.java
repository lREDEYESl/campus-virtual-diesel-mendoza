package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record FilaPersonal(
        long id,
        String dni,
        String nombre,
        String correo,
        String puesto,
        List<String> roles,
        boolean activo) {
    public long getId() { return id; }
    public String getDni() { return dni; }
    public String getNombre() { return nombre; }
    public String getCorreo() { return correo; }
    public String getPuesto() { return puesto; }
    public List<String> getRoles() { return roles; }
    public boolean isActivo() { return activo; }
}
