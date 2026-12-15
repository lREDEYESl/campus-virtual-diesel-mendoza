import { useEffect, useState } from 'react'
import { animate, useReducedMotion } from 'framer-motion'
import { cn } from '../../lib/cn'

function useContador(destino) {
  const reducir = useReducedMotion()
  const [valor, setValor] = useState(reducir ? destino : 0)
  useEffect(() => {
    const final = Number(destino)
    if (reducir || Number.isNaN(final)) { setValor(final); return undefined }
    const control = animate(0, final, { duration: 0.8, ease: 'easeOut', onUpdate: (v) => setValor(Math.round(v)) })
    return () => control.stop()
  }, [destino, reducir])
  return valor
}

const TONOS = {
  primary: 'bg-primary-soft text-primary',
  success: 'bg-success-soft text-success-ink',
  info: 'bg-info-soft text-info-ink',
  warning: 'bg-warning-soft text-warning-ink',
  danger: 'bg-danger-soft text-danger-ink',
  dark: 'bg-ink text-white',
}

export default function StatCard({ titulo, valor, sufijo = '', icono: Icono, tono = 'primary', detalle, className }) {
  const numero = useContador(valor ?? 0)
  const esNumero = typeof valor === 'number' || (valor != null && !Number.isNaN(Number(valor)))
  return (
    <div className={cn('flex items-start justify-between gap-3 rounded-2xl border border-line bg-surface p-5 shadow-card', className)}>
      <div className="min-w-0">
        <p className="text-xs font-semibold uppercase tracking-wide text-ink-muted">{titulo}</p>
        <p className="mt-2 text-3xl font-extrabold tabular-nums text-ink">{esNumero ? numero : (valor ?? '—')}{esNumero && sufijo}</p>
        {detalle && <p className="mt-1 text-xs text-ink-muted">{detalle}</p>}
      </div>
      {Icono && <span className={cn('flex h-11 w-11 shrink-0 items-center justify-center rounded-xl', TONOS[tono])}><Icono className="h-5 w-5" /></span>}
    </div>
  )
}
