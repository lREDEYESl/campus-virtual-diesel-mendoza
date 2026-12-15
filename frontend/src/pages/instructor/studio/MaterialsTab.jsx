import { useState } from 'react'
import { BookText, FileText, FolderPlus, Link2, ListPlus, Paperclip, PlayCircle, Plus, Save, Trash2 } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../../api'
import {
  Alert, Badge, Button, Card, CardHeader, ConfirmDialog, EmptyState, Input, Modal, OriginField, ORIGEN_VACIO, Select, Textarea, anexarOrigen, errorDeOrigen,
} from '../../../components/ui'

// El tercer valor indica si el tipo solo admite enlace externo.
const TIPOS = [
  ['PDF', 'PDF / ficha técnica', false], ['VIDEO', 'Video', false], ['DOCUMENTO', 'Documento', false], ['IMAGEN', 'Imagen', false],
  ['DIAGRAMA', 'Diagrama', false], ['PRESENTACION', 'Presentación', false], ['ENLACE', 'Enlace externo', true], ['SIMULADOR', 'Simulador', true],
]
const CONTENIDO_VACIO = { titulo: '', tipo: 'PDF', descripcion: '' }
const soloEnlaceDe = (tipo) => Boolean(TIPOS.find(([codigo]) => codigo === tipo)?.[2])

function iconoDe(tipo) {
  if (tipo === 'VIDEO') return PlayCircle
  if (tipo === 'ENLACE' || tipo === 'SIMULADOR') return Link2
  return FileText
}

export default function MaterialsTab({ editor, cursoId, alCambiar }) {
  const [modulo, setModulo] = useState('')
  const [dialogo, setDialogo] = useState(null)
  const [trabajando, setTrabajando] = useState(false)
  const [error, setError] = useState('')
  const LECCION_VACIA = { titulo: '', duracionEstimadaMin: 20, contenidoTeorico: '' }
  const [leccion, setLeccion] = useState(LECCION_VACIA)
  const [borrar, setBorrar] = useState(null)
  const [contenido, setContenido] = useState(CONTENIDO_VACIO)
  const [origen, setOrigen] = useState(ORIGEN_VACIO)

  async function ejecutar(accion, mensaje) {
    setTrabajando(true); setError('')
    try {
      await accion()
      toast.success(mensaje)
      await alCambiar()
      return true
    } catch (ex) { setError(ex.message); toast.error(ex.message); return false } finally { setTrabajando(false) }
  }

  async function agregarModulo(evento) {
    evento.preventDefault()
    if (modulo.trim().length < 3) { setError('El título del módulo necesita al menos 3 caracteres.'); return }
    const ok = await ejecutar(() => api(`/api/instructor/cursos/${cursoId}/modulos`, { method: 'POST', body: { titulo: modulo.trim() } }), 'Módulo agregado')
    if (ok) setModulo('')
  }

  async function guardarLeccion(evento) {
    evento.preventDefault()
    if (leccion.titulo.trim().length < 3) { setError('El título de la lección necesita al menos 3 caracteres.'); return }
    const cuerpo = { titulo: leccion.titulo.trim(), duracionEstimadaMin: Number(leccion.duracionEstimadaMin) || 20, contenidoTeorico: leccion.contenidoTeorico.trim() || null }
    const edicion = dialogo.tipo === 'leccion-editar'
    const ok = await ejecutar(
      () => api(edicion ? `/api/instructor/lecciones/${dialogo.id}` : `/api/instructor/modulos/${dialogo.id}/lecciones`, { method: edicion ? 'PUT' : 'POST', body: cuerpo }),
      edicion ? 'Lección actualizada' : 'Lección agregada')
    if (ok) { setDialogo(null); setLeccion(LECCION_VACIA) }
  }

  const soloEnlace = soloEnlaceDe(contenido.tipo)

  function cambiarTipo(tipo) {
    setContenido({ ...contenido, tipo })
    // Un tipo que solo admite enlace descarta el archivo que se hubiera elegido.
    if (soloEnlaceDe(tipo) && origen.origen !== 'ENLACE') setOrigen({ origen: 'ENLACE', enlace: '', archivo: null })
  }

  async function agregarContenido(evento) {
    evento.preventDefault()
    if (contenido.titulo.trim().length < 3) { setError('Ponle un título al contenido (mínimo 3 caracteres).'); return }
    const problema = errorDeOrigen(origen)
    if (problema) { setError(problema); return }
    const datos = new FormData()
    datos.set('titulo', contenido.titulo.trim())
    datos.set('tipo', contenido.tipo)
    datos.set('descripcion', contenido.descripcion)
    anexarOrigen(datos, origen)
    const ok = await ejecutar(() => api(`/api/instructor/lecciones/${dialogo.id}/contenidos`, { method: 'POST', body: datos }), 'Contenido agregado')
    if (ok) { setDialogo(null); setContenido(CONTENIDO_VACIO); setOrigen(ORIGEN_VACIO) }
  }

  const modulos = editor.modulos || []
  const abrir = (tipo, id, titulo) => { setError(''); setLeccion(LECCION_VACIA); setContenido(CONTENIDO_VACIO); setOrigen(ORIGEN_VACIO); setDialogo({ tipo, id, titulo }) }
  const editarLeccion = (item) => { setError(''); setLeccion({ titulo: item.titulo, duracionEstimadaMin: item.duracionMin || 20, contenidoTeorico: item.contenidoTeorico || '' }); setDialogo({ tipo: 'leccion-editar', id: item.id, titulo: item.titulo }) }

  return (
    <div className="space-y-5">
      <Card>
        <CardHeader titulo="Estructura del curso" descripcion="Módulo → lección → contenidos (PDF, video, imágenes, enlaces)." />
        <form onSubmit={agregarModulo} className="flex flex-col gap-3 border-b border-line p-5 sm:flex-row">
          <Input value={modulo} onChange={(e) => setModulo(e.target.value)} placeholder="Título del nuevo módulo, ej. Diagnóstico en banco EPS" aria-label="Título del módulo" />
          <Button type="submit" icon={FolderPlus} loading={trabajando} className="sm:w-48">Agregar módulo</Button>
        </form>
        {error && <div className="p-5 pb-0"><Alert tono="danger">{error}</Alert></div>}
        <div className="space-y-4 p-5">
          {modulos.map((mod) => (
            <article key={mod.id} className="rounded-xl border border-line">
              <header className="flex flex-wrap items-center justify-between gap-2 rounded-t-xl bg-slate-50 px-4 py-3">
                <h3 className="font-bold"><span className="mr-2 text-primary">{mod.orden}.</span>{mod.titulo}</h3>
                <Button size="sm" variant="secondary" icon={ListPlus} onClick={() => abrir('leccion', mod.id, mod.titulo)}>Agregar lección</Button>
              </header>
              <div className="divide-y divide-line">
                {(mod.lecciones || []).map((item) => (
                  <div key={item.id} className="px-4 py-3">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <p className="text-sm font-semibold">{item.orden}. {item.titulo} {item.duracionMin ? <span className="ml-1 text-xs font-normal text-ink-muted">· {item.duracionMin} min</span> : null}</p>
                      <div className="flex gap-1">
                        <Button size="sm" variant="ghost" icon={BookText} onClick={() => editarLeccion(item)}>{item.contenidoTeorico ? 'Teoría y datos' : 'Agregar teoría'}</Button>
                        <Button size="sm" variant="ghost" icon={Paperclip} onClick={() => abrir('contenido', item.id, item.titulo)}>Material</Button>
                      </div>
                    </div>
                    <ul className="mt-2 flex flex-wrap gap-2">
                      {(item.contenidos || []).map((c) => {
                        const Icono = iconoDe(c.tipo)
                        return (
                          <li key={c.id}>
                            <Badge tono="neutral" className="gap-1.5 py-1"><Icono className="h-3 w-3" /> {c.tipo} · {c.titulo}
                              <button type="button" aria-label={`Eliminar ${c.titulo}`} onClick={() => setBorrar(c)} className="ml-1 rounded-full p-0.5 text-ink-faint hover:bg-danger-soft hover:text-danger"><Trash2 className="h-3 w-3" /></button>
                            </Badge>
                          </li>
                        )
                      })}
                      {(item.contenidos || []).length === 0 && <li className="text-xs text-ink-faint">Sin contenidos todavía.</li>}
                    </ul>
                  </div>
                ))}
                {(mod.lecciones || []).length === 0 && <p className="px-4 py-4 text-sm text-ink-muted">Este módulo aún no tiene lecciones.</p>}
              </div>
            </article>
          ))}
          {modulos.length === 0 && <EmptyState titulo="Empieza creando un módulo" mensaje="Un curso necesita al menos un módulo con una lección para poder publicarse." icono={FolderPlus} />}
        </div>
      </Card>

      <Modal abierto={dialogo?.tipo === 'leccion' || dialogo?.tipo === 'leccion-editar'} alCerrar={() => setDialogo(null)} tamano="lg"
        titulo={dialogo?.tipo === 'leccion-editar' ? 'Editar lección' : 'Nueva lección'} descripcion={dialogo?.titulo}
        pie={<><Button variant="secondary" onClick={() => setDialogo(null)}>Cancelar</Button><Button type="submit" form="form-leccion" loading={trabajando} icon={dialogo?.tipo === 'leccion-editar' ? Save : Plus}>{dialogo?.tipo === 'leccion-editar' ? 'Guardar cambios' : 'Agregar'}</Button></>}>
        <form id="form-leccion" onSubmit={guardarLeccion} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-[1fr_12rem]">
            <Input label="Título de la lección" requerido value={leccion.titulo} onChange={(e) => setLeccion({ ...leccion, titulo: e.target.value })} autoFocus />
            <Input label="Duración estimada (min)" type="number" min={1} value={leccion.duracionEstimadaMin} onChange={(e) => setLeccion({ ...leccion, duracionEstimadaMin: e.target.value })} />
          </div>
          <Textarea label="Contenido teórico (opcional)" rows={10} value={leccion.contenidoTeorico} onChange={(e) => setLeccion({ ...leccion, contenidoTeorico: e.target.value })}
            ayuda="Explicación en texto que verá el participante junto a los archivos descargables. Usa líneas en blanco para separar párrafos y «- » para listas." />
          {error && <Alert tono="danger">{error}</Alert>}
        </form>
      </Modal>

      <Modal abierto={dialogo?.tipo === 'contenido'} alCerrar={() => setDialogo(null)} tamano="md" titulo="Agregar contenido" descripcion={dialogo?.titulo}
        pie={<><Button variant="secondary" onClick={() => setDialogo(null)}>Cancelar</Button><Button type="submit" form="form-contenido" loading={trabajando} icon={Plus}>Agregar contenido</Button></>}>
        <form id="form-contenido" onSubmit={agregarContenido} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <Input label="Título" requerido value={contenido.titulo} onChange={(e) => setContenido({ ...contenido, titulo: e.target.value })} autoFocus />
            <Select label="Tipo de contenido" value={contenido.tipo} onChange={(e) => cambiarTipo(e.target.value)} ayuda="Los enlaces y simuladores solo admiten enlace externo; el resto puede ser un enlace o un archivo.">
              {TIPOS.map(([codigo, etiqueta]) => <option key={codigo} value={codigo}>{etiqueta}</option>)}
            </Select>
          </div>
          <Textarea label="Descripción" rows={2} value={contenido.descripcion} onChange={(e) => setContenido({ ...contenido, descripcion: e.target.value })} />
          <OriginField valor={origen} alCambiar={(nuevo) => { setError(''); setOrigen(nuevo) }} soloEnlace={soloEnlace} nombre="origen-contenido" />
          {error && <Alert tono="danger">{error}</Alert>}
        </form>
      </Modal>
      <ConfirmDialog abierto={Boolean(borrar)} alCerrar={() => setBorrar(null)} peligro titulo="Eliminar material" textoConfirmar="Eliminar" cargando={trabajando}
        mensaje={`Se quitará «${borrar?.titulo || ''}» de la lección. Esta acción no se puede deshacer.`}
        alConfirmar={async () => { await ejecutar(() => api(`/api/instructor/contenidos/${borrar.id}`, { method: 'DELETE' }), 'Material eliminado'); setBorrar(null) }} />
    </div>
  )
}
