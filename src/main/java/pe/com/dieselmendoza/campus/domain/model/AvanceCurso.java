package pe.com.dieselmendoza.campus.domain.model;

/**
 * Avance real de un participante en un curso: cuentan por igual las lecciones completadas
 * y las evaluaciones publicadas que ya aprobó. Nunca llega a 100 % con algo pendiente.
 */
public record AvanceCurso(
        int leccionesCompletadas,
        int totalLecciones,
        int evaluacionesAprobadas,
        int totalEvaluaciones,
        int evaluacionesPendientes,
        int porcentaje,
        boolean completo) {

    public static AvanceCurso de(int leccionesCompletadas, int totalLecciones, int evaluacionesAprobadas, int totalEvaluaciones) {
        int lecciones = Math.max(0, Math.min(leccionesCompletadas, totalLecciones));
        int aprobadas = Math.max(0, Math.min(evaluacionesAprobadas, totalEvaluaciones));
        int total = totalLecciones + totalEvaluaciones;
        boolean completo = totalLecciones > 0 && lecciones == totalLecciones && aprobadas == totalEvaluaciones;
        int porcentaje = total == 0 ? 0 : (int) Math.round(((lecciones + aprobadas) * 100.0) / total);
        if (!completo && porcentaje >= 100) {
            porcentaje = 99;
        }
        return new AvanceCurso(lecciones, totalLecciones, aprobadas, totalEvaluaciones,
                totalEvaluaciones - aprobadas, porcentaje, completo);
    }

    public static AvanceCurso vacio() {
        return de(0, 0, 0, 0);
    }
}
