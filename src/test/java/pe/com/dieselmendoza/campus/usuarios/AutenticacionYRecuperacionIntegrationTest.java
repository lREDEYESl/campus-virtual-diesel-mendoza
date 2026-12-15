package pe.com.dieselmendoza.campus.usuarios;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AutenticacionYRecuperacionIntegrationTest {

    private static final String CARLOS = "carlos.mendoza@dieselmendoza.pe";
    private static final String NUEVO = "nuevo.tecnico@dieselmendoza.pe";
    private static final String JUAN = "juan.perez@dieselmendoza.pe";
    private static final String CLAVE = "Taller2026!";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @BeforeEach
    void liberaAJuan() {
        jdbc.update("""
                UPDATE usuarios
                SET intentos_fallidos = 0, bloqueado_hasta = NULL, actualizado_en = CURRENT_TIMESTAMP
                WHERE correo = ?
                """, JUAN);
    }

    @Test
    void carlosEntraConElRolDetectado() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + CARLOS + "\",\"password\":\"" + CLAVE + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rolDetectado").value("ROLE_ADMIN"))
                .andExpect(jsonPath("$.rutaRedireccion").value("/admin"))
                .andExpect(jsonPath("$.nombreRolVisible").value("Administrador"));
    }

    @Test
    void nuevoTecnicoQuedaObligadoACambiarLaClave() throws Exception {
        MvcResult ingreso = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + NUEVO + "\",\"password\":\"" + CLAVE + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cambioObligatorio").value(true))
                .andExpect(jsonPath("$.rutaRedireccion").value("/cambiar-password-obligatorio"))
                .andReturn();

        MockHttpSession sesion = (MockHttpSession) ingreso.getRequest().getSession(false);
        mvc.perform(get("/api/dashboard").session(sesion))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CAMBIO_OBLIGATORIO"));
    }

    @Test
    void cincoFallosBloqueanQuinceMinutosYQuedanEnLaBitacora() throws Exception {
        int bloqueosAntes = contarEvento("CUENTA_BLOQUEADA");
        int fallosAntes = contarEvento("LOGIN_FALLIDO");

        for (int intento = 1; intento <= 4; intento++) {
            mvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"correo\":\"" + JUAN + "\",\"password\":\"clave-incorrecta\"}"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.codigo").value("SEC-ERR-401"));
        }
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + JUAN + "\",\"password\":\"clave-incorrecta\"}"))
                .andExpect(status().is(423))
                .andExpect(jsonPath("$.codigo").value("SEC-LCK-423"));

        Integer intentos = jdbc.queryForObject(
                "SELECT intentos_fallidos FROM usuarios WHERE correo = ?", Integer.class, JUAN);
        LocalDateTime bloqueo = jdbc.queryForObject(
                "SELECT bloqueado_hasta FROM usuarios WHERE correo = ?", LocalDateTime.class, JUAN);
        LocalDateTime ahora = RelojCampus.ahora();

        assertThat(intentos).isEqualTo(5);
        assertThat(bloqueo).isAfter(ahora.plusMinutes(14)).isBefore(ahora.plusMinutes(16));
        assertThat(contarEvento("CUENTA_BLOQUEADA") - bloqueosAntes).isEqualTo(1);
        assertThat(contarEvento("LOGIN_FALLIDO") - fallosAntes).isEqualTo(5);
    }

    @Test
    void laRecuperacionRespondeIgualYGuardaSoloLaHuella() throws Exception {
        mvc.perform(post("/api/auth/recuperar-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"" + CARLOS + "\"}"))
                .andExpect(status().isOk());
        mvc.perform(post("/api/auth/recuperar-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"nadie@dieselmendoza.pe\"}"))
                .andExpect(status().isOk());

        Integer tokens = jdbc.queryForObject("""
                SELECT COUNT(*)
                FROM tokens_recuperacion t
                JOIN usuarios u ON u.id = t.usuario_id
                WHERE u.correo = ?
                """, Integer.class, CARLOS);
        String huella = jdbc.queryForObject("""
                SELECT t.hash_token
                FROM tokens_recuperacion t
                JOIN usuarios u ON u.id = t.usuario_id
                WHERE u.correo = ?
                ORDER BY t.id DESC
                LIMIT 1
                """, String.class, CARLOS);
        LocalDateTime expira = jdbc.queryForObject("""
                SELECT t.expira_en
                FROM tokens_recuperacion t
                JOIN usuarios u ON u.id = t.usuario_id
                WHERE u.correo = ?
                ORDER BY t.id DESC
                LIMIT 1
                """, LocalDateTime.class, CARLOS);

        assertThat(tokens).isGreaterThan(0);
        assertThat(contarUsuarios()).isEqualTo(5);
        assertThat(huella).hasSize(64).matches("[0-9a-f]+");
        assertThat(expira).isAfter(RelojCampus.ahora().plusMinutes(50));
    }

    private int contarEvento(String tipo) {
        Integer total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM bitacora_auditoria WHERE tipo_evento = ? AND correo_afectado = ?",
                Integer.class, tipo, JUAN);
        return total == null ? 0 : total;
    }

    private int contarUsuarios() {
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM usuarios", Integer.class);
        return total == null ? 0 : total;
    }
}
