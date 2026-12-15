import { useEffect, useMemo, useState } from 'react'
import { CheckCircle2, Info, Rocket, Save, Sparkles } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../../api'
import { PORTADAS, portadaPorTema } from '../../../constants/media'
import { cn } from '../../../lib/cn'
import { Alert, Badge, Button, Card, CardBody, CardHeader, CourseCard, Input, Select, SmartImage, Textarea } from '../../../components/ui'

const VACIO = {
  codigo: '', nombre: '', descripcion: '', nivel: 'NIVEL INTERMEDIO', audienciaObjetivo: 'TECNICO',
  vigenciaMeses: 12, sinVencimiento: false, imagenPortada: '', instructorId: '', competencias: [],
}

const GRUPOS = [
  ['FABRICANTE', '1. Fabricante del sistema diésel'],
  ['APLICACION', '2. Aplicación vehicular, minería y transporte'],
  ['GESTION', '3. Gestión y atención al cliente'],
]

function aFormulario(editor, competencias) {
  if (!editor) return VACIO
  return {
    codigo: editor.codigo || '', nombre: editor.nombre || '', descripcion: editor.descripcion || '',
    nivel: editor.nivel || 'NIVEL INTERMEDIO', audienciaObjetivo: editor.audienciaObjetivo || 'TODOS',
    vigenciaMeses: editor.vigenciaMeses ?? 12, sinVencimiento: editor.vigenciaMeses == null,
    imagenPortada: editor.imagenPortada || '', instructorId: editor.instructorId || '',
    competencias: (competencias || []).filter((c) => c.seleccionada).map((c) => c.id),
  }
}

function validar(f) {
  const e = {}
  if (f.nombre.trim().length < 3) e.nombre = 'Escribe el nombre del programa (mínimo 3 caracteres).'
  if (f.nombre.length > 200) e.nombre = 'El nombre admite hasta 200 caracteres.'
  if (f.descripcion.trim().length < 10) e.descripcion = 'Describe el alcance con al menos 10 caracteres.'
  if (f.descripcion.length > 2000) e.descripcion = 'La descripción admite hasta 2000 caracteres.'
  if (f.codigo && !/^[A-Za-z0-9-]{3,40}$/.test(f.codigo.trim())) e.codigo = 'Usa 3 a 40 letras, números o guiones, sin espacios.'
  if (!f.sinVencimiento) {
    const meses = Number(f.vigenciaMeses)
    if (!Number.isInteger(meses) || meses < 1 || meses > 120) e.vigenciaMeses = 'Entre 1 y 120 meses.'
  }
  if (f.imagenPortada && !/^(https?:\/\/|\/)/.test(f.imagenPortada.trim())) e.imagenPortada = 'Debe ser una URL que empiece con http(s)://'
  return e
}

export default function ConfigTab({ editor, competencias, alGuardar, alPublicar, alArchivar }) {
  const [form, setForm] = useState(() => aFormulario(editor, competencias))
  const [tocado, setTocado] = useState({})
  const [guardando, setGuardando] = useState(false)
  const [error, setError] = useState('')
  const nuevo = !editor

  useEffect(() => {
    setForm(aFormulario(editor, competencias))
    setTocado({}); setError('')
  }, [editor?.id, competencias])

  const errores = useMemo(() => validar(form), [form])
  const ver = (campo) => (tocado[campo] ? errores[campo] : undefined)
  const poner = (campo) => (e) => setForm((f) => ({ ...f, [campo]: e.target.value }))
  const tocar = (campo) => () => setTocado((t) => ({ ...t, [campo]: true }))

  const portadaActiva = form.imagenPortada.trim() || portadaPorTema(form.codigo, form.nombre)

  async function enviar(evento) {
    evento.preventDefault()
    setTocado({ nombre: true, descripcion: true, codigo: true, vigenciaMeses: true, imagenPortada: true })
    if (Object.keys(errores).length) { setError('Revisa los campos marcados en rojo.'); return }
    setGuardando(true); setError('')
    const cuerpo = {
      codigo: form.codigo.trim() || null,
      nombre: form.nombre.trim(),
      descripcion: form.descripcion.trim(),
      nivel: form.nivel,
      audienciaObjetivo: form.audienciaObjetivo,
      sinVencimiento: form.sinVencimiento,
      vigenciaMeses: form.sinVencimiento ? null : Number(form.vigenciaMeses),
      imagenPortada: form.imagenPortada.trim() || null,
      instructorId: null,
      competencias: form.competencias,
    }
    try {
      if (nuevo) {
        const creado = await api('/api/instructor/cursos', { method: 'POST', body: cuerpo })
        toast.success('Curso creado en borrador. Ahora agrega módulos y contenidos.')
        await alGuardar(creado.id, true)
      } else {
        await api(`/api/instructor/cursos/${editor.id}`, { method: 'PUT', body: cuerpo })
        toast.success('Cambios guardados')
        await alGuardar(editor.id, false)
      }
    } catch (ex) {
      setError(ex.message)
      toast.error(ex.message)
    } finally { setGuardando(false) }
  }

  const alternarCompetencia = (id) => setForm((f) => ({ ...f, competencias: f.competencias.includes(id) ? f.competencias.filter((c) => c !== id) : [...f.competencias, id] }))

  return (
    <form onSubmit={enviar} noValidate className="grid gap-6 xl:grid-cols-[minmax(0,1fr)_340px]">
      <div className="space-y-6">
        <Card>
          <CardHeader titulo="Datos del programa" descripcion="Lo esencial para que los colaboradores lo encuentren y lo entiendan." />
          <CardBody className="space-y-5">
            <Input label="Nombre oficial del programa" requerido value={form.nombre} onChange={poner('nombre')} onBlur={tocar('nombre')} error={ver('nombre')} placeholder="Ej. Diagnóstico y calibración de inyectores Common Rail Bosch" maxLength={200} />
            <div className="grid gap-5 sm:grid-cols-2">
              <Input label="Código" value={form.codigo} onChange={poner('codigo')} onBlur={tocar('codigo')} error={ver('codigo')} placeholder="Automático si lo dejas vacío"
                ayuda="Identificador único del curso, por ejemplo CRDI-BOSCH-301. Si lo omites, el sistema genera uno a partir del nombre." disabled={!nuevo && editor?.estado === 'PUBLICADO'} pista={!nuevo && editor?.estado === 'PUBLICADO' ? 'No se cambia con el curso publicado.' : undefined} />
              <Select label="Nivel" value={form.nivel} onChange={poner('nivel')}>
                <option value="NIVEL BASICO">Básico</option><option value="NIVEL INTERMEDIO">Intermedio</option><option value="NIVEL AVANZADO">Avanzado</option>
              </Select>
              <Select label="Audiencia" value={form.audienciaObjetivo} onChange={poner('audienciaObjetivo')} ayuda="Define a quién se dirige el curso. Puedes inscribir a cualquier colaborador igualmente.">
                <option value="TECNICO">Técnicos</option><option value="RECEPCIONISTA">Recepción</option><option value="TODOS">Todos</option>
              </Select>
            </div>
            <Textarea label="Alcance técnico y protocolos" requerido value={form.descripcion} onChange={poner('descripcion')} onBlur={tocar('descripcion')} error={ver('descripcion')} rows={4} maxLength={2000}
              contador={`${form.descripcion.length}/2000`} placeholder="¿Qué aprenderá el colaborador? Menciona sistemas, equipos de banco y resultados esperados." />
            <div className="flex flex-wrap items-start gap-5">
              <Input label="Vigencia del certificado (meses)" type="number" min={1} max={120} disabled={form.sinVencimiento} value={form.sinVencimiento ? '' : form.vigenciaMeses}
                onChange={poner('vigenciaMeses')} onBlur={tocar('vigenciaMeses')} error={ver('vigenciaMeses')} className="w-52" />
              <label className="mt-8 flex cursor-pointer items-center gap-2 text-sm font-medium">
                <input type="checkbox" className="h-4 w-4 accent-primary" checked={form.sinVencimiento} onChange={(e) => setForm((f) => ({ ...f, sinVencimiento: e.target.checked }))} />
                Sin vencimiento
              </label>
            </div>
          </CardBody>
        </Card>

        <Card>
          <CardHeader titulo="Portada del curso" descripcion="Elige una imagen representativa. Se muestra en el catálogo y en el panel del técnico." />
          <CardBody className="space-y-4">
            <div role="radiogroup" aria-label="Portada" className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              {PORTADAS.map((opcion) => {
                const activa = portadaActiva === opcion.url
                return (
                  <button key={opcion.clave} type="button" role="radio" aria-checked={activa} onClick={() => setForm((f) => ({ ...f, imagenPortada: opcion.url }))}
                    className={cn('group relative overflow-hidden rounded-xl border-2 text-left transition', activa ? 'border-primary ring-4 ring-primary/15' : 'border-transparent hover:border-slate-300')}>
                    <SmartImage src={opcion.url} titulo={opcion.etiqueta} alt={opcion.etiqueta} className="aspect-[4/3] w-full" />
                    <span className="absolute inset-x-0 bottom-0 bg-gradient-to-t from-ink/80 to-transparent px-2 pb-1.5 pt-6 text-[11px] font-bold text-white">{opcion.etiqueta}</span>
                    {activa && <CheckCircle2 className="absolute right-2 top-2 h-5 w-5 rounded-full bg-primary text-white" />}
                  </button>
                )
              })}
            </div>
            <Input label="O pega la URL de tu propia imagen" value={form.imagenPortada} onChange={poner('imagenPortada')} onBlur={tocar('imagenPortada')} error={ver('imagenPortada')} placeholder="https://…" pista="Déjalo vacío para usar la imagen sugerida según el tema del curso." />
          </CardBody>
        </Card>

        <Card>
          <CardHeader titulo="Matriz de competencias" descripcion="Las competencias que certifica este curso aparecerán en los reportes del administrador." />
          <CardBody className="space-y-5">
            {GRUPOS.map(([grupo, titulo]) => {
              const items = (competencias || []).filter((c) => c.grupo === grupo)
              if (!items.length) return null
              return (
                <div key={grupo}>
                  <p className="text-[11px] font-bold uppercase tracking-wide text-ink-muted">{titulo}</p>
                  <div className="mt-2 flex flex-wrap gap-2">
                    {items.map((item) => {
                      const activa = form.competencias.includes(item.id)
                      return (
                        <button key={item.id} type="button" aria-pressed={activa} onClick={() => alternarCompetencia(item.id)}
                          className={cn('rounded-full border px-3.5 py-1.5 text-xs font-bold transition', activa ? 'border-info bg-info-soft text-info-ink' : 'border-line bg-white text-ink-soft hover:border-slate-300')}>
                          {item.etiqueta}
                        </button>
                      )
                    })}
                  </div>
                </div>
              )
            })}
            {!(competencias || []).length && <p className="text-sm text-ink-muted">No hay competencias configuradas todavía.</p>}
          </CardBody>
        </Card>

        {error && <Alert tono="danger" titulo="No pudimos guardar el curso">{error}</Alert>}

        <div className="flex flex-wrap items-center justify-between gap-3">
          <div className="flex flex-wrap gap-2">
            {!nuevo && editor.estado !== 'PUBLICADO' && <Button variant="dark" icon={Rocket} onClick={alPublicar}>Publicar en el taller</Button>}
            {!nuevo && editor.estado !== 'ARCHIVADO' && <Button variant="ghost" className="text-danger hover:bg-danger-soft" onClick={alArchivar}>Archivar curso</Button>}
          </div>
          <Button type="submit" size="lg" loading={guardando} icon={nuevo ? Sparkles : Save}>{nuevo ? 'Crear curso' : 'Guardar cambios'}</Button>
        </div>
      </div>

      <aside className="xl:sticky xl:top-6 xl:self-start">
        <div className="mb-2 flex items-center justify-between">
          <p className="text-sm font-bold">Vista previa en vivo</p>
          <Badge tono="neutral">{nuevo ? 'Nuevo' : editor.estado}</Badge>
        </div>
        <CourseCard
          curso={{ codigo: form.codigo.trim().toUpperCase() || 'AUTO-000', nombre: form.nombre.trim() || 'Nombre del programa', descripcion: form.descripcion.trim() || 'La descripción de tu curso aparecerá aquí.', nivel: form.nivel, imagenPortada: portadaActiva }}
          avance={0} etiqueta={form.audienciaObjetivo === 'TODOS' ? 'General' : form.audienciaObjetivo === 'TECNICO' ? 'Técnicos' : 'Recepción'}
        />
        <p className="mt-3 flex gap-2 text-xs text-ink-muted"><Info className="mt-0.5 h-3.5 w-3.5 shrink-0" /> Así verán el curso los colaboradores en su panel.</p>
      </aside>
    </form>
  )
}
