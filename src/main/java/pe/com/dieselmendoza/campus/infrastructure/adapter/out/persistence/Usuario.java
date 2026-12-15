package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

/**
 * El bloqueo de 15 minutos, los intentos fallidos y el cambio obligatorio
 * viven en esta tabla (V1). La credencial solo guarda el hash BCrypt.
 */
@Entity
@Table(name = "usuarios")
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String correo;

    @Column(name = "nombre_completo", nullable = false, length = 120)
    private String nombreCompleto;

    @Column(nullable = false, length = 12)
    private String dni;

    @Column(nullable = false, length = 150)
    private String puesto;

    @Column(nullable = false)
    private boolean activo = true;

    @Column(name = "cambio_obligatorio", nullable = false)
    private boolean cambioObligatorio = true;

    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos;

    @Column(name = "bloqueado_hasta")
    private LocalDateTime bloqueadoHasta;

    @Column(name = "ultimo_acceso")
    private LocalDateTime ultimoAcceso;

    @Column(name = "creado_en", nullable = false)
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en", nullable = false)
    private LocalDateTime actualizadoEn;

    @Column(name = "desactivado_en")
    private LocalDateTime desactivadoEn;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "usuarios_roles",
            joinColumns = @JoinColumn(name = "usuario_id"),
            inverseJoinColumns = @JoinColumn(name = "rol_id"))
    private Set<Rol> roles = new HashSet<>();

    protected Usuario() {
    }

    public static Usuario registrar(
            String correo,
            String nombreCompleto,
            String dni,
            String puesto,
            boolean cambioObligatorio,
            LocalDateTime ahora) {
        Usuario usuario = new Usuario();
        usuario.correo = correo;
        usuario.nombreCompleto = nombreCompleto;
        usuario.dni = dni;
        usuario.puesto = puesto;
        usuario.activo = true;
        usuario.cambioObligatorio = cambioObligatorio;
        usuario.intentosFallidos = 0;
        usuario.bloqueadoHasta = null;
        usuario.creadoEn = ahora;
        usuario.actualizadoEn = ahora;
        return usuario;
    }

    public void exigirCambioDeClave(LocalDateTime ahora) {
        this.cambioObligatorio = true;
        this.actualizadoEn = ahora;
    }

    public void desactivar(LocalDateTime ahora) {
        this.activo = false;
        this.desactivadoEn = ahora;
        this.actualizadoEn = ahora;
    }

    public void reactivar(LocalDateTime ahora) {
        this.activo = true;
        this.desactivadoEn = null;
        this.actualizadoEn = ahora;
    }

    public void actualizarDatos(String nombreCompleto, String puesto, LocalDateTime ahora) {
        this.nombreCompleto = nombreCompleto;
        this.puesto = puesto;
        this.actualizadoEn = ahora;
    }

    public void reemplazarRoles(Set<Rol> nuevos) {
        this.roles.clear();
        this.roles.addAll(nuevos);
    }

    public boolean estaBloqueado(LocalDateTime ahora) {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(ahora);
    }

    public void limpiarBloqueoExpirado(LocalDateTime ahora) {
        this.intentosFallidos = 0;
        this.bloqueadoHasta = null;
        this.actualizadoEn = ahora;
    }

    public void registrarIntentoFallido(LocalDateTime ahora, int maximo, int minutosBloqueo) {
        this.intentosFallidos = this.intentosFallidos + 1;
        this.actualizadoEn = ahora;
        if (this.intentosFallidos >= maximo) {
            this.bloqueadoHasta = ahora.plusMinutes(minutosBloqueo);
        }
    }

    public void registrarAccesoExitoso(LocalDateTime ahora) {
        this.intentosFallidos = 0;
        this.bloqueadoHasta = null;
        this.ultimoAcceso = ahora;
        this.actualizadoEn = ahora;
    }

    public void marcarPasswordActualizada(LocalDateTime ahora) {
        this.cambioObligatorio = false;
        this.intentosFallidos = 0;
        this.bloqueadoHasta = null;
        this.actualizadoEn = ahora;
    }

    public Long getId() {
        return id;
    }

    public String getCorreo() {
        return correo;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getDni() {
        return dni;
    }

    public String getPuesto() {
        return puesto;
    }

    public boolean isActivo() {
        return activo;
    }

    public boolean isCambioObligatorio() {
        return cambioObligatorio;
    }

    public int getIntentosFallidos() {
        return intentosFallidos;
    }

    public LocalDateTime getBloqueadoHasta() {
        return bloqueadoHasta;
    }

    public LocalDateTime getUltimoAcceso() {
        return ultimoAcceso;
    }

    public Set<Rol> getRoles() {
        return roles;
    }
}
