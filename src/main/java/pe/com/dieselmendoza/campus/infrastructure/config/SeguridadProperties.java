package pe.com.dieselmendoza.campus.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import pe.com.dieselmendoza.campus.domain.port.out.PoliticaSeguridadPort;

@ConfigurationProperties(prefix = "campus.seguridad")
public class SeguridadProperties implements PoliticaSeguridadPort {

    private int sesionMinutos = 30;
    private int bloqueoMinutos = 15;
    private int maxIntentosFallidos = 5;
    private int recuperacionMinutos = 60;
    private int limiteAuthPorMinuto = 20;
    private int limitePublicoPorMinuto = 60;

    public int getSesionMinutos() {
        return sesionMinutos;
    }

    public void setSesionMinutos(int sesionMinutos) {
        this.sesionMinutos = sesionMinutos;
    }

    @Override
    public int getBloqueoMinutos() {
        return bloqueoMinutos;
    }

    public void setBloqueoMinutos(int bloqueoMinutos) {
        this.bloqueoMinutos = bloqueoMinutos;
    }

    @Override
    public int getMaxIntentosFallidos() {
        return maxIntentosFallidos;
    }

    public void setMaxIntentosFallidos(int maxIntentosFallidos) {
        this.maxIntentosFallidos = maxIntentosFallidos;
    }

    @Override
    public int getRecuperacionMinutos() {
        return recuperacionMinutos;
    }

    public void setRecuperacionMinutos(int recuperacionMinutos) {
        this.recuperacionMinutos = recuperacionMinutos;
    }

    public int getLimiteAuthPorMinuto() {
        return limiteAuthPorMinuto;
    }

    public void setLimiteAuthPorMinuto(int limiteAuthPorMinuto) {
        this.limiteAuthPorMinuto = limiteAuthPorMinuto;
    }

    public int getLimitePublicoPorMinuto() {
        return limitePublicoPorMinuto;
    }

    public void setLimitePublicoPorMinuto(int limitePublicoPorMinuto) {
        this.limitePublicoPorMinuto = limitePublicoPorMinuto;
    }
}
