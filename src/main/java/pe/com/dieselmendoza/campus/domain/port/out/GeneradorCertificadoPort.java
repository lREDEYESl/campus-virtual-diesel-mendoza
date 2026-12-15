package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.DatosCertificado;

/**
 * Genera el PDF del certificado con su código QR de verificación.
 */
public interface GeneradorCertificadoPort {

    byte[] generar(DatosCertificado datos);
}
