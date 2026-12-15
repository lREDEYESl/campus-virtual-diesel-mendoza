package pe.com.dieselmendoza.campus.infrastructure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.core.ResultSetExtractor;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.SqlDialecto;

import javax.sql.DataSource;

@Configuration
public class JdbcCampusConfig {

    @Bean
    public JdbcTemplate jdbcTemplate(DataSource dataSource) {
        return new JdbcTemplate(dataSource) {
            @Override
            public int update(String sql, PreparedStatementSetter pss) {
                return super.update(SqlDialecto.adaptar(sql), pss);
            }

            @Override
            public <T> T query(String sql, PreparedStatementSetter pss, ResultSetExtractor<T> rse) {
                return super.query(SqlDialecto.adaptar(sql), pss, rse);
            }

            // Consultas y actualizaciones sin parámetros: también llevan literales TRUE/FALSE.
            @Override
            public <T> T query(String sql, ResultSetExtractor<T> rse) {
                return super.query(SqlDialecto.adaptar(sql), rse);
            }

            @Override
            public int update(String sql) {
                return super.update(SqlDialecto.adaptar(sql));
            }
        };
    }
}
