import { AlertTriangle, CheckCircle2, Info, XCircle } from 'lucide-react'
import { cn } from '../../lib/cn'

const ESTILOS = {
  info: ['border-blue-200 bg-info-soft text-info-ink', Info],
  success: ['border-emerald-200 bg-success-soft text-success-ink', CheckCircle2],
  warning: ['border-amber-200 bg-warning-soft text-warning-ink', AlertTriangle],
  danger: ['border-red-200 bg-danger-soft text-danger-ink', XCircle],
}

export default function Alert({ tono = 'info', titulo, children, className, accion }) {
  const [clases, Icono] = ESTILOS[tono]
  return (
    <div role={tono === 'danger' ? 'alert' : 'status'} className={cn('flex gap-3 rounded-xl border px-4 py-3 text-sm', clases, className)}>
      <Icono className="mt-0.5 h-4 w-4 shrink-0" aria-hidden />
      <div className="min-w-0 flex-1">
        {titulo && <p className="font-bold">{titulo}</p>}
        {children && <div className={titulo ? 'mt-0.5 opacity-90' : ''}>{children}</div>}
      </div>
      {accion}
    </div>
  )
}
