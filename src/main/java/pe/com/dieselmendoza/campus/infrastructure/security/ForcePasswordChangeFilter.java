package pe.com.dieselmendoza.campus.infrastructure.security;

import jakarta.servlet.DispatcherType;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * RF06: con cambio obligatorio no se entra al campus hasta definir la nueva clave.
 */
public class ForcePasswordChangeFilter extends OncePerRequestFilter {

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        DispatcherType tipo = request.getDispatcherType();
        return tipo == DispatcherType.FORWARD || tipo == DispatcherType.ERROR || tipo == DispatcherType.ASYNC;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion == null
                || !autenticacion.isAuthenticated()
                || !(autenticacion.getPrincipal() instanceof CampusUserDetails usuario)
                || !usuario.isCambioObligatorio()
                || permitido(request)) {
            chain.doFilter(request, response);
            return;
        }
        if (uri(request).startsWith("/api/")) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"codigo\":\"CAMBIO_OBLIGATORIO\",\"cambioObligatorio\":true,\"mensaje\":\"Debes cambiar la contraseña.\"}");
            return;
        }
        response.sendRedirect(request.getContextPath() + "/cambiar-password");
    }

    private static boolean permitido(HttpServletRequest request) {
        String ruta = uri(request);
        return ruta.startsWith("/api/auth/")
                || ruta.startsWith("/api/public/")
                || ruta.startsWith("/api/constancias/public/")
                || ruta.startsWith("/verificar")
                || ruta.equals("/error")
                || ruta.equals("/")
                || ruta.equals("/index.html")
                || ruta.equals("/login")
                || ruta.equals("/cambiar-password")
                || ruta.equals("/cambiar-password-obligatorio")
                || ruta.startsWith("/recuperar-password")
                || ruta.startsWith("/assets/")
                || ruta.startsWith("/resources/")
                || esEstatico(ruta);
    }

    private static boolean esEstatico(String ruta) {
        return ruta.endsWith(".js")
                || ruta.endsWith(".css")
                || ruta.endsWith(".svg")
                || ruta.endsWith(".ico")
                || ruta.endsWith(".png")
                || ruta.endsWith(".webp")
                || ruta.endsWith(".woff2")
                || ruta.endsWith(".map");
    }

    private static String uri(HttpServletRequest request) {
        return request.getRequestURI().substring(request.getContextPath().length());
    }
}
