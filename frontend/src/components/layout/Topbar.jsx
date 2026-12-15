import { useEffect, useMemo, useRef, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { AnimatePresence, motion } from 'framer-motion'
import { Award, Bell, BookOpen, CheckCheck, ChevronDown, ClipboardList, KeyRound, LogOut, Menu, Search } from 'lucide-react'
import { api } from '../../api'
import { navegacionDe } from '../../constants/navigation'
import { ROLES } from '../../constants/roles'
import { cn } from '../../lib/cn'
import { hace } from '../../lib/format'
import Avatar from '../ui/Avatar'
import Badge from '../ui/Badge'

function useCerrarAlClicFuera(ref, alCerrar) {
  useEffect(() => {
    const manejar = (evento) => { if (ref.current && !ref.current.contains(evento.target)) alCerrar() }
    document.addEventListener('mousedown', manejar)
    return () => document.removeEventListener('mousedown', manejar)
  }, [ref, alCerrar])
}

function Buscador({ rol }) {
  const navegar = useNavigate()
  const [texto, setTexto] = useState('')
  const [abierto, setAbierto] = useState(false)
  const caja = useRef(null)
  const movil = useRef(null)
  const campo = useRef(null)
  useEffect(() => {
    const manejar = (evento) => {
      const dentro = (caja.current && caja.current.contains(evento.target)) || (movil.current && movil.current.contains(evento.target))
      if (!dentro) setAbierto(false)
    }
    document.addEventListener('mousedown', manejar)
    return () => document.removeEventListener('mousedown', manejar)
  }, [])

  useEffect(() => {
    const atajo = (evento) => {
      if (evento.key === '/' && !['INPUT', 'TEXTAREA', 'SELECT'].includes(document.activeElement?.tagName)) {
        evento.preventDefault()
        campo.current?.focus()
      }
    }
    document.addEventListener('keydown', atajo)
    return () => document.removeEventListener('keydown', atajo)
  }, [])

  const resultados = useMemo(() => {
    const items = navegacionDe(rol)
    const limpio = texto.trim().toLowerCase()
    return limpio ? items.filter((item) => item.label.toLowerCase().includes(limpio)) : items
  }, [rol, texto])

  function ir(destino) {
    navegar(destino)
    setTexto('')
    setAbierto(false)
    campo.current?.blur()
  }

  const panel = (
    <>
      <AnimatePresence>
        {abierto && (
          <motion.ul
            initial={{ opacity: 0, y: -6 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0, y: -6 }} transition={{ duration: 0.18 }}
            className="absolute left-0 right-0 top-12 z-40 overflow-hidden rounded-xl border border-line bg-white p-1.5 shadow-lift"
          >
            {resultados.map((item) => (
              <li key={item.to}>
                <button type="button" onClick={() => ir(item.to)} className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-left text-sm font-medium text-ink-soft hover:bg-slate-50">
                  <item.icono className="h-4 w-4 text-primary" aria-hidden /> {item.label}
                </button>
              </li>
            ))}
            {resultados.length === 0 && <li className="px-3 py-3 text-sm text-ink-muted">Sin coincidencias. Prueba con otra palabra.</li>}
          </motion.ul>
        )}
      </AnimatePresence>
    </>
  )

  return (
    <>
    <div ref={caja} className="relative hidden min-w-0 flex-1 lg:block lg:max-w-md">
      <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-ink-faint" aria-hidden />
      <input
        ref={campo} value={texto} onChange={(e) => { setTexto(e.target.value); setAbierto(true) }} onFocus={() => setAbierto(true)}
        onKeyDown={(e) => { if (e.key === 'Enter' && resultados[0]) ir(resultados[0].to); if (e.key === 'Escape') setAbierto(false) }}
        placeholder="Ir a una sección…" aria-label="Buscar sección"
        className="h-10 w-full rounded-xl border border-transparent bg-slate-100 pl-10 pr-10 text-sm transition placeholder:text-ink-faint focus:border-primary focus:bg-white focus:outline-none focus:ring-4 focus:ring-primary/15"
      />
      <kbd className="pointer-events-none absolute right-3 top-1/2 -translate-y-1/2 rounded border border-line bg-white px-1.5 text-[10px] font-bold text-ink-faint">/</kbd>
      {panel}
    </div>
    <div ref={movil} className="relative lg:hidden">
      <button type="button" onClick={() => setAbierto((v) => !v)} aria-label="Buscar sección" aria-expanded={abierto} className="flex h-10 w-10 items-center justify-center rounded-xl text-ink-soft hover:bg-slate-100">
        <Search className="h-5 w-5" />
      </button>
      {abierto && (
        <div className="fixed inset-x-3 top-[4.25rem] z-40 rounded-xl border border-line bg-white p-2 shadow-lift">
          <input
            value={texto} onChange={(e) => setTexto(e.target.value)} autoFocus
            onKeyDown={(e) => { if (e.key === 'Enter' && resultados[0]) ir(resultados[0].to); if (e.key === 'Escape') setAbierto(false) }}
            placeholder="Ir a una sección…" aria-label="Buscar sección"
            className="h-10 w-full rounded-lg border border-line px-3 text-sm focus:border-primary focus:outline-none focus:ring-4 focus:ring-primary/15"
          />
          <ul className="mt-1 max-h-64 overflow-auto">
            {resultados.map((item) => (
              <li key={item.to}>
                <button type="button" onClick={() => ir(item.to)} className="flex w-full items-center gap-3 rounded-lg px-3 py-2 text-left text-sm font-medium text-ink-soft hover:bg-slate-50">
                  <item.icono className="h-4 w-4 text-primary" aria-hidden /> {item.label}
                </button>
              </li>
            ))}
            {resultados.length === 0 && <li className="px-3 py-3 text-sm text-ink-muted">Sin coincidencias.</li>}
          </ul>
        </div>
      )}
    </div>
    </>
  )
}

const SIN_AVISOS = { noLeidas: 0, avisos: [] }
const REFRESCO_AVISOS_MS = 60000
const ICONO_AVISO = {
  EVALUACION_PENDIENTE: ClipboardList, EVALUACION_APROBADA: Award, CONSTANCIA_POR_VENCER: Award,
  LECCION_PUBLICADA: BookOpen, CURSO_ASIGNADO: BookOpen,
}
const DESTINO_AVISO = { EVALUACION_APROBADA: '/certificados', CONSTANCIA_POR_VENCER: '/certificados' }

/** Campana conectada a la tabla de notificaciones: contador de no leídas y panel desplegable. */
function Notificaciones({ rol }) {
  const navegar = useNavigate()
  const ubicacion = useLocation()
  const [datos, setDatos] = useState(SIN_AVISOS)
  const [abierto, setAbierto] = useState(false)
  const [marcando, setMarcando] = useState(false)
  const caja = useRef(null)
  useCerrarAlClicFuera(caja, () => setAbierto(false))

  const cargar = () => api('/api/notificaciones').then((r) => setDatos(r || SIN_AVISOS)).catch(() => {})

  // Se refresca al navegar, al volver a la pestaña y cada minuto.
  useEffect(() => { cargar() }, [ubicacion.pathname])
  useEffect(() => {
    const reloj = setInterval(() => { if (!document.hidden) cargar() }, REFRESCO_AVISOS_MS)
    const alVolver = () => { if (!document.hidden) cargar() }
    document.addEventListener('visibilitychange', alVolver)
    return () => { clearInterval(reloj); document.removeEventListener('visibilitychange', alVolver) }
  }, [])

  async function abrirAviso(aviso) {
    if (!aviso.leida) {
      try { setDatos(await api(`/api/notificaciones/${aviso.id}/leer`, { method: 'PATCH' }) || SIN_AVISOS) } catch { /* el aviso sigue sin leer si falla */ }
    }
    if (rol === 'ROLE_TECNICO' || rol === 'ROLE_RECEPCIONISTA') {
      setAbierto(false)
      navegar(DESTINO_AVISO[aviso.tipo] || '/cursos')
    }
  }

  async function leerTodas() {
    setMarcando(true)
    try { setDatos(await api('/api/notificaciones/leer-todas', { method: 'PATCH' }) || SIN_AVISOS) } catch { /* se reintenta en el próximo refresco */ } finally { setMarcando(false) }
  }

  const avisos = datos.avisos || []
  const noLeidas = datos.noLeidas || 0

  return (
    <div ref={caja} className="relative">
      <button type="button" onClick={() => { if (!abierto) cargar(); setAbierto((v) => !v) }} aria-label={`Notificaciones, ${noLeidas} sin leer`} aria-expanded={abierto}
        className="relative flex h-10 w-10 items-center justify-center rounded-xl text-ink-soft transition hover:bg-slate-100">
        <Bell className="h-[18px] w-[18px]" />
        {noLeidas > 0 && (
          <span className="absolute right-1 top-1 flex h-[18px] min-w-[18px] items-center justify-center rounded-full bg-red-600 px-1 text-[10px] font-bold leading-none text-white ring-2 ring-white">
            {noLeidas > 99 ? '99+' : noLeidas}
          </span>
        )}
      </button>
      <AnimatePresence>
        {abierto && (
          <motion.div
            initial={{ opacity: 0, y: -6, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: -6 }} transition={{ duration: 0.2 }}
            className="absolute right-0 top-12 z-40 w-[22rem] max-w-[calc(100vw-1.5rem)] rounded-2xl border border-line bg-white p-3 shadow-lift"
          >
            <div className="flex items-center justify-between gap-2 px-2 pb-2">
              <p className="flex items-center gap-2 whitespace-nowrap text-sm font-extrabold">Notificaciones {noLeidas > 0 && <span className="rounded-full bg-red-600 px-1.5 py-0.5 text-[10px] font-bold leading-none text-white">{noLeidas}</span>}</p>
              {noLeidas > 0 && (
                <button type="button" onClick={leerTodas} disabled={marcando} title="Marcar todas como leídas" className="inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-lg px-2 py-1 text-xs font-semibold text-primary hover:bg-primary-soft disabled:opacity-60">
                  <CheckCheck className="h-3.5 w-3.5" /> Marcar todas
                </button>
              )}
            </div>
            <ul className="scroll-thin max-h-96 space-y-1.5 overflow-auto">
              {avisos.map((aviso) => {
                const Icono = ICONO_AVISO[aviso.tipo] || Bell
                return (
                  <li key={aviso.id}>
                    <button type="button" onClick={() => abrirAviso(aviso)}
                      className={cn('flex w-full gap-3 rounded-xl p-3 text-left transition hover:bg-primary-soft', aviso.leida ? 'bg-white' : 'bg-slate-50')}>
                      <span className={cn('mt-0.5 flex h-8 w-8 shrink-0 items-center justify-center rounded-lg', aviso.leida ? 'bg-slate-100 text-ink-faint' : 'bg-primary-soft text-primary')}>
                        <Icono className="h-4 w-4" aria-hidden />
                      </span>
                      <span className="min-w-0 flex-1">
                        <span className={cn('block text-sm', aviso.leida ? 'font-semibold text-ink-soft' : 'font-bold text-ink')}>{aviso.titulo}</span>
                        <span className="mt-0.5 block text-xs text-ink-muted">{aviso.mensaje}</span>
                        {aviso.creadaEn && <span className="mt-1 block text-[10px] text-ink-faint">{hace(aviso.creadaEn)}</span>}
                      </span>
                      {!aviso.leida && <span className="mt-1.5 h-2 w-2 shrink-0 rounded-full bg-red-600" aria-label="Sin leer" />}
                    </button>
                  </li>
                )
              })}
              {avisos.length === 0 && <li className="px-2 py-6 text-center text-sm text-ink-muted">Todo al día. No tienes notificaciones.</li>}
            </ul>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}

function MenuPerfil({ usuario, rol, alSalir }) {
  const [abierto, setAbierto] = useState(false)
  const caja = useRef(null)
  useCerrarAlClicFuera(caja, () => setAbierto(false))
  return (
    <div ref={caja} className="relative">
      <button type="button" onClick={() => setAbierto((v) => !v)} aria-expanded={abierto} aria-label="Menú de perfil"
        className="flex items-center gap-2.5 rounded-xl py-1 pl-1 pr-2 transition hover:bg-slate-100">
        <Avatar nombre={usuario?.nombreCompleto} tamano="sm" />
        <span className="hidden text-left leading-tight sm:block">
          <span className="block max-w-[10rem] truncate text-sm font-bold">{usuario?.nombreCompleto}</span>
          <span className="block text-[11px] text-ink-muted">{ROLES[rol]?.corto}</span>
        </span>
        <ChevronDown className="hidden h-4 w-4 text-ink-faint sm:block" />
      </button>
      <AnimatePresence>
        {abierto && (
          <motion.div
            initial={{ opacity: 0, y: -6, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: -6 }} transition={{ duration: 0.2 }}
            className="absolute right-0 top-12 z-40 w-64 rounded-2xl border border-line bg-white p-2 shadow-lift"
          >
            <div className="px-3 py-2">
              <p className="truncate text-sm font-bold">{usuario?.nombreCompleto}</p>
              <p className="truncate text-xs text-ink-muted">{usuario?.correo}</p>
              <Badge tono="primary" className="mt-2">{ROLES[rol]?.nivel}</Badge>
            </div>
            <div className="my-1 border-t border-line" />
            <Link to="/cambiar-password" onClick={() => setAbierto(false)} className="flex items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-ink-soft hover:bg-slate-50"><KeyRound className="h-4 w-4" /> Cambiar contraseña</Link>
            <button type="button" onClick={alSalir} className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-sm font-medium text-danger-ink hover:bg-danger-soft"><LogOut className="h-4 w-4" /> Cerrar sesión</button>
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}

export default function Topbar({ usuario, rol, alAbrirMenu, alSalir }) {
  return (
    <header className="sticky top-0 z-30 flex h-16 min-w-0 shrink-0 items-center gap-2 border-b border-line bg-white/85 px-3 backdrop-blur sm:gap-3 sm:px-4 lg:px-8">
      <button type="button" onClick={alAbrirMenu} aria-label="Abrir menú" className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl text-ink-soft hover:bg-slate-100 lg:hidden"><Menu className="h-5 w-5" /></button>
      <Link to="/" aria-label="Laboratorio Diesel Mendoza" className="flex min-w-0 items-center">
        <img src="/logo-diesel-mendoza.png" alt="Laboratorio Diesel Mendoza" className="h-8 w-auto max-w-[min(180px,38vw)] shrink-0 object-contain sm:h-9 sm:max-w-[180px]" />
      </Link>
      <Buscador rol={rol} />
      <div className="ml-auto flex shrink-0 items-center gap-1">
        <Notificaciones rol={rol} />
        <MenuPerfil usuario={usuario} rol={rol} alSalir={alSalir} />
      </div>
    </header>
  )
}
