package pe.com.dieselmendoza.campus.domain.model;

public record ResultadoIntento(Long usuarioId, String correo, int intentos, boolean bloqueada, boolean desconocido) {

    public static ResultadoIntento sinCuenta() {
        return new ResultadoIntento(null, null, 0, false, true);
    }
}
