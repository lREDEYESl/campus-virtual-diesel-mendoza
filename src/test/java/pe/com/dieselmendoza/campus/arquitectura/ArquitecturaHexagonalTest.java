package pe.com.dieselmendoza.campus.arquitectura;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Regla de dependencia: infraestructura → aplicación → dominio. Se verifica sobre los imports del código fuente.
 */
class ArquitecturaHexagonalTest {

    private static final Path RAIZ = Path.of("src/main/java/pe/com/dieselmendoza/campus");
    private static final Pattern IMPORT = Pattern.compile("^import (?:static )?([\\w.]+)", Pattern.MULTILINE);

    @Test
    void elDominioNoDependeDeFrameworksNiDeCapasExternas() throws IOException {
        assertThat(violaciones("domain", List.of(
                "org.springframework", "jakarta.", "javax.", "com.fasterxml", "org.hibernate",
                "pe.com.dieselmendoza.campus.application", "pe.com.dieselmendoza.campus.infrastructure"))).isEmpty();
    }

    @Test
    void laAplicacionSoloConoceAlDominio() throws IOException {
        assertThat(violaciones("application", List.of(
                "jakarta.servlet", "org.springframework.web", "org.springframework.jdbc", "org.springframework.data",
                "org.springframework.security", "jakarta.persistence",
                "pe.com.dieselmendoza.campus.infrastructure"))).isEmpty();
    }

    @Test
    void losControladoresNoTocanPersistenciaDirecta() throws IOException {
        assertThat(violaciones("infrastructure/adapter/in", List.of(
                "org.springframework.jdbc", "org.springframework.data", "jakarta.persistence",
                "pe.com.dieselmendoza.campus.infrastructure.adapter.out"))).isEmpty();
    }

    private static List<String> violaciones(String paquete, List<String> prohibidos) throws IOException {
        try (Stream<Path> archivos = Files.walk(RAIZ.resolve(paquete))) {
            return archivos.filter(p -> p.toString().endsWith(".java")).flatMap(p -> {
                try {
                    Matcher m = IMPORT.matcher(Files.readString(p));
                    List<String> malos = new java.util.ArrayList<>();
                    while (m.find()) {
                        String importado = m.group(1);
                        if (prohibidos.stream().anyMatch(importado::startsWith)) {
                            malos.add(p.getFileName() + " -> " + importado);
                        }
                    }
                    return malos.stream();
                } catch (IOException ex) {
                    throw new IllegalStateException(ex);
                }
            }).toList();
        }
    }
}
