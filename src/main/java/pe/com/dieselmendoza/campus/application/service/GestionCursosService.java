package pe.com.dieselmendoza.campus.application.service;

import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.model.FilaCalificacion;
import pe.com.dieselmendoza.campus.domain.model.OrigenContenido;
import pe.com.dieselmendoza.campus.domain.model.SolicitudCurso;
import pe.com.dieselmendoza.campus.domain.model.TallerVista;
import pe.com.dieselmendoza.campus.domain.port.in.GestionCursosUseCase;
import pe.com.dieselmendoza.campus.domain.port.out.GestionCursosPort;
import pe.com.dieselmendoza.campus.domain.port.out.NotificacionesPort;

import java.util.List;
import java.util.Map;

/**
 * Orquesta la autoría de cursos y avisa a los inscritos cuando un curso publicado recibe lecciones o contenidos.
 */
@Service
public class GestionCursosService implements GestionCursosUseCase {

    private final GestionCursosPort puerto;
    private final NotificacionesPort notificaciones;

    public GestionCursosService(GestionCursosPort puerto, NotificacionesPort notificaciones) {
        this.puerto = puerto;
        this.notificaciones = notificaciones;
    }

    @Override
    public TallerVista cargar(Actor actor, Long cursoId, boolean formularioNuevo) {
        return puerto.cargar(actor, cursoId, formularioNuevo);
    }

    @Override
    public long crear(SolicitudCurso solicitud, Actor actor) {
        return puerto.crear(solicitud, actor);
    }

    @Override
    public void guardar(long cursoId, SolicitudCurso solicitud, boolean competenciasPresentes, Actor actor) {
        puerto.guardar(cursoId, solicitud, competenciasPresentes, actor);
    }

    @Override
    public void publicar(long cursoId, Actor actor, String ip) {
        puerto.publicar(cursoId, actor, ip);
    }

    @Override
    public long agregarModulo(long cursoId, String titulo, Actor actor) {
        return puerto.agregarModulo(cursoId, titulo, actor);
    }

    @Override
    public long agregarLeccion(long cursoId, long moduloId, String titulo, Integer duracion, String teoria, Actor actor) {
        long leccionId = puerto.agregarLeccion(cursoId, moduloId, titulo, duracion, teoria, actor);
        notificaciones.notificarInscritos(cursoId, "LECCION_PUBLICADA", "Nueva lección disponible",
                "Se agregó la lección «" + recortar(titulo) + "» al curso {curso}.");
        return leccionId;
    }

    @Override
    public void actualizarLeccion(long leccionId, String titulo, Integer duracion, String teoria, Actor actor) {
        puerto.actualizarLeccion(leccionId, titulo, duracion, teoria, actor);
    }

    @Override
    public void eliminarContenido(long contenidoId, Actor actor) {
        puerto.eliminarContenido(contenidoId, actor);
    }

    @Override
    public void agregarContenido(long cursoId, long leccionId, String titulo, String tipo, String descripcion, String origen, String enlace, ArchivoSubido archivo, Actor actor) {
        OrigenContenido elegido = OrigenContenido.resolver(origen, tipo, enlace, archivo);
        puerto.agregarContenido(cursoId, leccionId, titulo, tipo, descripcion, elegido, enlace, archivo, actor);
        notificaciones.notificarInscritos(cursoId, "LECCION_PUBLICADA", "Nuevo contenido disponible",
                "Se agregó el contenido «" + recortar(titulo) + "» al curso {curso}.");
    }

    private static String recortar(String titulo) {
        String limpio = titulo == null ? "" : titulo.trim();
        return limpio.length() > 120 ? limpio.substring(0, 120) + "…" : limpio;
    }

    @Override
    public List<FilaCalificacion> bandeja(Actor actor) {
        return puerto.bandeja(actor);
    }

    @Override
    public List<Map<String, Object>> progreso(Actor actor) {
        return puerto.progreso(actor);
    }

    @Override
    public void cambiarEstado(long cursoId, String estado, Actor actor, String ip) {
        puerto.cambiarEstado(cursoId, estado, actor, ip);
    }

    @Override
    public long cursoDeModulo(long moduloId) {
        return puerto.cursoDeModulo(moduloId);
    }

    @Override
    public long cursoDeLeccion(long leccionId) {
        return puerto.cursoDeLeccion(leccionId);
    }
}
