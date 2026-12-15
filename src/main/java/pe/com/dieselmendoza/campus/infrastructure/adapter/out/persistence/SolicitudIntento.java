package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "solicitudes_intento")
public class SolicitudIntento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "evaluacion_id", nullable = false)
    private Long evaluacionId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(length = 1000)
    private String motivo;

    @Column(nullable = false, length = 20)
    private String estado = "PENDIENTE";

    @Column(name = "respuesta_instructor", length = 1000)
    private String respuestaInstructor;

    @Column(name = "revisado_por")
    private Long revisadoPor;

    @Column(name = "creada_en", nullable = false)
    private LocalDateTime creadaEn;

    @Column(name = "resuelta_en")
    private LocalDateTime resueltaEn;

    protected SolicitudIntento() {
    }
}
