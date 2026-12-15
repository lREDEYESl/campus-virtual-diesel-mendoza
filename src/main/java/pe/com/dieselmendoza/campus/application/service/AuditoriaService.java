package pe.com.dieselmendoza.campus.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.AuditoriaUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.BitacoraPort;
import pe.com.dieselmendoza.campus.domain.port.out.OrigenPeticionPort;

/**
 * Punto único para dejar rastro en la bitácora. Escribe en una transacción propia y
 * nunca propaga un fallo: auditar no puede bloquear la operación de negocio.
 */
@Service
public class AuditoriaService implements AuditoriaUseCase {

    private static final Logger LOG = LoggerFactory.getLogger(AuditoriaService.class);

    private final BitacoraPort bitacora;
    private final OrigenPeticionPort origen;
    private final TransactionTemplate transaccionNueva;

    public AuditoriaService(BitacoraPort bitacora, OrigenPeticionPort origen, PlatformTransactionManager transacciones) {
        this.bitacora = bitacora;
        this.origen = origen;
        this.transaccionNueva = new TransactionTemplate(transacciones);
        this.transaccionNueva.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public void registrar(
            Long actorId,
            String correoAfectado,
            TipoEventoAuditoria tipo,
            String descripcion,
            String direccionIp,
            String recurso) {
        String ip = direccionIp != null ? direccionIp : origen.ipActual();
        try {
            transaccionNueva.executeWithoutResult(estado ->
                    bitacora.append(actorId, correoAfectado, tipo, descripcion, ip, recurso));
        } catch (RuntimeException ex) {
            LOG.warn("No se pudo registrar el evento {} en la bitácora: {}", tipo, ex.getMessage());
        }
    }
}
