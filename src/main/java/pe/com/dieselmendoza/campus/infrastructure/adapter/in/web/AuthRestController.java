package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pe.com.dieselmendoza.campus.domain.model.EtiquetaRol;
import pe.com.dieselmendoza.campus.domain.model.ResultadoIntento;
import pe.com.dieselmendoza.campus.domain.port.in.AuthUseCase;
import pe.com.dieselmendoza.campus.domain.port.in.RecuperacionPasswordUseCase;
import pe.com.dieselmendoza.campus.infrastructure.security.CampusUserDetails;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthRestController {

    private final AuthenticationManager autenticador;
    private final AuthUseCase autenticacion;
    private final RecuperacionPasswordUseCase recuperacion;
    private final String baseUrl;

    public AuthRestController(
            AuthenticationManager autenticador,
            AuthUseCase autenticacion,
            RecuperacionPasswordUseCase recuperacion,
            @Value("${app.base-url:http://localhost:8080}") String baseUrl) {
        this.autenticador = autenticador;
        this.autenticacion = autenticacion;
        this.recuperacion = recuperacion;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        String correo = body.correo() == null ? "" : body.correo().trim();
        String ip = request.getRemoteAddr();
        try {
            Authentication auth = autenticador.authenticate(new UsernamePasswordAuthenticationToken(correo, body.clave()));
            CampusUserDetails usuario = (CampusUserDetails) auth.getPrincipal();
            UsernamePasswordAuthenticationToken autenticado = UsernamePasswordAuthenticationToken.authenticated(
                    usuario, null, autoridadesConPrefijo(auth, usuario));
            SecurityContext contexto = SecurityContextHolder.createEmptyContext();
            contexto.setAuthentication(autenticado);
            SecurityContextHolder.setContext(contexto);
            if (request.getSession(false) != null) {
                request.changeSessionId();
            }
            HttpSession sesionHttp = request.getSession(true);
            sesionHttp.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, contexto);
            new HttpSessionSecurityContextRepository().saveContext(contexto, request, response);
            autenticacion.registrarExito(usuario.getUsuarioId(), usuario.getUsername(), ip);
            return ResponseEntity.ok(sesion(usuario));
        } catch (LockedException ex) {
            autenticacion.registrarBloqueoVigente(correo, ip);
            return ResponseEntity.status(423).body(Map.<String, Object>of("codigo", "SEC-LCK-423", "mensaje", "La cuenta está bloqueada 15 minutos."));
        } catch (DisabledException ex) {
            autenticacion.registrarAccesoDenegado(correo, ip, "/api/auth/login");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.<String, Object>of("codigo", "SEC-ERR-401", "mensaje", "Credenciales inválidas."));
        } catch (BadCredentialsException ex) {
            ResultadoIntento fallo = autenticacion.registrarFallo(correo, ip);
            if (!fallo.desconocido() && fallo.bloqueada()) {
                return ResponseEntity.status(423).body(Map.<String, Object>of("codigo", "SEC-LCK-423", "mensaje", "La cuenta quedó bloqueada 15 minutos tras 5 intentos.", "intentos", fallo.intentos()));
            }
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.<String, Object>of(
                    "codigo", "SEC-ERR-401",
                    "mensaje", "Credenciales inválidas.",
                    "intentos", fallo.intentos()));
        }
    }

    @PostMapping("/logout")
    public Map<String, Boolean> logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof CampusUserDetails usuario) {
            autenticacion.registrarCierreDeSesion(usuario.getUsuarioId(), usuario.getUsername(), request.getRemoteAddr());
        }
        HttpSession sesion = request.getSession(false);
        if (sesion != null) {
            sesion.invalidate();
        }
        SecurityContextHolder.clearContext();
        for (String nombre : List.of("JSESSIONID", "XSRF-TOKEN")) {
            Cookie cookie = new Cookie(nombre, "");
            cookie.setPath("/");
            cookie.setMaxAge(0);
            cookie.setHttpOnly(!"XSRF-TOKEN".equals(nombre));
            response.addCookie(cookie);
        }
        return Map.of("ok", true);
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(Authentication authentication) {
        if (authentication == null || !(authentication.getPrincipal() instanceof CampusUserDetails usuario)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("codigo", "NO_AUTENTICADO", "mensaje", "Debes iniciar sesión."));
        }
        return ResponseEntity.ok(sesion(usuario));
    }

    @PostMapping("/recuperar-password")
    public Map<String, String> recuperar(@Valid @RequestBody CorreoRequest body, HttpServletRequest request) {
        recuperacion.solicitar(body.correo(), baseUrl, request.getRemoteAddr());
        return Map.of("mensaje", "Si el correo está registrado, enviamos un enlace de un solo uso con vigencia de 60 minutos.");
    }

    @PostMapping("/confirmar-password")
    public Map<String, String> confirmar(@Valid @RequestBody ConfirmarRequest body, HttpServletRequest request) {
        recuperacion.confirmar(body.token(), body.contrasena(), body.confirmacion(), request.getRemoteAddr());
        return Map.of("mensaje", "La contraseña quedó actualizada.");
    }

    @PostMapping({"/cambiar-password", "/cambiar-password-obligatorio"})
    public Map<String, String> cambiar(@Valid @RequestBody CambioRequest body, Authentication authentication, HttpServletRequest request) {
        CampusUserDetails usuario = (CampusUserDetails) authentication.getPrincipal();
        autenticacion.cambiarObligatoria(usuario.getUsuarioId(), body.actual(), body.nueva(), body.confirmacion(), request.getRemoteAddr());
        usuario.marcarClaveActualizada();
        return Map.of("mensaje", "Contraseña actualizada.");
    }

    private Map<String, Object> sesion(CampusUserDetails usuario) {
        List<String> roles = usuario.getRolesAsignados().stream()
                .map(rol -> conPrefijo(rol.getCodigo()))
                .toList();
        String rol = conPrefijo(usuario.rolPrincipal());
        String dni = autenticacion.documentoDe(usuario.getUsuarioId());
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("id", usuario.getUsuarioId());
        cuerpo.put("dniCe", dni);
        cuerpo.put("nombreCompleto", usuario.getNombreCompleto());
        cuerpo.put("correo", usuario.getUsername());
        cuerpo.put("puestoArea", usuario.getPuesto());
        cuerpo.put("roles", roles);
        cuerpo.put("rolDetectado", rol);
        cuerpo.put("rolPrincipal", rol);
        cuerpo.put("nombreRolVisible", EtiquetaRol.de(rol));
        cuerpo.put("cambioObligatorio", usuario.isCambioObligatorio());
        cuerpo.put("rutaRedireccion", rutaDe(usuario));
        return cuerpo;
    }

    private static String rutaDe(CampusUserDetails usuario) {
        if (usuario.isCambioObligatorio()) {
            return "/cambiar-password-obligatorio";
        }
        return switch (conPrefijo(usuario.rolPrincipal())) {
            case "ROLE_ADMIN" -> "/admin";
            case "ROLE_INSTRUCTOR" -> "/instructor";
            default -> "/dashboard";
        };
    }

    private static List<GrantedAuthority> autoridadesConPrefijo(Authentication auth, CampusUserDetails usuario) {
        LinkedHashSet<String> codigos = new LinkedHashSet<>();
        for (CampusUserDetails.RolAsignado rol : usuario.getRolesAsignados()) {
            codigos.add(conPrefijo(rol.getCodigo()));
        }
        for (GrantedAuthority autoridad : auth.getAuthorities()) {
            String codigo = autoridad.getAuthority();
            if (codigo == null || codigo.isBlank()) {
                continue;
            }
            codigos.add(codigo.trim());
            codigos.add(conPrefijo(codigo));
        }
        List<GrantedAuthority> autoridades = new ArrayList<>();
        for (String codigo : codigos) {
            autoridades.add(new SimpleGrantedAuthority(codigo));
        }
        return autoridades;
    }

    private static String conPrefijo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            return "ROLE_TECNICO";
        }
        String limpio = codigo.trim();
        return limpio.startsWith("ROLE_") ? limpio : "ROLE_" + limpio;
    }

    public record LoginRequest(
            @NotBlank @Size(max = 160) String correo,
            @Size(max = 128) String contrasena,
            @Size(max = 128) String password) {
        public String clave() {
            if (contrasena != null && !contrasena.isBlank()) {
                return contrasena;
            }
            return password == null ? "" : password;
        }
    }
    public record CorreoRequest(@NotBlank @Size(max = 160) String correo) {}
    public record ConfirmarRequest(
            @NotBlank @Size(max = 200) String token,
            @NotBlank @Size(max = 128) String contrasena,
            @NotBlank @Size(max = 128) String confirmacion) {}
    public record CambioRequest(
            @NotBlank @Size(max = 128) String actual,
            @NotBlank @Size(max = 128) String nueva,
            @NotBlank @Size(max = 128) String confirmacion) {}
}
