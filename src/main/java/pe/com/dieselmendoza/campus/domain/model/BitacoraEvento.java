package pe.com.dieselmendoza.campus.domain.model;

public record BitacoraEvento(
        long id,
        String fechaEvento,
        String tipoEvento,
        String entidadAfectada,
        String severidad,
        String descripcion,
        String actorNombre,
        String actorCorreo,
        String correoAfectado,
        String direccionIp,
        String recurso) {
}
