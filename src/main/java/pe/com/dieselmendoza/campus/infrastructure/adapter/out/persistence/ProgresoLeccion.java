package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "progreso_lecciones")
public class ProgresoLeccion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "inscripcion_id", nullable = false)
    private Long inscripcionId;

    @Column(name = "leccion_id", nullable = false)
    private Long leccionId;

    @Column(nullable = false)
    private boolean completada;

    @Column(nullable = false)
    private int porcentaje;

    @Column(name = "completada_en")
    private LocalDateTime completadaEn;

    @Column(name = "actualizado_en")
    private LocalDateTime actualizadoEn;

    protected ProgresoLeccion() {
    }
}
