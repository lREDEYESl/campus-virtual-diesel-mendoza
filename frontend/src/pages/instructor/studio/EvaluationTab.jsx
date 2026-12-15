import { useEffect, useMemo, useRef, useState } from 'react'
import { Check, ClipboardList, ClipboardPlus, Pencil, Plus, Rocket, Save, Trash2, X } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../../api'
import { cn } from '../../../lib/cn'
import { Alert, Badge, Button, Card, CardBody, CardHeader, ConfirmDialog, EmptyState, Input, ProgressBar, Select, Textarea } from '../../../components/ui'

const TIPO = {
  SELECCION_MULTIPLE: 'Opción única',
  CASILLAS_VERIFICACION: 'Casillas de verificación',
  VERDADERO_FALSO: 'Verdadero / Falso',
  RESPUESTA_CORTA: 'Respuesta corta',
  CASO_ESTUDIO: 'Caso de estudio',
  RESPUESTA_LARGA: 'Respuesta larga / Desarrollo',
}
const AYUDA_TIPO = {
  SELECCION_MULTIPLE: 'El participante elige una sola opción.',
  CASILLAS_VERIFICACION: 'El participante marca varias casillas; obtiene el puntaje solo si coincide el conjunto exacto.',
  VERDADERO_FALSO: 'Dos alternativas fijas: Verdadero o Falso.',
  RESPUESTA_CORTA: 'El participante escribe la respuesta; no se distinguen mayúsculas, tildes ni espacios.',
  CASO_ESTUDIO: 'El estudiante redactará su respuesta en un cuadro de texto libre y quedará pendiente de revisión en tu Bandeja de calificación.',
  RESPUESTA_LARGA: 'El estudiante redactará su respuesta en un cuadro de texto libre y quedará pendiente de revisión en tu Bandeja de calificación.',
}
const CON_OPCIONES = ['SELECCION_MULTIPLE', 'CASILLAS_VERIFICACION']
const ABIERTA = ['CASO_ESTUDIO', 'RESPUESTA_LARGA']
const MIN_OPCIONES = 2
const MAX_OPCIONES = 10
const NUEVA = 'nueva'
const CFG_VACIA = { titulo: '', notaMinima: 14, tiempoLimiteMinutos: 30, maximoIntentos: 2 }

function preguntaVacia(tipo = 'SELECCION_MULTIPLE') {
  return {
    tipo, enunciado: '', puntaje: 4,
    opciones: CON_OPCIONES.includes(tipo) ? ['', ''] : tipo === 'VERDADERO_FALSO' ? ['Verdadero', 'Falso'] : [],
    correcta: 1, correctas: [], respuestasAceptadas: '',
  }
}

function errorDePregunta(p) {
  if (p.enunciado.trim().length < 5) return 'Escribe el enunciado de la pregunta (mínimo 5 caracteres).'
  const puntaje = Number(p.puntaje)
  if (!(puntaje > 0) || puntaje > 20) return 'El puntaje debe ser mayor que 0 y no superar 20.'
  if (CON_OPCIONES.includes(p.tipo)) {
    if (p.opciones.length < MIN_OPCIONES) return 'Agrega al menos 2 opciones de respuesta.'
    if (p.opciones.some((o) => !o.trim())) return 'Completa el texto de todas las opciones o quita las que sobran.'
    const textos = p.opciones.map((o) => o.trim().toLowerCase())
    if (new Set(textos).size !== textos.length) return 'Hay opciones repetidas.'
    if (p.tipo === 'CASILLAS_VERIFICACION' && p.correctas.length === 0) return 'Marca al menos una casilla correcta.'
  }
  if (p.tipo === 'RESPUESTA_CORTA' && !p.respuestasAceptadas.split(/[,;\n]/).some((r) => r.trim())) return 'Escribe al menos una respuesta aceptada.'
  return ''
}

function cuerpoDePregunta(p) {
  const cuerpo = { tipo: p.tipo, enunciado: p.enunciado.trim(), puntaje: Number(p.puntaje) }
  if (CON_OPCIONES.includes(p.tipo)) cuerpo.opciones = p.opciones.map((o) => o.trim())
  if (p.tipo === 'CASILLAS_VERIFICACION') cuerpo.correctas = [...p.correctas].sort((a, b) => a - b)
  else if (p.tipo === 'RESPUESTA_CORTA') cuerpo.respuestasAceptadas = p.respuestasAceptadas.trim()
  else if (!ABIERTA.includes(p.tipo)) cuerpo.correcta = Number(p.correcta)
  return cuerpo
}

/** Opciones dinámicas (mínimo 2): radios para una sola correcta, casillas para varias. */
function EditorOpciones({ pregunta, alCambiar }) {
  const varias = pregunta.tipo === 'CASILLAS_VERIFICACION'
  const { opciones } = pregunta

  const escribir = (i, texto) => alCambiar({ ...pregunta, opciones: opciones.map((o, k) => (k === i ? texto : o)) })
  const agregar = () => alCambiar({ ...pregunta, opciones: [...opciones, ''] })
  const quitar = (i) => {
    const posicion = i + 1
    const correcta = pregunta.correcta === posicion ? 1 : pregunta.correcta > posicion ? pregunta.correcta - 1 : pregunta.correcta
    const correctas = pregunta.correctas.filter((c) => c !== posicion).map((c) => (c > posicion ? c - 1 : c))
    alCambiar({ ...pregunta, opciones: opciones.filter((_, k) => k !== i), correcta, correctas })
  }
  const marcar = (i) => {
    const posicion = i + 1
    if (!varias) { alCambiar({ ...pregunta, correcta: posicion }); return }
    const correctas = pregunta.correctas.includes(posicion) ? pregunta.correctas.filter((c) => c !== posicion) : [...pregunta.correctas, posicion]
    alCambiar({ ...pregunta, correctas })
  }

  return (
    <div className="space-y-2">
      <p className="text-sm font-semibold">Opciones · {varias ? 'marca todas las correctas' : 'marca la correcta'}</p>
      {opciones.map((opcion, i) => (
        <div key={i} className="flex items-center gap-2">
          <input
            type={varias ? 'checkbox' : 'radio'} name="opcion-correcta" className="h-4 w-4 shrink-0 accent-primary"
            checked={varias ? pregunta.correctas.includes(i + 1) : Number(pregunta.correcta) === i + 1}
            onChange={() => marcar(i)} aria-label={`Opción ${i + 1} correcta`}
          />
          <div className="min-w-0 flex-1"><Input value={opcion} placeholder={`Opción ${i + 1}`} maxLength={500} onChange={(e) => escribir(i, e.target.value)} aria-label={`Texto de la opción ${i + 1}`} /></div>
          <Button size="icon" variant="ghost" aria-label={`Quitar opción ${i + 1}`} title={opciones.length <= MIN_OPCIONES ? 'Se necesitan al menos 2 opciones' : 'Quitar opción'}
            disabled={opciones.length <= MIN_OPCIONES} className="shrink-0 text-ink-muted hover:bg-danger-soft hover:text-danger" onClick={() => quitar(i)}>
            <X className="h-4 w-4" />
          </Button>
        </div>
      ))}
      <div className="flex items-center justify-between gap-3">
        <Button size="sm" variant="secondary" icon={Plus} onClick={agregar} disabled={opciones.length >= MAX_OPCIONES}>Agregar opción</Button>
        <span className="text-xs text-ink-muted">{opciones.length} de {MAX_OPCIONES} · mínimo {MIN_OPCIONES}</span>
      </div>
    </div>
  )
}

function TarjetaPregunta({ item, numero, enEdicion, alEditar, alBorrar }) {
  const correctas = item.tipo === 'CASILLAS_VERIFICACION' ? (item.correctas || []) : item.correcta ? [item.correcta] : []
  return (
    <li className={cn('rounded-xl border p-3 transition', enEdicion ? 'border-primary bg-primary-soft/40 ring-2 ring-primary/15' : 'border-line')}>
      <div className="flex items-start justify-between gap-3">
        <div className="min-w-0">
          <p className="text-xs font-bold text-ink-muted">{numero}. {TIPO[item.tipo] || item.tipo} · {item.puntaje} pts</p>
          <p className="mt-0.5 whitespace-pre-wrap text-sm">{item.enunciado}</p>
        </div>
        <div className="flex shrink-0 gap-1">
          <Button size="icon" variant="ghost" aria-label="Editar pregunta" title="Editar" className="text-primary hover:bg-primary-soft" onClick={alEditar}><Pencil className="h-4 w-4" /></Button>
          <Button size="icon" variant="ghost" aria-label="Eliminar pregunta" title="Eliminar" className="text-danger hover:bg-danger-soft" onClick={alBorrar}><Trash2 className="h-4 w-4" /></Button>
        </div>
      </div>
      {(item.opciones || []).length > 0 && (
        <ul className="mt-2 space-y-1">
          {item.opciones.map((texto, i) => {
            const correcta = correctas.includes(i + 1)
            return (
              <li key={i} className={cn('flex items-start gap-2 text-xs', correcta ? 'font-semibold text-success-ink' : 'text-ink-muted')}>
                <span className={cn('mt-0.5 flex h-3.5 w-3.5 shrink-0 items-center justify-center rounded-full border', correcta ? 'border-success bg-success text-white' : 'border-slate-300')}>{correcta && <Check className="h-2.5 w-2.5" aria-label="Correcta" />}</span>
                <span className="min-w-0 break-words">{texto}</span>
              </li>
            )
          })}
        </ul>
      )}
      {item.tipo === 'RESPUESTA_CORTA' && item.respuestasAceptadas && <p className="mt-2 text-xs text-success-ink"><span className="font-semibold">Respuestas aceptadas:</span> {item.respuestasAceptadas}</p>}
    </li>
  )
}

export default function EvaluationTab({ editor, alCambiar }) {
  const cursoId = editor.id
  const evaluaciones = editor.evaluaciones || []
  const [activa, setActiva] = useState(() => evaluaciones[0]?.id ?? NUEVA)
  const evaluacion = activa === NUEVA ? null : evaluaciones.find((e) => e.id === activa) || null
  const [cfg, setCfg] = useState(CFG_VACIA)
  const [pregunta, setPregunta] = useState(preguntaVacia)
  const [editando, setEditando] = useState(null)
  const [borrar, setBorrar] = useState(null)
  const [borrarEvaluacion, setBorrarEvaluacion] = useState(false)
  const [trabajando, setTrabajando] = useState('')
  const [error, setError] = useState('')
  const formulario = useRef(null)

  // Si la evaluación elegida ya no existe (se eliminó), se pasa a la primera disponible.
  useEffect(() => {
    if (activa !== NUEVA && !evaluacion) setActiva(evaluaciones[0]?.id ?? NUEVA)
  }, [activa, evaluacion, evaluaciones])

  // La configuración y el formulario de pregunta siguen a la evaluación seleccionada.
  const cargada = evaluacion?.id ?? null
  useEffect(() => {
    setCfg(evaluacion
      ? { titulo: evaluacion.titulo || '', notaMinima: evaluacion.notaMinima ?? 14, tiempoLimiteMinutos: evaluacion.tiempo ?? 30, maximoIntentos: evaluacion.intentos ?? 2 }
      : { ...CFG_VACIA, titulo: `Evaluación ${evaluaciones.length + 1}` })
    setPregunta(preguntaVacia()); setEditando(null); setError('')
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [activa, cargada])

  const preguntas = evaluacion?.preguntas || []
  const total = useMemo(() => preguntas.reduce((suma, p) => suma + Number(p.puntaje || 0), 0), [preguntas])
  const minima = Number(cfg.notaMinima) || 0
  const coherente = total > 0 && minima > 0 && minima <= total
  const conIntentos = (evaluacion?.intentosEnviados || 0) > 0

  async function ejecutar(clave, accion, mensaje) {
    setTrabajando(clave); setError('')
    try {
      const respuesta = await accion()
      toast.success(mensaje)
      await alCambiar()
      return respuesta || true
    } catch (ex) { setError(ex.message); toast.error(ex.message); return null } finally { setTrabajando('') }
  }

  async function guardarCfg(evento) {
    evento.preventDefault()
    if (cfg.titulo.trim().length < 3) { setError('Ponle un título a la evaluación (mínimo 3 caracteres).'); return }
    const cuerpo = { titulo: cfg.titulo.trim(), notaMinima: Number(cfg.notaMinima), tiempoLimiteMinutos: Number(cfg.tiempoLimiteMinutos), maximoIntentos: Number(cfg.maximoIntentos) }
    if (evaluacion) {
      await ejecutar('cfg', () => api(`/api/instructor/evaluaciones/${evaluacion.id}`, { method: 'PUT', body: cuerpo }), 'Configuración guardada')
      return
    }
    const creada = await ejecutar('cfg', () => api(`/api/instructor/cursos/${cursoId}/evaluaciones`, { method: 'POST', body: cuerpo }), 'Evaluación creada')
    if (creada?.id) setActiva(creada.id)
  }

  async function guardarPregunta(evento) {
    evento.preventDefault()
    const problema = errorDePregunta(pregunta)
    if (problema) { setError(problema); return }
    const base = `/api/instructor/evaluaciones/${evaluacion.id}/preguntas`
    const ok = editando
      ? await ejecutar('pregunta', () => api(`${base}/${editando}`, { method: 'PUT', body: cuerpoDePregunta(pregunta) }), 'Pregunta actualizada')
      : await ejecutar('pregunta', () => api(base, { method: 'POST', body: cuerpoDePregunta(pregunta) }), 'Pregunta agregada')
    if (ok) { setPregunta(preguntaVacia(pregunta.tipo)); setEditando(null) }
  }

  function editarPregunta(item) {
    setError('')
    setEditando(item.id)
    setPregunta({
      tipo: item.tipo, enunciado: item.enunciado || '', puntaje: item.puntaje ?? 4,
      opciones: item.tipo === 'VERDADERO_FALSO' ? ['Verdadero', 'Falso'] : CON_OPCIONES.includes(item.tipo) ? [...(item.opciones || [])] : [],
      correcta: item.correcta || 1, correctas: [...(item.correctas || [])], respuestasAceptadas: item.respuestasAceptadas || '',
    })
    formulario.current?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }

  function cancelarEdicion() { setEditando(null); setPregunta(preguntaVacia()); setError('') }

  function cambiarTipo(tipo) {
    const conservar = CON_OPCIONES.includes(tipo) && CON_OPCIONES.includes(pregunta.tipo)
    const base = preguntaVacia(tipo)
    setPregunta({
      ...base, enunciado: pregunta.enunciado, puntaje: pregunta.puntaje,
      opciones: conservar ? pregunta.opciones : base.opciones,
      correcta: conservar ? pregunta.correcta : 1,
      correctas: conservar && tipo === 'CASILLAS_VERIFICACION' ? [pregunta.correcta] : [],
    })
  }

  async function eliminarEvaluacion() {
    const ok = await ejecutar('borrar-eval', () => api(`/api/instructor/evaluaciones/${evaluacion.id}`, { method: 'DELETE' }), 'Evaluación eliminada')
    setBorrarEvaluacion(false)
    if (ok) setActiva(evaluaciones.find((e) => e.id !== evaluacion.id)?.id ?? NUEVA)
  }

  return (
    <div className="space-y-6">
      <Card>
        <CardHeader titulo="Evaluaciones del curso" descripcion="Un curso puede tener varias evaluaciones. El participante debe aprobar todas las publicadas para obtener su constancia."
          accion={<Button size="sm" icon={Plus} onClick={() => setActiva(NUEVA)} disabled={activa === NUEVA}>Nueva evaluación</Button>} />
        <CardBody>
          {evaluaciones.length === 0
            ? <EmptyState icono={ClipboardList} titulo="Este curso aún no tiene evaluaciones" mensaje="Crea la primera con el formulario de abajo y agrega sus preguntas." className="py-6" />
            : (
              <ul className="grid gap-3 sm:grid-cols-2 xl:grid-cols-3">
                {evaluaciones.map((item) => {
                  const elegida = item.id === activa
                  return (
                    <li key={item.id}>
                      <button type="button" onClick={() => setActiva(item.id)} aria-current={elegida}
                        className={cn('flex h-full w-full flex-col rounded-xl border p-3 text-left transition', elegida ? 'border-primary bg-primary-soft/50 ring-2 ring-primary/15' : 'border-line bg-white hover:border-slate-300')}>
                        <span className="flex items-start justify-between gap-2">
                          <span className="line-clamp-2 text-sm font-bold leading-snug">{item.titulo}</span>
                          <Badge tono={item.estado === 'PUBLICADA' ? 'success' : 'warning'} punto>{item.estado === 'PUBLICADA' ? 'Publicada' : 'Borrador'}</Badge>
                        </span>
                        <span className="mt-2 text-xs text-ink-muted">{(item.preguntas || []).length} preguntas · {Number(item.puntajeTotal || 0)} pts · nota mínima {item.notaMinima}</span>
                        <span className="text-xs text-ink-muted">{item.tiempo} min · {item.intentos} {item.intentos === 1 ? 'intento' : 'intentos'}</span>
                      </button>
                    </li>
                  )
                })}
              </ul>
            )}
        </CardBody>
      </Card>

      {error && <Alert tono="danger">{error}</Alert>}

      <div className="grid gap-6 xl:grid-cols-2">
        <div className="space-y-6">
          <Card>
            <CardHeader titulo={evaluacion ? 'Configuración' : 'Nueva evaluación'} descripcion="Nota mínima, tiempo y número de intentos."
              accion={evaluacion && <Badge tono={evaluacion.estado === 'PUBLICADA' ? 'success' : 'warning'} punto>{evaluacion.estado}</Badge>} />
            <form onSubmit={guardarCfg}>
              <CardBody className="grid gap-4 sm:grid-cols-3">
                <div className="sm:col-span-3"><Input label="Título" requerido maxLength={200} value={cfg.titulo} onChange={(e) => setCfg({ ...cfg, titulo: e.target.value })} /></div>
                <Input label="Nota mínima" type="number" step="0.5" min="0" max="20" value={cfg.notaMinima} onChange={(e) => setCfg({ ...cfg, notaMinima: e.target.value })} ayuda="Puntaje mínimo para aprobar esta evaluación." />
                <Input label="Minutos" type="number" min="1" value={cfg.tiempoLimiteMinutos} onChange={(e) => setCfg({ ...cfg, tiempoLimiteMinutos: e.target.value })} />
                <Input label="Intentos" type="number" min="1" value={cfg.maximoIntentos} onChange={(e) => setCfg({ ...cfg, maximoIntentos: e.target.value })} />
              </CardBody>
              <div className="flex flex-wrap items-center justify-between gap-2 border-t border-line px-5 py-3">
                {evaluacion
                  ? <Button variant="ghost" icon={Trash2} className="text-danger hover:bg-danger-soft" onClick={() => setBorrarEvaluacion(true)}>Eliminar evaluación</Button>
                  : <span className="text-xs text-ink-muted">Después podrás agregar las preguntas y publicarla.</span>}
                <div className="flex flex-wrap gap-2">
                  {evaluacion && evaluacion.estado !== 'PUBLICADA' && (
                    <Button variant="dark" icon={Rocket} loading={trabajando === 'pub'}
                      onClick={() => ejecutar('pub', () => api(`/api/instructor/evaluaciones/${evaluacion.id}/publicar`, { method: 'POST' }), 'Evaluación publicada. Los inscritos fueron notificados.')}>Publicar</Button>
                  )}
                  <Button type="submit" icon={evaluacion ? Save : Plus} loading={trabajando === 'cfg'}>{evaluacion ? 'Guardar configuración' : 'Crear evaluación'}</Button>
                </div>
              </div>
            </form>
          </Card>

          {evaluacion && (
            <div ref={formulario} className="scroll-mt-6">
            <Card className={cn(editando && 'ring-2 ring-primary/30')}>
              <CardHeader titulo={editando ? 'Editar pregunta' : 'Nueva pregunta'} descripcion={editando ? 'Modifica el enunciado, el tipo, el puntaje o las opciones y guarda los cambios.' : undefined}
                accion={editando && <Badge tono="primary">Modo edición</Badge>} />
              <form onSubmit={guardarPregunta}>
                <CardBody className="space-y-4">
                  {conIntentos && <Alert tono="warning">Esta evaluación ya tiene intentos enviados: solo puedes corregir el texto del enunciado y de las opciones.</Alert>}
                  <Select label="Tipo de pregunta" value={pregunta.tipo} onChange={(e) => cambiarTipo(e.target.value)} pista={AYUDA_TIPO[pregunta.tipo]}>
                    {Object.entries(TIPO).map(([codigo, etiqueta]) => <option key={codigo} value={codigo}>{etiqueta}</option>)}
                  </Select>
                  <Textarea label={ABIERTA.includes(pregunta.tipo) ? 'Caso y pregunta' : 'Enunciado'} requerido rows={ABIERTA.includes(pregunta.tipo) ? 6 : 3} maxLength={2000}
                    value={pregunta.enunciado} onChange={(e) => setPregunta({ ...pregunta, enunciado: e.target.value })} />
                  {CON_OPCIONES.includes(pregunta.tipo) && <EditorOpciones pregunta={pregunta} alCambiar={setPregunta} />}
                  {pregunta.tipo === 'VERDADERO_FALSO' && (
                    <Select label="Respuesta correcta" value={pregunta.correcta} onChange={(e) => setPregunta({ ...pregunta, correcta: Number(e.target.value) })}>
                      <option value={1}>Verdadero</option><option value={2}>Falso</option>
                    </Select>
                  )}
                  {pregunta.tipo === 'RESPUESTA_CORTA' && (
                    <Input label="Respuesta(s) aceptada(s)" requerido value={pregunta.respuestasAceptadas} onChange={(e) => setPregunta({ ...pregunta, respuestasAceptadas: e.target.value })}
                      placeholder="Ej. Common Rail, riel común" pista="Separa con comas las respuestas que se darán por válidas." />
                  )}
                  <div className="w-32"><Input label="Puntaje" type="number" min="0.5" max="20" step="0.5" value={pregunta.puntaje} onChange={(e) => setPregunta({ ...pregunta, puntaje: e.target.value })} /></div>
                </CardBody>
                <div className="flex flex-wrap justify-end gap-2 border-t border-line px-5 py-3">
                  {editando
                    ? <><Button variant="secondary" onClick={cancelarEdicion} disabled={trabajando === 'pregunta'}>Cancelar</Button><Button type="submit" icon={Save} loading={trabajando === 'pregunta'}>Guardar cambios</Button></>
                    : <Button type="submit" variant="dark" icon={ClipboardPlus} loading={trabajando === 'pregunta'}>Agregar pregunta</Button>}
                </div>
              </form>
            </Card>
            </div>
          )}
        </div>

        <Card className="self-start">
          <CardHeader titulo="Banco de preguntas" descripcion={evaluacion ? `${evaluacion.titulo} · ${preguntas.length} preguntas · ${total} puntos` : 'Crea la evaluación para empezar a agregar preguntas.'} />
          <CardBody>
            {!evaluacion ? <EmptyState titulo="Primero crea la evaluación" mensaje="Guarda la configuración para poder agregar preguntas." className="py-8" /> : (
              <>
                <div className="flex items-center justify-between text-xs font-semibold"><span>Puntaje total {total}</span><span>Nota mínima {minima}</span></div>
                <ProgressBar className="mt-2" valor={total === 0 ? 0 : Math.min(100, (minima / Math.max(total, minima)) * 100)} tono={coherente ? 'success' : 'warning'} />
                <p className={cn('mt-2 text-xs', coherente ? 'text-success-ink' : 'text-warning-ink')}>{coherente ? 'La nota mínima cabe en el puntaje total.' : 'Puedes guardar el borrador así; al publicar, la nota mínima debe ser mayor que 0 y no superar el puntaje total.'}</p>
                <ul className="mt-4 space-y-2">
                  {preguntas.map((item, i) => (
                    <TarjetaPregunta key={item.id} item={item} numero={i + 1} enEdicion={editando === item.id} alEditar={() => editarPregunta(item)} alBorrar={() => setBorrar(item)} />
                  ))}
                </ul>
                {preguntas.length === 0 && <EmptyState titulo="Sin preguntas todavía" mensaje="Agrega preguntas para armar la evaluación." className="py-8" />}
              </>
            )}
          </CardBody>
        </Card>
      </div>

      <ConfirmDialog abierto={Boolean(borrar)} alCerrar={() => setBorrar(null)} peligro titulo="Eliminar pregunta" textoConfirmar="Eliminar" cargando={trabajando === 'borrar'}
        mensaje="La pregunta se quitará del banco de la evaluación. Esta acción no se puede deshacer."
        alConfirmar={async () => {
          const id = borrar.id
          await ejecutar('borrar', () => api(`/api/instructor/evaluaciones/${evaluacion.id}/preguntas/${id}`, { method: 'DELETE' }), 'Pregunta eliminada')
          if (editando === id) cancelarEdicion()
          setBorrar(null)
        }} />
      <ConfirmDialog abierto={borrarEvaluacion} alCerrar={() => setBorrarEvaluacion(false)} peligro titulo="Eliminar evaluación" textoConfirmar="Eliminar" cargando={trabajando === 'borrar-eval'}
        mensaje={conIntentos
          ? `«${evaluacion?.titulo || ''}» ya tiene intentos enviados: se archivará para conservar el historial y dejará de exigirse a los participantes.`
          : `Se eliminará «${evaluacion?.titulo || ''}» con todas sus preguntas. Esta acción no se puede deshacer.`}
        alConfirmar={eliminarEvaluacion} />
    </div>
  )
}
