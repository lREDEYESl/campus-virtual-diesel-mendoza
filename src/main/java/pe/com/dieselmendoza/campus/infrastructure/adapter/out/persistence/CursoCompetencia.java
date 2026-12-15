package pe.com.dieselmendoza.campus.infrastructure.adapter.out.persistence;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;

import java.io.Serializable;
import java.util.Objects;

@Entity
@Table(name = "cursos_competencias")
@IdClass(CursoCompetencia.Clave.class)
public class CursoCompetencia {

    @Id
    @Column(name = "curso_id")
    private Long cursoId;

    @Id
    @Column(name = "competencia_id")
    private Long competenciaId;

    protected CursoCompetencia() {
    }

    public static class Clave implements Serializable {
        private Long cursoId;
        private Long competenciaId;

        public Clave() {
        }

        @Override
        public boolean equals(Object otro) {
            if (this == otro) {
                return true;
            }
            if (!(otro instanceof Clave clave)) {
                return false;
            }
            return Objects.equals(cursoId, clave.cursoId) && Objects.equals(competenciaId, clave.competenciaId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(cursoId, competenciaId);
        }
    }
}
