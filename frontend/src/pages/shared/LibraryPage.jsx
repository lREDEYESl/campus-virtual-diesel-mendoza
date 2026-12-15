import { useEffect, useMemo, useState } from 'react'
import { AnimatePresence, motion } from 'framer-motion'
import { Download, ExternalLink, Eye, FileText, Image as ImagenIcono, LibraryBig, Link2, NotebookText, PlayCircle, Plus, Presentation, Trash2, Upload } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../api'
import { useAuth } from '../../context/AuthContext'
import { rolPrincipal, tieneRol } from '../../constants/roles'
import { useApi } from '../../hooks/useApi'
import { bytes, fecha } from '../../lib/format'
import { urlSegura } from '../../lib/url'
import {
  Alert, Badge, Button, Card, ConfirmDialog, EmptyState, Input, Modal, OriginField, ORIGEN_VACIO, PageHeader, SearchInput, Select, Skeleton, Textarea,
  anexarOrigen, errorDeOrigen,
} from '../../components/ui'

const TIPOS = {
  PDF: { etiqueta: 'PDF', icono: FileText, modo: 'archivo' },
  DOCUMENTO: { etiqueta: 'Documento', icono: FileText, modo: 'archivo' },
  PRESENTACION: { etiqueta: 'Presentación', icono: Presentation, modo: 'archivo' },
  IMAGEN: { etiqueta: 'Imagen', icono: ImagenIcono, modo: 'archivo' },
  DIAGRAMA: { etiqueta: 'Diagrama', icono: ImagenIcono, modo: 'archivo' },
  VIDEO: { etiqueta: 'Video', icono: PlayCircle, modo: 'ambos' },
  ENLACE: { etiqueta: 'Enlace externo', icono: Link2, modo: 'enlace' },
  SIMULADOR: { etiqueta: 'Simulador', icono: PlayCircle, modo: 'enlace' },
  NOTA_TECNICA: { etiqueta: 'Nota técnica', icono: NotebookText, modo: 'texto' },
}

const FORM_VACIO = { titulo: '', tipo: 'PDF', categoria: '', marca: '', descripcion: '', texto: '' }

function useRetardo(valor, ms = 300) {
  const [retardado, setRetardado] = useState(valor)
  useEffect(() => {
    const t = setTimeout(() => setRetardado(valor), ms)
    return () => clearTimeout(t)
  }, [valor, ms])
  return retardado
}

function Vista({ recurso }) {
  const { tipo, archivoUrl, nota, titulo } = recurso
  const enlace = urlSegura(recurso.enlace)
  const embed = urlSegura(recurso.embed)
  if (nota) return <div className="whitespace-pre-wrap rounded-xl bg-slate-50 p-4 text-sm leading-relaxed text-ink-soft">{nota}</div>
  if (embed) return <iframe title={titulo} src={embed} className="aspect-video w-full rounded-xl" allowFullScreen allow="accelerometer; autoplay; encrypted-media; picture-in-picture" />
  if (archivoUrl && ['IMAGEN', 'DIAGRAMA'].includes(tipo)) return <img src={archivoUrl} alt={titulo} className="mx-auto max-h-[70vh] rounded-xl object-contain" />
  if (archivoUrl && tipo === 'VIDEO') return <video src={archivoUrl} controls className="w-full rounded-xl" />
  if (archivoUrl && tipo === 'PDF') return <iframe title={titulo} src={archivoUrl} className="h-[70vh] w-full rounded-xl border border-line" />
  if (enlace) {
    return (
      <div className="rounded-xl bg-slate-50 p-5 text-sm">
        <p className="break-all text-ink-soft">{enlace}</p>
        <a href={enlace} target="_blank" rel="noopener noreferrer" className="mt-3 inline-flex h-10 items-center gap-2 rounded-xl bg-primary px-4 font-semibold text-white hover:bg-primary-hover"><ExternalLink className="h-4 w-4" /> Abrir enlace</a>
      </div>
    )
  }
  return <EmptyState titulo="Sin vista previa" mensaje="Este formato no se puede previsualizar. Descárgalo para abrirlo." icono={FileText} className="py-8" />
}

export default function LibraryPage() {
  const { usuario } = useAuth()
  const esInstructor = tieneRol(usuario, 'INSTRUCTOR')
  const rol = rolPrincipal(usuario)
  const [busqueda, setBusqueda] = useState('')
  const [tipo, setTipo] = useState('')
  const [marca, setMarca] = useState('')
  const [categoria, setCategoria] = useState('')
  const q = useRetardo(busqueda)
  const ruta = useMemo(() => {
    const p = new URLSearchParams()
    if (q.trim()) p.set('q', q.trim())
    if (tipo) p.set('tipo', tipo)
    if (marca) p.set('marca', marca)
    if (categoria) p.set('categoria', categoria)
    const qs = p.toString()
    return qs ? `/api/biblioteca?${qs}` : '/api/biblioteca'
  }, [q, tipo, marca, categoria])
  const { data, error, loading, recargar } = useApi(ruta)

  const [vista, setVista] = useState(null)
  const [formulario, setFormulario] = useState(null)
  const [origen, setOrigen] = useState(ORIGEN_VACIO)
  const [errorForm, setErrorForm] = useState('')
  const [guardando, setGuardando] = useState(false)
  const [borrar, setBorrar] = useState(null)
  const [borrando, setBorrando] = useState(false)

  const recursos = data?.recursos || []
  const modo = TIPOS[formulario?.tipo]?.modo || 'archivo'
  const inicio = rol === 'ROLE_ADMIN' ? '/admin' : rol === 'ROLE_INSTRUCTOR' ? '/instructor' : '/dashboard'
  const hayFiltros = Boolean(busqueda || tipo || marca || categoria)

  async function guardar(evento) {
    evento.preventDefault()
    setErrorForm('')
    if (formulario.titulo.trim().length < 3) { setErrorForm('Ponle un título al recurso (mínimo 3 caracteres).'); return }
    if (modo === 'texto') {
      if (!formulario.texto.trim()) { setErrorForm('Escribe el texto de la nota técnica.'); return }
    } else {
      const problema = errorDeOrigen(origen)
      if (problema) { setErrorForm(problema); return }
    }
    const datos = new FormData()
    datos.set('titulo', formulario.titulo.trim())
    datos.set('tipo', formulario.tipo)
    ;['categoria', 'marca', 'descripcion'].forEach((campo) => { if (formulario[campo].trim()) datos.set(campo, formulario[campo].trim()) })
    if (modo === 'texto') datos.set('texto', formulario.texto.trim())
    else anexarOrigen(datos, origen)
    setGuardando(true)
    try {
      const r = await api('/api/instructor/biblioteca', { method: 'POST', body: datos })
      toast.success(r.mensaje || 'Recurso agregado')
      setFormulario(null); setOrigen(ORIGEN_VACIO)
      await recargar()
    } catch (ex) { setErrorForm(ex.message) } finally { setGuardando(false) }
  }

  function abrirFormulario() { setErrorForm(''); setOrigen(ORIGEN_VACIO); setFormulario(FORM_VACIO) }

  function cambiarTipo(nuevo) {
    setFormulario({ ...formulario, tipo: nuevo })
    const destino = TIPOS[nuevo]?.modo
    // La nota técnica no lleva origen; los tipos de solo enlace descartan el archivo elegido.
    if (destino === 'texto') setOrigen(ORIGEN_VACIO)
    else if (destino === 'enlace' && origen.origen !== 'ENLACE') setOrigen({ origen: 'ENLACE', enlace: '', archivo: null })
  }

  async function eliminar() {
    setBorrando(true)
    try {
      const r = await api(`/api/instructor/biblioteca/${borrar.id}`, { method: 'DELETE' })
      toast.success(r.mensaje || 'Recurso eliminado')
      setBorrar(null)
      await recargar()
    } catch (ex) { toast.error(ex.message) } finally { setBorrando(false) }
  }

  return (
    <div>
      <PageHeader
        breadcrumbs={[{ label: 'Inicio', to: inicio }, { label: 'Biblioteca técnica' }]}
        titulo="Biblioteca técnica"
        descripcion="Fichas, manuales, diagramas, videos y notas técnicas del laboratorio, disponibles para todo el equipo."
        acciones={esInstructor && <Button icon={Plus} onClick={abrirFormulario}>Agregar recurso</Button>}
      />

      <Card className="mb-6 p-4">
        <div className="grid gap-3 md:grid-cols-[1.6fr_1fr_1fr_1fr]">
          <SearchInput valor={busqueda} alCambiar={setBusqueda} placeholder="Buscar por título o descripción…" />
          <Select aria-label="Filtrar por tipo" value={tipo} onChange={(e) => setTipo(e.target.value)}>
            <option value="">Todos los tipos</option>
            {(data?.tipos || []).map((t) => <option key={t} value={t}>{TIPOS[t]?.etiqueta || t}</option>)}
          </Select>
          <Select aria-label="Filtrar por marca" value={marca} onChange={(e) => setMarca(e.target.value)}>
            <option value="">Todas las marcas</option>
            {(data?.marcas || []).map((m) => <option key={m} value={m}>{m}</option>)}
          </Select>
          <Select aria-label="Filtrar por categoría" value={categoria} onChange={(e) => setCategoria(e.target.value)}>
            <option value="">Todas las categorías</option>
            {(data?.categorias || []).map((c) => <option key={c} value={c}>{c}</option>)}
          </Select>
        </div>
      </Card>

      {error && <Alert tono="danger" className="mb-4" titulo="No pudimos cargar la biblioteca">{error.message}</Alert>}
      {loading && !data ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">{[0, 1, 2].map((i) => <Skeleton key={i} className="h-44" />)}</div>
      ) : (
        <ul className="grid gap-4 sm:grid-cols-2 xl:grid-cols-3">
          <AnimatePresence initial={false}>
            {recursos.map((recurso) => {
              const Icono = TIPOS[recurso.tipo]?.icono || FileText
              const propio = esInstructor && (recurso.autorId == null || recurso.autorId === usuario?.id)
              return (
                <motion.li key={recurso.id} layout initial={{ opacity: 0, y: 10 }} animate={{ opacity: 1, y: 0 }} exit={{ opacity: 0 }} transition={{ duration: 0.22 }}
                  className="flex flex-col rounded-2xl border border-line bg-white p-4 shadow-card">
                  <div className="flex items-start gap-3">
                    <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-primary-soft text-primary"><Icono className="h-5 w-5" /></span>
                    <div className="min-w-0 flex-1">
                      <h3 className="line-clamp-2 font-bold leading-snug">{recurso.titulo}</h3>
                      <div className="mt-1.5 flex flex-wrap gap-1.5">
                        <Badge tono="primary">{TIPOS[recurso.tipo]?.etiqueta || recurso.tipo}</Badge>
                        {recurso.marca && <Badge tono="neutral">{recurso.marca}</Badge>}
                        {recurso.categoria && <Badge tono="info">{recurso.categoria}</Badge>}
                      </div>
                    </div>
                  </div>
                  {recurso.descripcion && recurso.descripcion !== recurso.titulo && <p className="mt-3 line-clamp-3 text-sm text-ink-muted">{recurso.descripcion}</p>}
                  <p className="mt-3 text-[11px] text-ink-faint">{recurso.autor ? `${recurso.autor} · ` : ''}{fecha(recurso.creadoEn)}{recurso.tamanoBytes ? ` · ${bytes(recurso.tamanoBytes)}` : ''}</p>
                  <div className="mt-auto flex flex-wrap gap-2 pt-4">
                    <Button size="sm" variant="secondary" icon={Eye} onClick={() => setVista(recurso)}>Vista previa</Button>
                    {recurso.tieneArchivo && <a href={`${recurso.archivoUrl}?descargar=true`} className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-line bg-white px-3 text-sm font-semibold text-ink-soft hover:bg-slate-50"><Download className="h-4 w-4" /> Descargar</a>}
                    {!recurso.tieneArchivo && urlSegura(recurso.enlace) && <a href={urlSegura(recurso.enlace)} target="_blank" rel="noopener noreferrer" className="inline-flex h-9 items-center gap-1.5 rounded-xl border border-line bg-white px-3 text-sm font-semibold text-ink-soft hover:bg-slate-50"><ExternalLink className="h-4 w-4" /> Abrir</a>}
                    {propio && <Button size="icon" variant="ghost" aria-label={`Eliminar ${recurso.titulo}`} className="ml-auto text-danger hover:bg-danger-soft" onClick={() => setBorrar(recurso)}><Trash2 className="h-4 w-4" /></Button>}
                  </div>
                </motion.li>
              )
            })}
          </AnimatePresence>
        </ul>
      )}
      {!loading && recursos.length === 0 && (
        <Card>
          <EmptyState icono={LibraryBig}
            titulo={hayFiltros ? 'Sin coincidencias' : 'La biblioteca aún no tiene recursos'}
            mensaje={hayFiltros ? 'Prueba con otra palabra o quita algún filtro.' : esInstructor ? 'Agrega el primer manual, ficha o nota técnica para el equipo.' : 'Cuando un instructor publique recursos técnicos, aparecerán aquí.'}
            accion={hayFiltros ? <Button variant="secondary" onClick={() => { setBusqueda(''); setTipo(''); setMarca(''); setCategoria('') }}>Limpiar filtros</Button> : esInstructor ? <Button icon={Plus} onClick={abrirFormulario}>Agregar recurso</Button> : null} />
        </Card>
      )}

      <Modal abierto={Boolean(vista)} alCerrar={() => setVista(null)} tamano="xl" titulo={vista?.titulo} descripcion={[vista?.marca, vista?.categoria].filter(Boolean).join(' · ') || undefined}
        pie={vista?.tieneArchivo ? <a href={`${vista.archivoUrl}?descargar=true`} className="inline-flex h-10 items-center gap-2 rounded-xl bg-primary px-4 text-sm font-semibold text-white hover:bg-primary-hover"><Download className="h-4 w-4" /> Descargar</a> : undefined}>
        {vista && <div className="space-y-3">{vista.descripcion && vista.descripcion !== vista.titulo && <p className="text-sm text-ink-muted">{vista.descripcion}</p>}<Vista recurso={vista} /></div>}
      </Modal>

      <Modal abierto={Boolean(formulario)} alCerrar={() => setFormulario(null)} tamano="lg" titulo="Agregar recurso técnico" descripcion="Elige el origen: enlace externo o archivo. Las notas técnicas se escriben como texto."
        pie={<><Button variant="secondary" onClick={() => setFormulario(null)}>Cancelar</Button><Button type="submit" form="form-biblioteca" icon={Upload} loading={guardando}>Guardar recurso</Button></>}>
        {formulario && (
          <form id="form-biblioteca" onSubmit={guardar} className="space-y-4">
            <div className="grid gap-4 sm:grid-cols-2">
              <Input label="Título" requerido value={formulario.titulo} onChange={(e) => setFormulario({ ...formulario, titulo: e.target.value })} autoFocus maxLength={200} />
              <Select label="Tipo de recurso" value={formulario.tipo} onChange={(e) => cambiarTipo(e.target.value)}>
                {Object.entries(TIPOS).map(([codigo, t]) => <option key={codigo} value={codigo}>{t.etiqueta}</option>)}
              </Select>
              <Input label="Marca / sistema" value={formulario.marca} onChange={(e) => setFormulario({ ...formulario, marca: e.target.value })} list="marcas-biblioteca" placeholder="Ej. Bosch, Denso, Scania" maxLength={120} />
              <Input label="Categoría" value={formulario.categoria} onChange={(e) => setFormulario({ ...formulario, categoria: e.target.value })} list="categorias-biblioteca" placeholder="Ej. Manuales, Torques, Esquemas" maxLength={80} />
            </div>
            <datalist id="marcas-biblioteca">{[...new Set([...(data?.catalogoMarcas || []), ...(data?.marcas || [])])].map((m) => <option key={m} value={m} />)}</datalist>
            <datalist id="categorias-biblioteca">{(data?.categorias || []).map((c) => <option key={c} value={c} />)}</datalist>
            <Textarea label="Descripción" rows={2} value={formulario.descripcion} onChange={(e) => setFormulario({ ...formulario, descripcion: e.target.value })} maxLength={2000} />
            {modo === 'texto' && <Textarea label="Texto de la nota técnica" requerido rows={8} value={formulario.texto} onChange={(e) => setFormulario({ ...formulario, texto: e.target.value })} />}
            {modo !== 'texto' && <OriginField valor={origen} alCambiar={(nuevo) => { setErrorForm(''); setOrigen(nuevo) }} soloEnlace={modo === 'enlace'} nombre="origen-biblioteca" />}
            {errorForm && <Alert tono="danger">{errorForm}</Alert>}
          </form>
        )}
      </Modal>

      <ConfirmDialog abierto={Boolean(borrar)} alCerrar={() => setBorrar(null)} peligro titulo="Eliminar recurso" textoConfirmar="Eliminar" cargando={borrando}
        mensaje={`Se eliminará «${borrar?.titulo || ''}» de la Biblioteca técnica para todo el equipo. Esta acción no se puede deshacer.`} alConfirmar={eliminar} />
    </div>
  )
}
