package pe.com.dieselmendoza.campus.infrastructure.adapter.out.mail;

import jakarta.mail.internet.InternetAddress;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;
import pe.com.dieselmendoza.campus.domain.port.out.CorreoRecuperacionPort;
import pe.com.dieselmendoza.campus.infrastructure.config.CorreoProperties;

import java.nio.charset.StandardCharsets;

@Component
public class CorreoRecuperacionAdapter implements CorreoRecuperacionPort {

    private final JavaMailSender mailSender;
    private final CorreoProperties propiedades;

    public CorreoRecuperacionAdapter(JavaMailSender mailSender, CorreoProperties propiedades) {
        this.mailSender = mailSender;
        this.propiedades = propiedades;
    }

    @Override
    public void enviarEnlace(String destino, String enlace, String tokenPlano) {
        try {
            var mensaje = mailSender.createMimeMessage();
            var helper = new MimeMessageHelper(mensaje, false, StandardCharsets.UTF_8.name());
            helper.setFrom(new InternetAddress(propiedades.getDesde(), propiedades.getNombre(), StandardCharsets.UTF_8.name()));
            helper.setTo(destino);
            helper.setSubject("Enlace seguro para restablecer tu contraseña");
            helper.setText("""
                    Campus Virtual Laboratorio Diesel Mendoza

                    Recibimos una solicitud para restablecer la contraseña de banco de trabajo.
                    El enlace es de un solo uso y vence en 60 minutos.

                    Enlace: %s
                    Código: %s

                    Si no solicitaste este cambio, ignora este mensaje. La cuenta no se modifica.
                    """.formatted(enlace, tokenPlano));
            mailSender.send(mensaje);
        } catch (Exception ex) {
            throw new IllegalStateException("No se pudo emitir el correo de recuperación.", ex);
        }
    }
}
