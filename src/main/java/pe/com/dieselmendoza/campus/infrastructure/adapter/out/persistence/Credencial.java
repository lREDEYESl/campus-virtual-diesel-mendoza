package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "credenciales")
public class Credencial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(name = "hash_contrasena", nullable = false, length = 100)
    private String hashContrasena;

    @Column(nullable = false, length = 20)
    private String algoritmo = "BCRYPT";

    @Column(nullable = false)
    private boolean temporal;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    protected Credencial() {
    }

    public static Credencial emitir(Long usuarioId, String hash, boolean temporal, LocalDateTime ahora) {
        Credencial credencial = new Credencial();
        credencial.usuarioId = usuarioId;
        credencial.hashContrasena = hash;
        credencial.algoritmo = "BCRYPT";
        credencial.temporal = temporal;
        credencial.actualizadoEn = ahora;
        return credencial;
    }

    public void actualizarHash(String hash, LocalDateTime ahora) {
        this.hashContrasena = hash;
        this.algoritmo = "BCRYPT";
        this.temporal = false;
        this.actualizadoEn = ahora;
    }

    public void asignarTemporal(String hash, LocalDateTime ahora) {
        this.hashContrasena = hash;
        this.algoritmo = "BCRYPT";
        this.temporal = true;
        this.actualizadoEn = ahora;
    }

    public Long getId() {
        return id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getHashContrasena() {
        return hashContrasena;
    }

    public String getAlgoritmo() {
        return algoritmo;
    }

    public boolean isTemporal() {
        return temporal;
    }
}
