package pe.com.dieselmendoza.campus.infrastructure.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Credencial;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.CredencialRepository;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.EsquemaConstancias;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Usuario;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.UsuarioRepository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Arranque idempotente del campus: roles, usuarios base con su clave de taller, marcas, competencias
 * y ajustes de esquema. No crea cursos, módulos, lecciones, evaluaciones, inscripciones, avisos
 * ni constancias: ese contenido lo registran los instructores desde la aplicación.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final List<String> USUARIOS_BASE = List.of(
            "carlos.mendoza@dieselmendoza.pe",
            "javier.ramos@dieselmendoza.pe",
            "juan.perez@dieselmendoza.pe",
            "lucia.gomez@dieselmendoza.pe");

    private final JdbcTemplate jdbc;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioRepository usuarios;
    private final CredencialRepository credenciales;

    private final String claveSemilla;

    public DataInitializer(
            JdbcTemplate jdbc,
            PasswordEncoder passwordEncoder,
            UsuarioRepository usuarios,
            CredencialRepository credenciales,
            @Value("${campus.seed.password:Taller2026!}") String claveSemilla) {
        this.claveSemilla = claveSemilla;
        this.jdbc = jdbc;
        this.passwordEncoder = passwordEncoder;
        this.usuarios = usuarios;
        this.credenciales = credenciales;
    }

    @Override
    @Transactional
    public void run(String... args) {
        Timestamp ahora = Timestamp.valueOf(RelojCampus.ahora());
        String hash = passwordEncoder.encode(claveSemilla);
        sembrarRoles();
        sembrarMarcasYCompetencias(ahora);
        sembrarUsuarios(hash, ahora);
        dejarRolUnico("carlos.mendoza@dieselmendoza.pe", "ROLE_ADMIN");
        dejarRolUnico("javier.ramos@dieselmendoza.pe", "ROLE_INSTRUCTOR");
        dejarRolUnico("juan.perez@dieselmendoza.pe", "ROLE_TECNICO");
        dejarRolUnico("lucia.gomez@dieselmendoza.pe", "ROLE_RECEPCIONISTA");
        reponerClavesBase();
        EsquemaConstancias.aplicar(jdbc.getDataSource());
        String producto = jdbc.execute((ConnectionCallback<String>) con ->
                con.getMetaData().getDatabaseProductName().toLowerCase());
        boolean postgres = producto != null && producto.contains("postgres");
        if (postgres) {
            alinearRestriccionesDeTipos();
            permitirVariasEvaluacionesPorCurso();
        }
    }

    private static final Pattern IDENTIFICADOR_SQL = Pattern.compile("[a-z][a-z_]{0,62}");

    /** Solo constantes del código: tabla, restricción, definición y valor de control. Nunca entrada del usuario. */
    private static final String[][] REGLAS_TIPOS = {
                {"preguntas", "chk_preguntas_tipo",
                        "tipo IN ('SELECCION_MULTIPLE', 'CASILLAS_VERIFICACION', 'VERDADERO_FALSO', 'RESPUESTA_CORTA', 'CASO_ESTUDIO', 'RESPUESTA_LARGA')",
                        "RESPUESTA_LARGA"},
                {"contenidos", "chk_contenidos_tipo",
                        "tipo IN ('PDF', 'VIDEO', 'IMAGEN', 'DIAGRAMA', 'DOCUMENTO', 'PRESENTACION', 'ENLACE', 'SIMULADOR', 'NOTA_TECNICA', 'TEXTO_TEORICO')",
                        "TEXTO_TEORICO"}};

    /** Alinea las restricciones CHECK de tipos con el catálogo vigente en PostgreSQL. Idempotente. */
    private void alinearRestriccionesDeTipos() {
        for (String[] regla : REGLAS_TIPOS) {
            if (!IDENTIFICADOR_SQL.matcher(regla[0]).matches() || !IDENTIFICADOR_SQL.matcher(regla[1]).matches()) {
                throw new IllegalStateException("Identificador SQL no permitido: " + regla[0] + "." + regla[1]);
            }
            Integer vigente = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM pg_constraint WHERE conname = ? AND pg_get_constraintdef(oid) LIKE ?",
                    Integer.class, regla[1], "%" + regla[3] + "%");
            if (vigente != null && vigente > 0) {
                continue;
            }
            jdbc.execute("ALTER TABLE " + regla[0] + " DROP CONSTRAINT IF EXISTS " + regla[1]);
            jdbc.execute("ALTER TABLE " + regla[0] + " ADD CONSTRAINT " + regla[1] + " CHECK (" + regla[2] + ")");
        }
    }

    /**
     * Un curso tiene muchas evaluaciones: retira cualquier restricción UNIQUE o índice único que exista
     * solo sobre evaluaciones(curso_id). Los nombres se leen del catálogo, así que es idempotente:
     * cuando ya no queda ninguno no hace nada.
     */
    private void permitirVariasEvaluacionesPorCurso() {
        List<String> restricciones = jdbc.queryForList("""
                SELECT con.conname
                FROM pg_constraint con
                JOIN pg_class rel ON rel.oid = con.conrelid
                JOIN pg_attribute att ON att.attrelid = rel.oid AND att.attnum = con.conkey[1]
                WHERE rel.relname = 'evaluaciones' AND con.contype = 'u'
                  AND array_length(con.conkey, 1) = 1 AND att.attname = 'curso_id'
                """, String.class);
        for (String restriccion : restricciones) {
            jdbc.execute("ALTER TABLE evaluaciones DROP CONSTRAINT IF EXISTS \"" + restriccion.replace("\"", "\"\"") + "\"");
        }
        List<String> indices = jdbc.queryForList("""
                SELECT idx.relname
                FROM pg_index ix
                JOIN pg_class tabla ON tabla.oid = ix.indrelid
                JOIN pg_class idx ON idx.oid = ix.indexrelid
                JOIN pg_attribute att ON att.attrelid = tabla.oid AND att.attnum = ix.indkey[0]
                WHERE tabla.relname = 'evaluaciones' AND ix.indisunique AND NOT ix.indisprimary
                  AND ix.indnatts = 1 AND att.attname = 'curso_id'
                  AND NOT EXISTS (SELECT 1 FROM pg_constraint con WHERE con.conindid = ix.indexrelid)
                """, String.class);
        for (String indice : indices) {
            jdbc.execute("DROP INDEX IF EXISTS \"" + indice.replace("\"", "\"\"") + "\"");
        }
    }

    private void reponerClavesBase() {
        LocalDateTime ahora = RelojCampus.ahora();
        String hash = passwordEncoder.encode(claveSemilla);
        for (String correo : USUARIOS_BASE) {
            usuarios.findByCorreo(correo).ifPresent(usuario -> guardarClaveDeTaller(usuario, hash, ahora));
        }
    }

    private void guardarClaveDeTaller(Usuario usuario, String hash, LocalDateTime ahora) {
        usuario.reactivar(ahora);
        usuario.marcarPasswordActualizada(ahora);
        usuarios.save(usuario);
        Credencial credencial = credenciales.findByUsuarioId(usuario.getId())
                .orElseGet(() -> Credencial.emitir(usuario.getId(), hash, false, ahora));
        credencial.actualizarHash(hash, ahora);
        credenciales.save(credencial);
    }

    private void sembrarRoles() {
        rol("ROLE_ADMIN", "Administrador", 4, "Gestiona usuarios, roles, reportes y la bitácora del campus.");
        rol("ROLE_INSTRUCTOR", "Instructor", 3, "Crea cursos, contenidos y evaluaciones del laboratorio.");
        rol("ROLE_TECNICO", "Técnico Operativo", 2, "Cursa contenidos técnicos y rinde evaluaciones.");
        rol("ROLE_RECEPCIONISTA", "Recepcionista / Personal de atención", 1, "Cursa protocolos de atención y la aplicación de gestión.");
    }

    private void rol(String codigo, String nombre, int nivel, String descripcion) {
        if (hay("SELECT COUNT(*) FROM roles WHERE codigo = ?", codigo)) {
            return;
        }
        jdbc.update(
                "INSERT INTO roles (codigo, nombre, nivel, descripcion, activo) VALUES (?, ?, ?, ?, ?)",
                codigo, nombre, nivel, descripcion, true);
    }

    private void sembrarMarcasYCompetencias(Timestamp ahora) {
        String[][] sistemas = {
                {"BOSCH", "BOSCH"},
                {"DENSO", "DENSO"},
                {"DELPHI", "DELPHI"},
                {"STANADYNE", "STANADYNE"},
                {"CATERPILLAR", "CATERPILLAR"},
                {"ZEXEL", "ZEXEL"}
        };
        String[][] vehiculos = {
                {"TOYOTA", "Toyota"},
                {"SCANIA", "Scania"},
                {"VOLVO_FMX", "Volvo FMX"},
                {"MERCEDES_BENZ_ACTROS", "Mercedes-Benz Actros"},
                {"CUMMINS_ISX", "Cummins ISX"},
                {"IVECO_TRAKKER", "Iveco Trakker"},
                {"JAC_MOTORS", "JAC Motors"},
                {"FOTON_AUMAN", "Foton Auman"}
        };
        for (String[] marca : sistemas) {
            marca(marca[0], marca[1], "SISTEMA_INYECCION", ahora);
            competencia("COMP_" + marca[0], "Sistemas de inyección " + marca[1],
                    "Diagnóstico y reparación de sistemas de inyección " + marca[1] + ".",
                    "SISTEMA_INYECCION", marca[0], ahora);
        }
        String[] codigosVehiculo = {
                "COMP_TOYOTA", "COMP_SCANIA", "COMP_VOLVO_FMX", "COMP_MB_ACTROS",
                "COMP_CUMMINS_ISX", "COMP_IVECO_TRAKKER", "COMP_JAC", "COMP_FOTON_AUMAN"
        };
        for (int i = 0; i < vehiculos.length; i++) {
            marca(vehiculos[i][0], vehiculos[i][1], "VEHICULO", ahora);
            competencia(codigosVehiculo[i], "Marca vehicular " + vehiculos[i][1],
                    "Procedimientos de diagnóstico y servicio para " + vehiculos[i][1] + ".",
                    "MARCA_VEHICULAR", vehiculos[i][0], ahora);
        }
        if (!hay("SELECT COUNT(*) FROM competencias WHERE codigo = ?", "COMP_PROTOCOLO_RECEPCION")) {
            jdbc.update("""
                    INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id, activa, creado_en)
                    VALUES (?, ?, ?, 'PROTOCOLO_ATENCION', NULL, ?, ?)
                    """, "COMP_PROTOCOLO_RECEPCION", "Protocolo de Atención y Recepción",
                    "Atención homogénea desde la recepción del vehículo hasta su entrega.", true, ahora);
        }
        if (!hay("SELECT COUNT(*) FROM competencias WHERE codigo = ?", "COMP_APP_GESTION")) {
            jdbc.update("""
                    INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id, activa, creado_en)
                    VALUES (?, ?, ?, 'SISTEMA_INTERNO', NULL, ?, ?)
                    """, "COMP_APP_GESTION", "Aplicación Web de Gestión y Repuestos",
                    "Uso de la aplicación de gestión: clientes, repuestos y reportes.", true, ahora);
        }
    }

    private void marca(String codigo, String nombre, String tipo, Timestamp ahora) {
        if (hay("SELECT COUNT(*) FROM marcas WHERE codigo = ?", codigo)) {
            return;
        }
        jdbc.update(
                "INSERT INTO marcas (codigo, nombre, tipo, activa, creado_en) VALUES (?, ?, ?, ?, ?)",
                codigo, nombre, tipo, true, ahora);
    }

    private void competencia(String codigo, String nombre, String descripcion, String tipo, String marca, Timestamp ahora) {
        if (hay("SELECT COUNT(*) FROM competencias WHERE codigo = ?", codigo)) {
            return;
        }
        Long marcaId = jdbc.queryForObject("SELECT id FROM marcas WHERE codigo = ?", Long.class, marca);
        jdbc.update("""
                INSERT INTO competencias (codigo, nombre, descripcion, tipo, marca_id, activa, creado_en)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, codigo, nombre, descripcion, tipo, marcaId, true, ahora);
    }

    private void sembrarUsuarios(String hash, Timestamp ahora) {
        usuario("carlos.mendoza@dieselmendoza.pe", "Ing. Carlos Mendoza", "20045120",
                "Jefe de Taller / Administrador General", false, hash, ahora, "ROLE_ADMIN");
        usuario("javier.ramos@dieselmendoza.pe", "Ing. Javier Ramos", "41258963",
                "Instructor de Banco de Inyectores", false, hash, ahora, "ROLE_INSTRUCTOR");
        usuario("juan.perez@dieselmendoza.pe", "Mecánico Juan Pérez", "45896321",
                "Banco de Inyectores", false, hash, ahora, "ROLE_TECNICO");
        usuario("lucia.gomez@dieselmendoza.pe", "Lic. Lucía Gómez", "72458963",
                "Recepción y Atención al Cliente", false, hash, ahora, "ROLE_RECEPCIONISTA");
        usuario("nuevo.tecnico@dieselmendoza.pe", "Téc. Mario Huamán", "70124589",
                "Diagnóstico Electrónico", true, hash, ahora, "ROLE_TECNICO");
    }

    private void dejarRolUnico(String correo, String rol) {
        jdbc.update("""
                DELETE FROM usuarios_roles
                WHERE usuario_id = (SELECT id FROM usuarios WHERE correo = ?)
                  AND rol_id <> (SELECT id FROM roles WHERE codigo = ?)
                """, correo, rol);
    }

    private void usuario(String correo, String nombre, String dni, String puesto, boolean cambio, String hash, Timestamp ahora, String rol) {
        if (!hay("SELECT COUNT(*) FROM usuarios WHERE correo = ?", correo)) {
            jdbc.update("""
                    INSERT INTO usuarios (correo, nombre_completo, dni, puesto, activo, cambio_obligatorio, intentos_fallidos, creado_en, actualizado_en)
                    VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?)
                    """, correo, nombre, dni, puesto, true, cambio, ahora, ahora);
        }
        Long usuarioId = id("SELECT id FROM usuarios WHERE correo = ?", correo);
        Long rolId = id("SELECT id FROM roles WHERE codigo = ?", rol);
        if (!hay("SELECT COUNT(*) FROM usuarios_roles WHERE usuario_id = ? AND rol_id = ?", usuarioId, rolId)) {
            jdbc.update("INSERT INTO usuarios_roles (usuario_id, rol_id) VALUES (?, ?)", usuarioId, rolId);
        }
        if (!hay("SELECT COUNT(*) FROM credenciales WHERE usuario_id = ?", usuarioId)) {
            jdbc.update("""
                    INSERT INTO credenciales (usuario_id, hash_contrasena, algoritmo, temporal, actualizado_en)
                    VALUES (?, ?, 'BCRYPT', ?, ?)
                    """, usuarioId, hash, cambio, ahora);
        }
    }

    private boolean hay(String sql, Object... args) {
        Integer total = jdbc.queryForObject(sql, Integer.class, args);
        return total != null && total > 0;
    }

    private long id(String sql, Object... args) {
        Long valor = jdbc.queryForObject(sql, Long.class, args);
        if (valor == null) {
            throw new IllegalStateException("No se obtuvo el id de la semilla.");
        }
        return valor;
    }
}
