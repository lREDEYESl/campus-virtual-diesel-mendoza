package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Curso;
import pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence.Usuario;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;

@Entity
@Table(name = "constancias")
public class Constancia {

    private static final String ALFABETO = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom ALEATORIO = new SecureRandom();

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "codigo_verificacion", unique = true, nullable = false, length = 64)
    private String codigoVerificacion;

    /**
     * Columna histórica {@code codigo}. Se conserva para no romper la restricción NOT NULL
     * ni el índice único ya desplegado en PostgreSQL.
     */
    @Column(name = "codigo", nullable = false, unique = true, length = 64)
    private String codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "curso_id", nullable = false)
    private Curso curso;

    @Column(name = "intento_id", nullable = true)
    private Long intentoId;

    @Column(name = "nota_final", nullable = false, precision = 4, scale = 2)
    private BigDecimal notaObtenida = new BigDecimal("20.00");

    @Column(name = "emitida_en", nullable = false)
    private LocalDateTime fechaEmision = LocalDateTime.now();

    @Column(name = "vence_en")
    private LocalDateTime fechaVencimiento;

    protected Constancia() {
    }

    public static String nuevoCodigo() {
        StringBuilder codigo = new StringBuilder("LDF-2026-");
        for (int i = 0; i < 8; i++) {
            codigo.append(ALFABETO.charAt(ALEATORIO.nextInt(ALFABETO.length())));
        }
        return codigo.toString();
    }

    public static Constancia emitir(
            Usuario usuario,
            Curso curso,
            Long intentoId,
            BigDecimal nota,
            LocalDateTime emision,
            String codigoVerificacion) {
        Constancia constancia = new Constancia();
        constancia.codigoVerificacion = codigoVerificacion;
        constancia.codigo = codigoVerificacion;
        constancia.usuario = usuario;
        constancia.curso = curso;
        constancia.intentoId = intentoId;
        constancia.notaObtenida = nota == null ? new BigDecimal("20.00") : nota;
        constancia.fechaEmision = emision == null ? LocalDateTime.now() : emision;
        Integer meses = curso.getVigenciaMeses();
        if (meses != null && meses > 0) {
            constancia.fechaVencimiento = constancia.fechaEmision.plusMonths(meses);
        }
        return constancia;
    }

    public boolean vigente(LocalDateTime ahora) {
        return fechaVencimiento == null || fechaVencimiento.isAfter(ahora);
    }

    public Long getId() {
        return id;
    }

    public String getCodigoVerificacion() {
        return codigoVerificacion;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public Curso getCurso() {
        return curso;
    }

    public Long getIntentoId() {
        return intentoId;
    }

    public BigDecimal getNotaObtenida() {
        return notaObtenida;
    }

    public LocalDateTime getFechaEmision() {
        return fechaEmision;
    }

    public LocalDateTime getFechaVencimiento() {
        return fechaVencimiento;
    }
}
