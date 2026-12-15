import { useState } from 'react'
import { UserPlus, UsersRound } from 'lucide-react'
import { toast } from 'sonner'
import { api } from '../../../api'
import { ROLES } from '../../../constants/roles'
import { Alert, Avatar, Button, Card, CardBody, CardHeader, ConfirmDialog, EmptyState, Select } from '../../../components/ui'

export default function EnrollmentsTab({ editor, personas, cursoId, alCambiar }) {
  const [usuarioId, setUsuarioId] = useState('')
  const [masivo, setMasivo] = useState(null)
  const [trabajando, setTrabajando] = useState(false)
  const [error, setError] = useState('')
  const inscritos = editor.inscritos || []

  async function inscribir(e) {
    e.preventDefault()
    if (!usuarioId) { setError('Elige a un colaborador.'); return }
    setTrabajando(true); setError('')
    try {
      await api(`/api/instructor/cursos/${cursoId}/inscripciones`, { method: 'POST', body: { usuarioId: Number(usuarioId) } })
      toast.success('Colaborador inscrito')
      setUsuarioId('')
      await alCambiar()
    } catch (ex) { setError(ex.message) } finally { setTrabajando(false) }
  }

  async function inscribirRol() {
    setTrabajando(true)
    try {
      const r = await api(`/api/instructor/cursos/${cursoId}/inscripciones/rol`, { method: 'POST', body: { rol: masivo } })
      toast.success(`${r.creadas} inscripciones nuevas`)
      setMasivo(null)
      await alCambiar()
    } catch (ex) { toast.error(ex.message) } finally { setTrabajando(false) }
  }

  return (
    <div className="grid gap-6 lg:grid-cols-2">
      <div className="space-y-6">
        <Card>
          <CardHeader titulo="Inscribir colaborador" descripcion="El curso debe estar publicado para que el alumno lo vea." />
          <form onSubmit={inscribir}>
            <CardBody className="space-y-4">
              <Select label="Colaborador" value={usuarioId} onChange={(e) => setUsuarioId(e.target.value)}>
                <option value="">Selecciona…</option>
                {(personas || []).map((p) => <option key={p.id} value={p.id}>{p.nombre} · {p.puesto}</option>)}
              </Select>
              {error && <Alert tono="danger">{error}</Alert>}
            </CardBody>
            <div className="flex justify-end border-t border-line px-5 py-3"><Button type="submit" icon={UserPlus} loading={trabajando}>Inscribir</Button></div>
          </form>
        </Card>
        <Card>
          <CardHeader titulo="Inscripción masiva por rol" descripcion="Inscribe a todos los colaboradores activos de un rol." />
          <CardBody className="grid gap-2 sm:grid-cols-2">
            {['ROLE_TECNICO', 'ROLE_RECEPCIONISTA'].map((rol) => (
              <Button key={rol} variant="secondary" icon={UsersRound} onClick={() => setMasivo(rol)}>{ROLES[rol].corto}</Button>
            ))}
          </CardBody>
        </Card>
      </div>
      <Card className="self-start">
        <CardHeader titulo="Inscritos" descripcion={`${inscritos.length} colaboradores`} />
        <ul className="divide-y divide-line">
          {inscritos.map((nombre, i) => (
            <li key={`${nombre}-${i}`} className="flex items-center gap-3 px-5 py-3"><Avatar nombre={nombre} tamano="sm" /><span className="text-sm font-semibold">{nombre}</span></li>
          ))}
          {inscritos.length === 0 && <li><EmptyState titulo="Nadie inscrito aún" mensaje="Inscribe a colaboradores individualmente o por rol." className="py-8" /></li>}
        </ul>
      </Card>
      <ConfirmDialog abierto={Boolean(masivo)} alCerrar={() => setMasivo(null)} alConfirmar={inscribirRol} cargando={trabajando}
        titulo="Inscripción masiva" textoConfirmar="Inscribir a todos"
        mensaje={`Se inscribirá a todos los colaboradores activos con rol ${masivo ? ROLES[masivo].corto : ''} que aún no estén en este curso.`} />
    </div>
  )
}
