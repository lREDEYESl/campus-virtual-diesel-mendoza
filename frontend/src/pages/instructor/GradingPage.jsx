import { useState } from 'react'
import { motion } from 'framer-motion'
import { CheckCircle2, ClipboardCheck, Paperclip } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { useApi } from '../../hooks/useApi'
import { cn } from '../../lib/cn'
import { Alert, Avatar, Badge, Button, Card, CardBody, CardHeader, EmptyState, Input, PageHeader, Skeleton, Textarea } from '../../components/ui'

export default function GradingPage() {
  const { data, error, loading, recargar } = useApi('/api/instructor/calificaciones')
  const solicitudes = useApi('/api/instructor/solicitudes-intento')
  const [pestana, setPestana] = useState('calificar')
  const [detalle, setDetalle] = useState(null)
  const [notas, setNotas] = useState({})
  const [abriendo, setAbriendo] = useState(null)
  const [guardando, setGuardando] = useState(false)
  const [fallo, setFallo] = useState('')
  const [comentario, setComentario] = useState('')
  const filas = data || []

  async function abrir(intentoId) {
    setAbriendo(intentoId); setFallo('')
    try {
      const datos = await api(`/api/instructor/intentos/${intentoId}`)
      setDetalle(datos)
      const inicial = {}
      ;(datos.preguntas || []).filter((p) => p.manual).forEach((p) => {
        inicial[p.id] = { puntaje: p.respuesta?.puntajeObtenido ?? '', retroalimentacion: p.respuesta?.retroalimentacion || '' }
      })
      setNotas(inicial)
    } catch (ex) { toast.error(ex.message) } finally { setAbriendo(null) }
  }

  async function calificar(evento) {
    evento.preventDefault()
    setFallo('')
    const casos = (detalle.preguntas || []).filter((p) => p.manual)
    for (const caso of casos) {
      const valor = Number(notas[caso.id]?.puntaje)
      if (notas[caso.id]?.puntaje === '' || Number.isNaN(valor) || valor < 0 || valor > Number(caso.puntaje)) {
        setFallo(`Ingresa un puntaje entre 0 y ${caso.puntaje} en cada respuesta abierta.`)
        return
      }
    }
    setGuardando(true)
    try {
      const respuestas = Object.entries(notas).map(([preguntaId, v]) => ({ preguntaId: Number(preguntaId), puntaje: Number(v.puntaje), retroalimentacion: v.retroalimentacion }))
      const r = await api(`/api/instructor/intentos/${detalle.intentoId}/calificar`, { method: 'POST', body: { respuestas } })
      toast.success(`Intento ${String(r.estado).toLowerCase().replace(/_/g, ' ')}${r.notaFinal != null ? ` · nota ${r.notaFinal}` : ''}`)
      setDetalle(null)
      await recargar(true)
    } catch (ex) { setFallo(ex.message) } finally { setGuardando(false) }
  }

  const poner = (id, campo) => (e) => setNotas((previo) => ({ ...previo, [id]: { ...previo[id], [campo]: e.target.value } }))

  return (
    <div>
      <PageHeader breadcrumbs={[{ label: 'Instructor', to: '/instructor' }, { label: 'Calificación' }]} titulo="Bandeja de calificación" descripcion="Revisa respuestas abiertas y solicitudes de intento adicional." />
      <div className="mb-4 flex gap-2">
        <Button variant={pestana === 'calificar' ? 'dark' : 'secondary'} onClick={() => setPestana('calificar')}>Calificaciones <Badge tono="warning">{filas.length}</Badge></Button>
        <Button variant={pestana === 'solicitudes' ? 'dark' : 'secondary'} onClick={() => setPestana('solicitudes')}>Solicitudes de intento <Badge tono="warning">{(solicitudes.data || []).length}</Badge></Button>
      </div>
      {error && <Alert tono="danger" className="mb-6">{error.message}</Alert>}
      {pestana === 'solicitudes' ? (
        <div className="space-y-3">
          <Textarea rows={2} maxLength={1000} value={comentario} onChange={(e) => setComentario(e.target.value)} placeholder="Comentario opcional para el alumno" />
          {(solicitudes.data || []).map((solicitud) => (
            <Card key={solicitud.id}>
              <CardBody className="space-y-2">
                <p className="font-bold">{solicitud.alumno}</p>
                <p className="text-sm text-ink-muted">{solicitud.curso} · {solicitud.evaluacion}</p>
                <p className="text-sm">Intentos usados: {solicitud.intentosUsados}{solicitud.ultimaNota != null ? ` · última nota ${solicitud.ultimaNota}` : ''}</p>
                <p className="whitespace-pre-wrap text-sm">{solicitud.motivo || 'Sin motivo.'}</p>
                <div className="flex flex-wrap gap-2">
                  <Button onClick={() => resolver(solicitud.id, 'APROBAR')}>Aprobar (+1 intento)</Button>
                  <Button variant="secondary" onClick={() => resolver(solicitud.id, 'RECHAZAR')}>Rechazar</Button>
                </div>
              </CardBody>
            </Card>
          ))}
          {!solicitudes.loading && (solicitudes.data || []).length === 0 && <Card><EmptyState icono={CheckCircle2} titulo="Sin solicitudes" mensaje="Cuando un alumno pida un intento adicional, aparecerá aquí." /></Card>}
        </div>
      ) : (
      <div className="grid gap-6 lg:grid-cols-12">
        <section className="space-y-3 lg:col-span-5">
          {loading && !data && [0, 1, 2].map((i) => <Skeleton key={i} className="h-24" />)}
          {filas.map((fila) => (
            <motion.button key={fila.intentoId} type="button" onClick={() => abrir(fila.intentoId)} whileHover={{ y: -2 }} whileTap={{ scale: 0.99 }}
              className={cn('flex w-full items-center gap-3 rounded-2xl border bg-white p-4 text-left shadow-card transition', detalle?.intentoId === fila.intentoId ? 'border-primary ring-2 ring-primary/15' : 'border-line')}>
              <Avatar nombre={fila.alumno} />
              <span className="min-w-0 flex-1">
                <span className="block font-mono text-[11px] font-bold text-ink-muted">{fila.codigo}</span>
                <span className="block truncate font-bold">{fila.alumno}</span>
                <span className="block truncate text-xs text-ink-muted">{fila.curso ? `${fila.curso} · ` : ''}{fila.titulo}</span>
              </span>
              <span className="text-right"><Badge tono="warning" punto>{filas.length}</Badge><span className="mt-1 block text-[11px] text-ink-muted">{fila.enviadoEn ? String(fila.enviadoEn).replace('T', ' ').slice(0, 16) : 'Pendiente'}</span></span>
              {abriendo === fila.intentoId && <span className="h-4 w-4 animate-spin rounded-full border-2 border-primary border-t-transparent" />}
            </motion.button>
          ))}
          {!loading && filas.length === 0 && <Card><EmptyState icono={CheckCircle2} titulo="¡Bandeja al día!" mensaje="No hay casos de estudio pendientes. Cuando un alumno envíe uno, aparecerá aquí." /></Card>}
        </section>

        <section className="lg:col-span-7">
          {!detalle ? (
            <Card><EmptyState icono={ClipboardCheck} titulo="Elige un intento" mensaje="Selecciona un envío de la lista para leer la respuesta y asignar el puntaje." /></Card>
          ) : (
            <motion.form key={detalle.intentoId} onSubmit={calificar} initial={{ opacity: 0, x: 12 }} animate={{ opacity: 1, x: 0 }} transition={{ duration: 0.25 }}>
              <Card>
                <CardHeader titulo={detalle.curso} descripcion={`Puntaje automático ${detalle.puntajeAutomatico} · nota mínima ${detalle.notaMinima}`} />
                <CardBody className="space-y-5">
                  {(detalle.preguntas || []).filter((p) => p.manual).map((pregunta) => (
                    <article key={pregunta.id} className="rounded-xl border border-line p-4">
                      <p className="text-xs font-bold uppercase text-ink-muted">{pregunta.tipo === 'RESPUESTA_LARGA' ? 'Respuesta larga' : 'Caso de estudio'} · máx. {pregunta.puntaje}</p>
                      <p className="font-bold">{pregunta.enunciado}</p>
                      <p className="mt-3 whitespace-pre-wrap rounded-lg bg-slate-50 p-3 text-sm text-ink-soft">{pregunta.respuesta?.texto || 'El alumno no escribió respuesta.'}</p>
                      {pregunta.respuesta?.tieneAdjunto && <p className="mt-2 inline-flex items-center gap-1 text-xs font-semibold text-info-ink"><Paperclip className="h-3.5 w-3.5" /> Incluye archivo adjunto</p>}
                      <div className="mt-4 grid gap-4 sm:grid-cols-[140px_1fr]">
                        <Input label={`Puntaje (máx. ${pregunta.puntaje})`} requerido type="number" min="0" max={pregunta.puntaje} step="0.01" value={notas[pregunta.id]?.puntaje ?? ''} onChange={poner(pregunta.id, 'puntaje')} />
                        <Textarea label="Retroalimentación" rows={3} value={notas[pregunta.id]?.retroalimentacion || ''} onChange={poner(pregunta.id, 'retroalimentacion')} placeholder="Comenta qué estuvo bien y qué reforzar." />
                      </div>
                    </article>
                  ))}
                  {fallo && <Alert tono="danger">{fallo}</Alert>}
                </CardBody>
                <div className="flex justify-end gap-2 border-t border-line px-5 py-3">
                  <Button variant="secondary" onClick={() => setDetalle(null)}>Cancelar</Button>
                  <Button type="submit" loading={guardando} icon={CheckCircle2}>Guardar calificación</Button>
                </div>
              </Card>
            </motion.form>
          )}
        </section>
      </div>
      )}
    </div>
  )

  async function resolver(id, decision) {
    try {
      await api(`/api/instructor/solicitudes-intento/${id}/resolver`, { method: 'POST', body: { decision, comentario } })
      toast.success(decision === 'APROBAR' ? 'Intento adicional aprobado' : 'Solicitud rechazada')
      setComentario('')
      await solicitudes.recargar(true)
    } catch (ex) { toast.error(ex.message) }
  }
}
