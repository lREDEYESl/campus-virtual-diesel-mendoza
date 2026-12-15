package pe.com.dieselmendoza.campus.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "campus.contenidos")
public class ContenidosProperties {

    private String directorio = "./uploads/contenidos";

    public String getDirectorio() {
        return directorio;
    }

    public void setDirectorio(String directorio) {
        this.directorio = directorio;
    }
}
