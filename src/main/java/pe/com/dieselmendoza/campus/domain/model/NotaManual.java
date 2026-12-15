package pe.com.dieselmendoza.campus.domain.model;

import java.math.BigDecimal;

public record NotaManual(long preguntaId, BigDecimal puntaje, String retroalimentacion) {
}
