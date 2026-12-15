package pe.com.dieselmendoza.campus.academico;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;
import pe.com.dieselmendoza.campus.infrastructure.security.CustomUserDetailsService;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Varias evaluaciones por curso, los cinco tipos de pregunta, la edición del banco,
 * el avance real y la regla estricta de constancias.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class EvaluacionesYCertificacionIntegrationTest {

    private static final String JUAN = "juan.perez@dieselmendoza.pe";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private CustomUserDetailsService cuentas;

    private final ObjectMapper json = new ObjectMapper();

    @Test
    void laConstanciaSoloSeEmiteConTodasLasLeccionesYTodasLasEvaluacionesAprobadas() throws Exception {
        CampusUserDetails instructor = cuenta("javier.ramos@dieselmendoza.pe");
        CampusUserDetails juan = cuenta(JUAN);
        long juanId = juan.getUsuarioId();

        long cursoId = id(mvc.perform(post("/api/instructor/cursos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"codigo\":\"CERT-REGLA-801\",\"nombre\":\"Curso con dos evaluaciones\",\"descripcion\":\"Curso para probar la regla de certificación.\"}")
                        .with(user(instructor)))
                .andExpect(status().isCreated()).andReturn());
        long moduloId = id(mvc.perform(post("/api/instructor/cursos/" + cursoId + "/modulos")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"titulo\":\"Módulo\"}").with(user(instructor)))
                .andExpect(status().isOk()).andReturn());
        long leccionUno = leccion(instructor, moduloId, "Lección uno");
        mvc.perform(post("/api/instructor/cursos/" + cursoId + "/publicar").with(user(instructor)))
                .andExpect(status().isOk());
        mvc.perform(post("/api/instructor/cursos/" + cursoId + "/inscripciones")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"usuarioId\":" + juanId + "}").with(user(instructor)))
                .andExpect(status().isOk());

        // Inscribirse no emite constancia ni la habilita.
        assertThat(constancias(juanId, cursoId)).isZero();

        // Lección nueva en un curso publicado: aviso para el inscrito.
        long leccionDos = leccion(instructor, moduloId, "Lección dos");
        assertThat(avisos(juanId, "Nueva lección disponible")).isEqualTo(1);

        // Evaluación A con los cinco tipos de pregunta (20 puntos, aprueba con 12).
        long evaluacionA = evaluacion(instructor, cursoId, "Evaluación A", 12);
        long unica = pregunta(instructor, evaluacionA, """
                {"tipo":"SELECCION_MULTIPLE","enunciado":"¿Presión de prueba?","puntaje":4,"opciones":["800 bar","1800 bar","200 bar"],"correcta":2}
                """);
        pregunta(instructor, evaluacionA, """
                {"tipo":"CASILLAS_VERIFICACION","enunciado":"Marca los fabricantes de inyección","puntaje":4,"opciones":["Bosch","Toyota","Denso","Scania"],"correctas":[1,3]}
                """);
        pregunta(instructor, evaluacionA, """
                {"tipo":"VERDADERO_FALSO","enunciado":"El retorno alto indica desgaste","puntaje":4,"correcta":1}
                """);
        pregunta(instructor, evaluacionA, """
                {"tipo":"RESPUESTA_CORTA","enunciado":"¿Cómo se llama el sistema de riel de alta presión?","puntaje":4,"respuestasAceptadas":"Common Rail, riel común"}
                """);
        pregunta(instructor, evaluacionA, """
                {"tipo":"SELECCION_MULTIPLE","enunciado":"Un inyector gotea en ralentí. ¿Qué haces primero?","puntaje":4,"opciones":["Medir el retorno","Cambiar la bomba"],"correcta":1}
                """);

        long abierta = pregunta(instructor, evaluacionA, """
                {"tipo":"RESPUESTA_LARGA","enunciado":"Describe el procedimiento de retorno del inyector.","puntaje":2}
                """);
        long caso = pregunta(instructor, evaluacionA, """
                {"tipo":"CASO_ESTUDIO","enunciado":"El cliente reporta humo negro al arrancar.","puntaje":2}
                """);
        mvc.perform(delete("/api/instructor/evaluaciones/" + evaluacionA + "/preguntas/" + abierta).with(user(instructor)))
                .andExpect(status().isOk());
        mvc.perform(delete("/api/instructor/evaluaciones/" + evaluacionA + "/preguntas/" + caso).with(user(instructor)))
                .andExpect(status().isOk());

        // Reglas del banco: mínimo 2 opciones, una correcta y tipo conocido.
        for (String invalida : new String[]{
                "{\"tipo\":\"SELECCION_MULTIPLE\",\"enunciado\":\"Una sola opción\",\"puntaje\":2,\"opciones\":[\"Única\"],\"correcta\":1}",
                "{\"tipo\":\"CASILLAS_VERIFICACION\",\"enunciado\":\"Sin correctas\",\"puntaje\":2,\"opciones\":[\"A\",\"B\"],\"correctas\":[]}",
                "{\"tipo\":\"CASO_ESTUDIO\",\"enunciado\":\"Con alternativas\",\"puntaje\":2,\"opciones\":[\"A\",\"B\"],\"correcta\":1}",
                "{\"tipo\":\"RESPUESTA_CORTA\",\"enunciado\":\"Sin respuesta aceptada\",\"puntaje\":2,\"respuestasAceptadas\":\" , \"}",
                "{\"tipo\":\"ENSAYO\",\"enunciado\":\"Tipo desconocido\",\"puntaje\":2}"}) {
            mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionA + "/preguntas")
                            .contentType(MediaType.APPLICATION_JSON).content(invalida).with(user(instructor)))
                    .andExpect(status().isBadRequest());
        }

        // Edición de una pregunta: solo el instructor, y quedan las opciones nuevas.
        String edicion = """
                {"tipo":"SELECCION_MULTIPLE","enunciado":"¿Presión de prueba del CRI?","puntaje":4,"opciones":["1800 bar","800 bar"],"correcta":1}
                """;
        mvc.perform(put("/api/instructor/evaluaciones/" + evaluacionA + "/preguntas/" + unica)
                        .contentType(MediaType.APPLICATION_JSON).content(edicion).with(user(juan)))
                .andExpect(status().isForbidden());
        mvc.perform(put("/api/instructor/evaluaciones/" + evaluacionA + "/preguntas/" + unica)
                        .contentType(MediaType.APPLICATION_JSON).content(edicion).with(user(instructor)))
                .andExpect(status().isOk());
        mvc.perform(get("/api/instructor/cursos/" + cursoId + "/evaluaciones").with(user(instructor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].preguntas.length()").value(5))
                .andExpect(jsonPath("$[0].preguntas[0].enunciado").value("¿Presión de prueba del CRI?"))
                .andExpect(jsonPath("$[0].preguntas[0].opciones.length()").value(2))
                .andExpect(jsonPath("$[0].preguntas[0].correcta").value(1))
                .andExpect(jsonPath("$[0].preguntas[1].correctas[1]").value(3))
                .andExpect(jsonPath("$[0].preguntas[3].respuestasAceptadas").value("Common Rail, riel común"))
                .andExpect(jsonPath("$[0].puntajeTotal").value(20));

        // Publicar la evaluación avisa al inscrito. Una segunda evaluación convive en el mismo curso.
        mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionA + "/publicar").with(user(instructor)))
                .andExpect(status().isOk());
        assertThat(avisos(juanId, "Nueva evaluación disponible")).isEqualTo(1);
        long evaluacionB = evaluacion(instructor, cursoId, "Evaluación B", 10);
        pregunta(instructor, evaluacionB, """
                {"tipo":"VERDADERO_FALSO","enunciado":"La tobera se calibra en banco","puntaje":20,"correcta":1}
                """);
        mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionB + "/publicar").with(user(instructor)))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject(
                "SELECT COUNT(*) FROM evaluaciones WHERE curso_id = ? AND estado = 'PUBLICADA'", Integer.class, cursoId)).isEqualTo(2);
        mvc.perform(get("/api/aula/cursos/" + cursoId + "/evaluaciones").with(user(juan)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].estado").value("PENDIENTE"))
                .andExpect(jsonPath("$[1].etiqueta").value("Pendiente"));

        // Sin lecciones ni evaluaciones cumplidas: 400 con lo que falta.
        mvc.perform(post("/api/constancias/emitir")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cursoId\":" + cursoId + "}").with(user(juan)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("Lección uno")))
                .andExpect(jsonPath("$.mensaje").value(containsString("Evaluación A")))
                .andExpect(jsonPath("$.mensaje").value(containsString("Evaluación B")));

        // Todas las lecciones completas, evaluaciones pendientes: 2 de 4 hitos, nunca 100 %.
        completar(juan, cursoId, leccionUno);
        completar(juan, cursoId, leccionDos);
        assertThat(avance(juanId, cursoId)).isEqualTo(50);
        assertThat(constancias(juanId, cursoId)).isZero();
        mvc.perform(post("/api/constancias/emitir")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"cursoId\":" + cursoId + "}").with(user(juan)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensaje").value(containsString("Evaluaciones por aprobar")));
        mvc.perform(get("/api/constancias/mis-constancias").with(user(juan)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cursos[0].puedeEmitir").value(false))
                .andExpect(jsonPath("$.cursos[0].evaluacionesPendientes").value(2));

        // Intento desaprobado: nunca emite constancia.
        JsonNode primero = iniciar(juan, evaluacionA);
        assertThat(primero.get("preguntas").get(3).has("opciones")).isFalse();
        assertThat(primero.toString()).doesNotContain("riel común").doesNotContain("esCorrecta");
        JsonNode cierre = enviar(juan, primero, Map.of());
        assertThat(cierre.get("aprobado").asBoolean()).isFalse();
        assertThat(cierre.has("constancia")).isFalse();
        assertThat(constancias(juanId, cursoId)).isZero();
        mvc.perform(get("/api/aula/cursos/" + cursoId + "/evaluaciones").with(user(juan)))
                .andExpect(jsonPath("$[0].estado").value("DESAPROBADA"))
                .andExpect(jsonPath("$[0].etiqueta").value("Desaprobada · Te queda 1 intento"));

        // Segundo intento: falla solo la respuesta corta (16 de 20). Aprueba A, pero B sigue pendiente.
        JsonNode segundo = iniciar(juan, evaluacionA);
        JsonNode preguntas = segundo.get("preguntas");
        Map<Integer, String> respuestas = new LinkedHashMap<>();
        respuestas.put(0, "\"opcionId\":" + opcion(preguntas, 0, 0));
        respuestas.put(1, "\"opcionIds\":[" + opcion(preguntas, 1, 2) + "," + opcion(preguntas, 1, 0) + "]");
        respuestas.put(2, "\"opcionId\":" + opcion(preguntas, 2, 0));
        respuestas.put(3, "\"texto\":\"inyección directa\"");
        respuestas.put(4, "\"opcionId\":" + opcion(preguntas, 4, 0));
        JsonNode aprobadoA = enviar(juan, segundo, respuestas);
        assertThat(aprobadoA.get("aprobado").asBoolean()).isTrue();
        assertThat(aprobadoA.get("notaFinal").decimalValue()).isEqualByComparingTo("16");
        assertThat(aprobadoA.has("constancia")).isFalse();
        assertThat(constancias(juanId, cursoId)).isZero();
        assertThat(avance(juanId, cursoId)).isEqualTo(75);
        mvc.perform(get("/api/aula/cursos/" + cursoId + "/evaluaciones").with(user(juan)))
                .andExpect(jsonPath("$[0].etiqueta").value("Aprobada · Nota 16"));

        // Aprueba B: recién ahora se emite, con el promedio de las notas aprobatorias (16 y 20).
        JsonNode intentoB = iniciar(juan, evaluacionB);
        JsonNode aprobadoB = enviar(juan, intentoB, Map.of(0, "\"opcionId\":" + opcion(intentoB.get("preguntas"), 0, 0)));
        assertThat(aprobadoB.get("aprobado").asBoolean()).isTrue();
        assertThat(aprobadoB.has("constancia")).isTrue();
        assertThat(constancias(juanId, cursoId)).isEqualTo(1);
        assertThat(jdbc.queryForObject(
                "SELECT nota_final FROM constancias WHERE usuario_id = ? AND curso_id = ?", BigDecimal.class, juanId, cursoId))
                .isEqualByComparingTo("18.00");
        assertThat(avance(juanId, cursoId)).isEqualTo(100);
        assertThat(avisos(juanId, "Curso aprobado: constancia disponible")).isEqualTo(1);

        // La respuesta corta ignora mayúsculas, tildes y espacios.
        assertThat(pe.com.dieselmendoza.campus.domain.model.RespuestaCorta.coincide(
                "  COMMON   ráil ", java.util.List.of("Common Rail", "riel común"))).isTrue();

        // Campana: contador real, marcar una y marcar todas.
        MvcResult bandeja = mvc.perform(get("/api/notificaciones").with(user(juan)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noLeidas").value(4))
                .andReturn();
        long aviso = json.readTree(bandeja.getResponse().getContentAsString()).get("avisos").get(0).get("id").asLong();
        mvc.perform(patch("/api/notificaciones/" + aviso + "/leer").with(user(juan)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noLeidas").value(3));
        mvc.perform(patch("/api/notificaciones/leer-todas").with(user(juan)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.noLeidas").value(0));

        // Con intentos enviados solo se corrige texto; y eliminar la evaluación la archiva sin perder el historial.
        mvc.perform(put("/api/instructor/evaluaciones/" + evaluacionA + "/preguntas/" + unica)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"tipo\":\"SELECCION_MULTIPLE\",\"enunciado\":\"Cambia la correcta\",\"puntaje\":4,\"opciones\":[\"1800 bar\",\"800 bar\"],\"correcta\":2}")
                        .with(user(instructor)))
                .andExpect(status().isBadRequest());
        mvc.perform(delete("/api/instructor/evaluaciones/" + evaluacionB).with(user(instructor)))
                .andExpect(status().isOk());
        assertThat(jdbc.queryForObject("SELECT estado FROM evaluaciones WHERE id = ?", String.class, evaluacionB))
                .isEqualTo("ARCHIVADA");
        mvc.perform(get("/api/instructor/cursos/" + cursoId + "/evaluaciones").with(user(instructor)))
                .andExpect(jsonPath("$.length()").value(1));
    }

    private long leccion(CampusUserDetails instructor, long moduloId, String titulo) throws Exception {
        return id(mvc.perform(post("/api/instructor/modulos/" + moduloId + "/lecciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"" + titulo + "\",\"duracionEstimadaMin\":10}")
                        .with(user(instructor)))
                .andExpect(status().isOk()).andReturn());
    }

    private long evaluacion(CampusUserDetails instructor, long cursoId, String titulo, int notaMinima) throws Exception {
        return id(mvc.perform(post("/api/instructor/cursos/" + cursoId + "/evaluaciones")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"titulo\":\"" + titulo + "\",\"notaMinima\":" + notaMinima + ",\"tiempoLimiteMinutos\":30,\"maximoIntentos\":2}")
                        .with(user(instructor)))
                .andExpect(status().isCreated()).andReturn());
    }

    private long pregunta(CampusUserDetails instructor, long evaluacionId, String cuerpo) throws Exception {
        return id(mvc.perform(post("/api/instructor/evaluaciones/" + evaluacionId + "/preguntas")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo).with(user(instructor)))
                .andExpect(status().isCreated()).andReturn());
    }

    private void completar(CampusUserDetails alumno, long cursoId, long leccionId) throws Exception {
        mvc.perform(post("/api/aula/cursos/" + cursoId + "/lecciones/" + leccionId + "/completar").with(user(alumno)))
                .andExpect(status().isOk());
    }

    private JsonNode iniciar(CampusUserDetails alumno, long evaluacionId) throws Exception {
        MvcResult inicio = mvc.perform(post("/api/aula/evaluaciones/" + evaluacionId + "/iniciar").with(user(alumno)))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(inicio.getResponse().getContentAsString());
    }

    /** Guarda las respuestas indicadas por posición de pregunta y envía el intento. */
    private JsonNode enviar(CampusUserDetails alumno, JsonNode intento, Map<Integer, String> respuestas) throws Exception {
        long intentoId = intento.get("intentoId").asLong();
        StringBuilder cuerpo = new StringBuilder("{\"respuestas\":[");
        boolean primera = true;
        for (Map.Entry<Integer, String> respuesta : respuestas.entrySet()) {
            long preguntaId = intento.get("preguntas").get(respuesta.getKey()).get("id").asLong();
            cuerpo.append(primera ? "" : ",").append("{\"preguntaId\":").append(preguntaId).append(',').append(respuesta.getValue()).append('}');
            primera = false;
        }
        cuerpo.append("]}");
        mvc.perform(put("/api/aula/intentos/" + intentoId + "/autoguardar")
                        .contentType(MediaType.APPLICATION_JSON).content(cuerpo.toString()).with(user(alumno)))
                .andExpect(status().isOk());
        MvcResult envio = mvc.perform(post("/api/aula/intentos/" + intentoId + "/enviar").with(user(alumno)))
                .andExpect(status().isOk()).andReturn();
        return json.readTree(envio.getResponse().getContentAsString());
    }

    private static long opcion(JsonNode preguntas, int pregunta, int posicion) {
        return preguntas.get(pregunta).get("opciones").get(posicion).get("id").asLong();
    }

    private long id(MvcResult resultado) throws Exception {
        return json.readTree(resultado.getResponse().getContentAsString()).get("id").asLong();
    }

    private int constancias(long usuarioId, long cursoId) {
        return contar("SELECT COUNT(*) FROM constancias WHERE usuario_id = ? AND curso_id = ?", usuarioId, cursoId);
    }

    private int avisos(long usuarioId, String titulo) {
        return contar("SELECT COUNT(*) FROM notificaciones WHERE usuario_id = ? AND titulo = ?", usuarioId, titulo);
    }

    private int avance(long usuarioId, long cursoId) {
        return contar("SELECT avance_porcentaje FROM inscripciones WHERE usuario_id = ? AND curso_id = ?", usuarioId, cursoId);
    }

    private int contar(String sql, Object... args) {
        Integer valor = jdbc.queryForObject(sql, Integer.class, args);
        return valor == null ? 0 : valor;
    }

    private CampusUserDetails cuenta(String correo) {
        return (CampusUserDetails) cuentas.loadUserByUsername(correo);
    }
}
