package pe.com.dieselmendoza.campus.infrastructure.security;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.model.CuentaAcceso;
import pe.com.dieselmendoza.campus.domain.port.out.CuentaSeguridadPort;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final CuentaSeguridadPort cuentas;

    public CustomUserDetailsService(CuentaSeguridadPort cuentas) {
        this.cuentas = cuentas;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        CuentaAcceso cuenta = cuentas.buscarParaAutenticacion(username)
                .filter(encontrada -> encontrada.hashContrasena() != null && !encontrada.hashContrasena().isBlank())
                .orElseThrow(() -> new UsernameNotFoundException("credenciales"));
        return new CampusUserDetails(cuenta);
    }
}
