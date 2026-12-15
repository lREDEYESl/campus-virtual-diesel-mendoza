package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import javax.sql.DataSource;

/**
 * El esquema de constancias lo crea Flyway sobre PostgreSQL.
 * El gancho se conserva para que JPA arranque después del datasource.
 */
public final class EsquemaConstancias {

    private EsquemaConstancias() {
    }

    public static void aplicar(DataSource dataSource) {
        // Sin ajustes de motor ajeno: PostgreSQL ya trae usuario_id y curso_id desde V5.
    }
}
