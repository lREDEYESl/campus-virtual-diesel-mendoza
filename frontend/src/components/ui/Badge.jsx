import { cn } from '../../lib/cn'

const TONOS = {
  neutral: 'bg-slate-100 text-ink-soft',
  primary: 'bg-primary-soft text-primary-hover',
  success: 'bg-success-soft text-success-ink',
  warning: 'bg-warning-soft text-warning-ink',
  danger: 'bg-danger-soft text-danger-ink',
  info: 'bg-info-soft text-info-ink',
  dark: 'bg-ink text-white',
}

export default function Badge({ tono = 'neutral', punto = false, className, children }) {
  return (
    <span className={cn('inline-flex items-center gap-1.5 whitespace-nowrap rounded-full px-2.5 py-0.5 text-[11px] font-bold', TONOS[tono], className)}>
      {punto && <span className="h-1.5 w-1.5 rounded-full bg-current" aria-hidden />}
      {children}
    </span>
  )
}

export const TONO_ESTADO = {
  PUBLICADO: 'success', PUBLICADA: 'success', ACTIVA: 'success', ACTIVO: 'success', VIGENTE: 'success', APROBADO: 'success',
  BORRADOR: 'warning', PENDIENTE_CALIFICACION_MANUAL: 'warning', EN_CURSO: 'info',
  ARCHIVADO: 'neutral', INACTIVO: 'danger', VENCIDA: 'danger', DESAPROBADO: 'danger',
}
