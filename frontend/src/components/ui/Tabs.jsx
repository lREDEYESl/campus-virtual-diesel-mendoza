import { motion } from 'framer-motion'
import { cn } from '../../lib/cn'

export default function Tabs({ items, activo, alCambiar, className, idLayout = 'tabs' }) {
  return (
    <div role="tablist" className={cn('scroll-thin flex gap-1 overflow-x-auto rounded-xl border border-line bg-white p-1', className)}>
      {items.map((item) => {
        const seleccionado = item.id === activo
        return (
          <button
            key={item.id} type="button" role="tab" aria-selected={seleccionado}
            onClick={() => alCambiar(item.id)}
            className={cn('relative whitespace-nowrap rounded-lg px-4 py-2 text-sm font-semibold transition-colors', seleccionado ? 'text-white' : 'text-ink-muted hover:text-ink')}
          >
            {seleccionado && <motion.span layoutId={idLayout} className="absolute inset-0 rounded-lg bg-ink" transition={{ duration: 0.25 }} />}
            <span className="relative inline-flex items-center gap-2">
              {item.icono && <item.icono className="h-4 w-4" aria-hidden />}
              {item.label}
              {item.contador != null && <span className={cn('rounded-full px-1.5 text-[10px] font-bold', seleccionado ? 'bg-white/20' : 'bg-slate-100')}>{item.contador}</span>}
            </span>
          </button>
        )
      })}
    </div>
  )
}
