import { useEffect, useMemo, useState } from 'react'
import { BookOpen, Eye, UserPlus, Users } from 'lucide-react'
import { toast } from 'sonner'
import { api, inscribirIndividual, inscribirPorRol } from '../../api'
import { useApi } from '../../hooks/useApi'
import { ROLES } from '../../constants/roles'
import { nivelLegible } from '../../lib/format'
import { cn } from '../../lib/cn'
import { Alert, Badge, TONO_ESTADO, Button, Card, CourseCard, Drawer, EmptyState, Modal, PageHeader, SearchInput, SkeletonCards } from '../../components/ui'

const ROLES_OPERATIVOS = ['ROLE_TECNICO', 'ROLE_RECEPCIONISTA']
const PIE = 'Consulta de cursos y gestión de inscripciones. La creación y edición de contenido es responsabilidad de los instructores.'

function rolVisible(roles) {
  const operativo = (roles || []).find((rol) => ROLES_OPERATIVOS.includes(rol))
  return ROLES[operativo]?.corto || 'Personal'
}

function Detalle({ editor, alInscribir }) {
  const evaluaciones = editor.evaluaciones || []
  const publicado = editor.estado === 'PUBLICADO'
  return (
    <div className="space-y-5 text-sm">
      <div className="flex flex-wrap gap-2">
        <Badge tono={TONO_ESTADO[editor.estado] || 'neutral'} punto>{editor.estado}</Badge>
        <Badge tono="primary">{nivelLegible(editor.nivel)}</Badge>
        <Badge tono="neutral">Audiencia: {editor.audienciaObjetivo}</Badge>
      </div>
      <p className="text-ink-soft">{editor.descripcion}</p>
      <section>
        <h3 className="mb-2 font-bold">Temario</h3>
        {(editor.modulos || []).length === 0 && <p className="text-ink-muted">El instructor aún no armó el temario.</p>}
        <ol className="space-y-3">
          {(editor.modulos || []).map((modulo) => (
            <li key={modulo.id} className="rounded-xl border border-line p-3">
              <p className="font-semibold">{modulo.orden}. {modulo.titulo}</p>
              <ul className="mt-1.5 space-y-1 text-ink-muted">
                {(modulo.lecciones || []).map((leccion) => <li key={leccion.id}>• {leccion.titulo} <span className="text-xs">({(leccion.contenidos || []).length} materiales{leccion.contenidoTeorico ? ' + teoría' : ''})</span></li>)}
              </ul>
            </li>
          ))}
        </ol>
      </section>
      <section>
        <h3 className="mb-1 font-bold">Evaluaciones ({evaluaciones.length})</h3>
        {evaluaciones.length === 0 && <p className="text-ink-muted">Sin evaluaciones configuradas.</p>}
        <ul className="space-y-1 text-ink-muted">
          {evaluaciones.map((evaluacion) => (
            <li key={evaluacion.id}>• {evaluacion.titulo} · {evaluacion.estado} · nota mínima {evaluacion.notaMinima} · {(evaluacion.preguntas || []).length} preguntas</li>
          ))}
        </ul>
      </section>
      <section>
        <div className="mb-2 flex flex-wrap items-center justify-between gap-2">
          <h3 className="font-bold">Inscritos ({(editor.inscritos || []).length})</h3>
          <Button size="sm" icon={UserPlus} disabled={!publicado} title={publicado ? 'Inscribir personal' : 'Solo se puede inscribir personal en cursos publicados'} onClick={alInscribir}>
            Inscribir personal
          </Button>
        </div>
        {!publicado && <p className="mb-2 text-xs text-ink-muted">Solo se puede inscribir personal en cursos publicados.</p>}
        <p className="text-ink-muted">{(editor.inscritos || []).join(', ') || 'Sin participantes inscritos.'}</p>
      </section>
    </div>
  )
}

function ModalInscripcion({ abierto, alCerrar, cursoId, inscritos, alListo }) {
  const [modo, setModo] = useState('individual')
  const [texto, setTexto] = useState('')
  const [elegidos, setElegidos] = useState([])
  const [rol, setRol] = useState('ROLE_TECNICO')
  const [personal, setPersonal] = useState([])
  const [trabajando, setTrabajando] = useState(false)
  const [error, setError] = useState('')

  const ya = useMemo(() => new Set(inscritos || []), [inscritos])
  const operativos = useMemo(
    () => personal.filter((fila) => fila.activo && (fila.roles || []).some((codigo) => ROLES_OPERATIVOS.includes(codigo)) && !ya.has(fila.nombre)),
    [personal, ya],
  )
  const busqueda = texto.trim().toLowerCase()
  const visibles = operativos.filter((fila) => {
    const etiqueta = `${fila.nombre} ${fila.puesto} ${rolVisible(fila.roles)}`.toLowerCase()
    return !busqueda || etiqueta.includes(busqueda)
  })
  const delRol = operativos.filter((fila) => (fila.roles || []).includes(rol))

  useEffect(() => {
    if (!abierto) return undefined
    let vivo = true
    setError('')
    setElegidos([])
    api('/api/admin/usuarios')
      .then((respuesta) => { if (vivo) setPersonal(respuesta.panel?.filas || []) })
      .catch((ex) => { if (vivo) setError(ex.message) })
    return () => { vivo = false }
  }, [abierto])

  function alternar(id) {
    setElegidos((actual) => (actual.includes(id) ? actual.filter((item) => item !== id) : [...actual, id]))
  }

  async function confirmar() {
    setTrabajando(true)
    setError('')
    try {
      const resultado = modo === 'individual'
        ? await inscribirIndividual(cursoId, elegidos)
        : await inscribirPorRol(cursoId, rol)
      const n = resultado.inscritos || 0
      const extra = resultado.yaInscritos ? ` ${resultado.yaInscritos} ya estaban inscritos.` : ''
      toast.success(`${n} colaborador(es) inscrito(s) correctamente.${extra}`)
      setElegidos([])
      alListo()
    } catch (ex) {
      setError(ex.message)
    } finally {
      setTrabajando(false)
    }
  }

  return (
    <Modal
      abierto={abierto}
      alCerrar={alCerrar}
      titulo="Inscribir personal"
      descripcion="Técnicos y recepción activos. Quien ya está inscrito se omite."
      tamano="lg"
      pie={(
        <>
          <Button variant="secondary" onClick={alCerrar}>Cancelar</Button>
          <Button icon={UserPlus} loading={trabajando} disabled={modo === 'individual' ? elegidos.length === 0 : delRol.length === 0} onClick={confirmar}>
            Confirmar inscripción
          </Button>
        </>
      )}
    >
      <div className="mb-4 grid grid-cols-2 gap-2">
        {[{ id: 'individual', label: 'Individual' }, { id: 'rol', label: 'Por rol' }].map((opcion) => (
          <button
            key={opcion.id}
            type="button"
            onClick={() => { setModo(opcion.id); setError('') }}
            className={cn('rounded-xl border px-3 py-2 text-sm font-bold', modo === opcion.id ? 'border-primary bg-primary-soft text-primary-hover' : 'border-line text-ink-soft')}
          >
            {opcion.label}
          </button>
        ))}
      </div>
      {modo === 'individual' ? (
        <div className="space-y-3">
          <SearchInput valor={texto} alCambiar={setTexto} placeholder="Buscar por nombre, puesto o rol…" />
          <ul className="max-h-72 space-y-2 overflow-y-auto">
            {visibles.map((fila) => {
              const activo = elegidos.includes(fila.id)
              return (
                <li key={fila.id}>
                  <label className={cn('flex cursor-pointer items-center gap-3 rounded-xl border p-3', activo ? 'border-primary bg-primary-soft/50' : 'border-line')}>
                    <input type="checkbox" checked={activo} onChange={() => alternar(fila.id)} className="h-4 w-4 accent-primary" />
                    <span>
                      <span className="block text-sm font-bold">{fila.nombre}</span>
                      <span className="text-xs text-ink-muted">{fila.puesto} · {rolVisible(fila.roles)}</span>
                    </span>
                  </label>
                </li>
              )
            })}
            {visibles.length === 0 && <li className="text-sm text-ink-muted">No hay personal activo pendiente de inscripción.</li>}
          </ul>
        </div>
      ) : (
        <div className="grid gap-3 sm:grid-cols-2">
          {ROLES_OPERATIVOS.map((codigo) => {
            const cantidad = operativos.filter((fila) => (fila.roles || []).includes(codigo)).length
            return (
              <button
                key={codigo}
                type="button"
                onClick={() => setRol(codigo)}
                className={cn('rounded-xl border p-4 text-left', rol === codigo ? 'border-primary bg-primary-soft/50' : 'border-line')}
              >
                <span className="block font-bold">{ROLES[codigo].corto}</span>
                <span className="mt-1 block text-sm text-ink-muted">{cantidad} colaborador(es) activo(s) de este rol se inscribirán.</span>
              </button>
            )
          })}
        </div>
      )}
      {error && <Alert tono="danger" className="mt-4">{error}</Alert>}
    </Modal>
  )
}

/** Catálogo de cursos para el administrador: consulta y gestión de inscripciones. */
export default function CoursesPage() {
  const { data, error, loading, recargar } = useApi('/api/admin/cursos')
  const [texto, setTexto] = useState('')
  const [detalle, setDetalle] = useState(null)
  const [cargando, setCargando] = useState(false)
  const [fallo, setFallo] = useState('')
  const [modal, setModal] = useState(false)

  const cursos = (data?.cursos || []).filter((c) => `${c.codigo} ${c.nombre} ${c.instructor}`.toLowerCase().includes(texto.trim().toLowerCase()))

  async function ver(id) {
    setCargando(true); setFallo(''); setDetalle({ id })
    try {
      const r = await api(`/api/admin/cursos/${id}`)
      setDetalle({ id, editor: r.editor })
    } catch (ex) { setFallo(ex.message) } finally { setCargando(false) }
  }

  async function trasInscribir() {
    setModal(false)
    await recargar()
    if (detalle?.id) await ver(detalle.id)
  }

  return (
    <div>
      <PageHeader
        breadcrumbs={[{ label: 'Administración', to: '/admin' }, { label: 'Cursos' }]}
        titulo="Cursos del campus"
        descripcion={PIE}
        acciones={<Badge tono="neutral" className="gap-1.5 px-3 py-1.5"><Users className="h-3.5 w-3.5" /> Inscripciones</Badge>}
      />
      <SearchInput valor={texto} alCambiar={setTexto} placeholder="Buscar por código, nombre o instructor…" className="mb-6 max-w-md" />
      {error && <Alert tono="danger" className="mb-4">{error.message}</Alert>}
      {loading && !data ? <SkeletonCards cantidad={3} /> : (
        <div className="grid gap-5 sm:grid-cols-2 xl:grid-cols-3">
          {cursos.map((curso) => (
            <CourseCard key={curso.id} curso={curso} mostrarEstado
              pie={<Button size="sm" variant="secondary" icon={Eye} className="mt-3 w-full" onClick={() => ver(curso.id)}>Ver detalle</Button>} />
          ))}
        </div>
      )}
      {!loading && cursos.length === 0 && <Card><EmptyState icono={BookOpen} titulo={texto ? 'Sin coincidencias' : 'Aún no hay cursos'} mensaje={texto ? 'Prueba con otra búsqueda.' : 'Los cursos aparecerán cuando un instructor los cree.'} /></Card>}

      <Drawer abierto={Boolean(detalle)} alCerrar={() => { setDetalle(null); setModal(false) }} titulo={detalle?.editor ? `${detalle.editor.codigo} · ${detalle.editor.nombre}` : 'Detalle del curso'} ancho="max-w-xl">
        <div>
          {fallo && <Alert tono="danger">{fallo}</Alert>}
          {cargando && <p className="text-sm text-ink-muted">Cargando…</p>}
          {detalle?.editor && <Detalle editor={detalle.editor} alInscribir={() => setModal(true)} />}
          <p className="mt-6 flex items-center gap-2 text-xs text-ink-faint"><Users className="h-3.5 w-3.5" /> {PIE}</p>
        </div>
      </Drawer>
      {detalle?.editor && (
        <ModalInscripcion
          abierto={modal}
          alCerrar={() => setModal(false)}
          cursoId={detalle.id}
          inscritos={detalle.editor.inscritos}
          alListo={trasInscribir}
        />
      )}
    </div>
  )
}
