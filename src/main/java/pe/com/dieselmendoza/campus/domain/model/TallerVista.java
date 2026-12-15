package pe.com.dieselmendoza.campus.domain.model;

import java.util.List;

public record TallerVista(
        List<CursoResumen> cursos,
        EditorCurso editor,
        boolean formularioNuevo,
        List<CompetenciaChip> competencias,
        List<PersonaInscribible> personas) {
    public List<CursoResumen> getCursos() { return cursos; }
    public EditorCurso getEditor() { return editor; }
    public boolean isFormularioNuevo() { return formularioNuevo; }
    public List<CompetenciaChip> getCompetencias() { return competencias; }
    public List<PersonaInscribible> getPersonas() { return personas; }
}
