package pe.com.dieselmendoza.campus.domain.port.out;

public interface CorreoRecuperacionPort {

    void enviarEnlace(String destino, String enlace, String tokenPlano);
}
