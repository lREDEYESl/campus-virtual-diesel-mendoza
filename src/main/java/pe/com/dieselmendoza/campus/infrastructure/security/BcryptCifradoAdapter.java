package pe.com.dieselmendoza.campus.infrastructure.security;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pe.com.dieselmendoza.campus.domain.port.out.CifradoPasswordPort;

@Component
public class BcryptCifradoAdapter implements CifradoPasswordPort {

    private final PasswordEncoder encoder;

    public BcryptCifradoAdapter(PasswordEncoder encoder) {
        this.encoder = encoder;
    }

    @Override
    public String cifrar(String plano) {
        return encoder.encode(plano);
    }

    @Override
    public boolean coincide(String plano, String hash) {
        return plano != null && hash != null && encoder.matches(plano, hash);
    }
}
