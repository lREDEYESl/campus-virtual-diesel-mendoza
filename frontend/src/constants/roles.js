export const ROLES = {
  ROLE_ADMIN: {
    codigo: 'ROLE_ADMIN',
    corto: 'Administrador',
    nivel: 'Nivel 4 · Raíz',
    descripcion: 'Gestión global del taller, auditoría y reportes.',
    inicio: '/admin',
    tono: 'bg-ink text-white',
  },
  ROLE_INSTRUCTOR: {
    codigo: 'ROLE_INSTRUCTOR',
    corto: 'Instructor',
    nivel: 'Nivel 3 · Académico',
    descripcion: 'Diseño de cursos, contenidos y evaluaciones.',
    inicio: '/instructor',
    tono: 'bg-info-soft text-info-ink',
  },
  ROLE_TECNICO: {
    codigo: 'ROLE_TECNICO',
    corto: 'Técnico',
    nivel: 'Nivel 2 · Diagnóstico',
    descripcion: 'Bancos de prueba, manuales y certificación técnica.',
    inicio: '/dashboard',
    tono: 'bg-primary-soft text-primary-hover',
  },
  ROLE_RECEPCIONISTA: {
    codigo: 'ROLE_RECEPCIONISTA',
    corto: 'Recepción',
    nivel: 'Nivel 1 · Front-office',
    descripcion: 'Atención al cliente y aplicación de gestión.',
    inicio: '/dashboard',
    tono: 'bg-success-soft text-success-ink',
  },
}

export const LISTA_ROLES = Object.values(ROLES)

export function tieneRol(usuario, rol) {
  if (!usuario || !rol) return false
  const esperado = String(rol).startsWith('ROLE_') ? rol : `ROLE_${rol}`
  return (usuario.roles || []).includes(esperado) || usuario.rolPrincipal === esperado || usuario.rolDetectado === esperado
}

export function rolPrincipal(usuario) {
  return usuario?.rolPrincipal || usuario?.rolDetectado || null
}

export function destinoDe(usuario) {
  if (!usuario) return '/login'
  if (usuario.cambioObligatorio) return '/cambiar-password-obligatorio'
  return ROLES[rolPrincipal(usuario)]?.inicio || '/dashboard'
}
