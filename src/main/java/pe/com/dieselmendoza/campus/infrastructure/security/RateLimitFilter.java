package pe.com.dieselmendoza.campus.infrastructure.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import pe.com.dieselmendoza.campus.infrastructure.config.SeguridadProperties;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Límite de peticiones por IP y por minuto sobre los endpoints expuestos sin sesión
 * ({@code /api/auth/**} y la verificación pública de certificados). Responde 429.
 */
public final class RateLimitFilter extends OncePerRequestFilter {

    private static final long VENTANA_MS = 60_000L;
    private static final int LIMITE_MAPA = 20_000;

    private final SeguridadProperties propiedades;
    private final Map<String, Ventana> ventanas = new ConcurrentHashMap<>();

    public RateLimitFilter(SeguridadProperties propiedades) {
        this.propiedades = propiedades;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String grupo = grupoDe(request);
        if (grupo == null) {
            chain.doFilter(request, response);
            return;
        }
        long ahora = System.currentTimeMillis();
        if (ventanas.size() > LIMITE_MAPA) {
            ventanas.values().removeIf(v -> ahora - v.inicio > VENTANA_MS);
        }
        String clave = grupo + "|" + request.getRemoteAddr();
        Ventana ventana = ventanas.compute(clave, (k, actual) ->
                actual == null || ahora - actual.inicio > VENTANA_MS ? new Ventana(ahora) : actual);
        if (ventana.cuenta.incrementAndGet() > limiteDe(grupo)) {
            long espera = Math.max(1, (VENTANA_MS - (ahora - ventana.inicio)) / 1000);
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(espera));
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"codigo\":\"DEMASIADAS_SOLICITUDES\",\"mensaje\":\"Demasiados intentos. Espera un minuto e inténtalo de nuevo.\"}");
            return;
        }
        chain.doFilter(request, response);
    }

    private static String grupoDe(HttpServletRequest request) {
        String ruta = request.getRequestURI();
        boolean lectura = "GET".equalsIgnoreCase(request.getMethod()) || "HEAD".equalsIgnoreCase(request.getMethod());
        if (ruta.startsWith("/api/auth/")) {
            return lectura ? "auth-lectura" : "auth";
        }
        if (ruta.startsWith("/api/public/verificar") || ruta.startsWith("/api/constancias/public/")
                || ruta.startsWith("/api/certificacion/verificar")) {
            return "publico";
        }
        return null;
    }

    private int limiteDe(String grupo) {
        return switch (grupo) {
            case "auth" -> propiedades.getLimiteAuthPorMinuto();
            case "auth-lectura" -> propiedades.getLimiteAuthPorMinuto() * 15;
            default -> propiedades.getLimitePublicoPorMinuto();
        };
    }

    private static final class Ventana {
        private final long inicio;
        private final AtomicInteger cuenta = new AtomicInteger();

        private Ventana(long inicio) {
            this.inicio = inicio;
        }
    }
}
