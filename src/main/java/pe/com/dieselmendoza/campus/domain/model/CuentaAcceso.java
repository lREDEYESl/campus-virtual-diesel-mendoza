package pe.com.dieselmendoza.campus.domain.model;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Fotografía de la cuenta para autenticar. No es la fila JPA: el bloqueo,
 * los intentos y el cambio obligatorio se leen de {@code usuarios}.
 */
public record CuentaAcceso(
        Long id,
        String correo,
        String nombreCompleto,
        String puesto,
        boolean activo,
        boolean cambioObligatorio,
        int intentosFallidos,
        LocalDateTime bloqueadoHasta,
        String hashContrasena,
        List<RolCuenta> roles
) {

    public CuentaAcceso {
        roles = roles == null ? List.of() : List.copyOf(roles);
    }

    public boolean bloqueada(LocalDateTime ahora) {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(ahora);
    }

    public String nombreCorto() {
        String nombre = nombreCompleto == null ? "" : nombreCompleto.trim();
        for (String prefijo : List.of("Ing. ", "Téc. ", "Mecánico ", "Lic. ")) {
            if (nombre.startsWith(prefijo)) {
                return nombre.substring(prefijo.length()).trim();
            }
        }
        return nombre;
    }
}
