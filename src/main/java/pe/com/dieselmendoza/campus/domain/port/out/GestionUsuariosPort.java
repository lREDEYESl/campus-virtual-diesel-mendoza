package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.PanelPersonal;

import java.util.List;

/**
 * Puerto de salida de persistencia: GestionUsuarios.
 */
public interface GestionUsuariosPort {

    PanelPersonal listar();
    String registrar(String nombre, String documento, String correo, String puesto, String clave, List<String> rolesPedidos, boolean cambioObligatorio, long actorId, String ip);
    void actualizarRoles(long usuarioId, List<String> rolesPedidos, long actorId, String ip);
    void actualizarDatos(long usuarioId, String nombre, String puesto, long actorId, String ip);
    String restablecerClave(long usuarioId, long actorId, String ip);
    boolean cambiarEstado(long usuarioId, long actorId, String ip);
}
