package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

public interface TokenRecuperacionRepository extends Repository<TokenRecuperacion, Long> {

    TokenRecuperacion save(TokenRecuperacion token);

    Optional<TokenRecuperacion> findById(Long id);

    Optional<TokenRecuperacion> findByHashToken(String hashToken);

    List<TokenRecuperacion> findByUsuarioIdAndUsadoEnIsNull(Long usuarioId);
}
