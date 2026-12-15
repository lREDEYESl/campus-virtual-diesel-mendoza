package pe.com.dieselmendoza.campus.usuarios;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;
import pe.com.dieselmendoza.campus.infrastructure.security.CustomUserDetailsService;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GestionUsuariosYRolesIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CustomUserDetailsService cuentas;

    @Test
    void tecnicoYRecepcionistaReciben403EnRutasAjenas() throws Exception {
        int antes = contar("ACCESO_DENEGADO");
        for (String correo : new String[]{"juan.perez@dieselmendoza.pe", "lucia.gomez@dieselmendoza.pe"}) {
            CampusUserDetails cuenta = cuenta(correo);
            mvc.perform(get("/api/admin/usuarios").with(user(cuenta)))
                    .andExpect(status().isForbidden());
            mvc.perform(get("/api/instructor/cursos").with(user(cuenta)))
                    .andExpect(status().isForbidden());
        }
        assertThat(contar("ACCESO_DENEGADO")).isGreaterThan(antes);
    }

    @Test
    void elTecnicoVeSusCursosYElAdminAdministraElTaller() throws Exception {
        mvc.perform(get("/api/aula/mis-cursos").with(user(cuenta("juan.perez@dieselmendoza.pe"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$").isEmpty());

        CampusUserDetails admin = cuenta("carlos.mendoza@dieselmendoza.pe");
        mvc.perform(get("/api/admin/cursos").with(user(admin))).andExpect(status().isOk())
                .andExpect(jsonPath("$.cursos").isArray());
        mvc.perform(get("/api/instructor/cursos").with(user(admin))).andExpect(status().isForbidden());
        mvc.perform(post("/api/instructor/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Mantenimiento de turbos VGT\",\"descripcion\":\"Diagnóstico y reparación de turbocompresores.\"}")
                        .with(user(admin)))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/auditoria").with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventos").isArray())
                .andExpect(jsonPath("$.total").isNumber());
        mvc.perform(get("/api/admin/auditoria").with(user(cuenta("javier.ramos@dieselmendoza.pe"))))
                .andExpect(status().isForbidden());

        CampusUserDetails instructor = cuenta("javier.ramos@dieselmendoza.pe");
        mvc.perform(get("/api/instructor/cursos").with(user(instructor))).andExpect(status().isOk());
        mvc.perform(get("/api/admin/usuarios").with(user(instructor))).andExpect(status().isForbidden());
    }

    @Test
    void elAdministradorRegistraUnColaboradorYAplicaSoftLock() throws Exception {
        CampusUserDetails admin = cuenta("carlos.mendoza@dieselmendoza.pe");
        mvc.perform(post("/api/admin/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Téc. Prueba Fase","documento":"84561239","correo":"prueba.fase3@dieselmendoza.pe","puesto":"Banco de Inyectores","clave":"Taller2026!","roles":["ROLE_TECNICO","ROLE_INSTRUCTOR"],"cambioObligatorio":true}
                                """)
                        .with(user(admin)))
                .andExpect(status().isOk());

        Long id = jdbc.queryForObject(
                "SELECT id FROM usuarios WHERE correo = ?", Long.class, "prueba.fase3@dieselmendoza.pe");
        assertThat(id).isNotNull();
        assertThat(jdbc.queryForObject(
                "SELECT cambio_obligatorio FROM usuarios WHERE id = ?", Boolean.class, id)).isTrue();
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM usuarios_roles ur
                JOIN roles r ON r.id = ur.rol_id
                WHERE ur.usuario_id = ? AND r.codigo IN ('ROLE_TECNICO', 'ROLE_INSTRUCTOR')
                """, Integer.class, id)).isEqualTo(2);

        mvc.perform(patch("/api/admin/usuarios/" + id + "/estado").with(user(admin)))
                .andExpect(status().isOk());

        assertThat(jdbc.queryForObject("SELECT activo FROM usuarios WHERE id = ?", Boolean.class, id)).isFalse();
        assertThat(jdbc.queryForObject("SELECT desactivado_en FROM usuarios WHERE id = ?", Object.class, id)).isNotNull();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM usuarios WHERE id = ?", Integer.class, id)).isEqualTo(1);
        assertThat(jdbc.queryForObject("""
                SELECT COUNT(*) FROM bitacora_auditoria
                WHERE tipo_evento = 'DESACTIVACION_USUARIO' AND correo_afectado = ?
                """, Integer.class, "prueba.fase3@dieselmendoza.pe")).isEqualTo(1);
    }

    private CampusUserDetails cuenta(String correo) {
        return (CampusUserDetails) cuentas.loadUserByUsername(correo);
    }

    private int contar(String tipo) {
        Integer total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM bitacora_auditoria WHERE tipo_evento = ?", Integer.class, tipo);
        return total == null ? 0 : total;
    }
}
