package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.data.repository.Repository;

import java.util.Optional;

public interface CredencialRepository extends Repository<Credencial, Long> {

    Credencial save(Credencial credencial);

    Optional<Credencial> findByUsuarioId(Long usuarioId);
}
