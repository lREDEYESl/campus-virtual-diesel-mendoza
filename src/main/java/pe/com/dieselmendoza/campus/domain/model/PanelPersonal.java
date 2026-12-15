package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record PanelPersonal(List<FilaPersonal> filas, long activos) {
    public List<FilaPersonal> getFilas() {
        return filas;
    }

    public long getActivos() {
        return activos;
    }
}
