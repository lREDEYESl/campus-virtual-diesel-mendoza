package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Component;

import java.sql.SQLException;
import javax.sql.DataSource;

public final class SqlDialecto {

    private SqlDialecto() {
    }

    public static void configurar(String producto) {
        // El motor de producción y de desarrollo es PostgreSQL. El argumento se conserva para el arranque.
    }

    public static String limite(int cantidad) {
        return " LIMIT " + cantidad;
    }

    public static String adaptar(String sql) {
        return sql;
    }
}

@Component
class ArranqueSqlDialecto {

    ArranqueSqlDialecto(DataSource dataSource) throws SQLException {
        try (var conexion = dataSource.getConnection()) {
            SqlDialecto.configurar(conexion.getMetaData().getDatabaseProductName());
        }
    }
}
