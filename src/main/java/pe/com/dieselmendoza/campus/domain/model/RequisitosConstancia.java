package pe.com.dieselmendoza.campus.domain.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Lo que un participante debe cumplir para recibir la constancia de un curso:
 * todas las lecciones completadas y todas las evaluaciones publicadas aprobadas.
 */
public record RequisitosConstancia(
        int totalLecciones,
        List<String> leccionesPendientes,
        List<EvaluacionRequerida> evaluaciones) {

    /**
     * @param notaAprobatoria mejor nota de un intento aprobado; {@code null} si aún no aprueba
     * @param intentoId       intento aprobado al que corresponde la nota
     */
    public record EvaluacionRequerida(long id, String titulo, BigDecimal notaMinima, BigDecimal notaAprobatoria, Long intentoId) {

        public boolean aprobada() {
            return notaAprobatoria != null && notaMinima != null && notaAprobatoria.compareTo(notaMinima) >= 0;
        }
    }

    public boolean leccionesCompletas() {
        return totalLecciones > 0 && leccionesPendientes.isEmpty();
    }

    public List<String> evaluacionesPendientes() {
        return evaluaciones.stream().filter(evaluacion -> !evaluacion.aprobada()).map(EvaluacionRequerida::titulo).toList();
    }

    public boolean cumple() {
        return leccionesCompletas() && evaluacionesPendientes().isEmpty();
    }

    /** Explica qué falta. Cadena vacía cuando se cumple todo. */
    public String detallePendiente() {
        List<String> partes = new ArrayList<>();
        if (totalLecciones == 0) {
            partes.add("El curso todavía no tiene lecciones publicadas.");
        } else if (!leccionesPendientes.isEmpty()) {
            partes.add("Lecciones por completar (" + leccionesPendientes.size() + " de " + totalLecciones + "): "
                    + enumerar(leccionesPendientes) + ".");
        }
        List<String> sinAprobar = evaluacionesPendientes();
        if (!sinAprobar.isEmpty()) {
            partes.add("Evaluaciones por aprobar (" + sinAprobar.size() + " de " + evaluaciones.size() + "): "
                    + enumerar(sinAprobar) + ".");
        }
        return String.join(" ", partes);
    }

    /** Promedio de las notas aprobatorias; {@code null} si el curso no tiene evaluaciones publicadas. */
    public BigDecimal notaPromedio() {
        List<BigDecimal> notas = evaluaciones.stream()
                .filter(EvaluacionRequerida::aprobada)
                .map(EvaluacionRequerida::notaAprobatoria)
                .toList();
        if (notas.isEmpty()) {
            return null;
        }
        BigDecimal suma = notas.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return suma.divide(BigDecimal.valueOf(notas.size()), 2, RoundingMode.HALF_UP);
    }

    /** Intento aprobado más reciente, para dejar trazabilidad en la constancia. */
    public Long intentoDeReferencia() {
        return evaluaciones.stream()
                .filter(EvaluacionRequerida::aprobada)
                .map(EvaluacionRequerida::intentoId)
                .filter(id -> id != null)
                .max(Long::compare)
                .orElse(null);
    }

    private static String enumerar(List<String> titulos) {
        int visibles = Math.min(titulos.size(), 5);
        String texto = String.join(", ", titulos.subList(0, visibles).stream().map(titulo -> "«" + titulo + "»").toList());
        return titulos.size() > visibles ? texto + " y " + (titulos.size() - visibles) + " más" : texto;
    }
}
