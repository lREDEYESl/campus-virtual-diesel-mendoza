package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import pe.com.dieselmendoza.campus.domain.model.RelojCampus;
import pe.com.dieselmendoza.campus.domain.model.TokenEmitido;
import pe.com.dieselmendoza.campus.domain.port.out.TokenRecuperacionPort;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
@Transactional
public class TokenRecuperacionJpa implements TokenRecuperacionPort {

    private final TokenRecuperacionRepository tokens;
    private final UsuarioRepository usuarios;

    public TokenRecuperacionJpa(TokenRecuperacionRepository tokens, UsuarioRepository usuarios) {
        this.tokens = tokens;
        this.usuarios = usuarios;
    }

    @Override
    public void invalidarPendientes(Long usuarioId) {
        LocalDateTime ahora = RelojCampus.ahora();
        tokens.findByUsuarioIdAndUsadoEnIsNull(usuarioId).forEach(token -> token.marcarUsado(ahora));
    }

    @Override
    public void guardar(Long usuarioId, String hashToken, LocalDateTime expiraEn) {
        LocalDateTime creado = RelojCampus.ahora();
        LocalDateTime vence = expiraEn.isAfter(creado) ? expiraEn : creado.plusMinutes(60);
        tokens.save(new TokenRecuperacion(usuarioId, hashToken, creado, vence));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<TokenEmitido> buscarVigente(String hashToken) {
        return tokens.findByHashToken(hashToken)
                .filter(token -> token.vigente(RelojCampus.ahora()))
                .flatMap(token -> usuarios.findById(token.getUsuarioId())
                        .map(usuario -> new TokenEmitido(token.getId(), usuario.getId(), usuario.getCorreo())));
    }

    @Override
    public void marcarUsado(Long tokenId) {
        tokens.findById(tokenId).ifPresent(token -> token.marcarUsado(RelojCampus.ahora()));
    }
}
