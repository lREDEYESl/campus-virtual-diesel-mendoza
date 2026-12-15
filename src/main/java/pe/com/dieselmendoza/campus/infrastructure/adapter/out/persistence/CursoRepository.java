package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;

import java.util.List;
import java.util.Optional;

public interface CursoRepository extends Repository<Curso, Long> {

    Optional<Curso> findById(Long id);

    @Query("select c from Curso c where c.estado = 'PUBLICADO' order by c.codigo")
    List<Curso> publicados();
}
