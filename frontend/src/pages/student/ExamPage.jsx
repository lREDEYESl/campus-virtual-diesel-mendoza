import { useCallback, useEffect, useRef, useState } from 'react'
import { Link, useNavigate, useParams } from 'react-router-dom'
import { motion } from 'framer-motion'
import { Clock, Hourglass, Save, Send, ShieldX, Trophy, XCircle } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { cn } from '../../lib/cn'
import { Alert, Badge, Button, Card, CardBody, ConfirmDialog, Input, ProgressBar, Skeleton, Textarea } from '../../components/ui'

/** Una pregunta cuenta como respondida según la forma en que se contesta. */
function respondida(pregunta, respuesta) {
  if (!respuesta) return false
  if (pregunta.manual || pregunta.tipo === 'RESPUESTA_CORTA') return Boolean(respuesta.texto?.trim())
  if (pregunta.tipo === 'CASILLAS_VERIFICACION') return (respuesta.opcionIds || []).length > 0
  return Boolean(respuesta.opcionId)
}

function reloj(segundos) {
  const total = Math.max(0, segundos)
  return `${String(Math.floor(total / 60)).padStart(2, '0')}:${String(total % 60).padStart(2, '0')}`
}

function Resultado({ resultado }) {
  const aprobado = resultado.estado === 'APROBADO'
  const manual = resultado.pendienteManual || resultado.estado === 'PENDIENTE_CALIFICACION_MANUAL'
  const conConstancia = Boolean(resultado.constancia)
  const config = manual
    ? { icono: Hourglass, tono: 'bg-warning-soft text-warning-ink', titulo: 'Evaluación enviada · Pendiente de calificación por el instructor', texto: 'Tus respuestas abiertas quedaron en la bandeja del instructor. La nota definitiva aparecerá cuando las califique.' }
    : aprobado
      ? {
        icono: Trophy, tono: 'bg-success-soft text-success-ink', titulo: '¡Aprobaste la evaluación!',
        texto: conConstancia
          ? 'Completaste el curso: tu constancia ya está disponible en la sección de certificados.'
          : 'La constancia se emite cuando completes todas las lecciones y apruebes todas las evaluaciones publicadas del curso.',
      }
      : { icono: XCircle, tono: 'bg-danger-soft text-danger-ink', titulo: 'No alcanzaste la nota mínima', texto: 'Repasa el material del curso e inténtalo de nuevo si aún te quedan intentos. Un intento desaprobado no genera constancia.' }
  const Icono = config.icono
  return (
    <motion.section initial={{ opacity: 0, scale: 0.97 }} animate={{ opacity: 1, scale: 1 }} transition={{ duration: 0.3 }} className="mx-auto max-w-xl">
      <Card className="overflow-hidden text-center">
        <CardBody className="py-10">
          <motion.span initial={{ scale: 0 }} animate={{ scale: 1 }} transition={{ type: 'spring', stiffness: 240, damping: 14, delay: 0.1 }} className={cn('mx-auto flex h-20 w-20 items-center justify-center rounded-full', config.tono)}><Icono className="h-10 w-10" /></motion.span>
          <h1 className="mt-5 text-2xl font-extrabold">{config.titulo}</h1>
          <p className="mt-1 text-sm text-ink-muted">{resultado.titulo}</p>
          <p className="mx-auto mt-4 max-w-sm text-sm text-ink-soft">{config.texto}</p>
          {resultado.notaFinal != null && (
            <div className="mx-auto mt-6 max-w-lg text-left">
              <div className="flex items-center justify-center gap-8 rounded-2xl bg-slate-50 py-4">
                <div className="text-center"><p className="text-[11px] font-bold uppercase text-ink-faint">Tu nota</p><p className="text-3xl font-extrabold tabular-nums">{resultado.notaFinal}</p></div>
                <div className="text-center"><p className="text-[11px] font-bold uppercase text-ink-faint">Mínima</p><p className="text-3xl font-extrabold tabular-nums text-ink-muted">{resultado.notaMinima}</p></div>
              </div>
              <ul className="mt-4 space-y-2">
                {(resultado.preguntas || []).map((pregunta, i) => (
                  <li key={pregunta.id} className="rounded-xl border border-line p-3 text-sm">
                    <p className="font-bold">{i + 1}. {pregunta.enunciado}</p>
                    <p className="mt-1 text-ink-muted">Puntaje: {pregunta.respuesta?.puntajeObtenido ?? 0} / {pregunta.puntaje}</p>
                    {pregunta.respuesta?.retroalimentacion && <p className="mt-1 text-ink-soft">{pregunta.respuesta.retroalimentacion}</p>}
                  </li>
                ))}
              </ul>
            </div>
          )}
          {resultado.constancia && <p className="mt-4"><Badge tono="success" punto>Constancia {resultado.constancia.codigoVerificacion}</Badge></p>}
          <div className="mt-8 flex flex-wrap justify-center gap-2">
            <Link to={resultado.cursoId ? `/aula/cursos/${resultado.cursoId}#evaluaciones` : '/cursos'}><Button variant="secondary">{resultado.cursoId ? 'Volver al curso' : 'Volver a mis cursos'}</Button></Link>
            {conConstancia && <Link to="/certificados"><Button>Ver mis certificados</Button></Link>}
          </div>
        </CardBody>
      </Card>
    </motion.section>
  )
}

export default function ExamPage() {
  const { id } = useParams()
  const navegar = useNavigate()
  const [intento, setIntento] = useState(null)
  const [respuestas, setRespuestas] = useState({})
  const [segundos, setSegundos] = useState(0)
  const [guardado, setGuardado] = useState('')
  const [error, setError] = useState('')
  const [resultado, setResultado] = useState(null)
  const [confirmar, setConfirmar] = useState(false)
  const [enviandoUi, setEnviandoUi] = useState(false)
  const [guardandoUi, setGuardandoUi] = useState(false)
  const enviando = useRef(false)
  const respuestasRef = useRef(respuestas)
  respuestasRef.current = respuestas
  const intentoId = intento?.intentoId
  const preguntas = intento?.preguntas || []

  useEffect(() => {
    let activo = true
    api(`/api/aula/evaluaciones/${id}/iniciar`, { method: 'POST' })
      .then((datos) => {
        if (!activo) return
        setIntento(datos)
        setSegundos(datos.segundosRestantes || 0)
        const previas = {}
        ;(datos.preguntas || []).forEach((p) => { if (p.respuesta) previas[p.id] = { opcionId: p.respuesta.opcionId, opcionIds: p.respuesta.opcionIds || [], texto: p.respuesta.texto || '' } })
        setRespuestas(previas)
        if (datos.estado && datos.estado !== 'EN_CURSO') setResultado(datos)
      })
      .catch((ex) => { if (activo) setError(ex.message) })
    return () => { activo = false }
  }, [id])

  const cuerpo = useCallback(() => ({
    respuestas: Object.entries(respuestasRef.current).map(([preguntaId, v]) => ({ preguntaId: Number(preguntaId), opcionId: v.opcionId || null, opcionIds: v.opcionIds || [], texto: v.texto || null })),
  }), [])

  const guardar = useCallback(async (manual) => {
    if (!intentoId || resultado) return
    if (manual) setGuardandoUi(true)
    try {
      const datos = await api(`/api/aula/intentos/${intentoId}/autoguardar`, { method: 'PUT', body: cuerpo() })
      if (datos.estado && datos.estado !== 'EN_CURSO') { setResultado(datos); return }
      setGuardado(new Date().toLocaleTimeString('es-PE', { hour: '2-digit', minute: '2-digit', second: '2-digit' }))
      if (manual) toast.success('Respuestas guardadas')
    } catch (ex) { if (manual) toast.error(ex.message) } finally { if (manual) setGuardandoUi(false) }
  }, [intentoId, resultado, cuerpo])

  const enviar = useCallback(async (automatico) => {
    if (!intentoId || enviando.current || resultado) return
    enviando.current = true
    setEnviandoUi(true)
    try {
      await api(`/api/aula/intentos/${intentoId}/autoguardar`, { method: 'PUT', body: cuerpo() })
      const datos = await api(`/api/aula/intentos/${intentoId}/enviar`, { method: 'POST' })
      setResultado(datos)
      if (automatico) toast.info('Se agotó el tiempo: enviamos tus respuestas automáticamente.')
    } catch (ex) { if (!automatico) toast.error(ex.message) } finally { enviando.current = false; setEnviandoUi(false); setConfirmar(false) }
  }, [intentoId, resultado, cuerpo])

  useEffect(() => {
    if (!intentoId || resultado) return undefined
    const timer = setInterval(() => setSegundos((s) => Math.max(0, s - 1)), 1000)
    return () => clearInterval(timer)
  }, [intentoId, resultado])

  useEffect(() => { if (intentoId && !resultado && segundos === 0) enviar(true) }, [segundos, intentoId, resultado, enviar])

  useEffect(() => {
    if (!intentoId || resultado) return undefined
    const timer = setInterval(() => guardar(false), 30000)
    return () => clearInterval(timer)
  }, [intentoId, resultado, guardar])

  if (error && !intento) {
    return (
      <div className="mx-auto max-w-xl space-y-4">
        <Alert tono="danger" titulo="No pudimos iniciar la evaluación" accion={<Button size="sm" variant="secondary" onClick={() => navegar(-1)}>Volver</Button>}><span className="inline-flex items-center gap-2"><ShieldX className="h-4 w-4" />{error}</span></Alert>
        {String(error).toLowerCase().includes('intento') && <SolicitudDesdeExamen evaluacionId={id} />}
      </div>
    )
  }
  if (!intento) return <div className="mx-auto max-w-3xl space-y-4"><Skeleton className="h-20" /><Skeleton className="h-48" /><Skeleton className="h-48" /></div>
  if (resultado) return <Resultado resultado={resultado} />

  const contestadas = preguntas.filter((p) => respondida(p, respuestas[p.id])).length
  const fijar = (preguntaId, cambio) => setRespuestas((prev) => ({ ...prev, [preguntaId]: { ...(prev[preguntaId] || {}), ...cambio } }))
  const alternarCasilla = (preguntaId, opcionId) => setRespuestas((prev) => {
    const actuales = prev[preguntaId]?.opcionIds || []
    const opcionIds = actuales.includes(opcionId) ? actuales.filter((o) => o !== opcionId) : [...actuales, opcionId]
    return { ...prev, [preguntaId]: { ...(prev[preguntaId] || {}), opcionIds } }
  })
  const urgente = segundos <= 60
  const sinResponder = preguntas.length - contestadas

  return (
    <div className="mx-auto max-w-3xl">
      <div className="sticky top-16 z-20 lg:top-0 -mx-1 mb-5 rounded-2xl border border-line bg-white/95 p-4 shadow-lift backdrop-blur">
        <div className="flex items-center justify-between gap-4">
          <div className="min-w-0"><p className="truncate text-xs font-semibold text-ink-muted">{intento.titulo}</p><p className="text-xs text-ink-faint">{guardado ? `Guardado a las ${guardado}` : 'Autoguardado cada 30 s'}</p></div>
          <div className={cn('flex items-center gap-2 rounded-xl px-4 py-2 font-extrabold tabular-nums transition-colors', urgente ? 'animate-pulse bg-danger-soft text-danger-ink' : 'bg-ink text-white')}><Clock className="h-4 w-4" /><span className="text-xl">{reloj(segundos)}</span></div>
        </div>
        <div className="mt-3 flex items-center gap-3"><ProgressBar valor={(contestadas / Math.max(1, preguntas.length)) * 100} tono="primary" /><span className="shrink-0 text-xs font-bold tabular-nums">{contestadas}/{preguntas.length}</span></div>
      </div>

      <div className="space-y-4">
        {preguntas.map((pregunta, indice) => (
          <motion.article key={pregunta.id} initial={{ opacity: 0, y: 12 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.25, delay: Math.min(indice * 0.04, 0.3) }}>
            <Card>
              <CardBody>
                <div className="flex items-center justify-between"><Badge tono="neutral">Pregunta {indice + 1}</Badge><span className="text-xs font-bold text-ink-muted">{pregunta.puntaje} pts</span></div>
                <h2 className="mt-3 whitespace-pre-wrap text-base font-bold leading-snug">{pregunta.enunciado}</h2>
                {pregunta.manual || pregunta.tipo === 'CASO_ESTUDIO' || pregunta.tipo === 'RESPUESTA_LARGA' ? (
                  <div className="mt-4 space-y-2">
                    <Textarea rows={8} maxLength={4000} value={respuestas[pregunta.id]?.texto || ''} onChange={(e) => fijar(pregunta.id, { texto: e.target.value.slice(0, 4000) })} placeholder="Redacta tu respuesta…" />
                    <p className="text-right text-xs text-ink-muted">{(respuestas[pregunta.id]?.texto || '').length}/4000</p>
                  </div>
                ) : pregunta.tipo === 'RESPUESTA_CORTA' ? (
                  <div className="mt-4">
                    <Input value={respuestas[pregunta.id]?.texto || ''} maxLength={500} autoComplete="off" onChange={(e) => fijar(pregunta.id, { texto: e.target.value })}
                      placeholder="Escribe tu respuesta…" aria-label={`Respuesta a la pregunta ${indice + 1}`} pista="No importan las mayúsculas ni las tildes." />
                  </div>
                ) : pregunta.tipo === 'CASILLAS_VERIFICACION' ? (
                  <div className="mt-4 space-y-2" role="group" aria-label="Marca todas las opciones correctas">
                    <p className="text-xs font-semibold text-ink-muted">Marca todas las opciones correctas.</p>
                    {(pregunta.opciones || []).map((opcion) => {
                      const activa = (respuestas[pregunta.id]?.opcionIds || []).includes(opcion.id)
                      return (
                        <label key={opcion.id} className={cn('flex cursor-pointer items-center gap-3 rounded-xl border px-4 py-3 text-sm transition', activa ? 'border-primary bg-primary-soft/60 font-semibold ring-2 ring-primary/20' : 'border-line hover:border-slate-300 hover:bg-slate-50')}>
                          <input type="checkbox" checked={activa} onChange={() => alternarCasilla(pregunta.id, opcion.id)} className="h-4 w-4 rounded accent-primary" />
                          {opcion.texto}
                        </label>
                      )
                    })}
                  </div>
                ) : (
                  <div className="mt-4 space-y-2" role="radiogroup">
                    {(pregunta.opciones || []).map((opcion) => {
                      const activa = respuestas[pregunta.id]?.opcionId === opcion.id
                      return (
                        <label key={opcion.id} className={cn('flex cursor-pointer items-center gap-3 rounded-xl border px-4 py-3 text-sm transition', activa ? 'border-primary bg-primary-soft/60 font-semibold ring-2 ring-primary/20' : 'border-line hover:border-slate-300 hover:bg-slate-50')}>
                          <input type="radio" name={`p-${pregunta.id}`} checked={activa} onChange={() => fijar(pregunta.id, { opcionId: opcion.id })} className="h-4 w-4 accent-primary" />
                          {opcion.texto}
                        </label>
                      )
                    })}
                  </div>
                )}
              </CardBody>
            </Card>
          </motion.article>
        ))}
      </div>

      <div className="mt-6 flex flex-wrap justify-end gap-2">
        <Button variant="secondary" icon={Save} loading={guardandoUi} onClick={() => guardar(true)}>Guardar ahora</Button>
        <Button size="lg" icon={Send} onClick={() => setConfirmar(true)}>Enviar evaluación</Button>
      </div>
      <ConfirmDialog abierto={confirmar} alCerrar={() => setConfirmar(false)} alConfirmar={() => enviar(false)} cargando={enviandoUi} titulo="¿Enviar tu evaluación?" textoConfirmar="Sí, enviar"
        mensaje={sinResponder > 0 ? `Tienes ${sinResponder} pregunta${sinResponder > 1 ? 's' : ''} sin responder. Una vez enviada no podrás cambiar tus respuestas.` : 'Una vez enviada no podrás cambiar tus respuestas.'} />
    </div>
  )
}

function SolicitudDesdeExamen({ evaluacionId }) {
  const [abierto, setAbierto] = useState(false)
  const [motivo, setMotivo] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [pendiente, setPendiente] = useState(false)
  if (pendiente) return <Alert tono="warning">Solicitud pendiente de aprobación del instructor</Alert>
  return (
    <div>
      <Button variant="secondary" onClick={() => setAbierto(true)}>Solicitar intento adicional</Button>
      {abierto && (
        <form className="mt-3 space-y-3 rounded-2xl border border-line bg-white p-4" onSubmit={async (evento) => {
          evento.preventDefault()
          setEnviando(true)
          try {
            await api(`/api/aula/evaluaciones/${evaluacionId}/solicitar-intento`, { method: 'POST', body: { motivo } })
            toast.success('Solicitud enviada')
            setPendiente(true)
            setAbierto(false)
          } catch (ex) { toast.error(ex.message) } finally { setEnviando(false) }
        }}>
          <Textarea rows={4} maxLength={1000} value={motivo} onChange={(e) => setMotivo(e.target.value)} placeholder="Motivo opcional" />
          <div className="flex justify-end gap-2">
            <Button type="button" variant="ghost" onClick={() => setAbierto(false)}>Cancelar</Button>
            <Button type="submit" loading={enviando}>Enviar solicitud</Button>
          </div>
        </form>
      )}
    </div>
  )
}
