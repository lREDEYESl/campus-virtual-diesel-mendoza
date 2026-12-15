package pe.com.dieselmendoza.campus.domain.port.out;

/**
 * Parámetros de seguridad de cuentas (bloqueo por intentos y vigencia de recuperación).
 */
public interface PoliticaSeguridadPort {

    int getMaxIntentosFallidos();

    int getBloqueoMinutos();

    int getRecuperacionMinutos();
}
