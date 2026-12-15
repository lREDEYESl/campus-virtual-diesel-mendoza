package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record BitacoraListado(List<BitacoraEvento> eventos, long total) {
}
