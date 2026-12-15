package pe.com.dieselmendoza.campus.domain.model;

import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * RN01 y RN02: el alta la hace el administrador, el correo es del taller
 * y la cuenta recibe uno o más roles.
 */
public final class AltaColaborador {

    public static final List<String> PUESTOS = List.of(
            "Banco de Inyectores",
            "Bombas de Inyección",
            "Diagnóstico Electrónico",
            "Recepción y Atención al Cliente",
            "Jefatura / Administración");

    public static final List<String> ROLES = List.of(
            "ROLE_ADMIN",
            "ROLE_INSTRUCTOR",
            "ROLE_TECNICO",
            "ROLE_RECEPCIONISTA");

    private AltaColaborador() {
    }

    public static String nombre(String valor) {
        String nombre = valor == null ? "" : valor.trim();
        if (nombre.length() < 3 || nombre.length() > 120) {
            throw new ReglaNegocioException("Indica el nombre y apellidos del colaborador.");
        }
        return nombre;
    }

    public static String documento(String valor) {
        String documento = valor == null ? "" : valor.trim().toUpperCase(Locale.ROOT);
        if (!documento.matches("[A-Z0-9]{8,12}")) {
            throw new ReglaNegocioException("El documento debe tener entre 8 y 12 caracteres.");
        }
        return documento;
    }

    public static String correo(String valor) {
        String correo = valor == null ? "" : valor.trim().toLowerCase(Locale.ROOT);
        if (!correo.matches("[a-z0-9._+-]+@dieselmendoza\\.pe")) {
            throw new ReglaNegocioException("El correo debe pertenecer al dominio @dieselmendoza.pe.");
        }
        return correo;
    }

    public static String puesto(String valor) {
        String puesto = valor == null ? "" : valor.trim();
        if (!PUESTOS.contains(puesto)) {
            throw new ReglaNegocioException("Selecciona un puesto del taller.");
        }
        return puesto;
    }

    public static List<String> roles(List<String> valor) {
        if (valor == null || valor.isEmpty()) {
            throw new ReglaNegocioException("Asigna al menos un rol de la matriz.");
        }
        Set<String> unicos = new LinkedHashSet<>();
        for (String codigo : valor) {
            if (codigo == null || !ROLES.contains(codigo)) {
                throw new ReglaNegocioException("Hay un rol que no pertenece a la matriz del taller.");
            }
            unicos.add(codigo);
        }
        return new ArrayList<>(unicos);
    }
}
