package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.data.repository.Repository;

/**
 * Solo agregado. No declara borrado ni actualización (RN10, RNF11).
 */
public interface BitacoraAuditoriaRepository extends Repository<BitacoraAuditoria, Long> {

    BitacoraAuditoria save(BitacoraAuditoria registro);
}
