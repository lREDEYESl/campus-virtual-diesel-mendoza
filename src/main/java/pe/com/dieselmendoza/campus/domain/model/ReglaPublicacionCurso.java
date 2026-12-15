package pe.com.dieselmendoza.campus.domain.model;

import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;

/**
 * CU-07 flujo alterno 5a: no se publica un curso vacío.
 */
public final class ReglaPublicacionCurso {

    private ReglaPublicacionCurso() {
    }

    public static void validar(int modulos, int lecciones) {
        if (modulos < 1 || lecciones < 1) {
            throw new ReglaNegocioException(
                    "Publica el curso solo cuando tenga al menos un módulo y una lección.");
        }
    }
}
