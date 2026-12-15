import {
  BookOpen, ClipboardCheck, FileBadge2, FolderKanban, GraduationCap, LayoutDashboard,
  LibraryBig, ScrollText, ShieldCheck, Users, BarChart3,
} from 'lucide-react'

const ADMIN = [
  { to: '/admin', label: 'Panel general', icono: LayoutDashboard, fin: true },
  { to: '/admin/usuarios', label: 'Usuarios y roles', icono: Users },
  { to: '/admin/cursos', label: 'Cursos (solo lectura)', icono: FolderKanban },
  { to: '/biblioteca', label: 'Biblioteca técnica', icono: LibraryBig },
  { to: '/admin/constancias', label: 'Constancias', icono: FileBadge2 },
  { to: '/admin/reportes', label: 'Competencias y reportes', icono: BarChart3 },
  { to: '/admin/auditoria', label: 'Auditoría y trazabilidad', icono: ShieldCheck },
]

const INSTRUCTOR = [
  { to: '/instructor', label: 'Panel del instructor', icono: LayoutDashboard, fin: true },
  { to: '/instructor/cursos', label: 'Mis cursos', icono: FolderKanban },
  { to: '/biblioteca', label: 'Biblioteca técnica', icono: LibraryBig },
  { to: '/instructor/calificaciones', label: 'Bandeja de calificación', icono: ClipboardCheck },
  { to: '/instructor/progreso', label: 'Progreso de alumnos', icono: GraduationCap },
]

const TECNICO = [
  { to: '/dashboard', label: 'Mi inicio', icono: LayoutDashboard, fin: true },
  { to: '/cursos', label: 'Mis cursos', icono: BookOpen },
  { to: '/biblioteca', label: 'Biblioteca técnica', icono: LibraryBig },
  { to: '/certificados', label: 'Certificados', icono: ScrollText },
]

const RECEPCION = [
  { to: '/dashboard', label: 'Mi inicio', icono: LayoutDashboard, fin: true },
  { to: '/cursos', label: 'Mis cursos', icono: BookOpen },
  { to: '/biblioteca', label: 'Biblioteca técnica', icono: LibraryBig },
  { to: '/certificados', label: 'Certificados', icono: ScrollText },
]

const NAVEGACION = {
  ROLE_ADMIN: ADMIN,
  ROLE_INSTRUCTOR: INSTRUCTOR,
  ROLE_TECNICO: TECNICO,
  ROLE_RECEPCIONISTA: RECEPCION,
}

export function navegacionDe(rol) {
  return NAVEGACION[rol] || TECNICO
}
