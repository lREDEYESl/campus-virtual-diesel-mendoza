package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.exception.AccesoDenegadoException;
import pe.com.dieselmendoza.campus.domain.exception.RecursoNoEncontradoException;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ArchivoBiblioteca;
import pe.com.dieselmendoza.campus.domain.model.ArchivoGuardado;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.model.OrigenContenido;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.AlmacenArchivosPort;
import pe.com.dieselmendoza.campus.domain.port.out.BibliotecaPort;

import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.PreparedStatement;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Biblioteca Técnica: recursos de consulta que no pertenecen a una lección (contenidos.es_biblioteca_tecnica = TRUE). */
@Service
public class BibliotecaPersistenceAdapter implements BibliotecaPort {

    static final Set<String> TIPOS = Set.of(
            "PDF", "VIDEO", "IMAGEN", "DIAGRAMA", "DOCUMENTO", "PRESENTACION", "ENLACE", "SIMULADOR", "NOTA_TECNICA");

    private final JdbcTemplate jdbc;
    private final AlmacenArchivosPort almacenamiento;
    private final AuditoriaUseCase auditoria;

    public BibliotecaPersistenceAdapter(JdbcTemplate jdbc, AlmacenArchivosPort almacenamiento, AuditoriaUseCase auditoria) {
        this.jdbc = jdbc;
        this.almacenamiento = almacenamiento;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> listar(String q, String tipo, String marca, String categoria) {
        StringBuilder sql = new StringBuilder("""
                SELECT ct.id AS id, ct.titulo AS titulo, ct.tipo AS tipo, ct.categoria AS categoria,
                       ct.marca_referencia AS marca, ct.descripcion AS descripcion, ct.enlace_externo AS enlace,
                       ct.texto_nota AS nota, ct.ruta_archivo AS ruta, ct.nombre_archivo_original AS archivo,
                       ct.mime_type AS mime, ct.tamanio_bytes AS bytes, ct.creado_en AS creado,
                       ct.creado_por AS autor_id, u.nombre_completo AS autor
                FROM contenidos ct
                LEFT JOIN usuarios u ON u.id = ct.creado_por
                WHERE ct.es_biblioteca_tecnica = TRUE AND ct.estado = 'PUBLICADO'
                """);
        List<Object> args = new ArrayList<>();
        if (tipo != null && !tipo.isBlank()) {
            sql.append(" AND ct.tipo = ?");
            args.add(tipo.trim().toUpperCase(Locale.ROOT));
        }
        if (marca != null && !marca.isBlank()) {
            sql.append(" AND ct.marca_referencia = ?");
            args.add(marca.trim());
        }
        if (categoria != null && !categoria.isBlank()) {
            sql.append(" AND ct.categoria = ?");
            args.add(categoria.trim());
        }
        if (q != null && !q.isBlank()) {
            sql.append(" AND (LOWER(ct.titulo) LIKE ? OR LOWER(ct.descripcion) LIKE ? OR LOWER(ct.palabras_clave) LIKE ?)");
            String patron = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
            args.add(patron);
            args.add(patron);
            args.add(patron);
        }
        sql.append(" ORDER BY ct.creado_en DESC, ct.id DESC");
        List<Map<String, Object>> recursos = jdbc.query(sql.toString(), (rs, row) -> {
            Map<String, Object> fila = new LinkedHashMap<>();
            long id = rs.getLong("id");
            fila.put("id", id);
            fila.put("titulo", rs.getString("titulo"));
            fila.put("tipo", rs.getString("tipo"));
            fila.put("categoria", rs.getString("categoria"));
            fila.put("marca", rs.getString("marca"));
            fila.put("descripcion", rs.getString("descripcion"));
            fila.put("enlace", rs.getString("enlace"));
            fila.put("embed", embed(rs.getString("enlace")));
            fila.put("nota", rs.getString("nota"));
            boolean conArchivo = rs.getString("ruta") != null;
            fila.put("tieneArchivo", conArchivo);
            fila.put("archivoUrl", conArchivo ? "/api/biblioteca/" + id + "/archivo" : null);
            fila.put("nombreArchivo", rs.getString("archivo"));
            fila.put("mime", rs.getString("mime"));
            long bytes = rs.getLong("bytes");
            fila.put("tamanoBytes", rs.wasNull() ? null : bytes);
            Timestamp creado = rs.getTimestamp("creado");
            fila.put("creadoEn", creado == null ? null : creado.toLocalDateTime().toString());
            fila.put("autorId", rs.getObject("autor_id") == null ? null : rs.getLong("autor_id"));
            fila.put("autor", rs.getString("autor"));
            return fila;
        }, args.toArray());

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("recursos", recursos);
        cuerpo.put("tipos", jdbc.query("""
                SELECT DISTINCT tipo FROM contenidos WHERE es_biblioteca_tecnica = TRUE AND estado = 'PUBLICADO' ORDER BY tipo
                """, (rs, row) -> rs.getString(1)));
        cuerpo.put("marcas", jdbc.query("""
                SELECT DISTINCT marca_referencia FROM contenidos
                WHERE es_biblioteca_tecnica = TRUE AND estado = 'PUBLICADO' AND marca_referencia IS NOT NULL ORDER BY marca_referencia
                """, (rs, row) -> rs.getString(1)));
        cuerpo.put("categorias", jdbc.query("""
                SELECT DISTINCT categoria FROM contenidos
                WHERE es_biblioteca_tecnica = TRUE AND estado = 'PUBLICADO' AND categoria IS NOT NULL ORDER BY categoria
                """, (rs, row) -> rs.getString(1)));
        cuerpo.put("catalogoMarcas", jdbc.query("SELECT nombre FROM marcas ORDER BY nombre", (rs, row) -> rs.getString(1)));
        return cuerpo;
    }

    @Transactional
    public long crear(
            String titulo, String tipo, String categoria, String marca, String descripcion,
            OrigenContenido origen, String enlace, String texto, ArchivoSubido archivo, Actor actor) {
        String tituloOk = exigir(titulo, 3, 200, "Indica el título del recurso (entre 3 y 200 caracteres).");
        String tipoOk = tipo == null ? "" : tipo.trim().toUpperCase(Locale.ROOT);
        if (!TIPOS.contains(tipoOk)) {
            throw new ReglaNegocioException("Selecciona un tipo de recurso válido.");
        }
        String categoriaOk = opcional(categoria, 80, "La categoría admite hasta 80 caracteres.");
        String marcaOk = opcional(marca, 120, "La marca admite hasta 120 caracteres.");
        String descripcionOk = opcional(descripcion, 2000, "La descripción admite hasta 2000 caracteres.");
        String nota = texto == null || texto.isBlank() ? null : texto.trim();
        if (nota != null && nota.length() > 60000) {
            throw new ReglaNegocioException("La nota técnica admite hasta 60 000 caracteres.");
        }
        // Se guarda solo el campo del origen elegido: nunca enlace y archivo a la vez.
        String url = null;
        String ruta = null;
        Long bytes = null;
        String nombre = null;
        String mime = null;
        if ("NOTA_TECNICA".equals(tipoOk)) {
            if (nota == null) {
                throw new ReglaNegocioException("Escribe el texto de la nota técnica.");
            }
        } else if (origen == OrigenContenido.ENLACE) {
            url = OrigenContenido.validarEnlace(enlace);
            nota = null;
        } else {
            if (archivo == null || archivo.isEmpty()) {
                throw new ReglaNegocioException("Selecciona el archivo que vas a subir.");
            }
            ArchivoGuardado guardado = almacenamiento.guardar(archivo);
            ruta = guardado.ruta();
            bytes = guardado.bytes();
            nombre = archivo.getOriginalFilename() == null || archivo.getOriginalFilename().isBlank() ? "recurso" : archivo.getOriginalFilename();
            mime = archivo.getContentType() == null || archivo.getContentType().isBlank() ? "application/octet-stream" : archivo.getContentType();
            nota = null;
        }
        String descripcionFinal = descripcionOk == null ? tituloOk : descripcionOk;
        String claves = String.join(" ", tituloOk, categoriaOk == null ? "" : categoriaOk, marcaOk == null ? "" : marcaOk, tipoOk)
                .toLowerCase(Locale.ROOT).trim();
        if (claves.length() > 500) {
            claves = claves.substring(0, 500);
        }
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        String rutaF = ruta;
        Long bytesF = bytes;
        String nombreF = nombre;
        String mimeF = mime;
        String clavesF = claves;
        String urlF = url;
        String notaF = nota;
        KeyHolder holder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                    INSERT INTO contenidos (
                        leccion_id, titulo, tipo, estado, ruta_archivo, enlace_externo, descripcion, descripcion_recurso,
                        palabras_clave, orden, tamanio_bytes, nombre_archivo_original, mime_type, url_archivo,
                        es_biblioteca_tecnica, categoria, marca_referencia, texto_nota, creado_por, creado_en, actualizado_en
                    ) VALUES (NULL, ?, ?, 'PUBLICADO', ?, ?, ?, ?, ?, 1, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                    """, new String[]{"id"});
            ps.setString(1, tituloOk);
            ps.setString(2, tipoOk);
            nulo(ps, 3, rutaF);
            nulo(ps, 4, urlF);
            ps.setString(5, descripcionFinal);
            ps.setString(6, descripcionFinal);
            ps.setString(7, clavesF);
            if (bytesF == null) {
                ps.setNull(8, Types.BIGINT);
            } else {
                ps.setLong(8, bytesF);
            }
            nulo(ps, 9, nombreF);
            nulo(ps, 10, mimeF);
            nulo(ps, 11, rutaF);
            ps.setBoolean(12, true);
            nulo(ps, 13, categoriaOk);
            nulo(ps, 14, marcaOk);
            nulo(ps, 15, notaF);
            ps.setLong(16, actor.getUsuarioId());
            ps.setTimestamp(17, ahora);
            ps.setTimestamp(18, ahora);
            return ps;
        }, holder);
        Number id = holder.getKeys() != null && holder.getKeys().get("id") instanceof Number n ? n : holder.getKey();
        if (id == null) {
            throw new IllegalStateException("No se obtuvo el identificador del recurso.");
        }
        auditoria.registrar(actor.getUsuarioId(), actor.getUsername(), TipoEventoAuditoria.RECURSO_TECNICO_AGREGADO,
                "Recurso técnico «" + tituloOk + "» agregado a la Biblioteca (" + tipoOk + ").", null, "/instructor/biblioteca/" + id);
        return id.longValue();
    }

    @Transactional
    public void eliminar(long id, Actor actor) {
        Map<String, Object> fila = jdbc.query("""
                SELECT titulo, creado_por, ruta_archivo FROM contenidos WHERE id = ? AND es_biblioteca_tecnica = TRUE
                """, rs -> {
            if (!rs.next()) {
                return null;
            }
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("titulo", rs.getString("titulo"));
            m.put("autor", rs.getObject("creado_por") == null ? null : rs.getLong("creado_por"));
            m.put("ruta", rs.getString("ruta_archivo"));
            return m;
        }, id);
        if (fila == null) {
            throw new RecursoNoEncontradoException("No encontramos el recurso de la Biblioteca.");
        }
        Object autor = fila.get("autor");
        if (autor != null && !autor.equals(actor.getUsuarioId())) {
            throw new AccesoDenegadoException("Solo puedes eliminar los recursos que tú agregaste.");
        }
        jdbc.update("DELETE FROM contenidos WHERE id = ? AND es_biblioteca_tecnica = TRUE", id);
        Path archivo = almacenamiento.resolver((String) fila.get("ruta"));
        if (archivo != null) {
            try {
                Files.deleteIfExists(archivo);
            } catch (java.io.IOException ignorado) {
                // el registro ya se eliminó; el archivo huérfano no bloquea la operación
            }
        }
        auditoria.registrar(actor.getUsuarioId(), actor.getUsername(), TipoEventoAuditoria.RECURSO_TECNICO_ELIMINADO,
                "Recurso técnico «" + fila.get("titulo") + "» eliminado de la Biblioteca.", null, "/instructor/biblioteca/" + id);
    }

    @Transactional(readOnly = true)
    public ArchivoBiblioteca archivo(long id) {
        ArchivoBiblioteca fila = jdbc.query("""
                SELECT titulo, ruta_archivo, nombre_archivo_original, mime_type
                FROM contenidos WHERE id = ? AND es_biblioteca_tecnica = TRUE AND estado = 'PUBLICADO'
                """, rs -> rs.next()
                ? new ArchivoBiblioteca(rs.getString("titulo"), almacenamiento.resolver(rs.getString("ruta_archivo")),
                        rs.getString("nombre_archivo_original"), rs.getString("mime_type"))
                : null, id);
        return fila;
    }

    private static void nulo(PreparedStatement ps, int indice, String valor) throws java.sql.SQLException {
        if (valor == null) {
            ps.setNull(indice, Types.VARCHAR);
        } else {
            ps.setString(indice, valor);
        }
    }

    private static String exigir(String valor, int minimo, int maximo, String mensaje) {
        String limpio = valor == null ? "" : valor.trim();
        if (limpio.length() < minimo || limpio.length() > maximo) {
            throw new ReglaNegocioException(mensaje);
        }
        return limpio;
    }

    private static String opcional(String valor, int maximo, String mensaje) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.length() > maximo) {
            throw new ReglaNegocioException(mensaje);
        }
        return limpio;
    }

    private static String embed(String enlace) {
        if (enlace == null) {
            return null;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("(?:youtube\\.com/watch\\?v=|youtu\\.be/|youtube\\.com/embed/)([A-Za-z0-9_-]{6,15})").matcher(enlace);
        return m.find() ? "https://www.youtube.com/embed/" + m.group(1) : null;
    }
}
