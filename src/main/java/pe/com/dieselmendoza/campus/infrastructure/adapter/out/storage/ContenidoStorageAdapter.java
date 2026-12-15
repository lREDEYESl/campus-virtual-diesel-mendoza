package pe.com.dieselmendoza.campus.infrastructure.adapter.out.storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import pe.com.dieselmendoza.campus.domain.exception.ReglaNegocioException;
import pe.com.dieselmendoza.campus.domain.model.ArchivoGuardado;
import pe.com.dieselmendoza.campus.domain.model.ArchivoSubido;
import pe.com.dieselmendoza.campus.domain.port.out.AlmacenArchivosPort;
import pe.com.dieselmendoza.campus.infrastructure.config.ContenidosProperties;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.zip.ZipFile;

@Service
public class ContenidoStorageAdapter implements AlmacenArchivosPort {

    private static final Logger LOG = LoggerFactory.getLogger(ContenidoStorageAdapter.class);
    private static final long TAMANO_MAXIMO = 100L * 1024 * 1024;
    private static final Map<String, Set<String>> TIPOS_POR_EXTENSION = Map.of(
            "pdf", Set.of("application/pdf"),
            "png", Set.of("image/png"),
            "jpg", Set.of("image/jpeg"),
            "jpeg", Set.of("image/jpeg"),
            "webp", Set.of("image/webp"),
            "mp4", Set.of("video/mp4"),
            "docx", Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            "pptx", Set.of("application/vnd.openxmlformats-officedocument.presentationml.presentation"));

    private final Path directorio;

    public ContenidoStorageAdapter(ContenidosProperties propiedades) {
        this.directorio = Path.of(propiedades.getDirectorio()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.directorio);
        } catch (IOException ex) {
            LOG.warn("No se pudo crear el directorio de subidas {}: {}", this.directorio, ex.getMessage());
        }
    }

    @Override
    public ArchivoGuardado guardar(ArchivoSubido archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ReglaNegocioException("Selecciona un archivo para el contenido.");
        }
        if (archivo.getSize() > TAMANO_MAXIMO) {
            throw new ReglaNegocioException("El archivo supera el tamaño permitido (100 MB).");
        }
        String extension = extensionPermitida(archivo.getOriginalFilename());
        validarTipoDeclarado(extension, archivo.getContentType());
        String nombre = UUID.randomUUID() + "." + extension;
        Path destino = null;
        try {
            Files.createDirectories(directorio);
            destino = directorio.resolve(nombre).normalize();
            if (!destino.startsWith(directorio)) {
                throw new ReglaNegocioException("No se pudo guardar el archivo.");
            }
            try (InputStream entrada = archivo.getInputStream()) {
                Files.copy(entrada, destino);
            }
            if (!contenidoCoincide(destino, extension)) {
                Files.deleteIfExists(destino);
                throw new ReglaNegocioException("El contenido del archivo no coincide con su formato.");
            }
            return new ArchivoGuardado(destino.toString(), archivo.getSize());
        } catch (IOException ex) {
            LOG.warn("No se pudo guardar un archivo subido: {}", ex.getMessage());
            borrarSilencioso(destino);
            throw new ReglaNegocioException("No se pudo guardar el archivo en el taller.");
        }
    }

    @Override
    public Path resolver(String ruta) {
        if (ruta == null || ruta.isBlank()) {
            return null;
        }
        Path archivo = Path.of(ruta).normalize();
        if (!archivo.isAbsolute()) {
            archivo = directorio.resolve(archivo).normalize();
        }
        if (!archivo.startsWith(directorio) || !Files.isRegularFile(archivo)) {
            return null;
        }
        return archivo;
    }

    private static String extensionPermitida(String nombre) {
        if (nombre == null) {
            throw new ReglaNegocioException("Tipo de archivo no permitido. Usa PDF, PNG, JPG, WEBP, MP4, DOCX o PPTX.");
        }
        int punto = nombre.lastIndexOf('.');
        String ext = punto < 0 ? "" : nombre.substring(punto + 1).toLowerCase(Locale.ROOT);
        if (!TIPOS_POR_EXTENSION.containsKey(ext)) {
            throw new ReglaNegocioException("Tipo de archivo no permitido. Usa PDF, PNG, JPG, WEBP, MP4, DOCX o PPTX.");
        }
        return ext;
    }

    private static void validarTipoDeclarado(String extension, String declarado) {
        if (declarado == null || declarado.isBlank()) {
            return;
        }
        String tipo = declarado.toLowerCase(Locale.ROOT).split(";")[0].trim();
        if ("application/octet-stream".equals(tipo)) {
            return;
        }
        if (!TIPOS_POR_EXTENSION.get(extension).contains(tipo)) {
            throw new ReglaNegocioException("El tipo del archivo no coincide con su extensión.");
        }
    }

    private static boolean contenidoCoincide(Path archivo, String extension) throws IOException {
        byte[] cabecera = new byte[16];
        int leidos;
        try (InputStream entrada = Files.newInputStream(archivo)) {
            leidos = entrada.readNBytes(cabecera, 0, cabecera.length);
        }
        if (leidos < 8) {
            return false;
        }
        return switch (extension) {
            case "pdf" -> empieza(cabecera, '%', 'P', 'D', 'F', '-');
            case "png" -> empieza(cabecera, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
            case "jpg", "jpeg" -> empieza(cabecera, 0xFF, 0xD8, 0xFF);
            case "webp" -> empieza(cabecera, 'R', 'I', 'F', 'F') && cabecera[8] == 'W' && cabecera[9] == 'E'
                    && cabecera[10] == 'B' && cabecera[11] == 'P';
            case "mp4" -> cabecera[4] == 'f' && cabecera[5] == 't' && cabecera[6] == 'y' && cabecera[7] == 'p';
            case "docx" -> empieza(cabecera, 'P', 'K', 3, 4) && zipContiene(archivo, "word/");
            case "pptx" -> empieza(cabecera, 'P', 'K', 3, 4) && zipContiene(archivo, "ppt/");
            default -> false;
        };
    }

    private static boolean empieza(byte[] cabecera, int... esperado) {
        for (int i = 0; i < esperado.length; i++) {
            if ((cabecera[i] & 0xFF) != esperado[i]) {
                return false;
            }
        }
        return true;
    }

    private static boolean zipContiene(Path archivo, String prefijo) {
        try (ZipFile zip = new ZipFile(archivo.toFile())) {
            return zip.stream().anyMatch(entrada -> entrada.getName().startsWith(prefijo));
        } catch (IOException ex) {
            return false;
        }
    }

    private static void borrarSilencioso(Path destino) {
        if (destino == null) {
            return;
        }
        try {
            Files.deleteIfExists(destino);
        } catch (IOException ignorado) {
            LOG.debug("No se pudo limpiar el archivo parcial: {}", ignorado.getMessage());
        }
    }
}
