import { motion } from 'framer-motion'
import { cn } from '../../lib/cn'
import { useMotion } from '../../hooks/useReducedMotion'

export default function ProgressBar({ valor = 0, tono = 'success', altura = 'h-2', className, etiqueta }) {
  const { lenta } = useMotion()
  const limpio = Math.max(0, Math.min(100, Number(valor) || 0))
  const colores = { success: 'bg-success', primary: 'bg-primary', info: 'bg-info', warning: 'bg-warning' }
  return (
    <div
      className={cn('w-full overflow-hidden rounded-full bg-slate-200/80', altura, className)}
      role="progressbar" aria-valuenow={limpio} aria-valuemin={0} aria-valuemax={100} aria-label={etiqueta || 'Progreso'}
    >
      <motion.div
        className={cn('h-full rounded-full', colores[tono] || colores.success)}
        initial={{ width: 0 }} animate={{ width: `${limpio}%` }} transition={{ duration: lenta + 0.2, ease: 'easeOut' }}
      />
    </div>
  )
}
