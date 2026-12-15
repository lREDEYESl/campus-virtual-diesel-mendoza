package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.model.FilaCalificacion;
import pe.com.dieselmendoza.campus.domain.model.OrigenContenido;
import pe.com.dieselmendoza.campus.domain.model.SolicitudCurso;
import pe.com.dieselmendoza.campus.domain.model.TallerVista;

import java.util.List;
import java.util.Map;

/**
 * Puerto de salida de persistencia: GestionCursos.
 */
public interface GestionCursosPort {

    TallerVista cargar(Actor actor, Long cursoId, boolean formularioNuevo);
    long crear(SolicitudCurso solicitud, Actor actor);
    void guardar(long cursoId, SolicitudCurso solicitud, boolean competenciasPresentes, Actor actor);
    void publicar(long cursoId, Actor actor, String ip);
    long agregarModulo(long cursoId, String titulo, Actor actor);
    long agregarLeccion(long cursoId, long moduloId, String titulo, Integer duracion, String teoria, Actor actor);
    void actualizarLeccion(long leccionId, String titulo, Integer duracion, String teoria, Actor actor);
    void eliminarContenido(long contenidoId, Actor actor);
    void agregarContenido(long cursoId, long leccionId, String titulo, String tipo, String descripcion, OrigenContenido origen, String enlace, ArchivoSubido archivo, Actor actor);
    List<FilaCalificacion> bandeja(Actor actor);
    List<Map<String, Object>> progreso(Actor actor);
    void cambiarEstado(long cursoId, String estado, Actor actor, String ip);
    long cursoDeModulo(long moduloId);
    long cursoDeLeccion(long leccionId);
}
