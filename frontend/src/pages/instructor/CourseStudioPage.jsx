import { useCallback, useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { motion } from 'framer-motion'
import { ClipboardList, FilePlus2, FolderTree, Settings2, Users } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { portadaPorTema } from '../../constants/media'
import { useApi } from '../../hooks/useApi'
import { cn } from '../../lib/cn'
import {
  Alert, Badge, Button, ConfirmDialog, EmptyState, PageHeader, SearchInput, Skeleton, SmartImage, Tabs, TONO_ESTADO,
} from '../../components/ui'
import ConfigTab from './studio/ConfigTab'
import MaterialsTab from './studio/MaterialsTab'
import EvaluationTab from './studio/EvaluationTab'
import EnrollmentsTab from './studio/EnrollmentsTab'

function ListaCursos({ cursos, seleccionado, alElegir, alCrear, cargando }) {
  const [q, setQ] = useState('')
  const visibles = cursos.filter((c) => `${c.codigo} ${c.nombre}`.toLowerCase().includes(q.trim().toLowerCase()))
  return (
    <aside className="space-y-3 xl:sticky xl:top-6 xl:self-start">
      <Button onClick={alCrear} icon={FilePlus2} className="w-full">Nuevo curso</Button>
      <SearchInput valor={q} alCambiar={setQ} placeholder="Buscar curso…" />
      <ul className="scroll-thin max-h-[60vh] space-y-2 overflow-y-auto pr-1">
        {cargando && [0, 1, 2].map((i) => <li key={i}><Skeleton className="h-20" /></li>)}
        {visibles.map((curso) => {
          const activo = curso.id === seleccionado
          return (
            <li key={curso.id}>
              <motion.button
                type="button" onClick={() => alElegir(curso.id)} whileHover={{ x: 2 }} aria-current={activo}
                className={cn('flex w-full gap-3 rounded-xl border p-2.5 text-left transition', activo ? 'border-primary bg-primary-soft/50 ring-2 ring-primary/15' : 'border-line bg-white hover:border-slate-300')}
              >
                <SmartImage src={curso.imagenPortada || portadaPorTema(curso.codigo, curso.nombre)} titulo={curso.codigo} className="h-16 w-16 shrink-0 rounded-lg" />
                <span className="min-w-0 flex-1">
                  <span className="block truncate font-mono text-[11px] font-bold text-ink-muted">{curso.codigo}</span>
                  <span className="line-clamp-2 text-sm font-bold leading-snug">{curso.nombre}</span>
                  <Badge tono={TONO_ESTADO[curso.estado] || 'neutral'} punto className="mt-1">{curso.estado}</Badge>
                </span>
              </motion.button>
            </li>
          )
        })}
        {!cargando && visibles.length === 0 && <li className="rounded-xl border border-dashed border-line p-4 text-center text-sm text-ink-muted">{cursos.length ? 'Sin coincidencias.' : 'Aún no tienes cursos.'}</li>}
      </ul>
    </aside>
  )
}

export default function CourseStudioPage() {
  const [params, setParams] = useSearchParams()
  const lista = useApi('/api/instructor/cursos')
  const [seleccionado, setSeleccionado] = useState(params.get('curso') ? Number(params.get('curso')) : null)
  const [modoNuevo, setModoNuevo] = useState(params.get('nuevo') === '1')
  const [pestana, setPestana] = useState('config')
  const [detalle, setDetalle] = useState(null)
  const [cargandoDetalle, setCargandoDetalle] = useState(false)
  const [errorDetalle, setErrorDetalle] = useState('')
  const [confirmar, setConfirmar] = useState(null)
  const [trabajando, setTrabajando] = useState(false)

  const cursos = lista.data?.cursos || []

  const cargarDetalle = useCallback(async (id) => {
    if (!id) { setDetalle(null); return null }
    setCargandoDetalle(true); setErrorDetalle('')
    try {
      const datos = await api(`/api/instructor/cursos/${id}`)
      setDetalle(datos)
      return datos
    } catch (ex) { setErrorDetalle(ex.message); setDetalle(null); return null } finally { setCargandoDetalle(false) }
  }, [])

  useEffect(() => { cargarDetalle(seleccionado) }, [seleccionado, cargarDetalle])

  // Primer curso seleccionado automáticamente cuando no se pidió "nuevo".
  useEffect(() => {
    if (!lista.loading && !seleccionado && !modoNuevo && cursos.length > 0) setSeleccionado(cursos[0].id)
  }, [lista.loading, cursos, seleccionado, modoNuevo])

  useEffect(() => {
    if (params.get('nuevo') === '1' || params.get('curso')) setParams({}, { replace: true })
  }, [params, setParams])

  function elegir(id) { setModoNuevo(false); setSeleccionado(id); setPestana('config') }
  function crear() { setModoNuevo(true); setSeleccionado(null); setDetalle(null); setPestana('config') }

  async function alGuardar(id, esNuevo) {
    await lista.recargar(true)
    if (esNuevo) { setModoNuevo(false); setSeleccionado(id); setPestana('materiales') } else await cargarDetalle(id)
  }

  const refrescar = useCallback(async () => {
    await Promise.all([lista.recargar(true), cargarDetalle(seleccionado)])
  }, [lista, cargarDetalle, seleccionado])

  async function publicar() {
    try {
      await api(`/api/instructor/cursos/${seleccionado}/publicar`, { method: 'POST' })
      toast.success('Curso publicado. Ya está disponible para los inscritos.')
      await refrescar()
    } catch (ex) { toast.error(ex.message) }
  }

  async function archivar() {
    setTrabajando(true)
    try {
      await api(`/api/instructor/cursos/${seleccionado}`, { method: 'DELETE' })
      toast.success('Curso archivado. El historial se conserva.')
      setConfirmar(null)
      await refrescar()
    } catch (ex) { toast.error(ex.message) } finally { setTrabajando(false) }
  }

  const editor = detalle?.editor || null
  const enEdicion = Boolean(seleccionado) && !modoNuevo
  const pestanas = useMemo(() => [
    { id: 'config', label: 'Configuración', icono: Settings2 },
    { id: 'materiales', label: 'Módulos y materiales', icono: FolderTree, contador: editor?.modulos?.length },
    { id: 'eval', label: 'Evaluaciones', icono: ClipboardList, contador: editor?.evaluaciones?.length },
    { id: 'inscripciones', label: 'Inscripciones', icono: Users, contador: editor?.inscritos?.length },
  ], [editor])

  const competencias = enEdicion ? detalle?.competencias : lista.data?.competencias

  return (
    <div>
      <PageHeader
        breadcrumbs={[{ label: 'Instructor', to: '/instructor' }, { label: 'Cursos' }, ...(editor ? [{ label: editor.codigo }] : modoNuevo ? [{ label: 'Nuevo curso' }] : [])]}
        titulo={modoNuevo ? 'Nuevo curso' : editor ? editor.nombre : 'Estudio de cursos'}
        descripcion={modoNuevo ? 'Completa los datos básicos; podrás agregar módulos, contenidos y evaluaciones enseguida.' : 'Diseña el programa, sube materiales, arma las evaluaciones e inscribe a tu equipo.'}
        acciones={editor && <Badge tono={TONO_ESTADO[editor.estado] || 'neutral'} punto className="px-3 py-1 text-xs">{editor.estado}</Badge>}
      />

      {lista.error && <Alert tono="danger" className="mb-6" accion={<Button size="sm" variant="secondary" onClick={() => lista.recargar()}>Reintentar</Button>}>{lista.error.message}</Alert>}

      <div className="grid gap-6 xl:grid-cols-[300px_minmax(0,1fr)]">
        <ListaCursos cursos={cursos} seleccionado={enEdicion ? seleccionado : null} alElegir={elegir} alCrear={crear} cargando={lista.loading && !lista.data} />

        <section className="min-w-0 space-y-5">
          {!modoNuevo && !seleccionado && !lista.loading && cursos.length === 0 && (
            <div className="rounded-2xl border border-line bg-white">
              <EmptyState titulo="Crea tu primer curso" mensaje="Define el programa, elige una portada y agrega los módulos. Te guiamos paso a paso." accion={<Button icon={FilePlus2} onClick={crear}>Crear curso</Button>} />
            </div>
          )}

          {(modoNuevo || enEdicion) && (
            <>
              {!modoNuevo && <Tabs items={pestanas} activo={pestana} alCambiar={setPestana} idLayout="tabs-estudio" />}
              {errorDetalle && <Alert tono="danger">{errorDetalle}</Alert>}
              {cargandoDetalle && !editor && !modoNuevo ? (
                <div className="space-y-4"><Skeleton className="h-64" /><Skeleton className="h-48" /></div>
              ) : (
                <motion.div key={`${modoNuevo ? 'nuevo' : seleccionado}-${pestana}`} initial={{ opacity: 0, y: 8 }} animate={{ opacity: 1, y: 0 }} transition={{ duration: 0.25 }}>
                  {(modoNuevo || pestana === 'config') && (
                    <ConfigTab
                      editor={modoNuevo ? null : editor} competencias={competencias}
                      alGuardar={alGuardar} alPublicar={publicar} alArchivar={() => setConfirmar('archivar')}
                    />
                  )}
                  {!modoNuevo && editor && pestana === 'materiales' && <MaterialsTab editor={editor} cursoId={editor.id} alCambiar={refrescar} />}
                  {!modoNuevo && editor && pestana === 'eval' && <EvaluationTab key={editor.id} editor={editor} alCambiar={refrescar} />}
                  {!modoNuevo && editor && pestana === 'inscripciones' && <EnrollmentsTab editor={editor} personas={detalle?.personas} cursoId={editor.id} alCambiar={refrescar} />}
                </motion.div>
              )}
            </>
          )}
        </section>
      </div>

      <ConfirmDialog
        abierto={confirmar === 'archivar'} alCerrar={() => setConfirmar(null)} alConfirmar={archivar} cargando={trabajando} peligro
        titulo="Archivar curso" textoConfirmar="Archivar"
        mensaje="El curso dejará de estar disponible para nuevas inscripciones. Las constancias y el historial de los alumnos se conservan."
      />
    </div>
  )
}
