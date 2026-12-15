package pe.com.dieselmendoza.campus.infrastructure.config;

import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration;
import org.springframework.boot.autoconfigure.orm.jpa.EntityManagerFactoryDependsOnPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.EsquemaConstancias;

import javax.sql.DataSource;

@Configuration
@AutoConfigureAfter(DataSourceAutoConfiguration.class)
public class EsquemaConstanciasConfig {

    @Bean
    public String esquemaConstanciasListo(DataSource dataSource) {
        EsquemaConstancias.aplicar(dataSource);
        return "constancias";
    }

    @Bean
    public static EntityManagerFactoryDependsOnPostProcessor constanciasAntesDeJpa() {
        return new EntityManagerFactoryDependsOnPostProcessor("esquemaConstanciasListo");
    }
}
