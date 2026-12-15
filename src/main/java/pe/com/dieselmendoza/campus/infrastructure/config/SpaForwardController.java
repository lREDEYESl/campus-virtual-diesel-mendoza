package pe.com.dieselmendoza.campus.infrastructure.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Entrega el index de la SPA React para cualquier ruta del cliente.
 * No intercepta {@code /api/**} ni archivos con extensión (.js, .css, .png, .svg…),
 * de modo que la navegación directa y la recarga (F5) no devuelven 404.
 */
@Controller
public class SpaForwardController {

    private static final String SEGMENTO = "{s:^(?!api$|assets$|uploads$)[^\\.]*}";

    @GetMapping({
            "/" + SEGMENTO,
            "/" + SEGMENTO + "/{b:[^\\.]*}",
            "/" + SEGMENTO + "/{b:[^\\.]*}/{c:[^\\.]*}",
            "/" + SEGMENTO + "/{b:[^\\.]*}/{c:[^\\.]*}/{d:[^\\.]*}",
            "/" + SEGMENTO + "/{b:[^\\.]*}/{c:[^\\.]*}/{d:[^\\.]*}/{e:[^\\.]*}"
    })
    public String indice() {
        return "forward:/index.html";
    }
}
