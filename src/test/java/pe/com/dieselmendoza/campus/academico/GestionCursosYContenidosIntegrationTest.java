package pe.com.dieselmendoza.campus.academico;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;
import pe.com.dieselmendoza.campus.infrastructure.security.CustomUserDetailsService;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class GestionCursosYContenidosIntegrationTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CustomUserDetailsService cuentas;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void cadaParticipanteVeSoloLosCursosEnLosQueEstaInscrito() throws Exception {
        CampusUserDetails instructor = cuenta("javier.ramos@dieselmendoza.pe");
        long tecnico = cursoPublicado(instructor, "TEC-BANCO-701", "Calibración en banco de pruebas");
        long atencion = cursoPublicado(instructor, "ATEN-MOSTRADOR-702", "Protocolo de mostrador");
        inscribir(instructor, tecnico, "juan.perez@dieselmendoza.pe");
        inscribir(instructor, atencion, "lucia.gomez@dieselmendoza.pe");

        mvc.perform(get("/api/dashboard").with(user(cuenta("juan.perez@dieselmendoza.pe"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("TEC-BANCO-701")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("ATEN-MOSTRADOR-702"))));

        mvc.perform(get("/api/dashboard").with(user(cuenta("lucia.gomez@dieselmendoza.pe"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("ATEN-MOSTRADOR-702")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Recepcionista")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("TEC-BANCO-701"))));
    }

    @Test
    void elInstructorArmaElCursoYElInscritoAvanzaLaLeccion() throws Exception {
        CampusUserDetails instructor = cuenta("javier.ramos@dieselmendoza.pe");
        Long competenciaId = jdbc.queryForObject(
                "SELECT id FROM competencias WHERE codigo = 'COMP_BOSCH'", Long.class);

        MvcResult creado = mvc.perform(post("/api/instructor/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"codigo":"FASE3-DEMO-901","nombre":"Programa de prueba de autoría","descripcion":"Alcance de banco para validar la publicación.","nivel":"NIVEL AVANZADO","audienciaObjetivo":"TECNICO","vigenciaMeses":12,"sinVencimiento":false,"competencias":[%d]}
                                """.formatted(competenciaId))
                        .with(user(instructor)))
                .andExpect(status().isCreated())
                .andReturn();
        long cursoId = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();

        mvc.perform(post("/api/instructor/cursos/" + cursoId + "/publicar").with(user(instructor)))
                .andExpect(status().isBadRequest());
        assertThat(estado(cursoId)).isEqualTo("BORRADOR");

        MvcResult modulo = mvc.perform(post("/api/instructor/cursos/" + cursoId + "/modulos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Módulo de banco\"}")
                        .with(user(instructor)))
                .andExpect(status().isOk())
                .andReturn();
        long moduloId = json.readTree(modulo.getResponse().getContentAsString()).get("id").asLong();

        MvcResult leccion = mvc.perform(post("/api/instructor/modulos/" + moduloId + "/lecciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Lección de calibración\",\"duracionEstimadaMin\":20,\"contenidoTeorico\":\"La presión de prueba se verifica con el banco EPS 205.\"}")
                        .with(user(instructor)))
                .andExpect(status().isOk())
                .andReturn();
        long leccionId = json.readTree(leccion.getResponse().getContentAsString()).get("id").asLong();

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "ficha.pdf", MediaType.APPLICATION_PDF_VALUE, "%PDF-1.4 fase3".getBytes(StandardCharsets.UTF_8));
        mvc.perform(multipart("/api/instructor/lecciones/" + leccionId + "/contenidos")
                        .file(archivo)
                        .param("titulo", "Ficha de banco")
                        .param("tipo", "PDF")
                        .param("origen", "ARCHIVO")
                        .param("descripcion", "Manual de la lección")
                        .with(user(instructor)))
                .andExpect(status().isOk());
        mvc.perform(multipart("/api/instructor/lecciones/" + leccionId + "/contenidos")
                        .param("titulo", "Portal del fabricante")
                        .param("tipo", "ENLACE")
                        .param("origen", "ENLACE")
                        .param("enlaceExterno", "https://www.boschaftermarket.com/es/es/")
                        .param("descripcion", "Documentación externa")
                        .with(user(instructor)))
                .andExpect(status().isOk());
        // El origen elegido manda: no se aceptan enlace y archivo juntos, ni un origen sin su campo.
        mvc.perform(multipart("/api/instructor/lecciones/" + leccionId + "/contenidos")
                        .file(archivo)
                        .param("titulo", "Ambos orígenes")
                        .param("tipo", "PDF")
                        .param("origen", "ENLACE")
                        .param("enlaceExterno", "https://www.boschaftermarket.com/es/es/")
                        .with(user(instructor)))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/instructor/lecciones/" + leccionId + "/contenidos")
                        .param("titulo", "Enlace vacío")
                        .param("tipo", "VIDEO")
                        .param("origen", "ENLACE")
                        .param("enlaceExterno", "sin-protocolo")
                        .with(user(instructor)))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/instructor/lecciones/" + leccionId + "/contenidos")
                        .param("titulo", "Archivo ausente")
                        .param("tipo", "PDF")
                        .param("origen", "ARCHIVO")
                        .with(user(instructor)))
                .andExpect(status().isBadRequest());

        long evaluacionId = crearEvaluacion(instructor, cursoId, "Evaluación de banco", 14);
        mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionId + "/preguntas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo":"VERDADERO_FALSO","enunciado":"El inyector se prueba a 1800 bar","puntaje":4,"correcta":1}
                                """)
                        .with(user(instructor)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionId + "/preguntas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"tipo":"SELECCION_MULTIPLE","enunciado":"¿Cuál es la presión de prueba?","puntaje":14,"opciones":["800 bar","1800 bar","200 bar","50 bar"],"correcta":2}
                                """)
                        .with(user(instructor)))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionId + "/publicar").with(user(instructor)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/instructor/cursos/" + cursoId + "/publicar").with(user(instructor)))
                .andExpect(status().isOk());

        assertThat(estado(cursoId)).isEqualTo("PUBLICADO");
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM contenidos ct JOIN lecciones l ON l.id = ct.leccion_id WHERE l.id = ?",
                Integer.class, leccionId)).isEqualTo(2);
        assertThat(jdbc.queryForObject(
                "SELECT estado FROM evaluaciones WHERE id = ?", String.class, evaluacionId)).isEqualTo("PUBLICADA");

        Long juanId = jdbc.queryForObject(
                "SELECT id FROM usuarios WHERE correo = 'juan.perez@dieselmendoza.pe'", Long.class);
        mvc.perform(post("/api/instructor/cursos/" + cursoId + "/inscripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + juanId + "}")
                        .with(user(instructor)))
                .andExpect(status().isOk());

        mvc.perform(get("/api/aula/cursos/" + cursoId).with(user(cuenta("juan.perez@dieselmendoza.pe"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Programa de prueba de autoría")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Lección de calibración")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("banco EPS 205")));

        mvc.perform(post("/api/aula/cursos/" + cursoId + "/lecciones/" + leccionId + "/completar")
                        .with(user(cuenta("juan.perez@dieselmendoza.pe"))))
                .andExpect(status().isOk());

        // Completó la única lección, pero la evaluación publicada sigue sin aprobar: 1 de 2 hitos.
        assertThat(jdbc.queryForObject("""
                SELECT avance_porcentaje FROM inscripciones
                WHERE curso_id = ? AND usuario_id = ?
                """, Integer.class, cursoId, juanId)).isEqualTo(50);
        mvc.perform(get("/api/aula/cursos/" + cursoId).with(user(cuenta("juan.perez@dieselmendoza.pe"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.porcentaje").value(50))
                .andExpect(jsonPath("$.avance.leccionesCompletadas").value(1))
                .andExpect(jsonPath("$.avance.totalLecciones").value(1))
                .andExpect(jsonPath("$.avance.evaluacionesAprobadas").value(0))
                .andExpect(jsonPath("$.avance.evaluacionesPendientes").value(1));
    }

    @Test
    void laEvaluacionBorradorAceptaPuntajeCeroYSoloPublicarExigeCoherencia() throws Exception {
        CampusUserDetails instructor = cuenta("javier.ramos@dieselmendoza.pe");
        MvcResult creado = mvc.perform(post("/api/instructor/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Curso de borrador\",\"descripcion\":\"Curso para probar el borrador de evaluación.\"}")
                        .with(user(instructor)))
                .andExpect(status().isCreated()).andReturn();
        long cursoId = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
        long evaluacionId = crearEvaluacion(instructor, cursoId, "Borrador", 14);
        mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionId + "/publicar").with(user(instructor)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionId + "/preguntas")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"VERDADERO_FALSO\",\"enunciado\":\"¿Es verdadero?\",\"puntaje\":4,\"correcta\":1}")
                        .with(user(instructor)))
                .andExpect(status().isCreated());
        // La nota mínima (14) supera el puntaje total (4): no se puede publicar.
        mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionId + "/publicar").with(user(instructor)))
                .andExpect(status().isBadRequest());
        assertThat(jdbc.queryForObject("SELECT estado FROM evaluaciones WHERE id = ?", String.class, evaluacionId))
                .isEqualTo("BORRADOR");
    }

    @Test
    void bibliotecaTecnicaGuardaYDevuelveRecursosRealesYSoloElInstructorEscribe() throws Exception {
        CampusUserDetails instructor = cuenta("javier.ramos@dieselmendoza.pe");
        MvcResult nota = mvc.perform(multipart("/api/instructor/biblioteca")
                        .param("titulo", "Torque de inyectores CRI")
                        .param("tipo", "NOTA_TECNICA")
                        .param("categoria", "Torques")
                        .param("marca", "Bosch")
                        .param("texto", "Apretar a 30 Nm más 120 grados.")
                        .with(user(instructor)))
                .andExpect(status().isCreated()).andReturn();
        long id = json.readTree(nota.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(multipart("/api/instructor/biblioteca")
                        .file(new MockMultipartFile("archivo", "manual.pdf", MediaType.APPLICATION_PDF_VALUE, "%PDF-1.4".getBytes(StandardCharsets.UTF_8)))
                        .param("titulo", "Manual EPS 205").param("tipo", "PDF").param("marca", "Bosch")
                        .with(user(instructor)))
                .andExpect(status().isCreated());
        mvc.perform(multipart("/api/instructor/biblioteca")
                        .file(new MockMultipartFile("archivo", "doble.pdf", MediaType.APPLICATION_PDF_VALUE, "%PDF-1.4".getBytes(StandardCharsets.UTF_8)))
                        .param("titulo", "Recurso con dos orígenes").param("tipo", "PDF")
                        .param("enlaceExterno", "https://www.boschaftermarket.com/es/es/")
                        .with(user(instructor)))
                .andExpect(status().isBadRequest());
        mvc.perform(multipart("/api/instructor/biblioteca")
                        .param("titulo", "Catálogo en línea").param("tipo", "PDF").param("origen", "ENLACE")
                        .param("enlaceExterno", "https://www.boschaftermarket.com/es/es/catalogo.pdf")
                        .with(user(instructor)))
                .andExpect(status().isCreated());
        mvc.perform(get("/api/biblioteca").param("q", "torque").with(user(cuenta("lucia.gomez@dieselmendoza.pe"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Apretar a 30 Nm")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("Manual EPS 205"))));
        mvc.perform(get("/api/biblioteca").param("tipo", "PDF").with(user(cuenta("carlos.mendoza@dieselmendoza.pe"))))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Manual EPS 205")));
        mvc.perform(multipart("/api/instructor/biblioteca").param("titulo", "Intruso").param("tipo", "NOTA_TECNICA").param("texto", "x")
                        .with(user(cuenta("carlos.mendoza@dieselmendoza.pe"))))
                .andExpect(status().isForbidden());
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete("/api/instructor/biblioteca/" + id).with(user(instructor)))
                .andExpect(status().isOk());
    }

    @Test
    void elAdministradorInscribePersonalSoloEnCursosPublicados() throws Exception {
        CampusUserDetails instructor = cuenta("javier.ramos@dieselmendoza.pe");
        CampusUserDetails admin = cuenta("carlos.mendoza@dieselmendoza.pe");
        long publicado = cursoPublicado(instructor, "ADM-INS-801", "Inscripción administrativa");
        Long juan = jdbc.queryForObject("SELECT id FROM usuarios WHERE correo = ?", Long.class, "juan.perez@dieselmendoza.pe");

        mvc.perform(post("/api/admin/cursos/" + publicado + "/inscripciones/individual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioIds\":[" + juan + "]}")
                        .with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscritos").value(1))
                .andExpect(jsonPath("$.yaInscritos").value(0));
        mvc.perform(post("/api/admin/cursos/" + publicado + "/inscripciones/individual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioIds\":[" + juan + "]}")
                        .with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscritos").value(0))
                .andExpect(jsonPath("$.yaInscritos").value(1));

        jdbc.update("UPDATE inscripciones SET estado = 'RETIRADA' WHERE curso_id = ? AND usuario_id = ?", publicado, juan);
        mvc.perform(post("/api/admin/cursos/" + publicado + "/inscripciones/individual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioIds\":[" + juan + "]}")
                        .with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscritos").value(1));
        assertThat(jdbc.queryForObject(
                "SELECT estado FROM inscripciones WHERE curso_id = ? AND usuario_id = ?", String.class, publicado, juan))
                .isEqualTo("ACTIVA");
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM notificaciones WHERE usuario_id = ? AND tipo = 'CURSO_ASIGNADO'", Integer.class, juan))
                .isGreaterThanOrEqualTo(2);

        mvc.perform(post("/api/admin/cursos/" + publicado + "/inscripciones/individual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioIds\":[" + instructor.getUsuarioId() + "]}")
                        .with(user(admin)))
                .andExpect(status().isBadRequest());

        MvcResult borrador = mvc.perform(post("/api/instructor/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"ADM-BORR-802\",\"nombre\":\"Borrador sin publicar\",\"descripcion\":\"Aún no se publica.\"}")
                        .with(user(instructor)))
                .andExpect(status().isCreated()).andReturn();
        long borradorId = json.readTree(borrador.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post("/api/admin/cursos/" + borradorId + "/inscripciones/individual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioIds\":[" + juan + "]}")
                        .with(user(admin)))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/admin/cursos/" + publicado + "/inscripciones/por-rol")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"rol\":\"ROLE_RECEPCIONISTA\"}")
                        .with(user(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.inscritos").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));
        mvc.perform(post("/api/admin/cursos/" + publicado + "/inscripciones/individual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioIds\":[" + juan + "]}")
                        .with(user(instructor)))
                .andExpect(status().isForbidden());
    }

    /** Curso publicado mínimo: un módulo con una lección. */
    private long cursoPublicado(CampusUserDetails instructor, String codigo, String nombre) throws Exception {
        MvcResult creado = mvc.perform(post("/api/instructor/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"" + codigo + "\",\"nombre\":\"" + nombre
                                + "\",\"descripcion\":\"Curso de prueba para el tablero del participante.\"}")
                        .with(user(instructor)))
                .andExpect(status().isCreated()).andReturn();
        long cursoId = json.readTree(creado.getResponse().getContentAsString()).get("id").asLong();
        MvcResult modulo = mvc.perform(post("/api/instructor/cursos/" + cursoId + "/modulos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Módulo único\"}")
                        .with(user(instructor)))
                .andExpect(status().isOk()).andReturn();
        long moduloId = json.readTree(modulo.getResponse().getContentAsString()).get("id").asLong();
        mvc.perform(post("/api/instructor/modulos/" + moduloId + "/lecciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"Lección única\",\"duracionEstimadaMin\":10}")
                        .with(user(instructor)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/instructor/cursos/" + cursoId + "/publicar").with(user(instructor)))
                .andExpect(status().isOk());
        return cursoId;
    }

    private void inscribir(CampusUserDetails instructor, long cursoId, String correo) throws Exception {
        Long usuarioId = jdbc.queryForObject("SELECT id FROM usuarios WHERE correo = ?", Long.class, correo);
        mvc.perform(post("/api/instructor/cursos/" + cursoId + "/inscripciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"usuarioId\":" + usuarioId + "}")
                        .with(user(instructor)))
                .andExpect(status().isOk());
    }

    private long crearEvaluacion(CampusUserDetails instructor, long cursoId, String titulo, int notaMinima) throws Exception {
        MvcResult creada = mvc.perform(post("/api/instructor/cursos/" + cursoId + "/evaluaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"" + titulo + "\",\"notaMinima\":" + notaMinima
                                + ",\"tiempoLimiteMinutos\":30,\"maximoIntentos\":2}")
                        .with(user(instructor)))
                .andExpect(status().isCreated()).andReturn();
        return json.readTree(creada.getResponse().getContentAsString()).get("id").asLong();
    }

    private CampusUserDetails cuenta(String correo) {
        return (CampusUserDetails) cuentas.loadUserByUsername(correo);
    }

    private String estado(long cursoId) {
        return jdbc.queryForObject("SELECT estado FROM cursos WHERE id = ?", String.class, cursoId);
    }
}
