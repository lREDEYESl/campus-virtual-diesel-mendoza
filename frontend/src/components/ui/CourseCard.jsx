import { Link } from 'react-router-dom'
import { Users } from 'lucide-react'
import { portadaPorTema } from '../../constants/media'
import { nivelLegible } from '../../lib/format'
import { Card } from './Card'
import Badge, { TONO_ESTADO } from './Badge'
import ProgressBar from './ProgressBar'
import ProgressBreakdown from './ProgressBreakdown'
import SmartImage from './SmartImage'

/** Tarjeta de curso con portada, etiquetas de marca/nivel, progreso animado y su desglose opcional. */
export default function CourseCard({ curso, to, avance, progreso, etiqueta, mostrarEstado = false, pie }) {
  const imagen = curso.imagenPortada || portadaPorTema(curso.codigo, curso.nombre)
  const contenido = (
    <Card hover className="flex h-full flex-col overflow-hidden">
      <div className="relative">
        <SmartImage src={imagen} alt={curso.nombre} titulo={curso.codigo} className="aspect-[16/9] w-full" />
        <div className="absolute inset-0 bg-gradient-to-t from-ink/60 via-transparent to-transparent" />
        <div className="absolute left-3 top-3 flex flex-wrap gap-1.5">
          {etiqueta && <Badge tono="dark">{etiqueta}</Badge>}
          {curso.nivel && <Badge tono="primary" className="bg-white/90">{nivelLegible(curso.nivel)}</Badge>}
        </div>
        {mostrarEstado && curso.estado && <Badge tono={TONO_ESTADO[curso.estado] || 'neutral'} punto className="absolute right-3 top-3 bg-white/95">{curso.estado}</Badge>}
        <p className="absolute bottom-3 left-3 rounded-md bg-ink/70 px-2 py-0.5 font-mono text-[11px] font-semibold text-white backdrop-blur">{curso.codigo}</p>
      </div>
      <div className="flex flex-1 flex-col p-5">
        <h3 className="line-clamp-2 text-base font-bold leading-snug text-ink">{curso.nombre}</h3>
        {curso.descripcion && <p className="mt-1.5 line-clamp-2 text-sm text-ink-muted">{curso.descripcion}</p>}
        <div className="mt-auto pt-4">
          {avance != null && (
            <>
              <div className="mb-1.5 flex items-center justify-between text-xs font-semibold"><span className="text-ink-muted">Avance</span><span className="tabular-nums">{avance}%</span></div>
              <ProgressBar valor={avance} tono={avance >= 100 ? 'success' : 'primary'} />
              {progreso && <ProgressBreakdown avance={progreso} destino={to ? `${to}#evaluaciones` : undefined} className="mt-3" />}
            </>
          )}
          {(curso.instructor || curso.inscritos != null) && (
            <div className="mt-3 flex items-center justify-between text-xs text-ink-muted">
              {curso.instructor && <span className="truncate">{curso.instructor}</span>}
              {curso.inscritos != null && <span className="inline-flex shrink-0 items-center gap-1"><Users className="h-3.5 w-3.5" /> {curso.inscritos}</span>}
            </div>
          )}
          {pie}
        </div>
      </div>
    </Card>
  )
  return to ? <Link to={to} className="block h-full rounded-2xl focus-visible:outline-offset-4">{contenido}</Link> : contenido
}
