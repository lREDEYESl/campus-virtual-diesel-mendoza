package pe.com.dieselmendoza.campus.domain.port.out;

/**
 * Cifrado de contraseñas (hash adaptativo con sal); el dominio nunca ve el algoritmo.
 */
public interface CifradoPasswordPort {

    String cifrar(String plano);

    boolean coincide(String plano, String hash);
}
