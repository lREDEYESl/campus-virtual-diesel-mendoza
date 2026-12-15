package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import pe.com.dieselmendoza.campus.domain.model.BitacoraEvento;
import pe.com.dieselmendoza.campus.domain.model.BitacoraFiltro;
import pe.com.dieselmendoza.campus.domain.model.BitacoraListado;
import pe.com.dieselmendoza.campus.domain.model.BitacoraResumen;
import pe.com.dieselmendoza.campus.domain.model.PuntoDia;
import pe.com.dieselmendoza.campus.domain.model.PuntoTipo;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria.Entidad;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria.Severidad;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.out.ConsultaAuditoriaPort;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.SqlDialecto;

import java.sql.Date;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Consultas de solo lectura sobre {@code bitacora_auditoria}: listado filtrado y resumen para gráficas.
 */
@Repository
public class ConsultaAuditoriaPersistenceAdapter implements ConsultaAuditoriaPort {

    private static final int LIMITE_MAXIMO = 1000;

    private final JdbcTemplate jdbc;

    public ConsultaAuditoriaPersistenceAdapter(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public BitacoraListado buscar(BitacoraFiltro filtro) {
        List<Object> parametros = new ArrayList<>();
        String donde = condiciones(filtro, parametros);
        int limite = Math.max(1, Math.min(filtro.limite() <= 0 ? 300 : filtro.limite(), LIMITE_MAXIMO));
        List<BitacoraEvento> eventos = jdbc.query("""
                SELECT b.id AS id,
                       b.ocurrido_en AS ocurrido_en,
                       b.tipo_evento AS tipo_evento,
                       b.descripcion AS descripcion,
                       b.correo_afectado AS correo_afectado,
                       b.direccion_ip AS direccion_ip,
                       b.recurso AS recurso,
                       u.nombre_completo AS actor_nombre,
                       u.correo AS actor_correo
                FROM bitacora_auditoria b
                LEFT JOIN usuarios u ON u.id = b.actor_id
                """ + donde + " ORDER BY b.ocurrido_en DESC, b.id DESC" + SqlDialecto.limite(limite),
                (rs, fila) -> evento(
                        rs.getLong("id"),
                        rs.getTimestamp("ocurrido_en"),
                        rs.getString("tipo_evento"),
                        rs.getString("descripcion"),
                        rs.getString("correo_afectado"),
                        rs.getString("direccion_ip"),
                        rs.getString("recurso"),
                        rs.getString("actor_nombre"),
                        rs.getString("actor_correo")),
                parametros.toArray());
        Long total = jdbc.queryForObject("""
                SELECT COUNT(*) FROM bitacora_auditoria b
                LEFT JOIN usuarios u ON u.id = b.actor_id
                """ + donde, Long.class, parametros.toArray());
        return new BitacoraListado(eventos, total == null ? 0 : total);
    }

    public BitacoraResumen resumen(int dias) {
        int ventana = Math.max(1, Math.min(dias, 90));
        LocalDate hoy = RelojCampus.ahora().toLocalDate();
        LocalDate inicio = hoy.minusDays(ventana - 1L);
        Timestamp desde = Timestamp.valueOf(inicio.atStartOfDay());
        Map<LocalDate, long[]> porDia = new LinkedHashMap<>();
        for (int i = 0; i < ventana; i++) {
            porDia.put(inicio.plusDays(i), new long[3]);
        }
        Map<String, Long> porTipo = new LinkedHashMap<>();
        EnumMap<Severidad, Long> porSeveridad = new EnumMap<>(Severidad.class);
        for (Severidad severidad : Severidad.values()) {
            porSeveridad.put(severidad, 0L);
        }
        jdbc.query("""
                SELECT CAST(b.ocurrido_en AS DATE) AS dia, b.tipo_evento AS tipo, COUNT(*) AS n
                FROM bitacora_auditoria b
                WHERE b.ocurrido_en >= ?
                GROUP BY CAST(b.ocurrido_en AS DATE), b.tipo_evento
                """, rs -> {
            Date fecha = rs.getDate("dia");
            long cantidad = rs.getLong("n");
            String tipo = rs.getString("tipo");
            TipoEventoAuditoria conocido = TipoEventoAuditoria.deCodigo(tipo);
            Severidad severidad = conocido == null ? Severidad.INFO : conocido.severidad();
            long[] dia = fecha == null ? null : porDia.get(fecha.toLocalDate());
            if (dia != null) {
                dia[0] += cantidad;
                if (severidad == Severidad.ADVERTENCIA) {
                    dia[1] += cantidad;
                }
                if (severidad == Severidad.CRITICO) {
                    dia[2] += cantidad;
                }
            }
            porTipo.merge(tipo, cantidad, Long::sum);
            porSeveridad.merge(severidad, cantidad, Long::sum);
        }, desde);
        List<PuntoDia> serie = new ArrayList<>();
        porDia.forEach((fecha, valores) -> serie.add(new PuntoDia(fecha.toString(), valores[0], valores[1], valores[2])));
        List<PuntoTipo> tipos = porTipo.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(8)
                .map(e -> new PuntoTipo(e.getKey(), e.getValue()))
                .toList();
        Long total = jdbc.queryForObject("SELECT COUNT(*) FROM bitacora_auditoria", Long.class);
        Long actores = jdbc.queryForObject(
                "SELECT COUNT(DISTINCT actor_id) FROM bitacora_auditoria WHERE actor_id IS NOT NULL AND ocurrido_en >= ?",
                Long.class, desde);
        long enVentana = serie.stream().mapToLong(PuntoDia::total).sum();
        LocalDateTime inicioHoy = hoy.atStartOfDay();
        Long hoyTotal = jdbc.queryForObject(
                "SELECT COUNT(*) FROM bitacora_auditoria WHERE ocurrido_en >= ?", Long.class, Timestamp.valueOf(inicioHoy));
        return new BitacoraResumen(
                total == null ? 0 : total,
                enVentana,
                hoyTotal == null ? 0 : hoyTotal,
                porSeveridad.get(Severidad.CRITICO),
                porSeveridad.get(Severidad.ADVERTENCIA),
                actores == null ? 0 : actores,
                ventana,
                serie,
                tipos);
    }

    public List<String> tipos() {
        List<String> tipos = new ArrayList<>();
        for (TipoEventoAuditoria tipo : TipoEventoAuditoria.values()) {
            tipos.add(tipo.name());
        }
        return tipos;
    }

    private static String condiciones(BitacoraFiltro filtro, List<Object> parametros) {
        List<String> partes = new ArrayList<>();
        String tipo = limpio(filtro.tipoEvento());
        if (tipo != null) {
            partes.add("b.tipo_evento = ?");
            parametros.add(tipo.toUpperCase(Locale.ROOT));
        }
        String entidad = limpio(filtro.entidadAfectada());
        if (entidad != null) {
            agregarLista(partes, parametros, codigosPorEntidad(entidad));
        }
        String severidad = limpio(filtro.severidad());
        if (severidad != null) {
            agregarLista(partes, parametros, codigosPorSeveridad(severidad));
        }
        String texto = limpio(filtro.q());
        if (texto != null) {
            String comodin = "%" + texto.toLowerCase(Locale.ROOT) + "%";
            partes.add("""
                    (LOWER(COALESCE(u.nombre_completo, '')) LIKE ?
                     OR LOWER(COALESCE(u.correo, '')) LIKE ?
                     OR LOWER(COALESCE(b.correo_afectado, '')) LIKE ?
                     OR LOWER(b.descripcion) LIKE ?
                     OR LOWER(COALESCE(b.direccion_ip, '')) LIKE ?)""");
            for (int i = 0; i < 5; i++) {
                parametros.add(comodin);
            }
        }
        if (filtro.desde() != null) {
            partes.add("b.ocurrido_en >= ?");
            parametros.add(Timestamp.valueOf(filtro.desde().atStartOfDay()));
        }
        if (filtro.hasta() != null) {
            partes.add("b.ocurrido_en < ?");
            parametros.add(Timestamp.valueOf(filtro.hasta().plusDays(1).atStartOfDay()));
        }
        return partes.isEmpty() ? "" : " WHERE " + String.join(" AND ", partes) + " ";
    }

    private static void agregarLista(List<String> partes, List<Object> parametros, List<String> codigos) {
        if (codigos.isEmpty()) {
            partes.add("1 = 0");
            return;
        }
        partes.add("b.tipo_evento IN (" + String.join(", ", java.util.Collections.nCopies(codigos.size(), "?")) + ")");
        parametros.addAll(codigos);
    }

    private static List<String> codigosPorEntidad(String valor) {
        try {
            return TipoEventoAuditoria.codigosDe(Entidad.valueOf(valor.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return List.of();
        }
    }

    private static List<String> codigosPorSeveridad(String valor) {
        try {
            return TipoEventoAuditoria.codigosDe(Severidad.valueOf(valor.toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException ex) {
            return List.of();
        }
    }

    private static BitacoraEvento evento(
            long id, Timestamp cuando, String tipo, String descripcion, String correoAfectado,
            String ip, String recurso, String actorNombre, String actorCorreo) {
        TipoEventoAuditoria conocido = TipoEventoAuditoria.deCodigo(tipo);
        String entidad = conocido == null ? "SISTEMA" : conocido.entidad().name();
        String severidad = conocido == null ? Severidad.INFO.name() : conocido.severidad().name();
        String actor = actorNombre != null ? actorNombre : (correoAfectado != null ? correoAfectado : "Sistema");
        return new BitacoraEvento(
                id,
                cuando == null ? null : cuando.toLocalDateTime().toString(),
                tipo,
                entidad,
                severidad,
                descripcion,
                actor,
                actorCorreo != null ? actorCorreo : correoAfectado,
                correoAfectado,
                ip,
                recurso);
    }

    private static String limpio(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return valor.trim();
    }

}
