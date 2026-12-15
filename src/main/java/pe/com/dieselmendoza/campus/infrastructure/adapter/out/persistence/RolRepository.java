package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.data.repository.Repository;

import java.util.Optional;

public interface RolRepository extends Repository<Rol, Long> {

    Optional<Rol> findByCodigo(String codigo);
}
