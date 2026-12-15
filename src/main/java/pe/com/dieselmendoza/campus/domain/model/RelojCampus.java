package pe.com.dieselmendoza.campus.domain.model;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Reloj del campus en America/Lima. Las columnas de V1 son TIMESTAMP sin zona,
 * así que el dominio trabaja con hora local y no con un instante.
 */
public final class RelojCampus {

    public static final ZoneId ZONA = ZoneId.of("America/Lima");

    private RelojCampus() {
    }

    public static LocalDateTime ahora() {
        return LocalDateTime.now(ZONA);
    }
}
