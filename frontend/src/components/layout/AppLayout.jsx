import { Suspense, useEffect, useRef, useState } from 'react'
import { useLocation, useNavigate, useOutlet } from 'react-router-dom'
import { AnimatePresence } from 'framer-motion'
import { toast } from 'sonner'
import { useAuth } from '../../context/AuthContext'
import { rolPrincipal } from '../../constants/roles'
import PageTransition from '../ui/PageTransition'
import { SkeletonPage } from '../ui/Skeleton'
import Sidebar from './Sidebar'
import Topbar from './Topbar'

const CLAVE_COLAPSO = 'campus_sidebar_collapsed_v2'

export default function AppLayout() {
  const { usuario, logout } = useAuth()
  const navegar = useNavigate()
  const ubicacion = useLocation()
  const salida = useOutlet()
  const rol = rolPrincipal(usuario)
  const [colapsado, setColapsado] = useState(() => localStorage.getItem(CLAVE_COLAPSO) !== '0')
  const [movil, setMovil] = useState(false)
  const principal = useRef(null)

  useEffect(() => { setMovil(false) }, [ubicacion.pathname])
  // En escritorio el desplazamiento vive dentro de <main>; en móvil, en la ventana.
  useEffect(() => {
    principal.current?.scrollTo({ top: 0 })
    window.scrollTo({ top: 0 })
  }, [ubicacion.pathname])

  function alternar() {
    setColapsado((previo) => {
      const siguiente = !previo
      localStorage.setItem(CLAVE_COLAPSO, siguiente ? '1' : '0')
      return siguiente
    })
  }

  async function salir() {
    await logout()
    toast.success('Sesión cerrada. ¡Hasta pronto!')
    navegar('/login', { replace: true })
  }

  return (
    <div className="flex min-h-screen w-full overflow-x-clip bg-canvas lg:h-screen lg:overflow-hidden">
      <a href="#contenido" className="sr-only focus:not-sr-only focus:fixed focus:left-4 focus:top-4 focus:z-[100] focus:rounded-lg focus:bg-primary focus:px-4 focus:py-2 focus:text-white">Saltar al contenido</a>
      <Sidebar
        usuario={usuario} rol={rol} colapsado={colapsado} alColapsar={alternar}
        movilAbierto={movil} alCerrarMovil={() => setMovil(false)} alSalir={salir}
      />
      <div className="flex min-w-0 flex-1 flex-col lg:h-screen lg:overflow-hidden">
        <Topbar usuario={usuario} rol={rol} alAbrirMenu={() => setMovil(true)} alSalir={salir} />
        <main id="contenido" ref={principal} className="flex min-w-0 flex-1 flex-col overflow-y-auto lg:min-h-0">
          <div className="mx-auto w-full min-w-0 max-w-[1400px] flex-1 px-4 py-6 lg:px-8 lg:py-8">
            <AnimatePresence mode="wait" initial={false}>
              <PageTransition key={ubicacion.pathname}><Suspense fallback={<SkeletonPage />}>{salida}</Suspense></PageTransition>
            </AnimatePresence>
          </div>
          <footer className="px-4 pb-6 text-center text-xs text-ink-faint lg:px-8">Campus Virtual · Laboratorio Diesel Mendoza · Huancayo, Perú</footer>
        </main>
      </div>
    </div>
  )
}
