import { motion } from 'framer-motion'
import { cn } from '../../lib/cn'
import { saludoDelDia } from '../../lib/format'
import { useMotion } from '../../hooks/useReducedMotion'
import SmartImage from './SmartImage'

/** Banner de bienvenida con fotografía industrial y degradado oscuro para garantizar contraste. */
export default function WelcomeBanner({ imagen, nombre, etiqueta, mensaje, children, className }) {
  const { duracion } = useMotion()
  return (
    <motion.section
      initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: duracion }}
      className={cn('relative overflow-hidden rounded-2xl bg-ink text-white shadow-lift', className)}
    >
      <SmartImage src={imagen} titulo="Diesel Mendoza" className="absolute inset-0 h-full w-full" loading="eager" />
      <div className="absolute inset-0 bg-gradient-to-r from-ink via-ink/85 to-ink/30" />
      <div className="relative flex flex-col gap-6 p-6 sm:p-8 lg:flex-row lg:items-end lg:justify-between">
        <div className="max-w-xl">
          {etiqueta && <p className="text-[11px] font-bold uppercase tracking-[0.2em] text-primary-ring">{etiqueta}</p>}
          <h1 className="mt-2 text-2xl font-extrabold leading-tight sm:text-3xl">{saludoDelDia()}, {nombre}</h1>
          {mensaje && <p className="mt-2 text-sm text-slate-300">{mensaje}</p>}
        </div>
        {children && <div className="flex flex-wrap gap-2">{children}</div>}
      </div>
    </motion.section>
  )
}
