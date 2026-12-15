package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import pe.com.dieselmendoza.campus.domain.model.BitacoraFiltro;
import pe.com.dieselmendoza.campus.domain.model.BitacoraListado;
import pe.com.dieselmendoza.campus.domain.model.TipoEventoAuditoria;
import pe.com.dieselmendoza.campus.domain.port.in.ConsultaAuditoriaUseCase;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
public class AuditoriaRestController {

    private final ConsultaAuditoriaUseCase bitacora;

    public AuditoriaRestController(ConsultaAuditoriaUseCase bitacora) {
        this.bitacora = bitacora;
    }

    /**
     * Bitácora de auditoría, más reciente primero. Solo ROLE_ADMIN (ver SecurityConfig).
     */
    @GetMapping("/api/admin/auditoria")
    public Map<String, Object> auditoria(
            @RequestParam(required = false) String tipoEvento,
            @RequestParam(required = false) String entidadAfectada,
            @RequestParam(required = false) String severidad,
            @RequestParam(required = false, name = "q") String busqueda,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false, defaultValue = "300") int limite,
            @RequestParam(required = false, defaultValue = "14") int dias) {
        BitacoraListado listado = bitacora.buscar(new BitacoraFiltro(
                tipoEvento, entidadAfectada, severidad, busqueda, desde, hasta, limite));
        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("eventos", listado.eventos());
        cuerpo.put("total", listado.total());
        cuerpo.put("tipos", bitacora.tipos());
        cuerpo.put("entidades", Arrays.stream(TipoEventoAuditoria.Entidad.values()).map(Enum::name).toList());
        cuerpo.put("severidades", Arrays.stream(TipoEventoAuditoria.Severidad.values()).map(Enum::name).toList());
        cuerpo.put("resumen", bitacora.resumen(dias));
        return cuerpo;
    }
}
