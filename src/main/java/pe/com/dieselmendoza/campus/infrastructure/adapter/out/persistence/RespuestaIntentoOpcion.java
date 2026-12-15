package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

/** Casillas marcadas de una respuesta. La clave es (respuesta, opción). */
@Entity
@Table(name = "respuestas_intento_opciones")
@IdClass(RespuestaIntentoOpcion.Clave.class)
public class RespuestaIntentoOpcion {

    @Id
    @Column(name = "respuesta_intento_id", nullable = false)
    private Long respuestaIntentoId;

    @Id
    @Column(name = "opcion_id", nullable = false)
    private Long opcionId;

    protected RespuestaIntentoOpcion() {
    }

    public static final class Clave implements Serializable {
        public Long respuestaIntentoId;
        public Long opcionId;

        public Clave() {
        }

        @Override
        public boolean equals(Object otro) {
            if (this == otro) {
                return true;
            }
            if (!(otro instanceof Clave clave)) {
                return false;
            }
            return Objects.equals(respuestaIntentoId, clave.respuestaIntentoId)
                    && Objects.equals(opcionId, clave.opcionId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(respuestaIntentoId, opcionId);
        }
    }
}
