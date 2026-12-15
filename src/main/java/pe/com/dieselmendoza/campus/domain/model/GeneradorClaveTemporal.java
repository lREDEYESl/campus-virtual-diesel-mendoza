package pe.com.dieselmendoza.campus.domain.model;

import java.security.SecureRandom;

/**
 * Clave temporal compatible con RNF10: letra, número y al menos 8 caracteres.
 */
public final class GeneradorClaveTemporal {

    private final SecureRandom aleatorio = new SecureRandom();

    public String generar() {
        int numero = 100000 + aleatorio.nextInt(900000);
        return "Taller" + numero;
    }
}
