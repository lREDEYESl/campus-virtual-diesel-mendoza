package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "tokens_recuperacion")
public class TokenRecuperacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "hash_token", nullable = false, length = 128)
    private String hashToken;

    @Column(name = "expira_en", nullable = false)
    private LocalDateTime expiraEn;

    @Column(name = "usado_en")
    private LocalDateTime usadoEn;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    protected TokenRecuperacion() {
    }

    public TokenRecuperacion(Long usuarioId, String hashToken, LocalDateTime creadoEn, LocalDateTime expiraEn) {
        this.usuarioId = usuarioId;
        this.hashToken = hashToken;
        this.creadoEn = creadoEn;
        this.expiraEn = expiraEn;
    }

    public void marcarUsado(LocalDateTime ahora) {
        this.usadoEn = ahora;
    }

    public boolean vigente(LocalDateTime ahora) {
        return usadoEn == null && expiraEn.isAfter(ahora);
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getHashToken() {
        return hashToken;
    }

    public LocalDateTime getExpiraEn() {
        return expiraEn;
    }

    public LocalDateTime getUsadoEn() {
        return usadoEn;
    }
}
