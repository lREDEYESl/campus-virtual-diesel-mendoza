package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.PanelPersonal;
import pe.com.dieselmendoza.campus.domain.port.in.GestionUsuariosUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.GestionUsuariosPort;

import java.util.List;

/**
 * Orquesta el caso de uso sobre el puerto de salida; las reglas viven en el dominio y en el adaptador.
 */
@Service
public class GestionUsuariosService implements GestionUsuariosUseCase {

    private final GestionUsuariosPort puerto;

    public GestionUsuariosService(GestionUsuariosPort puerto) {
        this.puerto = puerto;
    }

    @Override
    public PanelPersonal listar() {
        return puerto.listar();
    }

    @Override
    public String registrar(String nombre, String documento, String correo, String puesto, String clave, List<String> rolesPedidos, boolean cambioObligatorio, long actorId, String ip) {
        return puerto.registrar(nombre, documento, correo, puesto, clave, rolesPedidos, cambioObligatorio, actorId, ip);
    }

    @Override
    public void actualizarRoles(long usuarioId, List<String> rolesPedidos, long actorId, String ip) {
        puerto.actualizarRoles(usuarioId, rolesPedidos, actorId, ip);
    }

    @Override
    public void actualizarDatos(long usuarioId, String nombre, String puesto, long actorId, String ip) {
        puerto.actualizarDatos(usuarioId, nombre, puesto, actorId, ip);
    }

    @Override
    public String restablecerClave(long usuarioId, long actorId, String ip) {
        return puerto.restablecerClave(usuarioId, actorId, ip);
    }

    @Override
    public boolean cambiarEstado(long usuarioId, long actorId, String ip) {
        return puerto.cambiarEstado(usuarioId, actorId, ip);
    }
}
