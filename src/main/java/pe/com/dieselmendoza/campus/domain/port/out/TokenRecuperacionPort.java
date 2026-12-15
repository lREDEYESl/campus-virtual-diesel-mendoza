package pe.com.dieselmendoza.campus.domain.port.out;

import pe.com.dieselmendoza.campus.domain.model.TokenEmitido;

import java.time.LocalDateTime;
import java.util.Optional;

public interface TokenRecuperacionPort {

    void invalidarPendientes(Long usuarioId);

    void guardar(Long usuarioId, String hashToken, LocalDateTime expiraEn);

    Optional<TokenEmitido> buscarVigente(String hashToken);

    void marcarUsado(Long tokenId);
}
