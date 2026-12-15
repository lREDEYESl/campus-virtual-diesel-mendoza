import { useEffect } from 'react'
import { NavLink, Link } from 'react-router-dom'
import { motion, AnimatePresence } from 'framer-motion'
import { ChevronsLeft, ChevronsRight, LogOut, X } from 'lucide-react'
import { cn } from '../../lib/cn'
import { navegacionDe } from '../../constants/navigation'
import { ROLES } from '../../constants/roles'
import Avatar from '../ui/Avatar'
import { IconoCompacto } from '../ui/Logo'
import { useMotion } from '../../hooks/useReducedMotion'

function Marca({ compacto }) {
  return (
    <Link to="/" className={cn('flex min-w-0 items-center overflow-hidden', compacto ? 'justify-center' : 'gap-3')} aria-label="Campus Virtual Diesel Mendoza">
      <IconoCompacto className="h-9 w-9" />
      {!compacto && (
        <span className="min-w-0">
          <span className="block truncate text-sm font-bold leading-tight text-white">Diesel Mendoza</span>
          <span className="mt-0.5 block truncate text-[11px] font-medium text-slate-400">Campus Virtual · Huancayo</span>
        </span>
      )}
    </Link>
  )
}

function Enlaces({ rol, compacto, alNavegar }) {
  return (
    <nav className="mt-2 w-full flex-1 space-y-1" aria-label="Navegación principal">
      {navegacionDe(rol).map((item) => (
        <NavLink
          key={item.to} to={item.to} end={item.fin} onClick={alNavegar} title={compacto ? item.label : undefined}
          className={({ isActive }) => cn(
            'relative flex items-center text-sm font-semibold transition-colors',
            compacto ? 'mx-auto h-11 w-11 justify-center px-0' : 'gap-3 rounded-xl px-4 py-2.5',
            isActive ? 'text-white' : 'text-slate-400 hover:bg-white/5 hover:text-white',
            isActive && !compacto && 'rounded-xl',
            isActive && compacto && 'rounded-xl',
          )}
        >
          {({ isActive }) => (
            <>
              {isActive && !compacto && <motion.span layoutId="nav-activo" className="absolute inset-0 rounded-xl bg-white/10 ring-1 ring-white/10" transition={{ duration: 0.2 }} />}
              {isActive && compacto && <span className="absolute inset-0 rounded-xl bg-white/10 ring-1 ring-white/10" aria-hidden />}
              {isActive && <span className="absolute left-0 top-1/2 h-6 w-1 -translate-y-1/2 rounded-r-full bg-accent" aria-hidden />}
              <item.icono className={cn('relative h-[18px] w-[18px] shrink-0', isActive && 'text-sky-300')} aria-hidden />
              {!compacto && <span className="relative truncate">{item.label}</span>}
            </>
          )}
        </NavLink>
      ))}
    </nav>
  )
}

function Perfil({ usuario, rol, compacto, alSalir }) {
  return (
    <div className={cn('mt-auto shrink-0 border-t border-white/10 pb-3 pt-3', compacto ? 'w-full px-0' : 'px-4')}>
      <div className={cn('flex items-center', compacto ? 'mx-auto h-11 w-11 justify-center' : 'gap-3 rounded-xl bg-white/5 p-2.5')}>
        <Avatar nombre={usuario?.nombreCompleto} tamano="sm" />
        {!compacto && (
          <div className="min-w-0 flex-1">
            <p className="truncate text-sm font-bold text-white">{usuario?.nombreCompleto}</p>
            <p className="truncate text-[11px] text-slate-400">{ROLES[rol]?.corto}</p>
          </div>
        )}
        {!compacto && (
          <button type="button" onClick={alSalir} aria-label="Cerrar sesión" title="Cerrar sesión" className="rounded-lg p-2 text-slate-400 transition hover:bg-white/10 hover:text-white">
            <LogOut className="h-4 w-4" />
          </button>
        )}
      </div>
      {compacto && (
        <button type="button" onClick={alSalir} aria-label="Cerrar sesión" className="mx-auto mt-1 flex h-11 w-11 items-center justify-center rounded-xl text-slate-400 hover:bg-white/10 hover:text-white">
          <LogOut className="h-4 w-4" />
        </button>
      )}
    </div>
  )
}

function Cuerpo({ usuario, rol, compacto, alColapsar, alNavegar, alSalir, alCerrar }) {
  return (
    <>
      <div className={cn('flex h-16 w-full shrink-0 items-center', compacto ? 'justify-center px-0' : 'justify-between px-4')}>
        <Marca compacto={compacto} />
        {alCerrar && (
          <button type="button" onClick={alCerrar} aria-label="Cerrar menú" className="rounded-lg p-2 text-slate-400 hover:bg-white/10"><X className="h-5 w-5" /></button>
        )}
      </div>
      <Enlaces rol={rol} compacto={compacto} alNavegar={alNavegar} />
      {alColapsar && (
        <button
          type="button" onClick={alColapsar} aria-label={compacto ? 'Expandir menú' : 'Contraer menú'}
          className={cn(
            'mb-2 mt-auto flex h-11 items-center justify-center rounded-xl text-xs font-semibold text-slate-500 transition hover:bg-white/5 hover:text-white',
            compacto ? 'mx-auto w-11 px-0' : 'mx-4 mt-2 gap-2',
          )}
        >
          {compacto ? <ChevronsRight className="h-4 w-4" /> : <><ChevronsLeft className="h-4 w-4" /> Contraer</>}
        </button>
      )}
      <Perfil usuario={usuario} rol={rol} compacto={compacto} alSalir={alSalir} />
    </>
  )
}

export default function Sidebar({ usuario, rol, colapsado, alColapsar, movilAbierto, alCerrarMovil, alSalir }) {
  const { duracion } = useMotion()

  useEffect(() => {
    if (!movilAbierto) return undefined
    const cerrar = (evento) => { if (evento.key === 'Escape') alCerrarMovil() }
    window.addEventListener('keydown', cerrar)
    return () => window.removeEventListener('keydown', cerrar)
  }, [movilAbierto, alCerrarMovil])

  return (
    <>
      <aside className={cn(
        'hidden h-screen shrink-0 flex-col justify-between overflow-y-auto overflow-x-hidden bg-ink transition-[width] duration-200 lg:flex lg:flex-col',
        colapsado ? 'w-[72px]' : 'w-64',
      )}>
        <Cuerpo usuario={usuario} rol={rol} compacto={colapsado} alColapsar={alColapsar} alSalir={alSalir} />
      </aside>

      <AnimatePresence>
        {movilAbierto && (
          <div className="lg:hidden">
            <motion.button
              type="button" aria-label="Cerrar menú" className="fixed inset-0 z-40 bg-ink/60"
              initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: duracion }}
              onClick={alCerrarMovil}
            />
            <motion.aside
              initial={{ x: -288 }} animate={{ x: 0 }} exit={{ x: -288 }} transition={{ duration: duracion, ease: 'easeOut' }}
              className="fixed inset-y-0 left-0 z-50 flex w-64 flex-col overflow-y-auto bg-ink" role="dialog" aria-modal="true" aria-label="Menú"
            >
              <Cuerpo usuario={usuario} rol={rol} alNavegar={alCerrarMovil} alSalir={alSalir} alCerrar={alCerrarMovil} />
            </motion.aside>
          </div>
        )}
      </AnimatePresence>
    </>
  )
}
