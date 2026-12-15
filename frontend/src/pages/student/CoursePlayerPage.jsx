import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useLocation, useParams } from 'react-router-dom'
import { AnimatePresence, motion } from 'framer-motion'
import { Award, CheckCircle2, ChevronRight, Circle, ClipboardList, Download, ExternalLink, FileText, Link2, PlayCircle, X, ZoomIn } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { bytes } from '../../lib/format'
import { urlSegura } from '../../lib/url'
import { cn } from '../../lib/cn'
import { useApi } from '../../hooks/useApi'
import { Alert, Badge, Button, Card, CardBody, CardHeader, EmptyState, PageHeader, ProgressBar, ProgressBreakdown, Skeleton, Textarea } from '../../components/ui'

const TONO_EVALUACION = { APROBADA: 'success', DESAPROBADA: 'danger', EN_REVISION: 'info', PENDIENTE: 'warning' }

/** Texto teórico opcional de la lección: párrafos, listas con guion y títulos con # sin HTML crudo. */
function Teoria({ texto }) {
  const bloques = String(texto).split(/\n{2,}/).map((b) => b.trim()).filter(Boolean)
  return (
    <article className="space-y-3 rounded-2xl border border-line bg-slate-50 p-5 text-[15px] leading-relaxed text-ink-soft">
      {bloques.map((bloque, i) => {
        const lineas = bloque.split('\n')
        if (lineas.every((l) => /^\s*[-*•]\s+/.test(l))) {
          return <ul key={i} className="list-disc space-y-1 pl-5">{lineas.map((l, j) => <li key={j}>{l.replace(/^\s*[-*•]\s+/, '')}</li>)}</ul>
        }
        if (/^#{1,3}\s+/.test(bloque) && lineas.length === 1) return <h3 key={i} className="pt-1 text-base font-extrabold text-ink">{bloque.replace(/^#{1,3}\s+/, '')}</h3>
        return <p key={i} className="whitespace-pre-line">{bloque}</p>
      })}
    </article>
  )
}

function Visor({ contenido, alAmpliar }) {
  const { recurso, tipo } = contenido
  const enlace = urlSegura(contenido.enlace)
  const embed = urlSegura(contenido.embed)
  const esImagen = ['IMAGEN', 'DIAGRAMA'].includes(tipo)
  return (
    <article className="rounded-xl border border-line p-4">
      <div className="flex items-center gap-2">
        <Badge tono="primary">{tipo}</Badge>
        <h3 className="font-bold">{contenido.titulo}</h3>
      </div>
      {contenido.descripcion && <p className="mt-1.5 text-sm text-ink-muted">{contenido.descripcion}</p>}
      {embed && <iframe title={contenido.titulo} src={embed} className="mt-3 aspect-video w-full rounded-xl" allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture" allowFullScreen />}
      {!embed && tipo === 'VIDEO' && recurso && <video className="mt-3 w-full rounded-xl" controls src={recurso} />}
      {!embed && enlace && (tipo === 'ENLACE' || tipo === 'SIMULADOR' || enlace.includes('drive.google.com') || tipo === 'VIDEO') && (
        <a className="mt-3 inline-flex h-10 items-center gap-2 rounded-xl bg-info px-4 text-sm font-semibold text-white hover:bg-blue-700" href={enlace} target="_blank" rel="noopener noreferrer"><ExternalLink className="h-4 w-4" /> Abrir en una pestaña nueva</a>
      )}
      {esImagen && recurso && (
        <div className="mt-3">
          <button type="button" onClick={() => alAmpliar(recurso)} className="group relative block overflow-hidden rounded-xl" aria-label="Ampliar imagen">
            <img alt={contenido.titulo} src={recurso} loading="lazy" className="max-h-96 rounded-xl object-contain transition group-hover:scale-[1.01]" />
            <span className="absolute right-2 top-2 rounded-lg bg-ink/70 p-1.5 text-white"><ZoomIn className="h-4 w-4" /></span>
          </button>
          <a href={recurso} download className="mt-2 inline-flex items-center gap-1 text-sm font-bold text-info"><Download className="h-4 w-4" /> Descargar</a>
        </div>
      )}
      {tipo === 'PDF' && recurso && (
        <div className="mt-3 space-y-2">
          <iframe title={contenido.titulo} src={recurso} className="h-96 w-full rounded-xl border border-line" />
          <a className="inline-flex items-center gap-1 text-sm font-bold text-info" href={recurso} target="_blank" rel="noopener noreferrer"><ExternalLink className="h-4 w-4" /> Abrir o descargar PDF</a>
        </div>
      )}
      {['DOCUMENTO', 'PRESENTACION'].includes(tipo) && (
        <div className="mt-3 flex items-center gap-3 rounded-xl bg-slate-50 p-4 text-sm">
          <FileText className="h-8 w-8 text-primary" />
          <div className="min-w-0 flex-1"><p className="truncate font-bold">{contenido.nombreArchivo || contenido.titulo}</p><p className="text-xs text-ink-muted">{bytes(contenido.tamanoBytes)}</p></div>
          {recurso && <a className="inline-flex items-center gap-1 font-bold text-info" href={recurso} download><Download className="h-4 w-4" /> Descargar</a>}
        </div>
      )}
    </article>
  )
}

export default function CoursePlayerPage() {
  const { id } = useParams()
  const [aula, setAula] = useState(null)
  const [error, setError] = useState('')
  const [cargando, setCargando] = useState(true)
  const [completando, setCompletando] = useState(false)
  const [zoom, setZoom] = useState(null)
  const evaluaciones = useApi(`/api/aula/cursos/${id}/evaluaciones`)
  const ubicacion = useLocation()
  const seccionEvaluaciones = useRef(null)
  const irAEvaluaciones = useCallback(() => seccionEvaluaciones.current?.scrollIntoView({ behavior: 'smooth', block: 'start' }), [])

  const cargar = useCallback(async (leccion) => {
    setCargando(true)
    try {
      const datos = await api(`/api/aula/cursos/${id}${leccion ? `?leccion=${leccion}` : ''}`)
      setAula(datos); setError('')
    } catch (ex) { setError(ex.message) } finally { setCargando(false) }
  }, [id])

  useEffect(() => { cargar() }, [cargar])
  // Acceso directo desde la etiqueta «evaluaciones pendientes» de las tarjetas de curso.
  const listo = Boolean(aula)
  useEffect(() => {
    if (listo && ubicacion.hash === '#evaluaciones') irAEvaluaciones()
  }, [listo, ubicacion.hash, irAEvaluaciones])
  useEffect(() => {
    const cerrar = (e) => { if (e.key === 'Escape') setZoom(null) }
    document.addEventListener('keydown', cerrar)
    return () => document.removeEventListener('keydown', cerrar)
  }, [])

  async function completar() {
    setCompletando(true)
    try {
      const r = await api(`/api/aula/cursos/${id}/lecciones/${aula.leccion.id}/completar`, { method: 'POST' })
      toast.success('Lección completada')
      await Promise.all([cargar(r.leccionId), evaluaciones.recargar(true)])
    } catch (ex) { toast.error(ex.message) } finally { setCompletando(false) }
  }

  if (error && !aula) return <Alert tono="danger" titulo="No pudimos abrir el curso" accion={<Link to="/cursos"><Button size="sm" variant="secondary">Volver a mis cursos</Button></Link>}>{error}</Alert>
  if (!aula) return <div className="space-y-4"><Skeleton className="h-32" /><div className="grid gap-6 lg:grid-cols-12"><Skeleton className="h-96 lg:col-span-4" /><Skeleton className="h-96 lg:col-span-8" /></div></div>

  const leccion = aula.leccion
  const porcentaje = aula.porcentaje || 0
  return (
    <div>
      <PageHeader
        breadcrumbs={[{ label: 'Mis cursos', to: '/cursos' }, { label: aula.codigo }]}
        titulo={aula.nombre}
        acciones={<Badge tono={porcentaje >= 100 ? 'success' : 'primary'} className="px-3 py-1 text-xs">{porcentaje}% completado</Badge>}
      />
      <Card className="mb-6 p-4 sm:p-5">
        <div className="mb-1.5 flex items-center justify-between text-xs font-semibold"><span className="text-ink-muted">Progreso del curso</span><span className="tabular-nums">{porcentaje}%</span></div>
        <ProgressBar valor={porcentaje} tono={porcentaje >= 100 ? 'success' : 'primary'} altura="h-2.5" />
        <ProgressBreakdown avance={aula.avance} alIrAPendientes={irAEvaluaciones} className="mt-3 max-w-md" />
        {aula.avance?.completo && <p className="mt-3 inline-flex items-center gap-1.5 text-xs font-semibold text-success-ink"><Award className="h-4 w-4" /> Curso aprobado. <Link to="/certificados" className="underline">Ver mi constancia</Link></p>}
      </Card>

      <div className="grid gap-6 lg:grid-cols-12">
        <aside className="lg:col-span-4">
          <Card className="lg:sticky lg:top-6">
            <CardHeader titulo="Temario" descripcion={`${(aula.modulos || []).length} módulos`} />
            <div className="scroll-thin max-h-[60vh] space-y-4 overflow-y-auto p-4">
              {(aula.modulos || []).map((modulo) => (
                <section key={modulo.id}>
                  <h3 className="px-2 text-[11px] font-bold uppercase tracking-wide text-ink-muted">{modulo.titulo}</h3>
                  <ul className="mt-1.5 space-y-0.5">
                    {(modulo.lecciones || []).map((item) => {
                      const activa = item.id === leccion?.id
                      return (
                        <li key={item.id}>
                          <button type="button" onClick={() => cargar(item.id)} aria-current={activa}
                            className={cn('flex w-full items-center gap-2.5 rounded-xl px-3 py-2.5 text-left text-sm font-medium transition', activa ? 'bg-ink text-white' : 'text-ink-soft hover:bg-slate-100')}>
                            {item.completada ? <CheckCircle2 className="h-4 w-4 shrink-0 text-success" /> : <Circle className={cn('h-4 w-4 shrink-0', activa ? 'text-white/60' : 'text-slate-300')} />}
                            <span className="flex-1">{item.titulo}</span>
                            {activa && <ChevronRight className="h-4 w-4" />}
                          </button>
                        </li>
                      )
                    })}
                  </ul>
                </section>
              ))}
            </div>
          </Card>
        </aside>

        <section className="space-y-6 lg:col-span-8">
          <AnimatePresence mode="wait">
            <motion.div key={leccion?.id || 'vacio'} initial={{ opacity: 0, y: 8 }} animate={{ opacity: cargando ? 0.6 : 1, y: 0 }} exit={{ opacity: 0 }} transition={{ duration: 0.2 }}>
              <Card>
                <CardHeader titulo={leccion?.titulo || 'Selecciona una lección'} descripcion={leccion ? 'Revisa los materiales y marca la lección como completada.' : undefined} />
                <CardBody className="space-y-4">
                  {leccion?.contenidoTeorico && <Teoria texto={leccion.contenidoTeorico} />}
                  {(leccion?.contenidos || []).map((c) => <Visor key={c.id} contenido={c} alAmpliar={setZoom} />)}
                  {leccion && (leccion.contenidos || []).length === 0 && !leccion.contenidoTeorico && <EmptyState icono={PlayCircle} titulo="Esta lección no tiene materiales" mensaje="Tu instructor aún no subió contenido. Puedes marcarla como completada cuando la hayas revisado." className="py-6" />}
                  {!leccion && <EmptyState titulo="Este curso no tiene lecciones" mensaje="Avisa a tu instructor para que agregue el temario." />}
                  {leccion && <div className="flex justify-end pt-2"><Button size="lg" icon={CheckCircle2} loading={completando} onClick={completar}>Marcar como completada</Button></div>}
                </CardBody>
              </Card>
            </motion.div>
          </AnimatePresence>

          <div ref={seccionEvaluaciones} id="evaluaciones" className="scroll-mt-6">
            <Card>
              <CardHeader titulo="Evaluaciones del curso" descripcion="Completa todas las lecciones y aprueba todas las evaluaciones publicadas para obtener tu constancia." />
              <CardBody className="grid gap-3 sm:grid-cols-2">
                {(evaluaciones.data || []).map((eva) => {
                  const aprobada = eva.estado === 'APROBADA'
                  return (
                    <article key={eva.id} className={cn('flex flex-col rounded-xl border p-4', aprobada ? 'border-emerald-200 bg-success-soft/40' : 'border-line')}>
                      <div className="flex items-start gap-3">
                        <span className={cn('flex h-10 w-10 shrink-0 items-center justify-center rounded-lg', aprobada ? 'bg-success-soft text-success-ink' : 'bg-primary-soft text-primary')}>{aprobada ? <CheckCircle2 className="h-5 w-5" /> : <ClipboardList className="h-5 w-5" />}</span>
                        <div className="min-w-0">
                          <p className="font-bold">{eva.titulo}</p>
                          <p className="mt-0.5 text-xs text-ink-muted">Nota mínima {eva.notaMinima} · {eva.puntajeTotal} pts · Intentos {eva.intentosUsados}/{eva.intentosPermitidos || eva.maxIntentos}</p>
                        </div>
                      </div>
                      <p className="mt-3"><Badge tono={TONO_EVALUACION[eva.estado] || 'neutral'} punto className="whitespace-normal text-left">{eva.etiqueta || 'Pendiente'}</Badge></p>
                      <div className="mt-auto pt-4">
                        {aprobada
                          ? <p className="text-xs font-semibold text-success-ink">Evaluación aprobada. No necesitas rendirla de nuevo.</p>
                          : eva.puedeIniciar
                            ? <Link to={`/aula/evaluaciones/${eva.id}`}><Button variant={eva.intentoActivoId ? 'primary' : 'dark'} className="w-full" iconRight={ChevronRight}>{eva.intentoActivoId ? 'Reanudar evaluación' : eva.intentosUsados > 0 ? 'Reintentar evaluación' : 'Iniciar evaluación'}</Button></Link>
                            : <div className="space-y-2">
                                <Button variant="secondary" className="w-full" disabled>{eva.estado === 'EN_REVISION' ? 'En revisión del instructor' : 'Sin intentos disponibles'}</Button>
                                <SolicitudIntento eva={eva} alEnviar={evaluaciones.recargar} />
                              </div>}
                      </div>
                    </article>
                  )
                })}
                {!evaluaciones.loading && (evaluaciones.data || []).length === 0 && <p className="col-span-full flex items-center gap-2 text-sm text-ink-muted"><Link2 className="h-4 w-4" /> Este curso todavía no tiene evaluaciones publicadas.</p>}
              </CardBody>
            </Card>
          </div>
        </section>
      </div>

      <AnimatePresence>
        {zoom && (
          <motion.div initial={{ opacity: 0 }} animate={{ opacity: 1 }} exit={{ opacity: 0 }} className="fixed inset-0 z-[80] flex items-center justify-center bg-ink/85 p-4" onClick={() => setZoom(null)} role="dialog" aria-modal="true" aria-label="Imagen ampliada">
            <button type="button" aria-label="Cerrar" className="absolute right-4 top-4 rounded-full bg-white/10 p-2 text-white hover:bg-white/20"><X className="h-5 w-5" /></button>
            <img alt="" src={zoom} className="max-h-[90vh] max-w-full rounded-xl" />
          </motion.div>
        )}
      </AnimatePresence>
    </div>
  )
}

function SolicitudIntento({ eva, alEnviar }) {
  const [abierto, setAbierto] = useState(false)
  const [motivo, setMotivo] = useState('')
  const [enviando, setEnviando] = useState(false)
  const solicitud = eva.solicitudActiva
  if (solicitud?.estado === 'PENDIENTE') {
    return <p className="text-xs font-semibold text-warning-ink">Solicitud pendiente de aprobación del instructor</p>
  }
  if (!eva.puedeSolicitarIntentoExtra) return null
  return (
    <div className="space-y-2">
      {solicitud?.estado === 'RECHAZADA' && (
        <p className="text-xs text-danger-ink">Solicitud rechazada{solicitud.respuestaInstructor ? `: ${solicitud.respuestaInstructor}` : '.'}</p>
      )}
      <Button size="sm" variant="secondary" className="w-full" onClick={() => setAbierto(true)}>Solicitar intento adicional</Button>
      {abierto && (
        <div className="fixed inset-0 z-[80] flex items-center justify-center bg-ink/50 p-4" role="dialog" aria-modal="true">
          <form className="w-full max-w-md rounded-2xl bg-white p-5 shadow-lift" onSubmit={async (evento) => {
            evento.preventDefault()
            setEnviando(true)
            try {
              await api(`/api/aula/evaluaciones/${eva.id}/solicitar-intento`, { method: 'POST', body: { motivo } })
              toast.success('Solicitud enviada')
              setAbierto(false)
              setMotivo('')
              await alEnviar?.(true)
            } catch (ex) { toast.error(ex.message) } finally { setEnviando(false) }
          }}>
            <p className="font-extrabold">Solicitar intento adicional</p>
            <Textarea className="mt-3" rows={4} maxLength={1000} value={motivo} onChange={(e) => setMotivo(e.target.value)} placeholder="Motivo opcional" />
            <div className="mt-3 flex justify-end gap-2">
              <Button type="button" variant="secondary" onClick={() => setAbierto(false)}>Cancelar</Button>
              <Button type="submit" loading={enviando}>Enviar solicitud</Button>
            </div>
          </form>
        </div>
      )}
    </div>
  )
}
