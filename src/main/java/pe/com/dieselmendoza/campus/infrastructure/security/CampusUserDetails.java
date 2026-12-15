package pe.com.dieselmendoza.campus.infrastructure.security;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import pe.com.dieselmendoza.campus.domain.model.Actor;
import pe.com.dieselmendoza.campus.domain.model.CuentaAcceso;
import pe.com.dieselmendoza.campus.domain.model.EtiquetaRol;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;

import java.io.Serial;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

public class CampusUserDetails implements UserDetails, Actor, CredentialsContainer, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final Long usuarioId;
    private final String correo;
    private final String nombreCompleto;
    private final String nombreCorto;
    private final String puesto;
    private final boolean enabled;
    private final boolean accountNonLocked;
    private final List<RolAsignado> roles;
    private final Collection<? extends GrantedAuthority> authorities;
    private boolean cambioObligatorio;
    private String password;

    public CampusUserDetails(CuentaAcceso cuenta) {
        this.usuarioId = cuenta.id();
        this.correo = cuenta.correo();
        this.nombreCompleto = cuenta.nombreCompleto();
        this.nombreCorto = cuenta.nombreCorto();
        this.puesto = cuenta.puesto();
        this.enabled = cuenta.activo();
        this.accountNonLocked = !cuenta.bloqueada(RelojCampus.ahora());
        this.cambioObligatorio = cuenta.cambioObligatorio();
        this.password = cuenta.hashContrasena();
        List<RolAsignado> asignados = new ArrayList<>();
        List<GrantedAuthority> granted = new ArrayList<>();
        cuenta.roles().stream()
                .sorted(Comparator.comparingInt(rol -> rol.nivel()))
                .forEach(rol -> {
                    asignados.add(new RolAsignado(rol.codigo(), EtiquetaRol.de(rol.codigo()), rol.nivel()));
                    granted.add(new SimpleGrantedAuthority(rol.codigo()));
                });
        this.roles = List.copyOf(asignados);
        this.authorities = List.copyOf(granted);
    }

    public void marcarClaveActualizada() {
        this.cambioObligatorio = false;
    }

    public boolean tieneRol(String codigo) {
        return roles.stream().anyMatch(rol -> rol.getCodigo().equals(codigo));
    }

    public String rolPrincipal() {
        return roles.stream()
                .max(Comparator.comparingInt(RolAsignado::getNivel))
                .map(RolAsignado::getCodigo)
                .orElse("ROLE_TECNICO");
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public String getNombreCompleto() {
        return nombreCompleto;
    }

    public String getNombreCorto() {
        return nombreCorto;
    }

    public String getPuesto() {
        return puesto;
    }

    public boolean isCambioObligatorio() {
        return cambioObligatorio;
    }

    public List<RolAsignado> getRolesAsignados() {
        return roles;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return correo;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    @Override
    public void eraseCredentials() {
        this.password = null;
    }

    public static final class RolAsignado implements Serializable {

        @Serial
        private static final long serialVersionUID = 1L;

        private final String codigo;
        private final String etiqueta;
        private final int nivel;

        public RolAsignado(String codigo, String etiqueta, int nivel) {
            this.codigo = codigo;
            this.etiqueta = etiqueta;
            this.nivel = nivel;
        }

        public String getCodigo() {
            return codigo;
        }

        public String getEtiqueta() {
            return etiqueta;
        }

        public int getNivel() {
            return nivel;
        }
    }
}
