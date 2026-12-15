package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "respuestas_intento")
public class RespuestaIntento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "intento_id", nullable = false)
    private Long intentoId;

    @Column(name = "pregunta_id", nullable = false)
    private Long preguntaId;

    @Column(name = "opcion_id")
    private Long opcionId;

    @Column(name = "respuesta_texto", length = 4000)
    private String respuestaTexto;

    @Column(name = "puntaje_obtenido", precision = 5, scale = 2)
    private BigDecimal puntajeObtenido;

    @Column(length = 2000)
    private String retroalimentacion;

    @Column(nullable = false)
    private boolean calificada;

    @Column(name = "autoguardado_en", nullable = false)
    private LocalDateTime autoguardadoEn;

    @Column(name = "ruta_adjunto", length = 500)
    private String rutaAdjunto;

    protected RespuestaIntento() {
    }
}
