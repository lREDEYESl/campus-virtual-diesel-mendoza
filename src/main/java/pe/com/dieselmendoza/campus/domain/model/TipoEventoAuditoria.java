package pe.com.dieselmendoza.campus.domain.model;

import java.util.Arrays;
import java.util.List;

/**
 * Códigos persistidos en {@code bitacora_auditoria.tipo_evento}.
 * Cada código declara la entidad que afecta y su severidad para la vista de trazabilidad.
 * Los valores heredados se conservan para que las filas históricas sigan siendo legibles.
 */
public enum TipoEventoAuditoria {
    LOGIN_EXITOSO(Entidad.SESION, Severidad.INFO),
    LOGIN_FALLIDO(Entidad.SESION, Severidad.ADVERTENCIA),
    LOGOUT(Entidad.SESION, Severidad.INFO),
    CUENTA_BLOQUEADA(Entidad.SEGURIDAD, Severidad.CRITICO),
    CAMBIO_PASSWORD(Entidad.SEGURIDAD, Severidad.INFO),
    SOLICITUD_RECUPERACION(Entidad.SEGURIDAD, Severidad.ADVERTENCIA),
    RESTABLECIMIENTO_PASSWORD(Entidad.SEGURIDAD, Severidad.ADVERTENCIA),
    CAMBIO_VISTA_ROL(Entidad.SESION, Severidad.INFO),
    ACCESO_DENEGADO(Entidad.SEGURIDAD, Severidad.CRITICO),
    INICIO_SESION_FALLIDO(Entidad.SESION, Severidad.ADVERTENCIA),
    ACCESO_NO_AUTORIZADO(Entidad.SEGURIDAD, Severidad.CRITICO),
    CAMBIO_ROL(Entidad.USUARIO, Severidad.ADVERTENCIA),
    CAMBIO_CONTRASENA(Entidad.SEGURIDAD, Severidad.INFO),
    RESTABLECIMIENTO_CONTRASENA(Entidad.SEGURIDAD, Severidad.ADVERTENCIA),
    DESACTIVACION_USUARIO(Entidad.USUARIO, Severidad.CRITICO),
    REACTIVACION_USUARIO(Entidad.USUARIO, Severidad.INFO),
    CALIFICACION(Entidad.EVALUACION, Severidad.INFO),
    CORRECCION_NOTA(Entidad.EVALUACION, Severidad.ADVERTENCIA),
    EMISION_CONSTANCIA(Entidad.CONSTANCIA, Severidad.INFO),
    ALTA_USUARIO(Entidad.USUARIO, Severidad.INFO),
    PUBLICACION_CURSO(Entidad.CURSO, Severidad.INFO),
    INSCRIPCION_CURSO(Entidad.CURSO, Severidad.INFO),
    USUARIO_CREADO(Entidad.USUARIO, Severidad.INFO),
    USUARIO_ACTUALIZADO(Entidad.USUARIO, Severidad.INFO),
    ROL_ASIGNADO(Entidad.USUARIO, Severidad.ADVERTENCIA),
    CURSO_CREADO(Entidad.CURSO, Severidad.INFO),
    CURSO_ACTUALIZADO(Entidad.CURSO, Severidad.INFO),
    CURSO_PUBLICADO(Entidad.CURSO, Severidad.INFO),
    CURSO_ARCHIVADO(Entidad.CURSO, Severidad.ADVERTENCIA),
    CONTENIDO_AGREGADO(Entidad.CONTENIDO, Severidad.INFO),
    RECURSO_TECNICO_AGREGADO(Entidad.CONTENIDO, Severidad.INFO),
    RECURSO_TECNICO_ELIMINADO(Entidad.CONTENIDO, Severidad.ADVERTENCIA),
    EVALUACION_ENVIADA(Entidad.EVALUACION, Severidad.INFO),
    CONSTANCIA_EMITIDA(Entidad.CONSTANCIA, Severidad.INFO);

    public enum Severidad { INFO, ADVERTENCIA, CRITICO }

    public enum Entidad { SESION, SEGURIDAD, USUARIO, CURSO, CONTENIDO, EVALUACION, CONSTANCIA }

    private final Entidad entidad;
    private final Severidad severidad;

    TipoEventoAuditoria(Entidad entidad, Severidad severidad) {
        this.entidad = entidad;
        this.severidad = severidad;
    }

    public Entidad entidad() {
        return entidad;
    }

    public Severidad severidad() {
        return severidad;
    }

    public static TipoEventoAuditoria deCodigo(String codigo) {
        if (codigo == null) {
            return null;
        }
        for (TipoEventoAuditoria tipo : values()) {
            if (tipo.name().equals(codigo)) {
                return tipo;
            }
        }
        return null;
    }

    public static List<String> codigosDe(Entidad entidad) {
        return Arrays.stream(values()).filter(tipo -> tipo.entidad == entidad).map(Enum::name).toList();
    }

    public static List<String> codigosDe(Severidad severidad) {
        return Arrays.stream(values()).filter(tipo -> tipo.severidad == severidad).map(Enum::name).toList();
    }
}
