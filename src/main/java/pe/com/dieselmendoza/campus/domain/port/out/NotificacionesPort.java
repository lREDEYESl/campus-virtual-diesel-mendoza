package pe.com.dieselmendoza.campus.domain.port.out;

import java.util.Map;

public interface NotificacionesPort {

    Map<String, Object> listar(long usuarioId);

    void marcarLeida(long notificacionId, long usuarioId);

    /** Marca como leídos todos los avisos pendientes del usuario y devuelve cuántos cambió. */
    int marcarTodas(long usuarioId);

    void notificar(long usuarioId, String tipo, String titulo, String mensaje);

    /**
     * Crea un aviso para cada participante con inscripción activa, solo si el curso está publicado.
     * El texto {@code {curso}} del mensaje se reemplaza por el nombre del curso.
     *
     * @return cantidad de avisos creados
     */
    int notificarInscritos(long cursoId, String tipo, String titulo, String mensaje);
}
