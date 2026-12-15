package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;

import java.time.LocalDateTime;

/**
 * Fila de solo agregado (RN10, RNF11). No hay setters: un registro no se corrige ni se borra.
 */
@Entity
@Immutable
@Table(name = "bitacora_auditoria")
public class BitacoraAuditoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(updatable = false)
    private Long id;

    @Column(name = "actor_id", updatable = false)
    private Long actorId;

    @Column(name = "correo_afectado", length = 180, updatable = false)
    private String correoAfectado;

    @Column(name = "tipo_evento", nullable = false, length = 60, updatable = false)
    private String tipoEvento;

    @Column(nullable = false, length = 2000, updatable = false)
    private String descripcion;

    @Column(name = "ocurrido_en", nullable = false, updatable = false)
    private LocalDateTime ocurridoEn;

    @Column(name = "direccion_ip", length = 64, updatable = false)
    private String direccionIp;

    @Column(length = 200, updatable = false)
    private String recurso;

    protected BitacoraAuditoria() {
    }

    public BitacoraAuditoria(
            Long actorId,
            String correoAfectado,
            TipoEventoAuditoria tipo,
            String descripcion,
            LocalDateTime ocurridoEn,
            String direccionIp,
            String recurso) {
        this.actorId = actorId;
        this.correoAfectado = correoAfectado;
        this.tipoEvento = tipo.name();
        this.descripcion = descripcion;
        this.ocurridoEn = ocurridoEn;
        this.direccionIp = direccionIp;
        this.recurso = recurso;
    }

    public Long getId() {
        return id;
    }

    public Long getActorId() {
        return actorId;
    }

    public String getCorreoAfectado() {
        return correoAfectado;
    }

    public String getTipoEvento() {
        return tipoEvento;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public LocalDateTime getOcurridoEn() {
        return ocurridoEn;
    }

    public String getDireccionIp() {
        return direccionIp;
    }

    public String getRecurso() {
        return recurso;
    }
}
