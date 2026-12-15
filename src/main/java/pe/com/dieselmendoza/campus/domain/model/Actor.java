package pe.com.dieselmendoza.campus.domain.model;

/**
 * Quién ejecuta el caso de uso. El dominio no conoce Spring Security: solo lo que necesita saber del actor.
 */
public interface Actor {

    Long getUsuarioId();

    String getUsername();

    boolean tieneRol(String codigo);
}
