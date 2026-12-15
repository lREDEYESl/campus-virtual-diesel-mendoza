import { motion } from 'framer-motion'
import { cn } from '../../lib/cn'

export function Card({ className, hover = false, children, ...resto }) {
  const Componente = hover ? motion.div : 'div'
  const animacion = hover ? { whileHover: { y: -3 }, transition: { duration: 0.2 } } : {}
  return (
    <Componente
      className={cn('rounded-2xl border border-line bg-surface shadow-card', hover && 'transition-shadow hover:shadow-lift', className)}
      {...animacion}
      {...resto}
    >
      {children}
    </Componente>
  )
}

export function CardHeader({ titulo, descripcion, accion, className }) {
  return (
    <div className={cn('flex flex-wrap items-start justify-between gap-3 border-b border-line px-5 py-4', className)}>
      <div className="min-w-0">
        <h2 className="text-base font-bold text-ink">{titulo}</h2>
        {descripcion && <p className="mt-0.5 text-sm text-ink-muted">{descripcion}</p>}
      </div>
      {accion}
    </div>
  )
}

export function CardBody({ className, children }) {
  return <div className={cn('p-5', className)}>{children}</div>
}
