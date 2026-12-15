package pe.com.dieselmendoza.campus.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "campus.correo")
public class CorreoProperties {

    private String desde = "campus@dieselmendoza.pe";
    private String nombre = "Campus Virtual Diesel Mendoza";

    public String getDesde() {
        return desde;
    }

    public void setDesde(String desde) {
        this.desde = desde;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}
