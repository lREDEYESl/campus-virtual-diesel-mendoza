export { api, EVENTO_SESION_EXPIRADA } from './client'

export function inscribirIndividual(cursoId, usuarioIds) {
  return api(`/api/admin/cursos/${cursoId}/inscripciones/individual`, {
    method: 'POST',
    body: { usuarioIds },
  })
}

export function inscribirPorRol(cursoId, rol) {
  return api(`/api/admin/cursos/${cursoId}/inscripciones/por-rol`, {
    method: 'POST',
    body: { rol },
  })
}
