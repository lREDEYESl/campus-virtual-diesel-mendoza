package pe.com.dieselmendoza.campus.domain.model;

import java.time.LocalDateTime;

/**
 * Datos que el certificado impreso necesita; no expone entidades de persistencia.
 */
public record DatosCertificado(
        String codigoVerificacion,
        String nombreColaborador,
        String documento,
        String puesto,
        String cursoNombre,
        String cursoCodigo,
        String cursoNivel,
        LocalDateTime fechaEmision,
        LocalDateTime fechaVencimiento,
        boolean vigente
) {
}
