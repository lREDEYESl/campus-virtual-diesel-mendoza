package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.port.out.NotificacionesPort;

import java.sql.Timestamp;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class NotificacionesPersistenceAdapter implements NotificacionesPort {

    private static final int LEIDAS_CONSERVADAS = 6;

    private final JdbcTemplate jdbc;

    public NotificacionesPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<String, Object> listar(long usuarioId) {
        Integer noLeidas = jdbc.queryForObject(
                "SELECT COUNT(*) FROM notificaciones WHERE usuario_id = ? AND leida = FALSE",
                Integer.class, usuarioId);
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("noLeidas", noLeidas == null ? 0 : noLeidas);
        cuerpo.put("avisos", jdbc.query("""
                SELECT id, tipo, titulo, mensaje, leida, creada_en FROM (
                    SELECT id, tipo, titulo, mensaje, leida, creada_en
                    FROM notificaciones
                    WHERE usuario_id = ? AND leida = FALSE
                    UNION ALL
                    SELECT id, tipo, titulo, mensaje, leida, creada_en FROM (
                        SELECT id, tipo, titulo, mensaje, leida, creada_en
                        FROM notificaciones
                        WHERE usuario_id = ? AND leida = TRUE
                        ORDER BY creada_en DESC, id DESC
                """ + SqlDialecto.limite(LEIDAS_CONSERVADAS) + """
                    ) leidas
                ) avisos
                ORDER BY leida ASC, creada_en DESC, id DESC
                """, (rs, row) -> {
            Map<String, Object> aviso = new LinkedHashMap<>();
            aviso.put("id", rs.getLong("id"));
            aviso.put("tipo", rs.getString("tipo"));
            aviso.put("titulo", rs.getString("titulo"));
            aviso.put("mensaje", rs.getString("mensaje"));
            aviso.put("leida", rs.getBoolean("leida"));
            Timestamp creada = rs.getTimestamp("creada_en");
            aviso.put("creadaEn", creada == null ? null : creada.toLocalDateTime().toString());
            return aviso;
        }, usuarioId, usuarioId));
        return cuerpo;
    }

    @Override
    @Transactional
    public void marcarLeida(long notificacionId, long usuarioId) {
        jdbc.update("""
                UPDATE notificaciones
                SET leida = TRUE, leida_en = ?
                WHERE id = ? AND usuario_id = ? AND leida = FALSE
                """, Timestamp.valueOf(RelojCampus.ahora()), notificacionId, usuarioId);
        podarLeidas(usuarioId);
    }

    @Override
    @Transactional
    public int marcarTodas(long usuarioId) {
        int cambiadas = jdbc.update("""
                UPDATE notificaciones
                SET leida = TRUE, leida_en = ?
                WHERE usuario_id = ? AND leida = FALSE
                """, Timestamp.valueOf(RelojCampus.ahora()), usuarioId);
        podarLeidas(usuarioId);
        return cambiadas;
    }

    @Override
    @Transactional
    public void notificar(long usuarioId, String tipo, String titulo, String mensaje) {
        jdbc.update("""
                INSERT INTO notificaciones (usuario_id, tipo, titulo, mensaje, leida, enviada_correo, creada_en)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, usuarioId, tipo, recortar(titulo, 200), recortar(mensaje, 2000), false, false,
                Timestamp.valueOf(RelojCampus.ahora()));
        podarLeidas(usuarioId);
    }

    @Override
    @Transactional
    public int notificarInscritos(long cursoId, String tipo, String titulo, String mensaje) {
        String curso = jdbc.query("SELECT nombre FROM cursos WHERE id = ? AND estado = 'PUBLICADO'",
                rs -> rs.next() ? rs.getString(1) : null, cursoId);
        if (curso == null) {
            return 0;
        }
        List<Long> inscritos = jdbc.query(
                "SELECT usuario_id FROM inscripciones WHERE curso_id = ? AND estado = 'ACTIVA'",
                (rs, row) -> rs.getLong(1), cursoId);
        String texto = mensaje == null ? "" : mensaje.replace("{curso}", curso);
        for (Long usuarioId : inscritos) {
            notificar(usuarioId, tipo, titulo, texto);
        }
        return inscritos.size();
    }

    private void podarLeidas(long usuarioId) {
        jdbc.update("""
                DELETE FROM notificaciones
                WHERE usuario_id = ? AND leida = TRUE
                  AND id NOT IN (
                    SELECT id FROM (
                        SELECT id FROM notificaciones
                        WHERE usuario_id = ? AND leida = TRUE
                        ORDER BY creada_en DESC, id DESC
                """ + SqlDialecto.limite(LEIDAS_CONSERVADAS) + """
                    ) recientes
                  )
                """, usuarioId, usuarioId);
    }

    private static String recortar(String valor, int maximo) {
        String limpio = valor == null ? "" : valor.trim();
        return limpio.length() > maximo ? limpio.substring(0, maximo) : limpio;
    }
}
