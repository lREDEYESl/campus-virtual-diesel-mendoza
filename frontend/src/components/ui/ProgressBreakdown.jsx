import { useNavigate } from 'react-router-dom'
import { AlertTriangle, BookOpen, ClipboardList } from 'lucide-react'
import { cn } from '../../lib/cn'

/**
 * Desglose del avance bajo la barra principal: lecciones completadas, evaluaciones aprobadas
 * y una etiqueta ámbar con acceso directo a las evaluaciones que faltan rendir.
 *
 * @param avance   { leccionesCompletadas, totalLecciones, evaluacionesAprobadas, totalEvaluaciones, evaluacionesPendientes }
 * @param destino  ruta a la que lleva la etiqueta de pendientes (o usa alIrAPendientes)
 */
export default function ProgressBreakdown({ avance, destino, alIrAPendientes, oscuro = false, className }) {
  const navegar = useNavigate()
  if (!avance) return null
  const pendientes = avance.evaluacionesPendientes || 0
  const tenue = oscuro ? 'text-slate-300' : 'text-ink-muted'
  const fuerte = oscuro ? 'text-white' : 'text-ink'

  // La tarjeta de curso ya es un enlace: se navega a mano para no anidar anclas.
  function irAPendientes(evento) {
    evento.preventDefault()
    evento.stopPropagation()
    if (alIrAPendientes) alIrAPendientes()
    else if (destino) navegar(destino)
  }
  const accesible = Boolean(alIrAPendientes || destino)

  return (
    <div className={cn('space-y-1.5 text-xs', className)}>
      <p className={cn('flex items-center justify-between gap-2', tenue)}>
        <span className="inline-flex items-center gap-1.5"><BookOpen className="h-3.5 w-3.5" aria-hidden /> Lecciones</span>
        <span className={cn('font-semibold tabular-nums', fuerte)}>{avance.leccionesCompletadas}/{avance.totalLecciones} completadas</span>
      </p>
      <p className={cn('flex items-center justify-between gap-2', tenue)}>
        <span className="inline-flex items-center gap-1.5"><ClipboardList className="h-3.5 w-3.5" aria-hidden /> Evaluaciones</span>
        <span className={cn('font-semibold tabular-nums', fuerte)}>
          {avance.totalEvaluaciones > 0 ? `${avance.evaluacionesAprobadas}/${avance.totalEvaluaciones} aprobadas` : 'Sin evaluaciones publicadas'}
        </span>
      </p>
      {pendientes > 0 && (
        <span
          role={accesible ? 'link' : undefined} tabIndex={accesible ? 0 : undefined}
          onClick={accesible ? irAPendientes : undefined}
          onKeyDown={accesible ? (e) => { if (e.key === 'Enter' || e.key === ' ') irAPendientes(e) } : undefined}
          title={accesible ? 'Ir a rendir las evaluaciones pendientes' : undefined}
          className={cn(
            'inline-flex items-center gap-1.5 rounded-full border border-amber-300 bg-amber-100 px-2.5 py-1 text-[11px] font-bold text-amber-800',
            accesible && 'cursor-pointer transition hover:bg-amber-200 focus-visible:outline focus-visible:outline-2 focus-visible:outline-amber-500',
          )}
        >
          <AlertTriangle className="h-3.5 w-3.5" aria-hidden />
          {pendientes} {pendientes === 1 ? 'evaluación pendiente' : 'evaluaciones pendientes'}
          {accesible && <span aria-hidden>→</span>}
        </span>
      )}
    </div>
  )
}
