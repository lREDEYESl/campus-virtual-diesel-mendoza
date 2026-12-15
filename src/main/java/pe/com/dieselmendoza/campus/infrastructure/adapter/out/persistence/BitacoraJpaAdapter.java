package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Repository;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.out.BitacoraPort;

@Repository
public class BitacoraJpaAdapter implements BitacoraPort {

    private final BitacoraAuditoriaRepository bitacora;

    public BitacoraJpaAdapter(BitacoraAuditoriaRepository bitacora) {
        this.bitacora = bitacora;
    }

    @Override
    public void append(
            Long actorId,
            String correoAfectado,
            TipoEventoAuditoria tipo,
            String descripcion,
            String direccionIp,
            String recurso) {
        bitacora.save(new BitacoraAuditoria(
                actorId,
                acotar(correoAfectado, 180),
                tipo,
                acotar(descripcion, 2000),
                RelojCampus.ahora(),
                acotar(direccionIp, 64),
                acotar(recurso, 200)));
    }

    private static String acotar(String valor, int maximo) {
        if (valor == null) {
            return null;
        }
        String limpio = valor.trim();
        if (limpio.isEmpty()) {
            return null;
        }
        return limpio.length() <= maximo ? limpio : limpio.substring(0, maximo);
    }
}
