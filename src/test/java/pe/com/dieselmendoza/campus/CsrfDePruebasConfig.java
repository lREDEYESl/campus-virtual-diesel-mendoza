package pe.com.dieselmendoza.campus;

import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/**
 * Las pruebas de casos de uso no ejercitan CSRF: envían un token válido en cada petición.
 * La protección CSRF se prueba aparte con un MockMvc sin este ajuste.
 */
@Configuration
@Profile("test")
class CsrfDePruebasConfig {

    @Bean
    MockMvcBuilderCustomizer tokenCsrfEnCadaPeticion() {
        return builder -> builder.defaultRequest(get("/").with(csrf()));
    }
}
