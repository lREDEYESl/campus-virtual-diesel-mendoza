package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "cursos")
public class Curso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String codigo;

    @Column(nullable = false, length = 200)
    private String nombre;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    @Column(nullable = false, length = 20)
    private String estado = "BORRADOR";

    @Column(nullable = false, length = 40)
    private String nivel;

    @Column(name = "audiencia_objetivo", nullable = false, length = 20)
    private String audienciaObjetivo = "TODOS";

    @Column(name = "imagen_portada", length = 500)
    private String imagenPortada;

    @Column(name = "vigencia_meses")
    private Integer vigenciaMeses;

    @Column(name = "instructor_id", nullable = false)
    private Long instructorId;

    @Column(name = "creado_en")
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en")
    private LocalDateTime actualizadoEn;

    @Column(name = "publicado_en")
    private LocalDateTime publicadoEn;

    @Column(name = "archivado_en")
    private LocalDateTime archivadoEn;

    protected Curso() {
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public String getNivel() {
        return nivel;
    }

    public Integer getVigenciaMeses() {
        return vigenciaMeses;
    }

    public String getImagenPortada() {
        return imagenPortada;
    }

    public String getAudienciaObjetivo() {
        return audienciaObjetivo;
    }
}
