package pe.com.dieselmendoza.campus.infrastructure.config;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import pe.com.dieselmendoza.campus.infrastructure.security.CsrfCookieFilter;
import pe.com.dieselmendoza.campus.infrastructure.security.CustomAccessDeniedHandler;
import pe.com.dieselmendoza.campus.infrastructure.security.ForcePasswordChangeFilter;
import pe.com.dieselmendoza.campus.infrastructure.security.RateLimitFilter;
import pe.com.dieselmendoza.campus.infrastructure.security.SpaCsrfTokenRequestHandler;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties({SeguridadProperties.class, CorreoProperties.class, ContenidosProperties.class})
public class SecurityConfig {

    private static final String CSP = String.join("; ",
            "default-src 'self'",
            "script-src 'self'",
            "style-src 'self' 'unsafe-inline' https://fonts.googleapis.com",
            "font-src 'self' https://fonts.gstatic.com data:",
            "img-src 'self' data: blob: https://images.unsplash.com https://*.unsplash.com https://i.ytimg.com",
            "media-src 'self' blob:",
            "connect-src 'self'",
            "frame-src 'self' blob: https://www.youtube.com https://www.youtube-nocookie.com",
            "object-src 'self'",
            "base-uri 'self'",
            "form-action 'self'",
            "frame-ancestors 'self'");

    @Value("${app.base-url:http://localhost:8080}")
    private String appBaseUrl;

    @Value("${campus.cors.origenes:http://localhost:5173,http://localhost:8080}")
    private List<String> origenesExtra;

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            CustomAccessDeniedHandler accesoDenegado,
            SeguridadProperties seguridad) throws Exception {
        CookieCsrfTokenRepository csrfRepo = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfRepo.setCookieCustomizer(cookie -> cookie.sameSite("Lax").path("/"));
        http
                .csrf(csrf -> csrf
                        .csrfTokenRepository(csrfRepo)
                        .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
                        .ignoringRequestMatchers("/api/auth/login"))
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .securityContext(sc -> sc.requireExplicitSave(false))
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        .sessionFixation(fijacion -> fijacion.migrateSession()))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        .requestMatchers(request -> {
                            String metodo = request.getMethod();
                            return ("GET".equalsIgnoreCase(metodo) || "HEAD".equalsIgnoreCase(metodo))
                                    && !request.getRequestURI().startsWith("/api");
                        }).permitAll()
                        .requestMatchers("/api/auth/**").permitAll()
                        .requestMatchers("/api/public/**", "/api/constancias/public/**", "/api/certificacion/verificar/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/instructor/**").hasAuthority("ROLE_INSTRUCTOR")
                        .requestMatchers("/api/aula/archivos/**").hasAnyRole("INSTRUCTOR", "TECNICO", "RECEPCIONISTA", "ADMIN")
                        .requestMatchers("/api/aula/**").hasAnyRole("TECNICO", "RECEPCIONISTA")
                        .requestMatchers("/api/certificacion/**", "/api/constancias/**", "/api/notificaciones/**")
                                .hasAnyRole("TECNICO", "RECEPCIONISTA", "INSTRUCTOR", "ADMIN")
                        .requestMatchers("/api/dashboard/**", "/api/evaluaciones/**").authenticated()
                        .anyRequest().authenticated())
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, error) -> escribir(response, 401, "NO_AUTENTICADO", "Debes iniciar sesión."))
                        .accessDeniedHandler(accesoDenegado))
                .headers(headers -> headers
                        .contentTypeOptions(Customizer.withDefaults())
                        .frameOptions(frame -> frame.sameOrigin())
                        .referrerPolicy(ref -> ref.policy(ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
                        .permissionsPolicyHeader(permisos -> permisos.policy("camera=(), microphone=(), geolocation=()"))
                        .contentSecurityPolicy(csp -> csp.policyDirectives(CSP)))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .logout(logout -> logout.disable())
                .addFilterBefore(new RateLimitFilter(seguridad), CsrfFilter.class)
                .addFilterAfter(new CsrfCookieFilter(), CsrfFilter.class)
                .addFilterAfter(new ForcePasswordChangeFilter(), UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration configuracion) throws Exception {
        return configuracion.getAuthenticationManager();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        Set<String> origenes = new LinkedHashSet<>();
        origenes.add("https://campus-diesel-mendoza-cvcehdhbhufuevbr.canadacentral-01.azurewebsites.net");
        origenes.add("https://*.azurewebsites.net");
        origenes.add("http://localhost:*");
        origenes.add("http://127.0.0.1:*");
        origenes.add(appBaseUrl.replaceAll("/+$", ""));
        origenesExtra.stream().map(String::trim).filter(o -> !o.isEmpty()).forEach(origenes::add);
        configuration.setAllowedOriginPatterns(List.copyOf(origenes));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Content-Type", "Accept", "X-XSRF-TOKEN", "X-Requested-With"));
        configuration.setMaxAge(1800L);
        configuration.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }

    public static void escribir(HttpServletResponse response, int status, String codigo, String mensaje) throws java.io.IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write("{\"codigo\":\"" + codigo + "\",\"mensaje\":\"" + mensaje + "\"}");
    }
}
