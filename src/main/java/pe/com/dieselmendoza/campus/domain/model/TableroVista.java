package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

/** Panel del participante. Todos los valores salen de consultas a la base de datos. */
public record TableroVista(
        String saludo,
        String reanudarUrl,
        long cursosEnCurso,
        long cursosEsteMes,
        long constanciasVigentes,
        int avancePromedio,
        long evaluacionesPendientes,
        String detallePendiente,
        CursoVista cursoPrincipal,
        List<CursoVista> otrosCursos,
        List<AvisoVista> avisos) {
}
