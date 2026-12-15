package pe.com.dieselmendoza.campus.domain.model;

import java.time.LocalDate;

public record BitacoraFiltro(
        String tipoEvento, String entidadAfectada, String severidad, String q,
        LocalDate desde, LocalDate hasta, int limite) {
}
