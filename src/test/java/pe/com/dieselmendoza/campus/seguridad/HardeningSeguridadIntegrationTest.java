package pe.com.dieselmendoza.campus.seguridad;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;
import pe.com.dieselmendoza.campus.infrastructure.security.CustomUserDetailsService;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@TestPropertySource(properties = "campus.seguridad.limite-auth-por-minuto=6")
class HardeningSeguridadIntegrationTest {

    @Autowired
    private WebApplicationContext contexto;

    @Autowired
    private CustomUserDetailsService cuentas;

    private MockMvc mvc;

    @BeforeEach
    void sinCsrfAutomatico() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
    }

    @Test
    void lasRespuestasLlevanLasCabecerasDeSeguridad() throws Exception {
        mvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("X-Frame-Options", "SAMEORIGIN"))
                .andExpect(header().string("Referrer-Policy", "strict-origin-when-cross-origin"))
                .andExpect(header().string("Permissions-Policy", "camera=(), microphone=(), geolocation=()"))
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'self'")));
    }

    @Test
    void unPostSinTokenCsrfEsRechazado() throws Exception {
        mvc.perform(post("/api/instructor/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}")
                        .with(user(cuenta("javier.ramos@dieselmendoza.pe"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("CSRF_INVALIDO"));
    }

    @Test
    void inyeccionSqlEnElLoginDaNoAutorizado() throws Exception {
        mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"correo\":\"' OR '1'='1\",\"contrasena\":\"' OR '1'='1\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void elAdministradorNoCreaCursos() throws Exception {
        mvc.perform(post("/api/instructor/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"X-1\",\"nombre\":\"No debe crearse\"}")
                        .with(csrf())
                        .with(user(cuenta("carlos.mendoza@dieselmendoza.pe"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void unTecnicoNoEmiteConstanciasDeOtroColaborador() throws Exception {
        mvc.perform(post("/api/constancias/emitir")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":1,\"cursoId\":1}")
                        .with(csrf())
                        .with(user(cuenta("juan.perez@dieselmendoza.pe"))))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.codigo").value("ACCESO_DENEGADO"));
    }

    @Test
    void soloSeAceptanArchivosDeFormatoPermitidoYContenidoReal() throws Exception {
        CampusUserDetails instructor = cuenta("javier.ramos@dieselmendoza.pe");
        mvc.perform(multipart("/api/instructor/biblioteca")
                        .file(new MockMultipartFile("archivo", "x.svg", "image/svg+xml", "<svg onload=alert(1)/>".getBytes(StandardCharsets.UTF_8)))
                        .param("titulo", "Svg").param("tipo", "DIAGRAMA")
                        .with(csrf()).with(user(instructor)))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/instructor/biblioteca")
                        .file(new MockMultipartFile("archivo", "falso.pdf", "application/pdf", "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8)))
                        .param("titulo", "Falso").param("tipo", "PDF")
                        .with(csrf()).with(user(instructor)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void demasiadosIntentosDesdeLaMismaIpDan429() throws Exception {
        int ultimo = 0;
        for (int i = 0; i < 8; i++) {
            ultimo = mvc.perform(post("/api/auth/recuperar-password")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"correo\":\"nadie@dieselmendoza.pe\"}")
                            .with(csrf()))
                    .andReturn().getResponse().getStatus();
        }
        org.assertj.core.api.Assertions.assertThat(ultimo).isEqualTo(429);
    }

    private CampusUserDetails cuenta(String correo) {
        return (CampusUserDetails) cuentas.loadUserByUsername(correo);
    }
}
