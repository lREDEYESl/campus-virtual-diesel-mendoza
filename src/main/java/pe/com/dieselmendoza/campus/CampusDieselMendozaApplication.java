package pe.com.dieselmendoza.campus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class CampusDieselMendozaApplication {

    public static void main(String[] args) {
        SpringApplication aplicacion = new SpringApplication(CampusDieselMendozaApplication.class);
        if (System.getenv("WEBSITE_SITE_NAME") != null && System.getenv("SPRING_PROFILES_ACTIVE") == null) {
            aplicacion.setAdditionalProfiles("azure");
        }
        aplicacion.run(args);
    }
}
