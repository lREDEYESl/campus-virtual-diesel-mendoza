package pe.com.dieselmendoza.campus.infrastructure.adapter.in.web;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import pe.com.dieselmendoza.campus.domain.port.out.OrigenPeticionPort;

/**
 * Dirección IP de la petición HTTP en curso, para dejarla en la bitácora.
 */
@Component
public class OrigenPeticionAdapter implements OrigenPeticionPort {

    @Override
    public String ipActual() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes atributos) {
            HttpServletRequest peticion = atributos.getRequest();
            return peticion.getRemoteAddr();
        }
        return null;
    }
}
