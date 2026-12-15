package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import pe.com.dieselmendoza.campus.domain.model.TipoContenido;

import java.time.LocalDateTime;

@Entity
@Table(name = "contenidos")
public class Contenido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "leccion_id")
    private Long leccionId;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoContenido tipo;

    @Column(nullable = false, length = 20)
    private String estado = "BORRADOR";

    @Column(name = "descripcion_recurso", length = 2000)
    private String descripcionRecurso;

    @Column(nullable = false, length = 2000)
    private String descripcion;

    @Column(name = "nombre_archivo_original", length = 255)
    private String nombreArchivoOriginal;

    @Column(name = "mime_type", length = 120)
    private String mimeType;

    @Column(name = "tamanio_bytes")
    private Long tamanoBytes;

    @Column(name = "url_archivo", length = 500)
    private String urlArchivo;

    @Column(name = "ruta_archivo", length = 500)
    private String rutaArchivo;

    @Column(name = "enlace_externo", length = 600)
    private String enlaceExterno;

    @Column(name = "palabras_clave", nullable = false, length = 500)
    private String palabrasClave;

    @Column(name = "orden", nullable = false)
    private int orden;

    @Column(name = "creado_en")
    private LocalDateTime creadoEn;

    @Column(name = "actualizado_en")
    private LocalDateTime actualizadoEn;

    @Column(name = "es_biblioteca_tecnica", nullable = false)
    private boolean esBibliotecaTecnica;

    @Column(name = "categoria", length = 80)
    private String categoria;

    @Column(name = "marca_referencia", length = 120)
    private String marcaReferencia;

    @Column(name = "texto_nota", columnDefinition = "TEXT")
    private String textoNota;

    @Column(name = "creado_por")
    private Long creadoPor;

    protected Contenido() {
    }
}
