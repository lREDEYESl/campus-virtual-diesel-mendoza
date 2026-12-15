package pe.com.dieselmendoza.campus.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.com.dieselmendoza.campus.domain.model.PoliticaPasswordValidator;

@Configuration
public class PoliticaPasswordConfig {

    @Bean
    public PoliticaPasswordValidator politicaPasswordValidator() {
        return new PoliticaPasswordValidator();
    }
}
