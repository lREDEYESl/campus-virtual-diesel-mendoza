package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.PreparedStatementSetter;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.RecursoNoEncontradoException;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.EvaluacionEditor;
import pe.com.dieselmendoza.campus.domain.model.EvaluacionPublicada;
import pe.com.dieselmendoza.campus.domain.model.PreguntaEditor;
import pe.com.dieselmendoza.campus.domain.model.PreguntaValida;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.TipoPregunta;
import pe.com.dieselmendoza.campus.domain.port.out.EvaluacionPort;

import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Un curso tiene muchas evaluaciones; cada operación se dirige a una evaluación por su id. */
@Service
public class EvaluacionPersistenceAdapter implements EvaluacionPort {

    private final JdbcTemplate jdbc;
    private final CursoAcceso acceso;
    private final ProgresoCursoJdbc progreso;

    public EvaluacionPersistenceAdapter(JdbcTemplate jdbc, CursoAcceso acceso, ProgresoCursoJdbc progreso) {
        this.jdbc = jdbc;
        this.acceso = acceso;
        this.progreso = progreso;
    }

    @Override
    @Transactional(readOnly = true)
    public List<EvaluacionEditor> deCurso(long cursoId, Actor actor) {
        acceso.exigirLectura(cursoId, actor);
        return listar(cursoId);
    }

    /** Evaluaciones vigentes del curso (las archivadas no se muestran), con su banco de preguntas. */
    public List<EvaluacionEditor> listar(long cursoId) {
        List<EvaluacionEditor> cabeceras = jdbc.query("""
                SELECT e.id AS id, e.titulo AS titulo, e.nota_minima AS nota_minima,
                       e.tiempo_limite_minutos AS tiempo, e.maximo_intentos AS intentos, e.estado AS estado,
                       (SELECT COUNT(*) FROM intentos_examen ie
                         WHERE ie.evaluacion_id = e.id AND ie.estado <> 'EN_CURSO') AS enviados
                FROM evaluaciones e
                WHERE e.curso_id = ? AND e.estado <> 'ARCHIVADA'
                ORDER BY e.id
                """, (rs, row) -> new EvaluacionEditor(
                rs.getLong("id"),
                rs.getString("titulo"),
                rs.getBigDecimal("nota_minima"),
                rs.getInt("tiempo"),
                rs.getInt("intentos"),
                rs.getString("estado"),
                List.of(),
                BigDecimal.ZERO,
                rs.getInt("enviados")), cursoId);
        List<EvaluacionEditor> completas = new ArrayList<>();
        for (EvaluacionEditor cabecera : cabeceras) {
            List<PreguntaEditor> preguntas = preguntas(cabecera.id());
            BigDecimal total = preguntas.stream().map(PreguntaEditor::puntaje).reduce(BigDecimal.ZERO, BigDecimal::add);
            completas.add(new EvaluacionEditor(
                    cabecera.id(), cabecera.titulo(), cabecera.notaMinima(), cabecera.tiempo(), cabecera.intentos(),
                    cabecera.estado(), preguntas, total, cabecera.intentosEnviados()));
        }
        return completas;
    }

    @Override
    @Transactional
    public long crear(long cursoId, String titulo, BigDecimal notaMinima, Integer tiempo, Integer intentos, Actor actor) {
        acceso.exigirEdicion(cursoId, actor);
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        return insertar("""
                INSERT INTO evaluaciones (
                    curso_id, titulo, descripcion, nota_minima, tiempo_limite_minutos, maximo_intentos, estado, creado_por, creado_en
                ) VALUES (?, ?, ?, ?, ?, ?, 'BORRADOR', ?, ?)
                """, ps -> {
            ps.setLong(1, cursoId);
            ps.setString(2, titulo);
            ps.setString(3, "Evaluación del programa técnico.");
            ps.setBigDecimal(4, notaMinima);
            ps.setInt(5, tiempo);
            ps.setInt(6, intentos);
            ps.setLong(7, actor.getUsuarioId());
            ps.setTimestamp(8, ahora);
        });
    }

    @Override
    @Transactional
    public void actualizar(long evaluacionId, String titulo, BigDecimal notaMinima, Integer tiempo, Integer intentos, Actor actor) {
        Fila evaluacion = exigir(evaluacionId, actor);
        if ("PUBLICADA".equals(evaluacion.estado())) {
            exigirNotaAlcanzable(evaluacionId, notaMinima);
        }
        jdbc.update("""
                UPDATE evaluaciones
                SET titulo = ?, nota_minima = ?, tiempo_limite_minutos = ?, maximo_intentos = ?
                WHERE id = ?
                """, titulo, notaMinima, tiempo, intentos, evaluacionId);
        if ("PUBLICADA".equals(evaluacion.estado())) {
            progreso.recalcularCurso(evaluacion.cursoId());
        }
    }

    @Override
    @Transactional
    public void eliminar(long evaluacionId, Actor actor) {
        Fila evaluacion = exigir(evaluacionId, actor);
        Integer intentos = jdbc.queryForObject(
                "SELECT COUNT(*) FROM intentos_examen WHERE evaluacion_id = ?", Integer.class, evaluacionId);
        if (intentos != null && intentos > 0) {
            jdbc.update("UPDATE evaluaciones SET estado = 'ARCHIVADA' WHERE id = ?", evaluacionId);
        } else {
            jdbc.update("""
                    DELETE FROM opciones_respuesta
                    WHERE pregunta_id IN (SELECT id FROM preguntas WHERE evaluacion_id = ?)
                    """, evaluacionId);
            jdbc.update("DELETE FROM preguntas WHERE evaluacion_id = ?", evaluacionId);
            jdbc.update("DELETE FROM evaluaciones WHERE id = ?", evaluacionId);
        }
        progreso.recalcularCurso(evaluacion.cursoId());
    }

    @Override
    @Transactional
    public EvaluacionPublicada publicar(long evaluacionId, Actor actor) {
        Fila evaluacion = exigir(evaluacionId, actor);
        List<PreguntaEditor> banco = preguntas(evaluacionId);
        if (banco.isEmpty()) {
            throw new ReglaNegocioException("La evaluación necesita al menos una pregunta válida.");
        }
        for (PreguntaEditor pregunta : banco) {
            exigirCompleta(pregunta);
        }
        exigirNotaAlcanzable(evaluacionId, evaluacion.notaMinima());
        boolean reciente = !"PUBLICADA".equals(evaluacion.estado());
        jdbc.update("""
                UPDATE evaluaciones
                SET estado = 'PUBLICADA', publicado_en = COALESCE(publicado_en, ?)
                WHERE id = ?
                """, Timestamp.valueOf(RelojCampus.ahora()), evaluacionId);
        progreso.recalcularCurso(evaluacion.cursoId());
        return new EvaluacionPublicada(evaluacionId, evaluacion.cursoId(), evaluacion.titulo(), reciente);
    }

    @Override
    @Transactional
    public long agregarPregunta(long evaluacionId, PreguntaValida pregunta, Actor actor) {
        exigir(evaluacionId, actor);
        int orden = siguiente(evaluacionId);
        long preguntaId = insertar("""
                INSERT INTO preguntas (evaluacion_id, enunciado, tipo, puntaje, orden)
                VALUES (?, ?, ?, ?, ?)
                """, ps -> {
            ps.setLong(1, evaluacionId);
            ps.setString(2, pregunta.enunciado());
            ps.setString(3, pregunta.tipo().name());
            ps.setBigDecimal(4, pregunta.puntaje());
            ps.setInt(5, orden);
        });
        for (int i = 0; i < pregunta.opciones().size(); i++) {
            insertarOpcion(preguntaId, pregunta.opciones().get(i), i + 1);
        }
        return preguntaId;
    }

    @Override
    @Transactional
    public void editarPregunta(long evaluacionId, long preguntaId, PreguntaValida pregunta, Actor actor) {
        exigir(evaluacionId, actor);
        exigirPregunta(evaluacionId, preguntaId);
        List<OpcionFila> actuales = opciones(preguntaId);
        if (intentosEnviados(evaluacionId) > 0 && !firmaActual(preguntaId, actuales).equals(pregunta.firmaDeCalificacion())) {
            throw new ReglaNegocioException(
                    "La evaluación ya tiene intentos enviados: solo puedes corregir el texto del enunciado y de las opciones.");
        }
        jdbc.update("UPDATE preguntas SET enunciado = ?, tipo = ?, puntaje = ? WHERE id = ?",
                pregunta.enunciado(), pregunta.tipo().name(), pregunta.puntaje(), preguntaId);
        List<PreguntaValida.Opcion> nuevas = pregunta.opciones();
        for (int i = 0; i < nuevas.size(); i++) {
            if (i < actuales.size()) {
                jdbc.update("UPDATE opciones_respuesta SET texto = ?, es_correcta = ?, orden = ? WHERE id = ?",
                        nuevas.get(i).texto(), nuevas.get(i).correcta(), i + 1, actuales.get(i).id());
            } else {
                insertarOpcion(preguntaId, nuevas.get(i), i + 1);
            }
        }
        for (int i = nuevas.size(); i < actuales.size(); i++) {
            long sobrante = actuales.get(i).id();
            jdbc.update("UPDATE respuestas_intento SET opcion_id = NULL WHERE opcion_id = ?", sobrante);
            jdbc.update("DELETE FROM opciones_respuesta WHERE id = ?", sobrante);
        }
    }

    @Override
    @Transactional
    public void eliminarPregunta(long evaluacionId, long preguntaId, Actor actor) {
        exigir(evaluacionId, actor);
        exigirPregunta(evaluacionId, preguntaId);
        if (intentosEnviados(evaluacionId) > 0) {
            throw new ReglaNegocioException("No se puede quitar la pregunta: la evaluación ya tiene intentos enviados.");
        }
        jdbc.update("DELETE FROM respuestas_intento WHERE pregunta_id = ?", preguntaId);
        jdbc.update("DELETE FROM opciones_respuesta WHERE pregunta_id = ?", preguntaId);
        jdbc.update("DELETE FROM preguntas WHERE id = ?", preguntaId);
    }

    private List<PreguntaEditor> preguntas(long evaluacionId) {
        List<PreguntaEditor> cabeceras = jdbc.query("""
                SELECT id, tipo, enunciado, puntaje FROM preguntas WHERE evaluacion_id = ? ORDER BY orden, id
                """, (rs, row) -> new PreguntaEditor(
                rs.getLong("id"),
                rs.getString("tipo"),
                rs.getString("enunciado"),
                rs.getBigDecimal("puntaje"),
                List.of(),
                null,
                List.of(),
                null), evaluacionId);
        List<PreguntaEditor> banco = new ArrayList<>();
        for (PreguntaEditor cabecera : cabeceras) {
            List<OpcionFila> opciones = opciones(cabecera.id());
            List<Integer> correctas = new ArrayList<>();
            for (int i = 0; i < opciones.size(); i++) {
                if (opciones.get(i).correcta()) {
                    correctas.add(i + 1);
                }
            }
            boolean corta = TipoPregunta.RESPUESTA_CORTA.name().equals(cabecera.tipo());
            List<String> textos = opciones.stream().map(OpcionFila::texto).toList();
            banco.add(new PreguntaEditor(
                    cabecera.id(),
                    cabecera.tipo(),
                    cabecera.enunciado(),
                    cabecera.puntaje(),
                    corta ? List.of() : textos,
                    corta || correctas.isEmpty() ? null : correctas.get(0),
                    corta ? List.of() : correctas,
                    corta ? String.join(", ", textos) : null));
        }
        return banco;
    }

    private List<OpcionFila> opciones(long preguntaId) {
        return jdbc.query("""
                SELECT id, texto, es_correcta FROM opciones_respuesta WHERE pregunta_id = ? ORDER BY orden, id
                """, (rs, row) -> new OpcionFila(rs.getLong("id"), rs.getString("texto"), rs.getBoolean("es_correcta")), preguntaId);
    }

    private String firmaActual(long preguntaId, List<OpcionFila> actuales) {
        return jdbc.query("SELECT tipo, puntaje FROM preguntas WHERE id = ?", rs -> {
            if (!rs.next()) {
                throw new RecursoNoEncontradoException("No encontramos la pregunta en esta evaluación.");
            }
            return new PreguntaValida(TipoPregunta.de(rs.getString("tipo")), "", rs.getBigDecimal("puntaje"),
                    actuales.stream().map(opcion -> new PreguntaValida.Opcion(opcion.texto(), opcion.correcta())).toList())
                    .firmaDeCalificacion();
        }, preguntaId);
    }

    /** Antes de publicar, cada pregunta debe poder calificarse. Los casos de estudio antiguos sin alternativas se califican a mano. */
    private static void exigirCompleta(PreguntaEditor pregunta) {
        TipoPregunta tipo = TipoPregunta.de(pregunta.tipo());
        int opciones = pregunta.opciones().size();
        int correctas = pregunta.correctas().size();
        boolean completa = switch (tipo) {
            case RESPUESTA_CORTA -> pregunta.respuestasAceptadas() != null && !pregunta.respuestasAceptadas().isBlank();
            case CASILLAS_VERIFICACION -> opciones >= 2 && correctas >= 1;
            case CASO_ESTUDIO, RESPUESTA_LARGA -> true;
            case SELECCION_MULTIPLE, VERDADERO_FALSO -> opciones >= 2 && correctas == 1;
        };
        if (!completa) {
            throw new ReglaNegocioException("Revisa la pregunta «" + abreviar(pregunta.enunciado())
                    + "»: necesita al menos 2 opciones y su respuesta correcta.");
        }
    }

    private void exigirNotaAlcanzable(long evaluacionId, BigDecimal minima) {
        BigDecimal total = jdbc.queryForObject(
                "SELECT COALESCE(SUM(puntaje), 0) FROM preguntas WHERE evaluacion_id = ?", BigDecimal.class, evaluacionId);
        if (minima == null || minima.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ReglaNegocioException("La nota mínima debe ser mayor que 0.");
        }
        if (total == null || minima.compareTo(total) > 0) {
            throw new ReglaNegocioException("La nota mínima no puede superar el puntaje total de la evaluación.");
        }
    }

    private Fila exigir(long evaluacionId, Actor actor) {
        Fila fila = jdbc.query("""
                SELECT curso_id, titulo, estado, nota_minima FROM evaluaciones WHERE id = ?
                """, rs -> rs.next()
                ? new Fila(rs.getLong("curso_id"), rs.getString("titulo"), rs.getString("estado"), rs.getBigDecimal("nota_minima"))
                : null, evaluacionId);
        if (fila == null || "ARCHIVADA".equals(fila.estado())) {
            throw new RecursoNoEncontradoException("No encontramos la evaluación.");
        }
        acceso.exigirEdicion(fila.cursoId(), actor);
        return fila;
    }

    private void exigirPregunta(long evaluacionId, long preguntaId) {
        Integer propia = jdbc.queryForObject(
                "SELECT COUNT(*) FROM preguntas WHERE id = ? AND evaluacion_id = ?", Integer.class, preguntaId, evaluacionId);
        if (propia == null || propia == 0) {
            throw new RecursoNoEncontradoException("No encontramos la pregunta en esta evaluación.");
        }
    }

    private int intentosEnviados(long evaluacionId) {
        Integer enviados = jdbc.queryForObject(
                "SELECT COUNT(*) FROM intentos_examen WHERE evaluacion_id = ? AND estado <> 'EN_CURSO'",
                Integer.class, evaluacionId);
        return enviados == null ? 0 : enviados;
    }

    private void insertarOpcion(long preguntaId, PreguntaValida.Opcion opcion, int orden) {
        jdbc.update("""
                INSERT INTO opciones_respuesta (pregunta_id, texto, es_correcta, orden)
                VALUES (?, ?, ?, ?)
                """, preguntaId, opcion.texto(), opcion.correcta(), orden);
    }

    private int siguiente(long evaluacionId) {
        Integer n = jdbc.queryForObject(
                "SELECT COALESCE(MAX(orden), 0) + 1 FROM preguntas WHERE evaluacion_id = ?", Integer.class, evaluacionId);
        return n == null ? 1 : n;
    }

    private static String abreviar(String texto) {
        String limpio = texto == null ? "" : texto.trim();
        return limpio.length() > 60 ? limpio.substring(0, 60) + "…" : limpio;
    }

    private long insertar(String sql, PreparedStatementSetter valores) {
        KeyHolder holder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(sql, new String[]{"id"});
            valores.setValues(ps);
            return ps;
        }, holder);
        List<Map<String, Object>> claves = holder.getKeyList();
        if (!claves.isEmpty()) {
            for (Object valor : claves.get(0).values()) {
                if (valor instanceof Number numero) {
                    return numero.longValue();
                }
            }
        }
        throw new IllegalStateException("No se obtuvo el identificador generado.");
    }

    private record Fila(long cursoId, String titulo, String estado, BigDecimal notaMinima) {
    }

    private record OpcionFila(long id, String texto, boolean correcta) {
    }
}
