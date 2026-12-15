package pe.com.dieselmendoza.campus.domain.model;

public final class EtiquetaRol {

    private EtiquetaRol() {
    }

    public static String de(String codigo) {
        return switch (codigo) {
            case "ROLE_ADMIN" -> "Administrador";
            case "ROLE_INSTRUCTOR" -> "Instructor";
            case "ROLE_TECNICO" -> "Técnico Mecánico";
            case "ROLE_RECEPCIONISTA" -> "Recepción y Atención";
            default -> codigo;
        };
    }

    public static String saludo(String codigo) {
        return switch (codigo) {
            case "ROLE_ADMIN" -> "Administrador";
            case "ROLE_INSTRUCTOR" -> "Instructor";
            case "ROLE_TECNICO" -> "Técnico";
            case "ROLE_RECEPCIONISTA" -> "Recepcionista";
            default -> "Técnico";
        };
    }
}
