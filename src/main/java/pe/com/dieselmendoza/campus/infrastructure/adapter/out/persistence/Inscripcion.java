package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "inscripciones")
public class Inscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "curso_id", nullable = false)
    private Long cursoId;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "inscrito_por", nullable = false)
    private Long inscritoPor;

    @Column(nullable = false, length = 20)
    private String origen;

    @Column(name = "rol_origen_id")
    private Long rolOrigenId;

    @Column(nullable = false, length = 20)
    private String estado = "ACTIVA";

    @Column(name = "avance_porcentaje", nullable = false)
    private int avancePorcentaje;

    @Column(name = "inscrito_en")
    private LocalDateTime inscritoEn;

    protected Inscripcion() {
    }
}
