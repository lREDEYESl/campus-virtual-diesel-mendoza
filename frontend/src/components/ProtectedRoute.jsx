import { Navigate, Outlet, useLocation } from 'react-router-dom'
import { useAuth } from '../context/AuthContext'
import { destinoDe, tieneRol } from '../constants/roles'
import { Skeleton } from './ui/Skeleton'

export function PantallaCarga() {
  return (
    <div className="flex min-h-screen items-center justify-center bg-canvas" role="status" aria-label="Cargando sesión">
      <div className="w-72 space-y-3">
        <Skeleton className="mx-auto h-12 w-12 rounded-2xl" />
        <Skeleton className="h-4 w-full" />
        <Skeleton className="h-4 w-2/3" />
      </div>
    </div>
  )
}

/** Exige sesión y, opcionalmente, alguno de los roles indicados. */
export default function ProtectedRoute({ roles }) {
  const { usuario, listo } = useAuth()
  const ubicacion = useLocation()
  if (!listo) return <PantallaCarga />
  if (!usuario) return <Navigate to="/login" replace state={{ desde: ubicacion.pathname }} />
  const enCambio = ubicacion.pathname.startsWith('/cambiar-password')
  if (usuario.cambioObligatorio && !enCambio) return <Navigate to="/cambiar-password-obligatorio" replace />
  if (roles && !roles.some((rol) => tieneRol(usuario, rol))) {
    return <Navigate to={destinoDe({ ...usuario, cambioObligatorio: false })} replace />
  }
  return <Outlet />
}
