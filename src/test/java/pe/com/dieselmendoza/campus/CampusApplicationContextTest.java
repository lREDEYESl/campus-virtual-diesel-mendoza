package pe.com.dieselmendoza.campus;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class CampusApplicationContextTest {

    private static final String CLAVE_TALLER = "Taller2026!";

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private Environment environment;

    @Test
    void elPerfilDePruebaUsaH2SinFlywayYSesionDeTreintaMinutos() {
        assertThat(environment.getActiveProfiles()).contains("test").doesNotContain("dev", "azure");
        assertThat(environment.getProperty("server.servlet.session.timeout")).isEqualTo("30m");
        assertThat(environment.getProperty("spring.datasource.url")).contains("MODE=PostgreSQL");
        assertThat(environment.getProperty("spring.flyway.enabled")).isEqualTo("false");
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("create-drop");
        assertThat(passwordEncoder.matches(CLAVE_TALLER, hashDe("nuevo.tecnico@dieselmendoza.pe"))).isTrue();
    }

    @Test
    void siembraLosCuatroRoles() {
        assertThat(contar("roles")).isEqualTo(4L);
        assertThat(codigos("SELECT codigo FROM roles ORDER BY nivel DESC"))
                .containsExactly("ROLE_ADMIN", "ROLE_INSTRUCTOR", "ROLE_TECNICO", "ROLE_RECEPCIONISTA");
    }

    @Test
    void siembraLasCatorceMarcas() {
        assertThat(contar("marcas")).isEqualTo(14L);
        assertThat(contar("marcas WHERE tipo = 'SISTEMA_INYECCION'")).isEqualTo(6L);
        assertThat(contar("marcas WHERE tipo = 'VEHICULO'")).isEqualTo(8L);
        assertThat(codigos("SELECT codigo FROM marcas"))
                .containsExactlyInAnyOrder(
                        "BOSCH", "DENSO", "DELPHI", "STANADYNE", "CATERPILLAR", "ZEXEL",
                        "TOYOTA", "SCANIA", "VOLVO_FMX", "MERCEDES_BENZ_ACTROS",
                        "CUMMINS_ISX", "IVECO_TRAKKER", "JAC_MOTORS", "FOTON_AUMAN");
    }

    @Test
    void siembraLosUsuariosBaseYNingunCursoDeDemostracion() {
        assertThat(contar("usuarios")).isEqualTo(5L);
        assertThat(codigos("SELECT correo FROM usuarios")).containsExactlyInAnyOrder(
                "carlos.mendoza@dieselmendoza.pe",
                "javier.ramos@dieselmendoza.pe",
                "juan.perez@dieselmendoza.pe",
                "nuevo.tecnico@dieselmendoza.pe",
                "lucia.gomez@dieselmendoza.pe");
        assertThat(texto("SELECT nombre_completo FROM usuarios WHERE correo = ?", "juan.perez@dieselmendoza.pe"))
                .isEqualTo("Mecánico Juan Pérez");
        assertThat(texto("SELECT nombre_completo FROM usuarios WHERE correo = ?", "lucia.gomez@dieselmendoza.pe"))
                .isEqualTo("Lic. Lucía Gómez");
        assertThat(texto("SELECT dni FROM usuarios WHERE correo = ?", "lucia.gomez@dieselmendoza.pe"))
                .isEqualTo("72458963");
        assertThat(booleano("SELECT cambio_obligatorio FROM usuarios WHERE correo = ?", "carlos.mendoza@dieselmendoza.pe"))
                .isFalse();
        assertThat(booleano("SELECT cambio_obligatorio FROM usuarios WHERE correo = ?", "nuevo.tecnico@dieselmendoza.pe"))
                .isTrue();
        assertThat(contar("""
                usuarios_roles ur
                JOIN usuarios u ON u.id = ur.usuario_id
                JOIN roles r ON r.id = ur.rol_id
                WHERE u.correo = 'carlos.mendoza@dieselmendoza.pe' AND r.codigo = 'ROLE_ADMIN'
                """)).isEqualTo(1L);
        assertThat(contar("competencias")).isEqualTo(16L);
        for (String tabla : List.of(
                "cursos", "modulos", "lecciones", "contenidos", "evaluaciones", "preguntas",
                "inscripciones", "progreso_lecciones", "notificaciones", "constancias")) {
            assertThat(contar(tabla)).as("La semilla no debe crear filas en %s", tabla).isZero();
        }
    }

    private String hashDe(String correo) {
        return texto("""
                SELECT c.hash_contrasena
                FROM credenciales c
                JOIN usuarios u ON u.id = c.usuario_id
                WHERE u.correo = ?
                """, correo);
    }

    private long contar(String from) {
        Long total = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM " + from, Long.class);
        return total == null ? 0L : total;
    }

    private List<String> codigos(String sql) {
        return jdbcTemplate.queryForList(sql, String.class);
    }

    private String texto(String sql, String parametro) {
        return jdbcTemplate.queryForObject(sql, String.class, parametro);
    }

    private Boolean booleano(String sql, String parametro) {
        return jdbcTemplate.queryForObject(sql, Boolean.class, parametro);
    }
}
