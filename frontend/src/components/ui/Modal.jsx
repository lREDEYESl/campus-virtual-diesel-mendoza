import { useEffect, useRef } from 'react'
import { createPortal } from 'react-dom'
import { AnimatePresence, motion } from 'framer-motion'
import { X } from 'lucide-react'
import { cn } from '../../lib/cn'
import { useMotion } from '../../hooks/useReducedMotion'

const ANCHOS = { sm: 'max-w-md', md: 'max-w-xl', lg: 'max-w-3xl' }

function useEscape(abierto, alCerrar) {
  useEffect(() => {
    if (!abierto) return undefined
    const manejar = (evento) => { if (evento.key === 'Escape') alCerrar() }
    document.addEventListener('keydown', manejar)
    const previo = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    return () => {
      document.removeEventListener('keydown', manejar)
      document.body.style.overflow = previo
    }
  }, [abierto, alCerrar])
}

export function Modal({ abierto, alCerrar, titulo, descripcion, tamano = 'md', pie, children }) {
  const { duracion } = useMotion()
  const panel = useRef(null)
  useEscape(abierto, alCerrar)
  useEffect(() => { if (abierto) panel.current?.focus() }, [abierto])

  return createPortal(
    <AnimatePresence>
      {abierto && (
        <div className="fixed inset-0 z-[70] flex items-end justify-center p-0 sm:items-center sm:p-6">
          <motion.div
            className="absolute inset-0 bg-ink/60 backdrop-blur-sm"
            initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: duracion }}
            onClick={alCerrar}
          />
          <motion.div
            ref={panel}
            tabIndex={-1}
            role="dialog"
            aria-modal="true"
            aria-label={titulo}
            initial={{ opacity: 0, y: 24, scale: 0.98 }} animate={{ opacity: 1, y: 0, scale: 1 }} exit={{ opacity: 0, y: 16, scale: 0.98 }}
            transition={{ duration: duracion, ease: 'easeOut' }}
            className={cn('relative flex max-h-[92vh] w-full flex-col overflow-hidden rounded-t-3xl bg-white shadow-pop outline-none sm:rounded-2xl', ANCHOS[tamano])}
          >
            <header className="flex items-start justify-between gap-4 border-b border-line px-6 py-4">
              <div>
                <h2 className="text-lg font-extrabold">{titulo}</h2>
                {descripcion && <p className="mt-0.5 text-sm text-ink-muted">{descripcion}</p>}
              </div>
              <button type="button" onClick={alCerrar} aria-label="Cerrar" className="rounded-lg p-1.5 text-ink-muted hover:bg-slate-100">
                <X className="h-5 w-5" />
              </button>
            </header>
            <div className="scroll-thin overflow-y-auto px-6 py-5">{children}</div>
            {pie && <footer className="flex flex-wrap justify-end gap-2 border-t border-line bg-slate-50 px-6 py-3">{pie}</footer>}
          </motion.div>
        </div>
      )}
    </AnimatePresence>,
    document.body,
  )
}

export function Drawer({ abierto, alCerrar, titulo, lado = 'right', ancho = 'max-w-lg', children }) {
  const { duracion } = useMotion()
  useEscape(abierto, alCerrar)
  const desde = lado === 'right' ? 48 : -48
  return createPortal(
    <AnimatePresence>
      {abierto && (
        <div className="fixed inset-0 z-[70]">
          <motion.div className="absolute inset-0 bg-ink/50" initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: duracion }} onClick={alCerrar} />
          <motion.aside
            role="dialog" aria-modal="true" aria-label={titulo}
            initial={{ x: desde, opacity: 0 }} animate={{ x: 0, opacity: 1 }} exit={{ x: desde, opacity: 0 }}
            transition={{ duration: duracion, ease: 'easeOut' }}
            className={cn('absolute top-0 flex h-full w-full flex-col bg-white shadow-pop', ancho, lado === 'right' ? 'right-0' : 'left-0')}
          >
            <header className="flex items-center justify-between border-b border-line px-5 py-4">
              <h2 className="text-lg font-extrabold">{titulo}</h2>
              <button type="button" onClick={alCerrar} aria-label="Cerrar" className="rounded-lg p-1.5 text-ink-muted hover:bg-slate-100"><X className="h-5 w-5" /></button>
            </header>
            <div className="scroll-thin flex-1 overflow-y-auto p-5">{children}</div>
          </motion.aside>
        </div>
      )}
    </AnimatePresence>,
    document.body,
  )
}
